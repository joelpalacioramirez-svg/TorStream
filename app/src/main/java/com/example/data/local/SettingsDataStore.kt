package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.ConversionProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.torStreamDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "torstream_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ACTIVE_PROVIDER = stringPreferencesKey("active_provider")
        val REAL_DEBRID_KEY = stringPreferencesKey("real_debrid_key")
        val ALL_DEBRID_KEY = stringPreferencesKey("all_debrid_key")
        val TORBOX_KEY = stringPreferencesKey("torbox_key")
        val AUTO_COPY = booleanPreferencesKey("auto_copy_on_convert")
        val PREFER_STREMIO = booleanPreferencesKey("prefer_stremio_app")
        val AUTO_FILTER_VIDEO = booleanPreferencesKey("auto_filter_video")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val settingsFlow: Flow<AppSettings> = context.torStreamDataStore.data.map { prefs ->
        AppSettings(
            activeProvider = ConversionProvider.fromId(
                prefs[Keys.ACTIVE_PROVIDER] ?: ConversionProvider.STREMIO_DIRECT.id
            ),
            realDebridKey = prefs[Keys.REAL_DEBRID_KEY].orEmpty(),
            allDebridKey = prefs[Keys.ALL_DEBRID_KEY].orEmpty(),
            torBoxKey = prefs[Keys.TORBOX_KEY].orEmpty(),
            autoCopyOnConvert = prefs[Keys.AUTO_COPY] ?: false,
            preferStremioApp = prefs[Keys.PREFER_STREMIO] ?: true,
            autoFilterVideoOnly = prefs[Keys.AUTO_FILTER_VIDEO] ?: true,
            darkTheme = prefs[Keys.DARK_THEME] ?: true
        )
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.torStreamDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_PROVIDER] = settings.activeProvider.id
            prefs[Keys.REAL_DEBRID_KEY] = settings.realDebridKey.trim()
            prefs[Keys.ALL_DEBRID_KEY] = settings.allDebridKey.trim()
            prefs[Keys.TORBOX_KEY] = settings.torBoxKey.trim()
            prefs[Keys.AUTO_COPY] = settings.autoCopyOnConvert
            prefs[Keys.PREFER_STREMIO] = settings.preferStremioApp
            prefs[Keys.AUTO_FILTER_VIDEO] = settings.autoFilterVideoOnly
            prefs[Keys.DARK_THEME] = settings.darkTheme
        }
    }

    suspend fun setActiveProvider(provider: ConversionProvider) {
        context.torStreamDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_PROVIDER] = provider.id
        }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.torStreamDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = dark
        }
    }
}
