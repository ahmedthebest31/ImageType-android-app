package com.ahmedsamy.imagetype

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.ahmedsamy.imagetype.ui.components.AppSnackbarHost
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The messages that say whether a save, a share or a template worked are on screen for a few
 * seconds and then gone, so they have to announce themselves: a screen reader user has no way
 * to go looking for them. This checks the semantics tree rather than trusting that a live
 * region somewhere in it is enough, because there was one on the host before and it did not
 * announce.
 */
@RunWith(RobolectricTestRunner::class)
class SnackbarAnnouncementTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun aSnackbarMessageIsAnnouncedByItsOwnLiveRegion() {
        var show: () -> Unit = {}
        rule.setContent {
            val hostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            show = { scope.launch { hostState.showSnackbar(MESSAGE) } }
            AppSnackbarHost(hostState = hostState)
        }

        rule.runOnIdle { show() }
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText(MESSAGE).fetchSemanticsNodes().isNotEmpty()
        }

        rule.onNodeWithText(MESSAGE).assertExists()
        val liveRegions = rule
            .onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive))
            .fetchSemanticsNodes()
        assertEquals("the message has to sit in a live region of its own", 1, liveRegions.size)
    }

    private companion object {
        const val MESSAGE = "Image saved to gallery"
    }
}
