package com.ahmedsamy.imagetype.util

import kotlinx.coroutines.CancellationException

/**
 * Runs a preference write and reports whether it landed.
 *
 * The result is what lets the screen announce success after the write instead of before
 * it, so a failed write (a full disk, a broken DataStore file) no longer tells the user
 * a template was saved when it was not.
 *
 * Cancellation is not a failure and is rethrown; anything else counts as a write that
 * did not happen.
 */
suspend fun writePreferences(write: suspend () -> Unit): Boolean =
    try {
        write()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }
