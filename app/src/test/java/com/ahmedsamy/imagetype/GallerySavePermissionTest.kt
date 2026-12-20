package com.ahmedsamy.imagetype

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.ahmedsamy.imagetype.util.BgType
import com.ahmedsamy.imagetype.util.GallerySavePermission
import com.ahmedsamy.imagetype.util.ImageStorageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The gallery write needs WRITE_EXTERNAL_STORAGE on Android 9 and older only.
 * These tests pin down when the app asks, when it must not ask, and that a save
 * without the permission is reported instead of quietly failing.
 */
@RunWith(RobolectricTestRunner::class)
class GallerySavePermissionTest {

    @Test
    fun android7To9NeedsTheRequestWhenNotGranted() {
        for (sdk in 24..28) {
            assertTrue("API $sdk should ask", GallerySavePermission.needsRequest(sdk, alreadyGranted = false))
            assertFalse("API $sdk must not ask again", GallerySavePermission.needsRequest(sdk, alreadyGranted = true))
        }
    }

    @Test
    fun android10AndNewerNeverAsks() {
        for (sdk in 29..36) {
            assertFalse("API $sdk must never ask", GallerySavePermission.needsRequest(sdk, alreadyGranted = false))
        }
    }

    @Test
    fun theLegacyCutoffIsAndroid9() {
        assertEquals(28, GallerySavePermission.lastLegacySdk)
        assertTrue(GallerySavePermission.isLegacySdk(28))
        assertFalse(GallerySavePermission.isLegacySdk(29))
    }

    @Test
    @Config(sdk = [28])
    fun saveOnAndroid9WithoutThePermissionIsReportedNotSwallowed() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ImageStorageManager(context)
        var outcome: ImageStorageManager.SaveOutcome? = null

        manager.saveToGallery(
            bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888),
            quality = 90,
            bgType = BgType.SolidColor,
            scope = CoroutineScope(Dispatchers.Unconfined)
        ) { outcome = it }

        assertEquals(ImageStorageManager.SaveOutcome.PERMISSION_DENIED, outcome)
    }
}
