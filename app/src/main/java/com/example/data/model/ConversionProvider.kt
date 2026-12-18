package com.example.data.model

enum class ConversionProvider(
    val id: String,
    val displayName: String,
    val shortName: String,
    val requiresApiKey: Boolean,
    val description: String,
    val tokenHelpUrl: String
) {
    STREMIO_DIRECT(
        id = "stremio_direct",
        displayName = "Enlace Stremio directo",
        shortName = "Stremio",
        requiresApiKey = false,
        description = "Genera enlaces directos stremio://, lista M3U y JSON de stream sin necesitar clave API.",
        tokenHelpUrl = "https://www.stremio.com/"
    ),
    REAL_DEBRID(
        id = "real_debrid",
        displayName = "Real-Debrid",
        shortName = "Real-Debrid",
        requiresApiKey = true,
        description = "Convierte torrents y magnets en enlaces HTTPS de alta velocidad listos para Stremio.",
        tokenHelpUrl = "https://real-debrid.com/apitoken"
    ),
    ALL_DEBRID(
        id = "all_debrid",
        displayName = "AllDebrid",
        shortName = "AllDebrid",
        requiresApiKey = true,
        description = "Desbloquea y cachea magnets en la nube devolviendo streams HTTPS directos.",
        tokenHelpUrl = "https://alldebrid.com/apikeys/"
    ),
    TORBOX(
        id = "torbox",
        displayName = "TorBox",
        shortName = "TorBox",
        requiresApiKey = true,
        description = "Procesa torrents en tu nube TorBox y obtiene enlaces de descarga directa compatibles.",
        tokenHelpUrl = "https://torbox.app/settings"
    );

    companion object {
        fun fromId(id: String): ConversionProvider =
            entries.firstOrNull { it.id == id } ?: STREMIO_DIRECT
    }
}

data class DebridAccountStatus(
    val provider: ConversionProvider,
    val isConnected: Boolean,
    val username: String = "",
    val plan: String = "",
    val expirationText: String = "",
    val errorMessage: String? = null
)

data class AppSettings(
    val activeProvider: ConversionProvider = ConversionProvider.STREMIO_DIRECT,
    val realDebridKey: String = "",
    val allDebridKey: String = "",
    val torBoxKey: String = "",
    val autoCopyOnConvert: Boolean = false,
    val preferStremioApp: Boolean = true,
    val autoFilterVideoOnly: Boolean = true,
    val darkTheme: Boolean = true
) {
    fun apiKeyFor(provider: ConversionProvider): String = when (provider) {
        ConversionProvider.STREMIO_DIRECT -> ""
        ConversionProvider.REAL_DEBRID -> realDebridKey.trim()
        ConversionProvider.ALL_DEBRID -> allDebridKey.trim()
        ConversionProvider.TORBOX -> torBoxKey.trim()
    }
}
