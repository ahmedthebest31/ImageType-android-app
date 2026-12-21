package com.ahmedsamy.imagetype.ui.components

import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

/**
 * The app's one transient-message host.
 *
 * A message that appears and disappears on its own has to be announced by itself: a screen
 * reader user has no way to go looking for it, and the messages here are exactly the ones
 * that say whether a save, a share or a template worked. The live region therefore sits on
 * the snackbar itself rather than on the host around it, because Material3 builds the
 * snackbar inside that host after the host already exists, and a live region only announces
 * content that changes under a node that is already there.
 */
@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
        )
    }
}
