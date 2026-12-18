package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.khutabDataStore: DataStore<Preferences> by preferencesDataStore(name = "khutab_settings")

data class UserPreferences(
    val darkTheme: Boolean = true,
    val languageCode: String = "ar",
    val teleprompterFontSizeSp: Float = 28f,
    val autoScrollSpeedPx: Float = 32f
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val TELEPROMPTER_FONT_SP = floatPreferencesKey("teleprompter_font_sp")
        val AUTO_SCROLL_SPEED = floatPreferencesKey("auto_scroll_speed")
    }

    val preferencesFlow: Flow<UserPreferences> = context.khutabDataStore.data.map { prefs ->
        UserPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            teleprompterFontSizeSp = prefs[Keys.TELEPROMPTER_FONT_SP] ?: 28f,
            autoScrollSpeedPx = prefs[Keys.AUTO_SCROLL_SPEED] ?: 32f
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.khutabDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setLanguageCode(code: String) {
        context.khutabDataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setTeleprompterFontSize(sizeSp: Float) {
        context.khutabDataStore.edit { it[Keys.TELEPROMPTER_FONT_SP] = sizeSp.coerceIn(18f, 48f) }
    }

    suspend fun setAutoScrollSpeed(speed: Float) {
        context.khutabDataStore.edit { it[Keys.AUTO_SCROLL_SPEED] = speed.coerceIn(10f, 120f) }
    }
}
