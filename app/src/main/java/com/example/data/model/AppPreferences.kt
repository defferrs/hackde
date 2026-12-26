package com.example.data.model

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ethical_security_prefs")

data class UserSettings(
    val language: AppLanguage = AppLanguage.ID,
    val selectedModel: String = "gemini-4-hydrogen",
    val allowSourceAiUpload: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val rateLimitDelayMs: Long = 350L
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val MODEL = stringPreferencesKey("ai_model")
        val ALLOW_SOURCE_AI = booleanPreferencesKey("allow_source_ai")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val RATE_LIMIT_MS = longPreferencesKey("rate_limit_ms")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.ID.code
        val lang = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.ID
        UserSettings(
            language = lang,
            selectedModel = prefs[Keys.MODEL] ?: "gemini-4-hydrogen",
            allowSourceAiUpload = prefs[Keys.ALLOW_SOURCE_AI] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            rateLimitDelayMs = (prefs[Keys.RATE_LIMIT_MS] ?: 350L).coerceIn(100L, 5000L)
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setSelectedModel(model: String) {
        context.dataStore.edit { it[Keys.MODEL] = model }
    }

    suspend fun setAllowSourceAi(allowed: Boolean) {
        context.dataStore.edit { it[Keys.ALLOW_SOURCE_AI] = allowed }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setRateLimitDelay(delayMs: Long) {
        context.dataStore.edit { it[Keys.RATE_LIMIT_MS] = delayMs.coerceIn(100L, 5000L) }
    }
}
