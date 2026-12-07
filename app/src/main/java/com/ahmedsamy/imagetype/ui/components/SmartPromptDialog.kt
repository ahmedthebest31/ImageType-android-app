package com.ahmedsamy.imagetype.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ahmedsamy.imagetype.R
import com.ahmedsamy.imagetype.data.local.SmartPromptType
import com.ahmedsamy.imagetype.util.stringRes

/**
 * One dialog for all three polite growth asks. Reuses the app theme, exposes real
 * buttons with 48dp targets, and maps back press / outside tap to "Not now".
 */
@Composable
fun SmartPromptDialog(
    type: SmartPromptType,
    onRating: () -> Unit,
    onShare: () -> Unit,
    onPaypal: () -> Unit,
    onInstapay: () -> Unit,
    onNotNow: () -> Unit,
    onDontShowAgain: () -> Unit
) {
    val title = when (type) {
        SmartPromptType.RATING -> stringRes(R.string.prompt_rating_title)
        SmartPromptType.SHARE -> stringRes(R.string.prompt_share_title)
        SmartPromptType.SUPPORT -> stringRes(R.string.prompt_support_title)
    }
    val body = when (type) {
        SmartPromptType.RATING -> stringRes(R.string.prompt_rating_body)
        SmartPromptType.SHARE -> stringRes(R.string.prompt_share_body)
        SmartPromptType.SUPPORT -> stringRes(R.string.prompt_support_body)
    }

    AlertDialog(
        onDismissRequest = onNotNow,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (type) {
                    SmartPromptType.RATING -> PromptButton(
                        text = stringRes(R.string.prompt_rating_primary),
                        onClick = onRating,
                        testTag = "prompt_primary_button"
                    )

                    SmartPromptType.SHARE -> PromptButton(
                        text = stringRes(R.string.prompt_share_primary),
                        onClick = onShare,
                        testTag = "prompt_primary_button"
                    )

                    SmartPromptType.SUPPORT -> {
                        PromptButton(
                            text = stringRes(R.string.prompt_support_paypal),
                            onClick = onPaypal,
                            testTag = "prompt_paypal_button"
                        )
                        PromptButton(
                            text = stringRes(R.string.prompt_support_instapay),
                            onClick = onInstapay,
                            testTag = "prompt_instapay_button"
                        )
                    }
                }
            }
        },
        dismissButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(
                    onClick = onNotNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("prompt_not_now_button")
                ) {
                    Text(
                        text = stringRes(R.string.prompt_not_now),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onDontShowAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("prompt_dont_show_again_button")
                ) {
                    Text(
                        text = stringRes(R.string.prompt_dont_show_again),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    )
}

@Composable
private fun PromptButton(text: String, onClick: () -> Unit, testTag: String) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(vertical = 2.dp),
            fontWeight = FontWeight.SemiBold
        )
    }
}
