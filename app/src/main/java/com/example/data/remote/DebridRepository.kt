package com.example.data.remote

import com.example.data.model.ConversionProvider
import com.example.data.model.DebridAccountStatus
import com.example.data.model.ParsedTorrent
import com.example.data.model.StreamFileItem
import com.example.domain.TorrentParser
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class DebridConversionResult(
    val directUrl: String,
    val statusLabel: String,
    val resolvedName: String,
    val totalSizeBytes: Long,
    val files: List<StreamFileItem>,
    val isHttpsDirect: Boolean
)

class DebridRepository {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val realDebridApi: RealDebridApi = Retrofit.Builder()
        .baseUrl("https://api.real-debrid.com/rest/1.0/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(RealDebridApi::class.java)

    private val allDebridApi: AllDebridApi = Retrofit.Builder()
        .baseUrl("https://api.alldebrid.com/v4/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AllDebridApi::class.java)

    private val torBoxApi: TorBoxApi = Retrofit.Builder()
        .baseUrl("https://api.torbox.app/v1/api/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(TorBoxApi::class.java)

    suspend fun downloadTorrentBytes(url: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(url).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("HTTP ${response.code} al descargar el .torrent")
                    )
                }
                val bytes = response.body?.bytes()
                    ?: return@withContext Result.failure(IOException("Respuesta vacía del servidor"))
                Result.success(bytes)
            }
        } catch (e: Exception) {
            Result.failure(IOException("No se pudo descargar el archivo .torrent: ${e.message}"))
        }
    }

    suspend fun verifyAccount(
        provider: ConversionProvider,
        apiKey: String
    ): DebridAccountStatus = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext DebridAccountStatus(
                provider = provider,
                isConnected = false,
                errorMessage = "Introduce tu token API antes de verificar."
            )
        }
        val bearer = "Bearer $cleanKey"
        try {
            when (provider) {
                ConversionProvider.STREMIO_DIRECT -> DebridAccountStatus(
                    provider = provider,
                    isConnected = true,
                    username = "Modo directo",
                    plan = "Sin clave API"
                )

                ConversionProvider.REAL_DEBRID -> {
                    val user = realDebridApi.getUser(bearer)
                    DebridAccountStatus(
                        provider = provider,
                        isConnected = true,
                        username = user.username ?: user.email ?: "Usuario Real-Debrid",
                        plan = (user.type ?: "free").replaceFirstChar { it.uppercase(Locale.ROOT) },
                        expirationText = formatIsoDate(user.expiration)
                    )
                }

                ConversionProvider.ALL_DEBRID -> {
                    val resp = allDebridApi.getUser(bearer)
                    if (resp.status != "success") {
                        return@withContext DebridAccountStatus(
                            provider = provider,
                            isConnected = false,
                            errorMessage = resp.error?.message ?: "Token de AllDebrid inválido."
                        )
                    }
                    val u = resp.data?.user
                    DebridAccountStatus(
                        provider = provider,
                        isConnected = true,
                        username = u?.username ?: u?.email ?: "Usuario AllDebrid",
                        plan = if (u?.isPremium == true) "Premium" else "Gratis",
                        expirationText = if ((u?.premiumUntil ?: 0L) > 0L) {
                            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                .format(Date(u!!.premiumUntil * 1000L))
                        } else ""
                    )
                }

                ConversionProvider.TORBOX -> {
                    val resp = torBoxApi.getMe(bearer)
                    if (!resp.success || resp.data == null) {
                        return@withContext DebridAccountStatus(
                            provider = provider,
                            isConnected = false,
                            errorMessage = resp.detail ?: resp.error ?: "Token de TorBox inválido."
                        )
                    }
                    val planName = when (resp.data.plan) {
                        1 -> "Essential"
                        2 -> "Pro"
                        3 -> "Standard"
                        else -> "Gratis"
                    }
                    DebridAccountStatus(
                        provider = provider,
                        isConnected = true,
                        username = resp.data.email ?: "Usuario TorBox",
                        plan = planName,
                        expirationText = formatIsoDate(resp.data.premiumExpiresAt)
                    )
                }
            }
        } catch (e: HttpException) {
            DebridAccountStatus(
                provider = provider,
                isConnected = false,
                errorMessage = mapHttpError(e.code(), provider.displayName)
            )
        } catch (e: Exception) {
            DebridAccountStatus(
                provider = provider,
                isConnected = false,
                errorMessage = "Error de conexión: ${e.localizedMessage ?: "sin respuesta"}"
            )
        }
    }

    suspend fun convertWithDebrid(
        provider: ConversionProvider,
        apiKey: String,
        parsed: ParsedTorrent,
        videoFilesOnly: Boolean,
        onProgress: (stepLabel: String, percent: Int?) -> Unit
    ): Result<DebridConversionResult> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Configura tu token de ${provider.displayName} en la pestaña Servicios.")
            )
        }

        val bearer = "Bearer $cleanKey"
        try {
            when (provider) {
                ConversionProvider.REAL_DEBRID ->
                    convertRealDebrid(bearer, parsed, videoFilesOnly, onProgress)
                ConversionProvider.ALL_DEBRID ->
                    convertAllDebrid(bearer, parsed, onProgress)
                ConversionProvider.TORBOX ->
                    convertTorBox(cleanKey, bearer, parsed, videoFilesOnly, onProgress)
                ConversionProvider.STREMIO_DIRECT -> Result.failure(
                    IllegalStateException("Proveedor directo no usa API Debrid.")
                )
            }
        } catch (e: HttpException) {
            Result.failure(IOException(mapHttpError(e.code(), provider.displayName)))
        } catch (e: IOException) {
            Result.failure(IOException("Error de red con ${provider.displayName}: ${e.message}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun convertRealDebrid(
        bearer: String,
        parsed: ParsedTorrent,
        videoFilesOnly: Boolean,
        onProgress: (String, Int?) -> Unit
    ): Result<DebridConversionResult> {
        onProgress("Enviando magnet a Real-Debrid…", 18)
        val addResp = realDebridApi.addMagnet(bearer, parsed.canonicalMagnet)
        val torrentId = addResp.id
            ?: return Result.failure(IOException("Real-Debrid no devolvió un ID de torrent."))

        onProgress("Consultando lista de archivos…", 38)
        var info = realDebridApi.getTorrentInfo(bearer, torrentId)

        if (info.status == "waiting_files_selection" || info.status == "magnet_conversion") {
            var retries = 0
            while (info.status == "magnet_conversion" && retries < 8) {
                delay(1200)
                retries++
                info = realDebridApi.getTorrentInfo(bearer, torrentId)
                onProgress("Resolviendo metadatos del magnet…", 42 + retries * 2)
            }

            if (info.files.isNotEmpty()) {
                val chosenIds = if (videoFilesOnly) {
                    info.files.filter { TorrentParser.isVideoFileName(it.path) }.map { it.id }
                        .ifEmpty { info.files.map { it.id } }
                } else {
                    info.files.map { it.id }
                }
                onProgress("Seleccionando ${chosenIds.size} archivo(s) de video…", 58)
                realDebridApi.selectFiles(bearer, torrentId, chosenIds.joinToString(","))
                info = realDebridApi.getTorrentInfo(bearer, torrentId)
            }
        }

        // Wait briefly for instant-cached torrents to become ready
        var poll = 0
        while (info.links.isEmpty() && poll < 8) {
            if (info.status in setOf("error", "virus", "dead", "magnet_error")) {
                return Result.failure(IOException("Real-Debrid reportó estado: ${info.status}"))
            }
            val pct = (62 + info.progress * 0.25f).toInt().coerceIn(60, 88)
            onProgress("Preparando stream (${info.progress.toInt()}%)…", pct)
            delay(1500)
            poll++
            info = realDebridApi.getTorrentInfo(bearer, torrentId)
        }

        if (info.links.isEmpty()) {
            return Result.failure(
                IllegalStateException(
                    "El torrent se añadió a tu nube de Real-Debrid (${info.status}, ${info.progress.toInt()}%). Vuelve a intentarlo cuando finalice la descarga."
                )
            )
        }

        onProgress("Desbloqueando enlace HTTPS directo…", 90)
        val resolvedFiles = mutableListOf<StreamFileItem>()
        info.links.take(15).forEachIndexed { idx, link ->
            try {
                val un = realDebridApi.unrestrictLink(bearer, link)
                val meta = TorrentParser.extractMetadata(un.filename)
                resolvedFiles.add(
                    StreamFileItem(
                        id = idx.toString(),
                        name = un.filename.ifBlank { "Stream ${idx + 1}" },
                        sizeBytes = un.filesize,
                        directUrl = un.download,
                        isVideo = TorrentParser.isVideoFileName(un.filename) || true,
                        qualityTag = meta.resolution.orEmpty()
                    )
                )
            } catch (_: Exception) {
                // Skip individual link failure if others succeed
            }
        }

        if (resolvedFiles.isEmpty()) {
            return Result.failure(IOException("No se pudo desbloquear ningún enlace en Real-Debrid."))
        }

        val sorted = resolvedFiles.sortedByDescending { it.sizeBytes }
        val primary = sorted.first()
        return Result.success(
            DebridConversionResult(
                directUrl = primary.directUrl,
                statusLabel = "HTTPS listo · Real-Debrid",
                resolvedName = info.filename.ifBlank { primary.name },
                totalSizeBytes = info.bytes.takeIf { it > 0L } ?: sorted.sumOf { it.sizeBytes },
                files = sorted,
                isHttpsDirect = true
            )
        )
    }

    private suspend fun convertAllDebrid(
        bearer: String,
        parsed: ParsedTorrent,
        onProgress: (String, Int?) -> Unit
    ): Result<DebridConversionResult> {
        onProgress("Subiendo magnet a AllDebrid…", 25)
        val upload = allDebridApi.uploadMagnet(bearer, parsed.canonicalMagnet)
        if (upload.status != "success") {
            return Result.failure(
                IOException(upload.error?.message ?: "AllDebrid rechazó el magnet.")
            )
        }
        val magnetObj = upload.data?.magnets?.firstOrNull()
            ?: return Result.failure(IOException("AllDebrid no devolvió datos del magnet."))

        onProgress("Comprobando caché instantánea…", 50)
        var status = allDebridApi.getMagnetStatus(bearer, magnetObj.id)
        var details = status.data?.magnets
        var poll = 0
        while ((details?.links.isNullOrEmpty()) && poll < 6) {
            delay(1500)
            poll++
            onProgress("Esperando enlaces en AllDebrid…", 55 + poll * 5)
            status = allDebridApi.getMagnetStatus(bearer, magnetObj.id)
            details = status.data?.magnets
        }

        val links = details?.links.orEmpty()
        if (links.isEmpty()) {
            return Result.failure(
                IllegalStateException(
                    "Magnet guardado en tu cola de AllDebrid (${details?.status ?: "en proceso"}). Intenta de nuevo en unos momentos."
                )
            )
        }

        onProgress("Desbloqueando enlaces directos…", 88)
        val resolved = mutableListOf<StreamFileItem>()
        links.take(15).forEachIndexed { idx, item ->
            try {
                val unlocked = allDebridApi.unlockLink(bearer, item.link)
                val url = unlocked.data?.link.orEmpty()
                if (url.isNotBlank()) {
                    val fileName = unlocked.data?.filename?.ifBlank { item.filename } ?: item.filename
                    val meta = TorrentParser.extractMetadata(fileName)
                    resolved.add(
                        StreamFileItem(
                            id = idx.toString(),
                            name = fileName.ifBlank { "Stream ${idx + 1}" },
                            sizeBytes = unlocked.data?.filesize ?: item.size,
                            directUrl = url,
                            isVideo = TorrentParser.isVideoFileName(fileName) || true,
                            qualityTag = meta.resolution.orEmpty()
                        )
                    )
                }
            } catch (_: Exception) {
                // Continue unlocking remaining files
            }
        }

        if (resolved.isEmpty()) {
            return Result.failure(IOException("No se pudo desbloquear ningún enlace de AllDebrid."))
        }

        val sorted = resolved.sortedByDescending { it.sizeBytes }
        return Result.success(
            DebridConversionResult(
                directUrl = sorted.first().directUrl,
                statusLabel = "HTTPS listo · AllDebrid",
                resolvedName = details?.filename?.ifBlank { parsed.displayName } ?: parsed.displayName,
                totalSizeBytes = details?.size ?: sorted.sumOf { it.sizeBytes },
                files = sorted,
                isHttpsDirect = true
            )
        )
    }

    private suspend fun convertTorBox(
        rawToken: String,
        bearer: String,
        parsed: ParsedTorrent,
        videoFilesOnly: Boolean,
        onProgress: (String, Int?) -> Unit
    ): Result<DebridConversionResult> {
        onProgress("Creando torrent en TorBox…", 28)
        val magnetPart = MultipartBody.Part.createFormData("magnet", parsed.canonicalMagnet)
        val created = torBoxApi.createTorrent(bearer, magnetPart)
        val torrentId = created.data?.torrentId
            ?: return Result.failure(
                IOException(created.detail ?: created.error ?: "TorBox no devolvió ID de torrent.")
            )

        onProgress("Consultando estado en TorBox…", 58)
        val listResp = torBoxApi.getMyList(bearer, bypassCache = true, id = torrentId)
        val item = listResp.data
            ?: return Result.failure(IOException("No se pudo consultar el torrent en TorBox."))

        if (!item.downloadFinished && !item.cached) {
            return Result.failure(
                IllegalStateException(
                    "El torrent se añadió a TorBox (${item.downloadState}, ${(item.progress * 100).toInt()}%). Reintenta cuando esté en caché."
                )
            )
        }

        val candidateFiles = if (videoFilesOnly) {
            item.files.filter { TorrentParser.isVideoFileName(it.name) }.ifEmpty { item.files }
        } else {
            item.files
        }.sortedByDescending { it.size }

        onProgress("Generando enlaces de descarga directa…", 88)
        val resolved = mutableListOf<StreamFileItem>()
        candidateFiles.take(15).forEach { file ->
            try {
                val dl = torBoxApi.requestDownloadLink(rawToken, torrentId, file.id)
                val url = dl.data.orEmpty()
                if (url.isNotBlank()) {
                    val label = file.shortName.ifBlank { file.name }
                    val meta = TorrentParser.extractMetadata(label)
                    resolved.add(
                        StreamFileItem(
                            id = file.id.toString(),
                            name = label,
                            sizeBytes = file.size,
                            directUrl = url,
                            isVideo = TorrentParser.isVideoFileName(label) || true,
                            qualityTag = meta.resolution.orEmpty()
                        )
                    )
                }
            } catch (_: Exception) {
                // Skip single file failure
            }
        }

        if (resolved.isEmpty()) {
            return Result.failure(IOException("TorBox no generó enlaces directos todavía."))
        }

        return Result.success(
            DebridConversionResult(
                directUrl = resolved.first().directUrl,
                statusLabel = "HTTPS listo · TorBox",
                resolvedName = item.name.ifBlank { parsed.displayName },
                totalSizeBytes = item.size.takeIf { it > 0L } ?: resolved.sumOf { it.sizeBytes },
                files = resolved,
                isHttpsDirect = true
            )
        )
    }

    private fun mapHttpError(code: Int, providerName: String): String = when (code) {
        401 -> "Token API de $providerName inválido o caducado (401)."
        403 -> "Acceso denegado por $providerName (403). Verifica si tu cuenta está activa."
        404 -> "Recurso no encontrado en $providerName (404)."
        429 -> "Demasiadas peticiones a $providerName (429). Espera unos segundos."
        in 500..599 -> "Error temporal en los servidores de $providerName ($code)."
        else -> "Error HTTP $code de $providerName."
    }

    private fun formatIsoDate(iso: String?): String {
        if (iso.isNullOrBlank()) return ""
        return try {
            val cleaned = iso.substringBefore("T")
            val parts = cleaned.split("-")
            if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else cleaned
        } catch (_: Exception) {
            iso
        }
    }
}
