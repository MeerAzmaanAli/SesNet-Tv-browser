package com.sesbyte.sesnet.ui.settings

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
import com.sesbyte.sesnet.ui.common.ThemeTokens
import com.sesbyte.sesnet.ui.common.tvFocus

/**
 * About dialog displaying exact version, upgrade path, and downgrade warning (HFR-34, HFR-42).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AboutDialog(
    versionName: String,
    onViewKnownLimits: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val closeFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { closeFocusRequester.requestFocus() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(16.dp)
        Box(
            modifier = modifier
                .width(540.dp)
                .clip(shape)
                .background(ThemeTokens.Surface)
                .border(1.dp, ThemeTokens.SurfaceVariant, shape)
                .padding(32.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = "SesNet", fontSize = ThemeTokens.TitleSize, fontWeight = FontWeight.Bold, color = ThemeTokens.TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Version $versionName", fontSize = ThemeTokens.CaptionSize, color = ThemeTokens.FocusRing)

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "A modern, lightweight web browser built specifically for Android TV with D-pad cursor physics and zero webview resize reflows.",
                    fontSize = ThemeTokens.BodySize,
                    color = ThemeTokens.TextSecondary
                )

                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ThemeTokens.SurfaceVariant)
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Update note: New versions install smoothly over existing installs without wiping your tiles or settings. Downgrading to an older version requires uninstalling first, which resets data.",
                        fontSize = ThemeTokens.CaptionSize,
                        color = ThemeTokens.TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ThemeTokens.SurfaceVariant)
                            .tvFocus(shape = RoundedCornerShape(8.dp))
                            .clickable(onClick = onViewKnownLimits)
                            .semantics { this.role = Role.Button; this.contentDescription = "Known Limits" }
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(text = "Known Limits", fontSize = ThemeTokens.BodySize, color = ThemeTokens.TextPrimary)
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .focusRequester(closeFocusRequester)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ThemeTokens.FocusRing)
                            .tvFocus(shape = RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                            .semantics { this.role = Role.Button; this.contentDescription = "Close" }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(text = "Close", fontSize = ThemeTokens.BodySize, fontWeight = FontWeight.Bold, color = ThemeTokens.Background)
                    }
                }
            }
        }
    }
}
