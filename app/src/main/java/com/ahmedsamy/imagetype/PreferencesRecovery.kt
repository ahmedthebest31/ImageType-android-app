package com.ahmedsamy.imagetype

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import java.io.IOException

/**
 * A preferences read can fail: a corrupt file, or a disk that is full while DataStore
 * writes back. Left alone that failure reaches the collector and takes the app down,
 * so a failed read falls back to the defaults the app would show on a fresh install.
 *
 * Only read failures are recovered; anything else keeps propagating.
 */
fun Flow<Preferences>.fallBackToDefaults(
    onError: (IOException) -> Unit = {}
): Flow<Preferences> = catch { error ->
    if (error is IOException) {
        onError(error)
        emit(emptyPreferences())
    } else {
        throw error
    }
}
