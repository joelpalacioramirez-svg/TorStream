package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.ConvertedLinkEntity
import com.example.data.local.ConvertedLinkRepository
import com.example.data.local.SettingsDataStore
import com.example.data.model.AppSettings
import com.example.data.model.ConversionProvider
import com.example.data.model.ConversionState
import com.example.data.model.DebridAccountStatus
import com.example.data.model.ParsedTorrent
import com.example.data.model.SourceKind
import com.example.data.model.StreamFileItem
import com.example.data.remote.DebridRepository
import com.example.domain.StremioLauncher
import com.example.domain.TorrentParser
import com.example.ui.navigation.LibraryFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TorStreamViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val linkRepository = ConvertedLinkRepository(database.convertedLinkDao())
    private val settingsDataStore = SettingsDataStore(application)
    private val debridRepository = DebridRepository()

    val settings: StateFlow<AppSettings> = settingsDataStore.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    private val _rawInput = MutableStateFlow("")
    val rawInput: StateFlow<String> = _rawInput.asStateFlow()

    private val _parsedTorrent = MutableStateFlow<ParsedTorrent?>(null)
    val parsedTorrent: StateFlow<ParsedTorrent?> = _parsedTorrent.asStateFlow()

    private val _conversionState = MutableStateFlow<ConversionState>(ConversionState.Idle)
    val conversionState: StateFlow<ConversionState> = _conversionState.asStateFlow()

    private val _latestResult = MutableStateFlow<ConvertedLinkEntity?>(null)
    val latestResult: StateFlow<ConvertedLinkEntity?> = _latestResult.asStateFlow()

    private val _selectedDetail = MutableStateFlow<ConvertedLinkEntity?>(null)
    val selectedDetail: StateFlow<ConvertedLinkEntity?> = _selectedDetail.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilter.ALL)
    val libraryFilter: StateFlow<LibraryFilter> = _libraryFilter.asStateFlow()

    private val _isVerifying = MutableStateFlow<ConversionProvider?>(null)
    val isVerifying: StateFlow<ConversionProvider?> = _isVerifying.asStateFlow()

    private val _accountStatuses = MutableStateFlow<Map<ConversionProvider, DebridAccountStatus>>(emptyMap())
    val accountStatuses: StateFlow<Map<ConversionProvider, DebridAccountStatus>> = _accountStatuses.asStateFlow()

    private val _isStremioInstalled = MutableStateFlow(StremioLauncher.isStremioInstalled(application))
    val isStremioInstalled: StateFlow<Boolean> = _isStremioInstalled.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val allLinks: StateFlow<List<ConvertedLinkEntity>> = linkRepository.allLinks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredLinks: StateFlow<List<ConvertedLinkEntity>> = combine(
        allLinks,
        _searchQuery,
        _libraryFilter
    ) { links, query, filter ->
        val q = query.trim().lowercase()
        links.filter { item ->
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.FAVORITES -> item.isFavorite
                LibraryFilter.DIRECT_HTTPS -> item.isHttpsDirect
                LibraryFilter.DEBRID -> item.providerId != ConversionProvider.STREMIO_DIRECT.id
            }
            val matchesQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.originalName.lowercase().contains(q) ||
                item.infoHash.lowercase().contains(q) ||
                item.qualityBadgesCsv.lowercase().contains(q) ||
                item.languageBadgesCsv.lowercase().contains(q) ||
                item.providerLabel.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun refreshStremioStatus() {
        _isStremioInstalled.value = StremioLauncher.isStremioInstalled(getApplication())
    }

    fun onInputChanged(value: String) {
        _rawInput.value = value
        if (_conversionState.value is ConversionState.Error) {
            _conversionState.value = ConversionState.Idle
        }
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            _parsedTorrent.value = null
        } else {
            _parsedTorrent.value = TorrentParser.parseTextInput(trimmed)
        }
    }

    fun clearInput() {
        _rawInput.value = ""
        _parsedTorrent.value = null
        _conversionState.value = ConversionState.Idle
        _latestResult.value = null
    }

    fun applySample(value: String) {
        _rawInput.value = value
        _parsedTorrent.value = TorrentParser.parseTextInput(value)
        _conversionState.value = ConversionState.Idle
        _latestResult.value = null
    }

    fun handleIncomingText(text: String) {
        val cleaned = text.trim()
        if (cleaned.isNotEmpty()) {
            applySample(cleaned)
            emitMessage("Enlace recibido listo para convertir")
        }
    }

    fun handleTorrentFileUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val context = getApplication<Application>()
                val displayName = withContext(Dispatchers.IO) { resolveDisplayName(uri) }
                    ?: "archivo.torrent"
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }
                if (bytes == null || bytes.isEmpty()) {
                    emitMessage("No se pudo leer el contenido del archivo")
                    return@launch
                }
                val parsed = withContext(Dispatchers.Default) {
                    TorrentParser.parseTorrentBytes(bytes, displayName)
                }
                if (parsed.isValid) {
                    _rawInput.value = parsed.canonicalMagnet
                    _parsedTorrent.value = parsed
                    _conversionState.value = ConversionState.Idle
                    _latestResult.value = null
                    emitMessage("Archivo .torrent analizado (${parsed.files.size} archivo(s))")
                } else {
                    _parsedTorrent.value = parsed
                    _conversionState.value = ConversionState.Error(
                        message = parsed.errorReason ?: "Archivo .torrent inválido"
                    )
                }
            } catch (e: Exception) {
                emitMessage("Error abriendo archivo .torrent: ${e.localizedMessage ?: ""}")
            }
        }
    }

    fun selectProvider(provider: ConversionProvider) {
        viewModelScope.launch {
            settingsDataStore.setActiveProvider(provider)
        }
    }

    fun convertCurrent() {
        val currentSettings = settings.value
        val provider = currentSettings.activeProvider
        val raw = _rawInput.value.trim()
        if (raw.isEmpty()) {
            _conversionState.value = ConversionState.Error(
                message = "Pega un enlace magnet:, hash SHA-1 o selecciona un archivo .torrent."
            )
            return
        }

        viewModelScope.launch {
            var parsed = _parsedTorrent.value?.takeIf { it.isValid }
                ?: TorrentParser.parseTextInput(raw)

            if (!parsed.isValid) {
                _conversionState.value = ConversionState.Error(
                    message = parsed.errorReason ?: "Formato no reconocido.",
                    hint = "Acepta enlaces magnet:?xt=urn:btih:..., hashes de 40 caracteres, archivos .torrent o URLs HTTP(S)."
                )
                return@launch
            }

            // If user pasted an HTTP link to a `.torrent` file, download & parse it first
            if (parsed.kind == SourceKind.TORRENT_URL) {
                _conversionState.value = ConversionState.InProgress("Descargando archivo .torrent…", 12)
                val downloadResult = debridRepository.downloadTorrentBytes(parsed.rawInput)
                val bytes = downloadResult.getOrElse { err ->
                    _conversionState.value = ConversionState.Error(
                        message = err.message ?: "Error al descargar el archivo .torrent"
                    )
                    return@launch
                }
                parsed = withContext(Dispatchers.Default) {
                    TorrentParser.parseTorrentBytes(bytes, parsed.displayName.ifBlank { "remoto.torrent" })
                }
                if (!parsed.isValid) {
                    _conversionState.value = ConversionState.Error(
                        message = parsed.errorReason ?: "El archivo descargado no es un .torrent válido."
                    )
                    return@launch
                }
                _parsedTorrent.value = parsed
            }

            // Direct HTTP/HTTPS stream needs no Debrid conversion
            if (parsed.kind == SourceKind.DIRECT_URL && parsed.directHttpUrl.isNotBlank()) {
                _conversionState.value = ConversionState.InProgress("Validando enlace directo…", 75)
                val entity = buildEntity(
                    parsed = parsed,
                    provider = ConversionProvider.STREMIO_DIRECT,
                    providerLabel = "Stream HTTPS",
                    directUrl = parsed.directHttpUrl,
                    statusLabel = "HTTPS directo listo",
                    files = parsed.files,
                    totalSizeBytes = parsed.totalSizeBytes,
                    isHttpsDirect = true
                )
                val id = linkRepository.insert(entity)
                val saved = entity.copy(id = id)
                finishSuccess(saved, currentSettings.autoCopyOnConvert, "Enlace directo listo para Stremio")
                return@launch
            }

            // If selected provider requires a Debrid API key
            if (provider.requiresApiKey) {
                val apiKey = currentSettings.apiKeyFor(provider)
                if (apiKey.isBlank()) {
                    _conversionState.value = ConversionState.Error(
                        message = "Falta tu token API de ${provider.displayName}.",
                        hint = "Ve a la pestaña Servicios para añadir tu clave o cambia a 'Stremio' para usar el modo sin clave."
                    )
                    return@launch
                }

                _conversionState.value = ConversionState.InProgress("Conectando con ${provider.displayName}…", 10)
                val result = debridRepository.convertWithDebrid(
                    provider = provider,
                    apiKey = apiKey,
                    parsed = parsed,
                    videoFilesOnly = currentSettings.autoFilterVideoOnly
                ) { step, pct ->
                    _conversionState.value = ConversionState.InProgress(step, pct)
                }

                result.fold(
                    onSuccess = { debrid ->
                        val updatedParsed = parsed.copy(
                            displayName = debrid.resolvedName.ifBlank { parsed.displayName },
                            metadata = TorrentParser.extractMetadata(debrid.resolvedName.ifBlank { parsed.displayName })
                        )
                        val entity = buildEntity(
                            parsed = updatedParsed,
                            provider = provider,
                            providerLabel = provider.shortName,
                            directUrl = debrid.directUrl,
                            statusLabel = debrid.statusLabel,
                            files = debrid.files,
                            totalSizeBytes = debrid.totalSizeBytes,
                            isHttpsDirect = debrid.isHttpsDirect
                        )
                        val id = linkRepository.insert(entity)
                        val saved = entity.copy(id = id)
                        finishSuccess(
                            saved,
                            currentSettings.autoCopyOnConvert,
                            "¡Stream HTTPS listo desde ${provider.shortName}!"
                        )
                    },
                    onFailure = { err ->
                        _conversionState.value = ConversionState.Error(
                            message = err.message ?: "Error al convertir con ${provider.displayName}.",
                            hint = "Puedes verificar tu token en Servicios o convertir usando el modo Stremio directo."
                        )
                    }
                )
            } else {
                // Zero-key Stremio direct link mode
                _conversionState.value = ConversionState.InProgress("Construyendo enlace directo Stremio…", 80)
                val deepLink = StremioLauncher.buildStremioDeepLink(
                    infoHash = parsed.infoHash,
                    directUrl = parsed.directHttpUrl,
                    canonicalMagnet = parsed.canonicalMagnet
                )
                val directOutput = if (parsed.canonicalMagnet.isNotBlank()) parsed.canonicalMagnet else deepLink
                val entity = buildEntity(
                    parsed = parsed,
                    provider = ConversionProvider.STREMIO_DIRECT,
                    providerLabel = "Stremio",
                    directUrl = directOutput,
                    statusLabel = "Listo para Stremio",
                    files = parsed.files,
                    totalSizeBytes = parsed.totalSizeBytes,
                    isHttpsDirect = false
                )
                val id = linkRepository.insert(entity)
                val saved = entity.copy(id = id)
                finishSuccess(saved, currentSettings.autoCopyOnConvert, "Enlace Stremio generado")
            }
        }
    }

    private fun finishSuccess(entity: ConvertedLinkEntity, autoCopy: Boolean, message: String) {
        _latestResult.value = entity
        _conversionState.value = ConversionState.Success(entity.id, message)
        if (autoCopy) {
            StremioLauncher.copyToClipboard(getApplication(), entity.title, entity.directUrl)
            emitMessage("$message · Copiado")
        } else {
            emitMessage(message)
        }
    }

    private fun buildEntity(
        parsed: ParsedTorrent,
        provider: ConversionProvider,
        providerLabel: String,
        directUrl: String,
        statusLabel: String,
        files: List<StreamFileItem>,
        totalSizeBytes: Long,
        isHttpsDirect: Boolean
    ): ConvertedLinkEntity {
        val deepLink = StremioLauncher.buildStremioDeepLink(
            infoHash = parsed.infoHash,
            directUrl = directUrl,
            canonicalMagnet = parsed.canonicalMagnet
        )
        val cleanTitle = parsed.metadata.cleanTitle.ifBlank { parsed.displayName.ifBlank { "Stream" } }
        return ConvertedLinkEntity(
            title = cleanTitle,
            originalName = parsed.displayName.ifBlank { cleanTitle },
            infoHash = parsed.infoHash,
            sourceInput = parsed.rawInput,
            sourceKind = parsed.kind.name,
            directUrl = directUrl,
            stremioDeepLink = deepLink,
            canonicalMagnet = parsed.canonicalMagnet,
            providerId = provider.id,
            providerLabel = providerLabel,
            status = statusLabel,
            qualityBadgesCsv = parsed.metadata.qualityBadges.joinToString("|"),
            languageBadgesCsv = parsed.metadata.languages.joinToString("|"),
            totalSizeBytes = totalSizeBytes,
            fileCount = if (files.isNotEmpty()) files.size else 1,
            filesJson = linkRepository.encodeFiles(files),
            trackersCsv = parsed.trackers.joinToString("|"),
            isHttpsDirect = isHttpsDirect,
            isFavorite = false,
            createdAt = System.currentTimeMillis()
        )
    }

    fun decodeFiles(entity: ConvertedLinkEntity): List<StreamFileItem> =
        linkRepository.decodeFiles(entity.filesJson)

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onFilterSelected(filter: LibraryFilter) {
        _libraryFilter.value = filter
    }

    fun openDetail(entity: ConvertedLinkEntity) {
        _selectedDetail.value = entity
    }

    fun closeDetail() {
        _selectedDetail.value = null
    }

    fun toggleFavorite(entity: ConvertedLinkEntity) {
        viewModelScope.launch {
            linkRepository.toggleFavorite(entity.id, entity.isFavorite)
            if (_selectedDetail.value?.id == entity.id) {
                _selectedDetail.value = entity.copy(isFavorite = !entity.isFavorite)
            }
            if (_latestResult.value?.id == entity.id) {
                _latestResult.value = entity.copy(isFavorite = !entity.isFavorite)
            }
        }
    }

    fun deleteEntry(entity: ConvertedLinkEntity) {
        viewModelScope.launch {
            linkRepository.deleteById(entity.id)
            if (_selectedDetail.value?.id == entity.id) {
                _selectedDetail.value = null
            }
            if (_latestResult.value?.id == entity.id) {
                _latestResult.value = null
            }
            emitMessage("Entrada eliminada")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            linkRepository.clearAll()
            _latestResult.value = null
            _selectedDetail.value = null
            emitMessage("Historial vaciado")
        }
    }

    fun saveSettings(newSettings: AppSettings) {
        viewModelScope.launch {
            settingsDataStore.saveSettings(newSettings)
            emitMessage("Configuración guardada localmente")
        }
    }

    fun toggleDarkTheme(dark: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setDarkTheme(dark)
        }
    }

    fun verifyProviderAccount(provider: ConversionProvider, apiKey: String) {
        viewModelScope.launch {
            _isVerifying.value = provider
            val status = debridRepository.verifyAccount(provider, apiKey)
            _accountStatuses.value = _accountStatuses.value + (provider to status)
            _isVerifying.value = null
            if (status.isConnected) {
                emitMessage("${provider.displayName} conectado: ${status.username}")
            } else {
                emitMessage(status.errorMessage ?: "No se pudo verificar la cuenta")
            }
        }
    }

    fun emitMessage(msg: String) {
        viewModelScope.launch {
            _snackbarEvents.emit(msg)
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        val resolver = getApplication<Application>().contentResolver
        return try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
