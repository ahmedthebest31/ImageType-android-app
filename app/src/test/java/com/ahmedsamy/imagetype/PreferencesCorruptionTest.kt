package com.ahmedsamy.imagetype

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * The app hands its DataStore the handler under test here, so these two cases cover the
 * real policy: an unreadable preferences file must not fail a read, and it must not fail
 * the write that follows either, which is what used to kill the app at startup.
 */
class PreferencesCorruptionTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val themeKey = stringPreferencesKey("theme")

    @After
    fun tearDown() {
        scope.cancel()
    }

    private fun storeOverCorruptFile(): DataStore<Preferences> {
        val directory = temporaryFolder.newFolder("datastore")
        val file = File(directory, "imagetype_preferences.preferences_pb")
        file.writeText("<!DOCTYPE html><html>this is not a preferences file</html>")
        return PreferenceDataStoreFactory.create(
            corruptionHandler = PreferencesManager.corruptionHandler,
            scope = scope,
            produceFile = { file }
        )
    }

    @Test
    fun aCorruptFileReadsAsDefaultsInsteadOfThrowing() = runBlocking {
        val store = storeOverCorruptFile()
        assertNull(store.data.first()[themeKey])
    }

    @Test
    fun aWriteLandsOnTopOfACorruptFile() = runBlocking {
        val store = storeOverCorruptFile()
        store.edit { preferences -> preferences[themeKey] = "Dark Mode" }
        assertEquals("Dark Mode", store.data.first()[themeKey])
    }
}
