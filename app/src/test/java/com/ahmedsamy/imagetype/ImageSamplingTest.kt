package com.ahmedsamy.imagetype

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ahmedsamy.imagetype.util.ImageGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The downsample decision for a background image. A background that is enormous in only
 * one axis - a long screenshot, a panorama - used to be decoded at full size, which is
 * where a large image could run the app out of memory.
 */
@RunWith(RobolectricTestRunner::class)
class ImageSamplingTest {

    private lateinit var generator: ImageGenerator

    @Before
    fun setUp() {
        generator = ImageGenerator(ApplicationProvider.getApplicationContext<Context>())
    }

    @Test
    fun aSmallImageIsNotSampled() {
        assertEquals(1, generator.sampleSizeFor(1080, 1080))
        assertEquals(1, generator.sampleSizeFor(1920, 1080))
    }

    @Test
    fun aLongScreenshotIsSampledEvenThoughItIsNarrow() {
        assertTrue(generator.sampleSizeFor(1080, 8000) > 1)
        assertTrue(generator.sampleSizeFor(12000, 1080) > 1)
    }

    @Test
    fun samplingBringsTheLongSideBackDown() {
        val height = 12000
        val sample = generator.sampleSizeFor(1080, height)
        assertTrue("height $height sampled by $sample", height / sample <= ImageGenerator.MAX_BOUND * 2)
    }

    @Test
    fun anUnreadableSizeFallsBackToFullSize() {
        assertEquals(1, generator.sampleSizeFor(0, 0))
        assertEquals(1, generator.sampleSizeFor(-1, 5000))
    }
}
