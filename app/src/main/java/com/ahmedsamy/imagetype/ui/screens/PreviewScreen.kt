package com.ahmedsamy.imagetype.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ahmedsamy.imagetype.EditorViewModel
import com.ahmedsamy.imagetype.R
import com.ahmedsamy.imagetype.util.BgType
import com.ahmedsamy.imagetype.util.checkerboardBackground
import com.ahmedsamy.imagetype.util.stringRes

@Composable
fun TabLivePreviewWorkspace(
    viewModel: EditorViewModel,
    snackbarHostState: SnackbarHostState
) {
    val bitmapState by viewModel.generatedBitmap.collectAsState()
    val isRendering by viewModel.isRendering.collectAsState()
    val renderFailed by viewModel.renderFailed.collectAsState()
    val bgType by viewModel.bgType.collectAsState()
    val inputText by viewModel.inputText.collectAsState()
    val scale by viewModel.previewScale.collectAsState()
    val offsetX by viewModel.previewOffsetX.collectAsState()
    val offsetY by viewModel.previewOffsetY.collectAsState()

    // Said out loud when a render finishes while this tab is on screen, which is the one
    // moment someone is waiting for it. Announcing every debounce cycle from the editor
    // would be constant chatter, so this stays here, where the preview is being watched.
    var wasRendering by remember { mutableStateOf(false) }
    val imageReadyText = stringRes(R.string.image_ready)
    val renderErrorText = stringRes(R.string.render_error)
    LaunchedEffect(isRendering, renderFailed) {
        if (isRendering) {
            wasRendering = true
        } else if (wasRendering) {
            wasRendering = false
            // One outcome, not two: a failed render used to announce "Image ready" and then
            // the error, which tells a screen reader user the opposite of what happened.
            snackbarHostState.showSnackbar(if (renderFailed) renderErrorText else imageReadyText)
        }
    }

    val renderingLabelSem = stringRes(R.string.rendering_label)
    val zoomOutSem = stringRes(R.string.zoom_out)
    val zoomInSem = stringRes(R.string.zoom_in)
    val resetZoomSem = stringRes(R.string.reset_zoom)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = bitmapState
        // A failed render used to be hidden whenever an older bitmap was still in memory,
        // which left the last good picture on screen with nothing said about the failure.
        if (renderFailed) {
            RenderFailedPanel()
        } else if (!inputText.isBlank() && bitmap != null) {
            val offset = Offset(offsetX, offsetY)
            val zoomLevelSem = stringRes(R.string.zoom_level, (scale * 100).toInt())
            // The centroid overload: the transform now carries the point it happened at,
            // which is what the deprecated three-argument form could not express.
            val transformState = rememberTransformableState { _, zoomChange, offsetChange, _ ->
                viewModel.onPreviewTransform(zoomChange, offsetChange.x, offsetChange.y)
            }

            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 72.dp),
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 1.dp,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (bgType == BgType.Transparent) {
                                Modifier.checkerboardBackground()
                            } else {
                                Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                            }
                        )
                        .transformable(state = transformState),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = stringRes(R.string.preview_description),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        contentScale = ContentScale.Fit
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = { viewModel.zoomPreviewBy(1f / 1.25f) },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics {
                                contentDescription = zoomOutSem
                                role = Role.Button
                            }
                    ) {
                        Text("-", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium)
                    }
                    TextButton(
                        onClick = { viewModel.resetPreviewTransform() },
                        modifier = Modifier
                            .widthIn(min = 56.dp)
                            .semantics {
                                contentDescription = resetZoomSem
                                stateDescription = zoomLevelSem
                                role = Role.Button
                            }
                    ) {
                        Text(
                            text = stringRes(R.string.zoom_level, (scale * 100).toInt()),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                    TextButton(
                        onClick = { viewModel.zoomPreviewBy(1.25f) },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics {
                                contentDescription = zoomInSem
                                role = Role.Button
                            }
                    ) {
                        Text("+", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium)
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 1.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        modifier = Modifier.size(72.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringRes(R.string.no_preview_available),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringRes(R.string.preview_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (isRendering) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.semantics { contentDescription = renderingLabelSem },
                            strokeWidth = 3.dp
                        )
                        Text(
                            text = stringRes(R.string.rendering_label),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderFailedPanel() {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .semantics { liveRegion = LiveRegionMode.Assertive },
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.EditNote,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringRes(R.string.render_error),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textAlign = TextAlign.Center
            )
        }
    }
}
