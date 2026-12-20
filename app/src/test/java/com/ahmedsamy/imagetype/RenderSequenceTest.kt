package com.ahmedsamy.imagetype

import com.ahmedsamy.imagetype.util.RenderSequence
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RenderSequenceTest {

    @Test
    fun firstAttemptIsCurrent() {
        val sequence = RenderSequence()
        assertTrue(sequence.isCurrent(sequence.begin()))
    }

    @Test
    fun aNewerAttemptInvalidatesTheOlderOne() {
        val sequence = RenderSequence()
        val first = sequence.begin()
        val second = sequence.begin()
        assertFalse(sequence.isCurrent(first))
        assertTrue(sequence.isCurrent(second))
    }

    @Test
    fun onlyTheNewestAttemptStaysCurrentAfterManyEdits() {
        val sequence = RenderSequence()
        val tokens = (1..5).map { sequence.begin() }
        assertTrue(sequence.isCurrent(tokens.last()))
        assertTrue(tokens.dropLast(1).none { sequence.isCurrent(it) })
    }
}
