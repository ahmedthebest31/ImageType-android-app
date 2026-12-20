package com.ahmedsamy.imagetype.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.ahmedsamy.imagetype.PreferencesManager
import com.ahmedsamy.imagetype.dataStore
import com.ahmedsamy.imagetype.fallBackToDefaults
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * DataStore-backed prompt store. Reuses the app's single preferences file and the
 * shared first-open timestamp created by [PreferencesManager], so there is only
 * one source of truth for usage and prompt state.
 */
class DataStoreSmartPromptStore(private val context: Context) : SmartPromptStore {

    private val lastGlobalPromptAtKey = longPreferencesKey("smart_prompt_last_global_at")

    /**
     * Reads go through the same fallback as the rest of the preferences, so a damaged
     * file shows defaults here too instead of failing the prompt evaluation that runs
     * from the composition and taking the app down with it.
     */
    private val data: Flow<Preferences> = context.dataStore.data.fallBackToDefaults()

    override suspend fun firstOpenAtMillis(now: Long): Long {
        var persisted = now
        context.dataStore.edit { preferences ->
            val existing = preferences[PreferencesManager.KEY_FIRST_OPEN_AT]
            if (existing == null || existing <= 0L) {
                preferences[PreferencesManager.KEY_FIRST_OPEN_AT] = now
                persisted = now
            } else {
                persisted = existing
            }
        }
        return persisted
    }

    override suspend fun lastGlobalPromptAtMillis(): Long {
        val preferences = data.first()
        return preferences[lastGlobalPromptAtKey] ?: 0L
    }

    override suspend fun record(type: SmartPromptType): SmartPromptRecord {
        val preferences = data.first()
        return SmartPromptRecord(
            dismissCount = preferences[dismissCountKey(type)] ?: 0,
            retired = preferences[retiredKey(type)] ?: false,
            lastShownAtMillis = preferences[lastShownKey(type)] ?: 0L
        )
    }

    override suspend fun markShown(type: SmartPromptType, now: Long) {
        context.dataStore.edit { preferences ->
            preferences[lastShownKey(type)] = now
            preferences[lastGlobalPromptAtKey] = now
        }
    }

    override suspend fun markDismissed(type: SmartPromptType, now: Long) {
        context.dataStore.edit { preferences ->
            preferences[dismissCountKey(type)] = (preferences[dismissCountKey(type)] ?: 0) + 1
        }
    }

    override suspend fun retire(type: SmartPromptType, now: Long) {
        context.dataStore.edit { preferences ->
            preferences[retiredKey(type)] = true
        }
    }

    private fun dismissCountKey(type: SmartPromptType) =
        intPreferencesKey("smart_prompt_${type.name.lowercase()}_dismiss_count")

    private fun retiredKey(type: SmartPromptType) =
        booleanPreferencesKey("smart_prompt_${type.name.lowercase()}_retired")

    private fun lastShownKey(type: SmartPromptType) =
        longPreferencesKey("smart_prompt_${type.name.lowercase()}_last_shown_at")
}
