package com.example.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameSettingsStore: DataStore<Preferences> by preferencesDataStore(name = "game_settings")

enum class GraphicsQuality(val labelId: String, val shadowMapSize: Int) {
    LOW("Hemat", 0),
    BALANCED("Seimbang", 1024),
    HIGH("Tinggi", 2048);

    companion object {
        fun fromName(name: String?): GraphicsQuality =
            entries.firstOrNull { it.name == name } ?: BALANCED
    }
}

data class GameSettings(
    val quality: GraphicsQuality = GraphicsQuality.BALANCED,
    val targetFps: Int = 60,
    val shadowsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val panSensitivity: Float = 1.0f,
    val showGridDebug: Boolean = true
)

class GameSettingsDataStore(private val context: Context) {
    private object Keys {
        val QUALITY = stringPreferencesKey("graphics_quality")
        val TARGET_FPS = intPreferencesKey("target_fps")
        val SHADOWS = booleanPreferencesKey("shadows_enabled")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val MUSIC = booleanPreferencesKey("music_enabled")
        val PAN_SENS = floatPreferencesKey("pan_sensitivity")
        val GRID_DEBUG = booleanPreferencesKey("show_grid_debug")
    }

    val settingsFlow: Flow<GameSettings> = context.gameSettingsStore.data.map { prefs ->
        GameSettings(
            quality = GraphicsQuality.fromName(prefs[Keys.QUALITY]),
            targetFps = if ((prefs[Keys.TARGET_FPS] ?: 60) == 30) 30 else 60,
            shadowsEnabled = prefs[Keys.SHADOWS] ?: true,
            soundEnabled = prefs[Keys.SOUND] ?: true,
            musicEnabled = prefs[Keys.MUSIC] ?: true,
            panSensitivity = (prefs[Keys.PAN_SENS] ?: 1.0f).coerceIn(0.6f, 1.8f),
            showGridDebug = prefs[Keys.GRID_DEBUG] ?: true
        )
    }

    suspend fun updateQuality(quality: GraphicsQuality) {
        context.gameSettingsStore.edit { it[Keys.QUALITY] = quality.name }
    }

    suspend fun updateTargetFps(fps: Int) {
        context.gameSettingsStore.edit { it[Keys.TARGET_FPS] = if (fps == 30) 30 else 60 }
    }

    suspend fun updateShadowsEnabled(enabled: Boolean) {
        context.gameSettingsStore.edit { it[Keys.SHADOWS] = enabled }
    }

    suspend fun updateSoundEnabled(enabled: Boolean) {
        context.gameSettingsStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun updateMusicEnabled(enabled: Boolean) {
        context.gameSettingsStore.edit { it[Keys.MUSIC] = enabled }
    }

    suspend fun updatePanSensitivity(value: Float) {
        context.gameSettingsStore.edit { it[Keys.PAN_SENS] = value.coerceIn(0.6f, 1.8f) }
    }

    suspend fun updateShowGridDebug(enabled: Boolean) {
        context.gameSettingsStore.edit { it[Keys.GRID_DEBUG] = enabled }
    }
}
