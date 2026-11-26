package com.sesbyte.sesnet.ui.browser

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
 * First-run introductory hint explaining Pointer Mode vs Focus Mode (NFR-U1, Section 4.5).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun FirstRunHintDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gotItFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { gotItFocusRequester.requestFocus() }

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
                Text(text = "Welcome to TVBrowse", fontSize = ThemeTokens.TitleSize, fontWeight = FontWeight.Bold, color = ThemeTokens.TextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "Two navigation modes built for TV remotes", fontSize = ThemeTokens.CaptionSize, color = ThemeTokens.FocusRing)

                Spacer(modifier = Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ThemeTokens.SurfaceVariant)
                        .padding(14.dp)
                ) {
                    Column {
                        Text(text = "1. Pointer Mode (Default)", fontSize = ThemeTokens.BodySize, fontWeight = FontWeight.SemiBold, color = ThemeTokens.TextPrimary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Steer the on-screen cursor freely with D-pad arrows. Press OK to click; hold OK for long-press.",
                            fontSize = ThemeTokens.CaptionSize,
                            color = ThemeTokens.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "2. Focus Mode", fontSize = ThemeTokens.BodySize, fontWeight = FontWeight.SemiBold, color = ThemeTokens.TextPrimary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Hops directly between clickable links and buttons with D-pad arrows.",
                            fontSize = ThemeTokens.CaptionSize,
                            color = ThemeTokens.TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Tip: Press MENU on your remote anytime to open the top toolbar, change modes, or access Settings.",
                    fontSize = ThemeTokens.CaptionSize,
                    color = ThemeTokens.TextSecondary
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .focusRequester(gotItFocusRequester)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ThemeTokens.FocusRing)
                            .tvFocus(shape = RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                            .semantics { this.role = Role.Button; this.contentDescription = "Got it, start browsing" }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(text = "Got it, start browsing", fontSize = ThemeTokens.BodySize, fontWeight = FontWeight.Bold, color = ThemeTokens.Background)
                    }
                }
            }
        }
    }
}
