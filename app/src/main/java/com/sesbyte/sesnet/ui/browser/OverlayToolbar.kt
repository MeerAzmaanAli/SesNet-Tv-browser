package com.sesbyte.sesnet.ui.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.sesbyte.sesnet.domain.UserAgentMode
import com.sesbyte.sesnet.input.InputMode
import com.sesbyte.sesnet.ui.common.ThemeTokens
import com.sesbyte.sesnet.ui.common.tvFocus

/**
 * Top floating overlay toolbar with controls, URL field, and loading bar (FR-09, HFR-12, NFR-A4, NFR-P9).
 */
@Composable
fun OverlayToolbar(
    uiState: BrowserUiState,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    onHome: () -> Unit,
    onUrlSubmitted: (String) -> Unit,
    onAddToQuickAccess: () -> Unit,
    onToggleInputMode: () -> Unit,
    onCycleZoom: () -> Unit,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onCycleUserAgentMode: () -> Unit = {},
    onToggleScrollLock: () -> Unit = {},
    onStartVoiceInput: () -> Unit = {},
    onStopVoiceInput: () -> Unit = {},
    onOpenKeyLegend: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    activeDownloadsCount: Int = 0
) {
    AnimatedVisibility(
        visible = uiState.isOverlayVisible,
        enter = if (uiState.reduceMotion) fadeIn(snap()) else fadeIn(tween(150)),
        exit = if (uiState.reduceMotion) fadeOut(snap()) else fadeOut(tween(150)),
        modifier = modifier
    ) {
        val focusRequester = remember { FocusRequester() }
        var urlText by remember(uiState.currentUrl) { mutableStateOf(uiState.currentUrl) }

        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
                .background(ThemeTokens.Surface.copy(alpha = 0.96f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ThemeTokens.OverscanHorizontalDp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Navigation buttons
                TvToolbarButton(
                    label = "Back",
                    text = "◀",
                    enabled = uiState.canGoBack,
                    reduceMotion = uiState.reduceMotion,
                    onClick = onBack
                )
                TvToolbarButton(
                    label = "Forward",
                    text = "▶",
                    enabled = uiState.canGoForward,
                    reduceMotion = uiState.reduceMotion,
                    onClick = onForward
                )
                TvToolbarButton(
                    label = if (uiState.isLoading) "Stop loading" else "Reload page",
                    text = if (uiState.isLoading) "⏹" else "⟳",
                    reduceMotion = uiState.reduceMotion,
                    onClick = if (uiState.isLoading) onStop else onReload
                )
                TvToolbarButton(
                    label = "Return to Home",
                    text = "Home",
                    reduceMotion = uiState.reduceMotion,
                    onClick = onHome
                )

                // URL & Search Field
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ThemeTokens.SurfaceVariant)
                        .tvFocus(shape = RoundedCornerShape(8.dp), reduceMotion = uiState.reduceMotion)
                        .focusRequester(focusRequester)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (uiState.isSecure) {
                            Text(
                                text = "🔒",
                                style = TextStyle(fontSize = ThemeTokens.CaptionSize),
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        BasicTextField(
                            value = urlText,
                            onValueChange = { urlText = it },
                            singleLine = true,
                            cursorBrush = SolidColor(ThemeTokens.FocusRing),
                            textStyle = TextStyle(
                                color = ThemeTokens.TextPrimary,
                                fontSize = ThemeTokens.BodySize,
                                fontWeight = FontWeight.Normal
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { onUrlSubmitted(urlText) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Voice search (FR-13, HFR-18)
                if (uiState.isVoiceInputAvailable) {
                    TvToolbarButton(
                        label = if (uiState.isVoiceListening) "Listening... Click to stop" else "Voice search",
                        text = if (uiState.isVoiceListening) "🔴" else "🎤",
                        reduceMotion = uiState.reduceMotion,
                        onClick = if (uiState.isVoiceListening) onStopVoiceInput else onStartVoiceInput
                    )
                }

                // Add to Quick Access
                TvToolbarButton(
                    label = if (uiState.isCurrentPageInQuickAccess) "Page saved to Quick access" else "Add current page to Quick access",
                    text = if (uiState.isCurrentPageInQuickAccess) "★ Saved" else "+ Add",
                    enabled = !uiState.isCurrentPageInQuickAccess && uiState.currentUrl.isNotBlank(),
                    reduceMotion = uiState.reduceMotion,
                    onClick = onAddToQuickAccess
                )

                // Input Mode Toggle & NFR-A1 Scroll Lock fallback
                TvToolbarButton(
                    label = "Toggle input mode",
                    text = if (uiState.inputMode == InputMode.POINTER) "Pointer" else "Focus",
                    reduceMotion = uiState.reduceMotion,
                    onClick = onToggleInputMode
                )
                if (uiState.inputMode == InputMode.POINTER) {
                    TvToolbarButton(
                        label = if (uiState.isScrollLocked) "Unlock panel scroll" else "Lock 4-way scroll at cursor",
                        text = if (uiState.isScrollLocked) "Scroll: ON" else "Scroll",
                        reduceMotion = uiState.reduceMotion,
                        onClick = onToggleScrollLock
                    )
                }

                // Zoom Level
                TvToolbarButton(
                    label = "Page zoom ${uiState.zoom}%",
                    text = "${uiState.zoom}%",
                    reduceMotion = uiState.reduceMotion,
                    onClick = onCycleZoom
                )

                // User-Agent Mode (FR-17, HFR-27)
                TvToolbarButton(
                    label = "User agent mode: ${uiState.userAgentMode.name}",
                    text = "UA: ${when (uiState.userAgentMode) { UserAgentMode.AUTO -> "Auto"; UserAgentMode.TV -> "TV"; UserAgentMode.DESKTOP -> "Desk"; UserAgentMode.MOBILE -> "Mob" }}",
                    reduceMotion = uiState.reduceMotion,
                    onClick = onCycleUserAgentMode
                )

                // Downloads
                val dlText = if (activeDownloadsCount > 0) "📥 $activeDownloadsCount" else "📥"
                val dlLabel = if (activeDownloadsCount > 0) "Downloads ($activeDownloadsCount downloading)" else "Downloads"
                TvToolbarButton(
                    label = dlLabel,
                    text = dlText,
                    reduceMotion = uiState.reduceMotion,
                    onClick = onOpenDownloads
                )

                // Key Legend (NFR-U1)
                TvToolbarButton(
                    label = "Key Legend",
                    text = "?",
                    reduceMotion = uiState.reduceMotion,
                    onClick = onOpenKeyLegend
                )

                // Settings
                TvToolbarButton(
                    label = "Settings",
                    text = "⚙",
                    reduceMotion = uiState.reduceMotion,
                    onClick = onNavigateSettings
                )
            }

            // 3 dp Progress bar
            OverlayProgressBar(
                progress = uiState.progress,
                isLoading = uiState.isLoading,
                reduceMotion = uiState.reduceMotion
            )
        }
    }
}

@Composable
private fun TvToolbarButton(
    label: String,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    reduceMotion: Boolean = false
) {
    val textColor = if (enabled) ThemeTokens.TextPrimary else ThemeTokens.TextSecondary.copy(alpha = 0.5f)
    val bgColor = if (enabled) ThemeTokens.SurfaceVariant else ThemeTokens.SurfaceVariant.copy(alpha = 0.4f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .semantics {
                this.contentDescription = label
                this.role = Role.Button
            }
            .then(
                if (enabled) {
                    Modifier
                        .tvFocus(shape = RoundedCornerShape(8.dp), reduceMotion = reduceMotion)
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = textColor,
                fontSize = ThemeTokens.CaptionSize,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}
