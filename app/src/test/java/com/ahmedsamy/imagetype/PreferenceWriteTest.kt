package com.ahmedsamy.imagetype

import com.ahmedsamy.imagetype.util.writePreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class PreferenceWriteTest {

    @Test
    fun aWriteThatLandsReportsSuccess() {
        var written = false
        runBlocking {
            assertTrue(writePreferences { written = true })
        }
        assertTrue(written)
    }

    @Test
    fun aWriteThatThrowsReportsFailure() {
        runBlocking {
            assertFalse(writePreferences { throw IOException("no space left on device") })
        }
    }

    @Test(expected = CancellationException::class)
    fun cancellationIsNotTreatedAsAFailedWrite() {
        runBlocking {
            writePreferences { throw CancellationException("view model cleared") }
        }
    }
}
