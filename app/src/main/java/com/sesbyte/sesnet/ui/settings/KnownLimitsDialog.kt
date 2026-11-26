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
 * TV dialog detailing v1 architectural and feature limits (HFR-42).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun KnownLimitsDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val closeFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { closeFocusRequester.requestFocus() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(16.dp)
        Box(
            modifier = modifier
                .width(560.dp)
                .clip(shape)
                .background(ThemeTokens.Surface)
                .border(1.dp, ThemeTokens.SurfaceVariant, shape)
                .padding(32.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = "Known Limitations", fontSize = ThemeTokens.HeadlineSize, fontWeight = FontWeight.Bold, color = ThemeTokens.TextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "Architecture and platform constraints in v1", fontSize = ThemeTokens.CaptionSize, color = ThemeTokens.FocusRing)

                Spacer(modifier = Modifier.height(16.dp))

                val limits = listOf(
                    "File Uploads & Downloads" to "Web file pickers and downloads are not supported in v1.",
                    "Camera & Microphone" to "Web camera and microphone capture are blocked for TV privacy.",
                    "Netflix Web Playback" to "Hardware Widevine L1 video is not supported in WebView; use native app handoff.",
                    "Shared Disk Cache" to "Android WebView shares disk cache globally; clear cache clears all sites."
                )

                limits.forEach { (title, desc) ->
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Text(text = "• $title", fontSize = ThemeTokens.BodySize, fontWeight = FontWeight.SemiBold, color = ThemeTokens.TextPrimary)
                        Text(text = desc, fontSize = ThemeTokens.CaptionSize, color = ThemeTokens.TextSecondary, modifier = Modifier.padding(start = 12.dp))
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
