package com.ahmedsamy.imagetype

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.ahmedsamy.imagetype.util.Template
import com.ahmedsamy.imagetype.util.TemplateImageStore
import com.ahmedsamy.imagetype.util.TemplateSerializer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * The picture behind a template, across the one thing that used to lose it: the app being
 * closed. The URI the picker returns lives only as long as the process that asked for it,
 * so what has to survive is the copy. This walks the chain the app walks - copy on save,
 * write the template, read it back in a new process, draw from what is stored - and it
 * deletes the picked file in between, so nothing here can pass on the original grant.
 */
@RunWith(RobolectricTestRunner::class)
class TemplateImageStoreTest {

    private lateinit var context: Context
    private lateinit var serializer: TemplateSerializer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        serializer = TemplateSerializer()
    }

    /** A real 4x3 PNG: small, but an actual picture rather than a fixture string. */
    private fun pickedPicture(): File {
        val file = File.createTempFile("picked-", ".png")
        file.writeBytes(Base64.decode(PNG_4_BY_3, Base64.DEFAULT))
        return file
    }

    private fun template(bgImage: String?) = Template(
        id = "1700000000000", name = "Poster", text = "Hello", fitText = true,
        fontSize = 60f, textPosition = "Center", fontFamily = "Cairo",
        fontStyle = "Regular", textColor = "White", textShadow = true,
        dimensions = "Square (1080x1080)", bgType = "Existing Image",
        bgColor = "Black", imageQuality = "100% (High)", bgImage = bgImage
    )

    @Test
    fun aTemplateStillDrawsItsPictureAfterThePickedFileIsGone() {
        val source = pickedPicture()
        val originalBytes = source.readBytes()

        val storedName = TemplateImageStore(context).save("1700000000000", Uri.fromFile(source))
        assertNotNull("the picture has to be copied in", storedName)

        // The grant the picker handed over dies with the process, and the file behind it
        // can go with it: nothing below may depend on either.
        assertTrue(source.delete())

        // A second store stands in for the next launch of the app.
        val nextLaunch = TemplateImageStore(context)
        val reloaded = serializer.fromJson(serializer.toJson(listOf(template(storedName)))).single()

        val uri = nextLaunch.uriFor(reloaded.bgImage!!)
        assertNotNull("the stored picture has to be found again", uri)
        assertEquals("file", uri!!.scheme)

        // The same read ImageGenerator does on a background, against the stored copy.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        assertEquals(4, bounds.outWidth)
        assertEquals(3, bounds.outHeight)

        val decoded = context.contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it)
        }
        assertNotNull("the renderer has to be able to decode it", decoded)
        assertEquals(4, decoded!!.width)
        assertEquals(3, decoded.height)

        // Byte for byte, so nothing was re-encoded or cut short on the way in.
        assertArrayEquals(originalBytes, File(context.filesDir, "template-images/$storedName").readBytes())
    }

    @Test
    fun aDeletedTemplateLeavesNoPictureBehind() {
        val store = TemplateImageStore(context)
        val name = store.save("1", Uri.fromFile(pickedPicture()))!!
        assertNotNull(store.uriFor(name))
        store.delete(name)
        assertNull(store.uriFor(name))
    }

    @Test
    fun aTemplateWithoutAPictureResolvesToNothing() {
        val reloaded = serializer.fromJson(serializer.toJson(listOf(template(null)))).single()
        assertNull(reloaded.bgImage)
    }

    @Test
    fun aNameThatPointsOutsideTheStoreResolvesToNothing() {
        val store = TemplateImageStore(context)
        assertNull(store.uriFor("../shared_prefs/com.ahmedsamy.imagetype_preferences.xml"))
        assertNull(store.uriFor(""))
    }

    private companion object {
        const val PNG_4_BY_3 =
            "iVBORw0KGgoAAAANSUhEUgAAAAQAAAADCAIAAAA7ljmRAAAAEElEQVR4nGP4z8AARww4OQD1MQv1NXv7ggAAAABJRU5ErkJggg=="
    }
}
