package com.ahmedsamy.imagetype

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class PreferencesRecoveryTest {

    private val themeKey = stringPreferencesKey("theme")

    @Test
    fun aFailedReadFallsBackToTheDefaults() = runBlocking {
        val failing = flow<Preferences> { throw IOException("corrupt preferences file") }
        var reported: IOException? = null

        val theme = failing
            .fallBackToDefaults { reported = it }
            .map { it[themeKey] ?: "System Default" }
            .first()

        assertEquals("System Default", theme)
        assertTrue(reported != null)
    }

    @Test
    fun aGoodReadIsPassedThroughUntouched() = runBlocking {
        val stored = androidx.datastore.preferences.core.preferencesOf(themeKey to "Dark")
        val theme = flowOf(stored)
            .fallBackToDefaults { throw AssertionError("should not be called") }
            .map { it[themeKey] }
            .first()
        assertEquals("Dark", theme)
    }

    @Test(expected = IllegalStateException::class)
    fun failuresOtherThanReadFailuresStillSurface() {
        runBlocking {
            flow<Preferences> { throw IllegalStateException("not a read failure") }
                .fallBackToDefaults()
                .first()
        }
    }
}
