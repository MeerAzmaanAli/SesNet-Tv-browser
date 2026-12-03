package com.sesbyte.sesnet.ui.browser

import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.sesbyte.sesnet.browser.DefaultBrowserController
import com.sesbyte.sesnet.browser.DownloadPlugin
import com.sesbyte.sesnet.browser.FullscreenContainer
import com.sesbyte.sesnet.browser.TvDownloadListener
import com.sesbyte.sesnet.browser.WebViewHolder
import com.sesbyte.sesnet.data.DownloadRepository
import com.sesbyte.sesnet.domain.DownloadItem
import com.sesbyte.sesnet.domain.DownloadSanitizer
import com.sesbyte.sesnet.input.CursorEngine
import com.sesbyte.sesnet.input.CursorView
import com.sesbyte.sesnet.input.InputMode
import com.sesbyte.sesnet.ui.common.KeyLegendDialog
import com.sesbyte.sesnet.ui.download.DownloadProgressHud
import com.sesbyte.sesnet.ui.download.DownloadsViewerDialog
import com.sesbyte.sesnet.ui.download.FilePreviewDialog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Top-level Browser Screen composable (FR-08, NFR-P9, Section 4.3).
 *
 * View Hierarchy Layers:
 * 1. Base Layer: WebViewHost (hosting system WebView full-screen with no persistent chrome)
 * 2. Video Layer: FullscreenContainer (FrameLayout hosting HTML5 video custom views)
 * 3. Pointer Layer: CursorView (plain View translated on GPU by Choreographer CursorEngine)
 * 4. Overlay Layer: Floating top toolbar (draws above WebView without resizing it)
 */
