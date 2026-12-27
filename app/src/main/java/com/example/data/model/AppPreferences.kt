package com.example.data.model

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.CveFeedConfig
import com.example.engine.CveFeedStatus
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

        // Local-only CVE feed settings (never synced to Firestore)
        val CVE_OSV_ENABLED = booleanPreferencesKey("cve_osv_enabled")
        val CVE_NVD_ENABLED = booleanPreferencesKey("cve_nvd_enabled")
        val CVE_NVD_API_KEY = stringPreferencesKey("cve_nvd_api_key")
        val CVE_LAST_STATUS = stringPreferencesKey("cve_last_status")
        val CVE_LAST_CHECKED_MS = longPreferencesKey("cve_last_checked_ms")
        val CVE_LAST_MESSAGE = stringPreferencesKey("cve_last_message")
        val CVE_LAST_LATENCY_MS = longPreferencesKey("cve_last_latency_ms")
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

    val cveFeedConfigFlow: Flow<CveFeedConfig> = context.dataStore.data.map { prefs ->
        val osvEnabled = prefs[Keys.CVE_OSV_ENABLED] ?: false
        val nvdEnabled = prefs[Keys.CVE_NVD_ENABLED] ?: false
        val storedStatus = CveFeedStatus.fromName(prefs[Keys.CVE_LAST_STATUS])
        CveFeedConfig(
            osvEnabled = osvEnabled,
            nvdEnabled = nvdEnabled,
            nvdApiKey = prefs[Keys.CVE_NVD_API_KEY].orEmpty(),
            lastStatus = if (!osvEnabled && !nvdEnabled) CveFeedStatus.DISABLED else storedStatus,
            lastCheckedMs = prefs[Keys.CVE_LAST_CHECKED_MS]?.takeIf { it > 0L },
            lastMessage = prefs[Keys.CVE_LAST_MESSAGE].orEmpty(),
            lastLatencyMs = prefs[Keys.CVE_LAST_LATENCY_MS]?.takeIf { it > 0L }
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

    suspend fun saveCveFeedConfig(config: CveFeedConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CVE_OSV_ENABLED] = config.osvEnabled
            prefs[Keys.CVE_NVD_ENABLED] = config.nvdEnabled
            val cleanKey = config.nvdApiKey.trim()
            if (cleanKey.isEmpty()) {
                prefs.remove(Keys.CVE_NVD_API_KEY)
            } else {
                prefs[Keys.CVE_NVD_API_KEY] = cleanKey
            }
            prefs[Keys.CVE_LAST_STATUS] = config.lastStatus.name
            val checkedMs = config.lastCheckedMs
            if (checkedMs != null && checkedMs > 0L) {
                prefs[Keys.CVE_LAST_CHECKED_MS] = checkedMs
            } else {
                prefs.remove(Keys.CVE_LAST_CHECKED_MS)
            }
            prefs[Keys.CVE_LAST_MESSAGE] = config.lastMessage.take(300)
            val latency = config.lastLatencyMs
            if (latency != null && latency > 0L) {
                prefs[Keys.CVE_LAST_LATENCY_MS] = latency
            } else {
                prefs.remove(Keys.CVE_LAST_LATENCY_MS)
            }
        }
    }

    suspend fun clearNvdApiKey() {
        context.dataStore.edit { it.remove(Keys.CVE_NVD_API_KEY) }
    }
}
