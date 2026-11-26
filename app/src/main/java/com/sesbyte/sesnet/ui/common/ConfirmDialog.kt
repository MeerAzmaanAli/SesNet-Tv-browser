package com.sesbyte.sesnet.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text

/**
 * Accessible TV Confirmation Dialog with Cancel button focused by default (FR-06, NFR-A7, Section 4.10).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String = "Delete",
    cancelLabel: String = "Cancel"
) {
    val cancelFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        // NFR-A7: Safe action (Cancel) is focused by default
        cancelFocusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogShape = RoundedCornerShape(16.dp)
        val buttonShape = RoundedCornerShape(8.dp)

        Box(
            modifier = modifier
                .width(480.dp)
                .clip(dialogShape)
                .background(ThemeTokens.Surface)
                .border(1.dp, ThemeTokens.SurfaceVariant, dialogShape)
                .padding(32.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    fontSize = ThemeTokens.HeadlineSize,
                    fontWeight = FontWeight.Bold,
                    color = ThemeTokens.TextPrimary
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = message,
                    fontSize = ThemeTokens.BodySize,
                    color = ThemeTokens.TextSecondary
                )

                Spacer(modifier = Modifier.height(32.dp))

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Safe action: Cancel (default focused per NFR-A7)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .focusRequester(cancelFocusRequester)
                            .semantics {
                                this.role = Role.Button
                                this.contentDescription = cancelLabel
                            }
                            .tvFocus(shape = buttonShape)
                            .clip(buttonShape)
                            .background(ThemeTokens.SurfaceVariant)
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = cancelLabel,
                            fontSize = ThemeTokens.BodySize,
                            fontWeight = FontWeight.Medium,
                            color = ThemeTokens.TextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Destructive action: Confirm / Delete
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .semantics {
                                this.role = Role.Button
                                this.contentDescription = confirmLabel
                            }
                            .tvFocus(
                                focusedBorderColor = ThemeTokens.Error,
                                shape = buttonShape
                            )
                            .clip(buttonShape)
                            .background(ThemeTokens.Error)
                            .clickable(onClick = onConfirm)
                            .padding(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = confirmLabel,
                            fontSize = ThemeTokens.BodySize,
                            fontWeight = FontWeight.Bold,
                            color = ThemeTokens.TextPrimary
                        )
                    }
                }
            }
        }
    }
}