@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    webViewHolder: WebViewHolder,
    cursorEngine: CursorEngine,
    modifier: Modifier = Modifier,
    fullscreenContainer: FullscreenContainer? = null,
    downloadPlugin: DownloadPlugin? = null,
    downloadRepository: DownloadRepository? = null,
    onNavigateHome: () -> Unit = {},
    onNavigateSettings: () -> Unit = {},
    onStartVoiceInput: () -> Unit = { viewModel.startVoiceInput({}) }
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isDownloadsViewerOpen by remember { mutableStateOf(false) }
    var previewingItem by remember { mutableStateOf<DownloadItem?>(null) }
    val downloadsList by (downloadRepository?.downloads?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val activeDownloadsMap by (downloadPlugin?.activeDownloads?.collectAsState() ?: remember { mutableStateOf(emptyMap()) })
    val latestNotification by (downloadPlugin?.latestNotification?.collectAsState() ?: remember { mutableStateOf(null) })
    val mergedDownloads = remember(downloadsList, activeDownloadsMap) {
        if (activeDownloadsMap.isEmpty()) downloadsList
        else downloadsList.map { activeDownloadsMap[it.id] ?: it }
    }

    val cursorView = remember {
        CursorView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    var edgeHoverJob by remember { mutableStateOf<Job?>(null) }
    var edgeCooldownUntilNs by remember { mutableStateOf(0L) }
    var hasLeftEdgeZone by remember { mutableStateOf(true) }

    LaunchedEffect(uiState.isScrollLocked, uiState.inputMode) {
        cursorEngine.isScrollMode = uiState.isScrollLocked && uiState.inputMode == InputMode.POINTER
    }

    LaunchedEffect(uiState.isOverlayVisible) {
        edgeHoverJob?.cancel()
        edgeHoverJob = null
        cursorEngine.reset()
        if (!uiState.isOverlayVisible) {
            val tb = 80f * cursorEngine.density
            if (cursorEngine.cursorY <= tb) {
                cursorEngine.updatePosition(cursorEngine.cursorX, tb + 16f * cursorEngine.density)
            }
            edgeCooldownUntilNs = System.nanoTime() + 2_000_000_000L
            hasLeftEdgeZone = true
        }
    }

    DisposableEffect(cursorEngine, cursorView) {
        cursorEngine.cursorView = cursorView
        cursorEngine.onCursorPositionChanged = { _, y ->
            val topEdgePx = 32f * cursorEngine.density
            val toolbarBottomPx = 80f * cursorEngine.density
            val now = System.nanoTime()

            if (y > toolbarBottomPx) {
                hasLeftEdgeZone = true
                edgeHoverJob?.cancel()
                edgeHoverJob = null
                if (viewModel.uiState.value.isOverlayVisible) viewModel.keepOverlayActive(false)
            } else if (y <= topEdgePx) {
                val webView = cursorEngine.targetWebView ?: webViewHolder.webView
                val isScrollZero = webView == null || (webView.scrollY <= 0 && !webView.canScrollVertically(-1))
                if (hasLeftEdgeZone && now >= edgeCooldownUntilNs && !viewModel.uiState.value.isOverlayVisible && isScrollZero) {
                    if (edgeHoverJob == null) {
                        edgeHoverJob = coroutineScope.launch {
                            delay(1200L)
                            val currWeb = cursorEngine.targetWebView ?: webViewHolder.webView
                            val stillZero = currWeb == null || (currWeb.scrollY <= 0 && !currWeb.canScrollVertically(-1))
                            if (stillZero && !viewModel.uiState.value.isOverlayVisible) {
                                viewModel.setOverlayVisible(true)
                                viewModel.keepOverlayActive(true)
                                hasLeftEdgeZone = false
                            }
                            edgeHoverJob = null
                        }
                    }
                } else if (!isScrollZero) {
                    edgeHoverJob?.cancel()
                    edgeHoverJob = null
                } else if (viewModel.uiState.value.isOverlayVisible) {
                    viewModel.keepOverlayActive(true)
                }
            } else if (y <= toolbarBottomPx) {
                edgeHoverJob?.cancel()
                edgeHoverJob = null
                if (viewModel.uiState.value.isOverlayVisible) viewModel.keepOverlayActive(true)
            }
        }
        onDispose {
            edgeHoverJob?.cancel()
            edgeHoverJob = null
            cursorEngine.cursorView = null
            cursorEngine.targetWebView = null
            cursorEngine.onCursorPositionChanged = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Layer 1: WebViewHost (Base web view layer)
        WebViewHost(
            webViewHolder = webViewHolder,
            onWebViewReady = { webView ->
                cursorEngine.targetWebView = webView
                webView.setDownloadListener(TvDownloadListener { url, userAgent, cd, mime, len ->
                    val fileName = DownloadSanitizer.sanitizeFileName(cd, url, mime)
                    (viewModel.browserController as? DefaultBrowserController)?.showDownloadConfirm(
                        fileName = fileName,
                        totalBytes = len,
                        url = url,
                        onConfirm = {
                            val webUrl = webView.url
                            val cookies = try {
                                CookieManager.getInstance().getCookie(url) ?: CookieManager.getInstance().getCookie(webUrl)
                            } catch (_: Exception) { null }
                            downloadPlugin?.startDownload(url, fileName, cd, mime, len, userAgent, cookies, referer = webUrl)
                        }
                    )
                })
            },
            modifier = Modifier.fillMaxSize()
        )

        // Layer 2: FullscreenContainer for HTML5 video
        if (fullscreenContainer != null) {
            AndroidView(
                factory = {
                    (fullscreenContainer.parent as? ViewGroup)?.removeView(fullscreenContainer)
                    fullscreenContainer.apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { container ->
                    container.visibility = if (uiState.isFullscreenVideo) View.VISIBLE else View.GONE
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Layer 3: Hardware-accelerated CursorView (Pointer mode only, hidden in video)
        if (uiState.inputMode == InputMode.POINTER && !uiState.isFullscreenVideo) {
            AndroidView(
                factory = { _ ->
                    (cursorView.parent as? ViewGroup)?.removeView(cursorView)
                    cursorView
                }
            )
        }

        // Layer 4 & 5: Floating Overlay and Dialogs container (drawn above native WebView)
        AndroidView(
            factory = { ctx ->
                ComposeView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
                }
            },
            update = { composeView ->
                composeView.setContent {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (uiState.isLoading && !uiState.isFullscreenVideo) {
                            OverlayProgressBar(
                                progress = uiState.progress,
                                isLoading = uiState.isLoading,
                                reduceMotion = uiState.reduceMotion,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                            )
                        }

                        OverlayToolbar(
                            uiState = uiState, onBack = { viewModel.goBack() }, onForward = { viewModel.goForward() },
                            onReload = { viewModel.reload() }, onStop = { viewModel.stopLoading() }, onHome = onNavigateHome,
                            onUrlSubmitted = { viewModel.onUrlSubmitted(it) }, onAddToQuickAccess = { viewModel.addCurrentPageToQuickAccess() },
                            onToggleInputMode = { viewModel.toggleInputMode() }, onToggleScrollLock = { viewModel.setOverlayVisible(false); viewModel.toggleScrollLock() }, onCycleZoom = { viewModel.cycleZoom() },
                            onCycleUserAgentMode = { viewModel.cycleUserAgentMode() }, onStartVoiceInput = onStartVoiceInput,
                            onStopVoiceInput = { viewModel.stopVoiceInput() }, onOpenKeyLegend = { viewModel.showKeyLegend() },
                            onOpenDownloads = { isDownloadsViewerOpen = true }, onNavigateSettings = onNavigateSettings,
                            activeDownloadsCount = activeDownloadsMap.size, modifier = Modifier.align(Alignment.TopCenter)
                        )

                        ModeChangeBadge(
                            message = uiState.modeIndicatorMessage, onDismiss = { viewModel.clearModeIndicatorMessage() },
                            reduceMotion = uiState.reduceMotion, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp)
                        )

                        if (uiState.showFirstRunHint) FirstRunHintDialog(onDismiss = { viewModel.dismissFirstRunHint() })
                        if (uiState.isKeyLegendOpen) KeyLegendDialog(onDismiss = { viewModel.dismissKeyLegend() })
                        uiState.activeDialog?.let { dialog -> BrowserDialogView(dialog = dialog, reduceMotion = uiState.reduceMotion, modifier = Modifier.fillMaxSize()) }
                        if (isDownloadsViewerOpen) {
                            DownloadsViewerDialog(
                                downloads = mergedDownloads, onOpenFile = { previewingItem = it },
                                onDeleteFile = { item -> coroutineScope.launch { downloadPlugin?.deleteDownload(item.id) } },
                                onCancelDownload = { item -> downloadPlugin?.cancelDownload(item.id) },
                                onDismiss = { isDownloadsViewerOpen = false }, reduceMotion = uiState.reduceMotion
                            )
                        }
                        previewingItem?.let { item -> FilePreviewDialog(item = item, onDismiss = { previewingItem = null }, reduceMotion = uiState.reduceMotion) }
                        DownloadProgressHud(
                            activeDownloads = activeDownloadsMap.values.toList(), latestNotification = latestNotification,
                            onOpenDownloads = { isDownloadsViewerOpen = true }, onOpenFile = { previewingItem = it },
                            onDismissNotification = { downloadPlugin?.clearNotification() }, reduceMotion = uiState.reduceMotion,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 32.dp, bottom = 32.dp)
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
