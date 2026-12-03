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
 * TV remote control key reference dialog (NFR-U1, Section 4.5).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun KeyLegendDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val closeFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { closeFocusRequester.requestFocus() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(16.dp)
        Box(
            modifier = modifier
                .width(580.dp)
                .clip(shape)
                .background(ThemeTokens.Surface)
                .border(1.dp, ThemeTokens.SurfaceVariant, shape)
                .padding(32.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = "Remote Key Legend", fontSize = ThemeTokens.HeadlineSize, fontWeight = FontWeight.Bold, color = ThemeTokens.TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Quick reference for your TV remote controls", fontSize = ThemeTokens.CaptionSize, color = ThemeTokens.FocusRing)

                Spacer(modifier = Modifier.height(18.dp))

                val keyMappings = listOf(
                    "D-pad Arrows" to "Move cursor (Pointer mode) / Scroll panel (Scroll lock) / Hop focus",
                    "OK Button" to "Tap to click; hold 0.5s to lock 4-way scroll (Back unlocks)",
                    "BACK Button" to "Navigate back in history / Dismiss toolbar / Return to Home",
                    "MENU Button" to "Show or hide the top overlay toolbar anytime",
                    "Channel Up / Down" to "Fast scroll page up or down",
                    "Play / Pause" to "Control fullscreen HTML5 video playback"
                )

                keyMappings.forEach { (key, desc) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = key,
                            fontSize = ThemeTokens.BodySize,
                            fontWeight = FontWeight.SemiBold,
                            color = ThemeTokens.TextPrimary,
                            modifier = Modifier.width(170.dp)
                        )
                        Text(
                            text = desc,
                            fontSize = ThemeTokens.CaptionSize,
                            color = ThemeTokens.TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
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
