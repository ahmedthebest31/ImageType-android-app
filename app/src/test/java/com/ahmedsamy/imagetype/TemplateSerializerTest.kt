package com.ahmedsamy.imagetype

import com.ahmedsamy.imagetype.util.Template
import com.ahmedsamy.imagetype.util.TemplateSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateSerializerTest {
    private val serializer = TemplateSerializer()

    @Test
    fun roundTripPreservesSingleTemplate() {
        val original = listOf(
            Template(
                id = "1", name = "Test", text = "Hello", fitText = true,
                fontSize = 60f, textPosition = "Center", fontFamily = "Amiri",
                fontStyle = "Regular", textColor = "White", textShadow = true,
                dimensions = "Square (1080x1080)", bgType = "Solid Color",
                bgColor = "Black", imageQuality = "100% (High)"
            )
        )
        val json = serializer.toJson(original)
        val restored = serializer.fromJson(json)
        assertEquals(original, restored)
    }

    @Test
    fun roundTripPreservesMultipleTemplates() {
        val original = listOf(
            Template(
                id = "1", name = "First", text = "Text1", fitText = true, fontSize = 60f,
                textPosition = "Center", fontFamily = "Amiri", fontStyle = "Regular",
                textColor = "White", textShadow = true, dimensions = "Square (1080x1080)",
                bgType = "Solid Color", bgColor = "Black", imageQuality = "100% (High)",
                textOutline = false
            ),
            Template(
                id = "2", name = "Second", text = "Text2", fitText = false, fontSize = 40f,
                textPosition = "Top Left", fontFamily = "Roboto", fontStyle = "Bold",
                textColor = "Red", textShadow = false, dimensions = "HD (1280x720)",
                bgType = "Transparent", bgColor = "N/A", imageQuality = "80% (Medium)",
                textOutline = true
            )
        )
        val json = serializer.toJson(original)
        val restored = serializer.fromJson(json)
        assertEquals(original, restored)
    }

    /**
     * Outline and shadow were one setting. A template written then has no outline field, and
     * null is what tells the editor to follow the shadow, which is what that one flag drew.
     */
    @Test
    fun aTemplateSavedBeforeTheEffectsWereSplitHasNoOutlineOfItsOwn() {
        val older = """[{"id":"1","name":"Old","text":"Hi","fitText":true,"fontSize":60.0,"textPosition":"Center","fontFamily":"Cairo","fontStyle":"Regular","textColor":"White","textShadow":true,"dimensions":"Square (1080x1080)","bgType":"Solid Color","bgColor":"Black","imageQuality":"100% (High)"}]"""
        val restored = serializer.fromJson(older).single()
        assertNull(restored.textOutline)
        assertTrue(restored.textShadow)
    }

    @Test
    fun oneUnreadableTemplateDoesNotTakeTheOthersWithIt() {
        val json = """[
            {"id":"1","name":"Good","text":"Hi","fitText":true,"fontSize":60.0,"textPosition":"Center","fontFamily":"Cairo","fontStyle":"Regular","textColor":"White","textShadow":true,"dimensions":"Square (1080x1080)","bgType":"Solid Color","bgColor":"Black","imageQuality":"100% (High)"},
            {"id":"2","name":"Broken"},
            {"id":"3","name":"Also good","text":"There","fitText":false,"fontSize":40.0,"textPosition":"Top Left","fontFamily":"Amiri","fontStyle":"Bold","textColor":"Red","textShadow":false,"dimensions":"HD (1280x720)","bgType":"Transparent","bgColor":"N/A","imageQuality":"80% (Medium)"}
        ]"""

        val result = serializer.read(json)

        assertEquals(2, result.templates.size)
        assertEquals(listOf("Good", "Also good"), result.templates.map { it.name })
        assertEquals(1, result.unreadable)
        assertTrue("a partial read is not a failure", !result.failed)
    }

    @Test
    fun aStoredListThatCannotBeReadAtAllIsReportedAsAFailure() {
        val result = serializer.read("""{"not":"a list"}""")
        assertTrue("nothing may be written over a list that was not read", result.failed)
        assertTrue(result.templates.isEmpty())
    }

    @Test
    fun fromJsonNullLiteralReturnsEmptyList() {
        val result = serializer.fromJson("null")
        assertTrue(result.isEmpty())
    }

    @Test
    fun theBackgroundPictureSurvivesTheRoundTrip() {
        val original = listOf(
            Template(
                id = "1", name = "Poster", text = "Hello", fitText = true,
                fontSize = 60f, textPosition = "Center", fontFamily = "Cairo",
                fontStyle = "Regular", textColor = "White", textShadow = true,
                dimensions = "Square (1080x1080)", bgType = "Existing Image",
                bgColor = "Black", imageQuality = "100% (High)",
                bgImage = "1700000000000.png"
            )
        )
        assertEquals(original, serializer.fromJson(serializer.toJson(original)))
    }

    /**
     * Templates written before templates kept their picture have no such field, and a
     * preferences file from that version still has to load after an update.
     */
    @Test
    fun aTemplateSavedBeforePicturesWereKeptStillReadsBack() {
        val older = """[{"id":"1","name":"Old","text":"Hi","fitText":true,"fontSize":60.0,"textPosition":"Center","fontFamily":"Cairo","fontStyle":"Regular","textColor":"White","textShadow":true,"dimensions":"Square (1080x1080)","bgType":"Existing Image","bgColor":"Black","imageQuality":"100% (High)"}]"""
        val restored = serializer.fromJson(older)
        assertEquals(1, restored.size)
        assertNull(restored.single().bgImage)
        assertEquals("Existing Image", restored.single().bgType)
    }
}
