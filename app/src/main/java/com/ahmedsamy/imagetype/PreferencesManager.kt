package com.ahmedsamy.imagetype

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar

/**
 * The app's single preferences file.
 *
 * A file that cannot be parsed is replaced with an empty one instead of being thrown at
 * every caller. Without a handler the corruption escapes both the reads and the writes,
 * and it was the writes - the first-open stamp taken at startup - that still took the app
 * down after the reads had been given a fallback.
 */
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "imagetype_preferences",
    corruptionHandler = PreferencesManager.corruptionHandler
)

data class UsageStats(
    val firstOpenAtMillis: Long = 0L,
    val savedSharedCount: Int = 0,
    val streakDays: Int = 0
)

class PreferencesManager(private val context: Context) {
    companion object {
        private const val TAG = "PreferencesManager"

        /**
         * Replaces an unreadable preferences file with an empty one. Kept here rather than
         * written inline so a test can open a real file-backed DataStore with the exact
         * policy the app ships.
         */
        val corruptionHandler = ReplaceFileCorruptionHandler<Preferences> { emptyPreferences() }
        val KEY_THEME = stringPreferencesKey("theme")
        val KEY_LANGUAGE = stringPreferencesKey("language")
        val KEY_HAPTICS = booleanPreferencesKey("haptics_enabled")
        val KEY_TEMPLATES = stringPreferencesKey("custom_templates")
        val KEY_HAS_SEEN_WELCOME = booleanPreferencesKey("has_seen_welcome")
        val KEY_FIRST_OPEN_AT = longPreferencesKey("first_open_at")
        val KEY_LAST_ACTIVE_DAY = longPreferencesKey("last_active_day")
        val KEY_STREAK_DAYS = intPreferencesKey("streak_days")
        val KEY_SAVED_SHARED_COUNT = intPreferencesKey("saved_shared_count")
        private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    }

    /**
     * Every read below goes through this, so a corrupt or unreadable preferences file
     * shows defaults instead of crashing the screen that collects it.
     */
    private val data: Flow<Preferences> = context.dataStore.data.fallBackToDefaults { error ->
        Log.e(TAG, "Preferences could not be read, using defaults", error)
    }

    val themeFlow: Flow<String> = data.map { preferences ->
        preferences[KEY_THEME] ?: "System Default"
    }

    val languageFlow: Flow<String> = data.map { preferences ->
        preferences[KEY_LANGUAGE] ?: "system"
    }

    val hapticsFlow: Flow<Boolean> = data.map { preferences ->
        preferences[KEY_HAPTICS] ?: true
    }

    val templatesFlow: Flow<String> = data.map { preferences ->
        preferences[KEY_TEMPLATES] ?: "[]"
    }

    val hasSeenWelcomeFlow: Flow<Boolean> = data.map { preferences ->
        preferences[KEY_HAS_SEEN_WELCOME] ?: false
    }

    val usageStatsFlow: Flow<UsageStats> = data.map { preferences ->
        UsageStats(
            firstOpenAtMillis = preferences[KEY_FIRST_OPEN_AT] ?: 0L,
            savedSharedCount = preferences[KEY_SAVED_SHARED_COUNT] ?: 0,
            streakDays = preferences[KEY_STREAK_DAYS] ?: 0
        )
    }

    suspend fun saveTheme(theme: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_THEME] = theme
        }
    }

    suspend fun saveLanguage(language: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LANGUAGE] = language
        }
    }

    suspend fun saveHaptics(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_HAPTICS] = enabled
        }
    }

    suspend fun saveTemplates(templatesJson: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_TEMPLATES] = templatesJson
        }
    }

    suspend fun markWelcomeSeen() {
        context.dataStore.edit { preferences ->
            preferences[KEY_HAS_SEEN_WELCOME] = true
        }
    }

    /**
     * Stamps the first-open timestamp exactly once and never moves it.
     * Returns the persisted value.
     */
    suspend fun ensureFirstOpenStamped(now: Long): Long {
        var persisted = now
        context.dataStore.edit { preferences ->
            val existing = preferences[KEY_FIRST_OPEN_AT]
            if (existing == null || existing <= 0L) {
                preferences[KEY_FIRST_OPEN_AT] = now
                persisted = now
            } else {
                persisted = existing
            }
        }
        return persisted
    }

    /**
     * Records that the user was active today and maintains the consecutive-day streak.
     * Day boundaries are local, derived without java.time for API 24 support.
     */
    suspend fun recordActiveDay(now: Long) {
        val today = localEpochDay(now)
        context.dataStore.edit { preferences ->
            val lastDay = preferences[KEY_LAST_ACTIVE_DAY] ?: 0L
            val currentStreak = preferences[KEY_STREAK_DAYS] ?: 0
            if (lastDay != today) {
                val nextStreak = when {
                    lastDay > 0L && lastDay == today - 1L -> currentStreak + 1
                    else -> 1
                }
                preferences[KEY_LAST_ACTIVE_DAY] = today
                preferences[KEY_STREAK_DAYS] = nextStreak
            } else if (currentStreak <= 0) {
                preferences[KEY_STREAK_DAYS] = 1
            }
        }
    }

    suspend fun incrementSavedSharedCount() {
        context.dataStore.edit { preferences ->
            preferences[KEY_SAVED_SHARED_COUNT] = (preferences[KEY_SAVED_SHARED_COUNT] ?: 0) + 1
        }
    }

    suspend fun currentUsageStats(): UsageStats = usageStatsFlow.first()

    private fun localEpochDay(now: Long): Long {
        val calendar = Calendar.getInstance().apply { timeInMillis = now }
        val offset = calendar.timeZone.getOffset(now)
        return Math.floorDiv(now + offset, DAY_MILLIS)
    }
}
