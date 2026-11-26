package com.sesbyte.sesnet.app

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.sesbyte.sesnet.browser.BrowserController
import com.sesbyte.sesnet.browser.DefaultBrowserController
import com.sesbyte.sesnet.browser.DownloadPlugin
import com.sesbyte.sesnet.browser.SiteDataManager
import com.sesbyte.sesnet.browser.WebViewHolder
import com.sesbyte.sesnet.data.AppPreferencesStore
import com.sesbyte.sesnet.data.DefaultDownloadRepository
import com.sesbyte.sesnet.data.DefaultFaviconStore
import com.sesbyte.sesnet.data.DefaultQuickAccessRepository
import com.sesbyte.sesnet.data.DefaultSessionRepository
import com.sesbyte.sesnet.data.DefaultSettingsRepository
import com.sesbyte.sesnet.data.DownloadRepository
import com.sesbyte.sesnet.data.FaviconStore
import com.sesbyte.sesnet.data.QuickAccessRepository
import com.sesbyte.sesnet.data.SessionRepository
import com.sesbyte.sesnet.data.SettingsRepository
import com.sesbyte.sesnet.input.CursorEngine
import com.sesbyte.sesnet.platform.AccessibilityDetector
import com.sesbyte.sesnet.platform.AppLauncher
import com.sesbyte.sesnet.platform.CrashLogger
import com.sesbyte.sesnet.platform.DefaultAccessibilityDetector
import com.sesbyte.sesnet.platform.DefaultAppLauncher
import com.sesbyte.sesnet.platform.DefaultCrashLogger
import com.sesbyte.sesnet.platform.DefaultDownloader
import com.sesbyte.sesnet.platform.DefaultMotionPolicy
import com.sesbyte.sesnet.platform.DefaultNetworkMonitor
import com.sesbyte.sesnet.platform.DefaultSpeechInput
import com.sesbyte.sesnet.platform.Downloader
import com.sesbyte.sesnet.platform.MotionPolicy
import com.sesbyte.sesnet.platform.NetworkMonitor
import com.sesbyte.sesnet.platform.SpeechInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

private val Context.dataStore by preferencesDataStore(name = "tvbrowse_preferences")

/**
 * Dependency container for TVBrowse application (D-006, Section 4.3).
 *
 * Manual dependency injection graph without Hilt or reflection.
 */
class AppContainer(private val context: Context) {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val crashLogger: CrashLogger by lazy {
        val crashFile = File(context.filesDir, "crash.log")
        DefaultCrashLogger(crashLogFile = crashFile).also { it.init() }
    }

    val preferencesStore: AppPreferencesStore by lazy {
        AppPreferencesStore(
            dataStore = context.dataStore,
            scope = appScope,
            ioDispatcher = Dispatchers.IO,
            debounceMs = 500L
        )
    }

    val quickAccessRepository: QuickAccessRepository by lazy {
        DefaultQuickAccessRepository(
            store = preferencesStore,
            scope = appScope
        )
    }

    val settingsRepository: SettingsRepository by lazy {
        DefaultSettingsRepository(
            store = preferencesStore,
            scope = appScope
        )
    }

    val sessionRepository: SessionRepository by lazy {
        DefaultSessionRepository(
            store = preferencesStore,
            scope = appScope
        )
    }

    val faviconStore: FaviconStore by lazy {
        val faviconsDir = File(context.filesDir, "favicons")
        DefaultFaviconStore(faviconsDir = faviconsDir)
    }

    val networkMonitor: NetworkMonitor by lazy {
        DefaultNetworkMonitor(context = context)
    }

    val siteDataManager: SiteDataManager by lazy {
        SiteDataManager()
    }

    val webViewHolder: WebViewHolder by lazy {
        WebViewHolder(appContext = context)
    }

    val browserController: BrowserController by lazy {
        DefaultBrowserController(
            webViewHolder = webViewHolder,
            siteDataManager = siteDataManager,
            coroutineScope = appScope
        )
    }

    val cursorEngine: CursorEngine by lazy {
        val dm = context.resources.displayMetrics
        CursorEngine(
            screenWidth = dm.widthPixels.toFloat(),
            screenHeight = dm.heightPixels.toFloat(),
            density = dm.density
        )
    }

    val speechInput: SpeechInput by lazy {
        DefaultSpeechInput(context = context)
    }

    val appLauncher: AppLauncher by lazy {
        DefaultAppLauncher(context = context)
    }

    val accessibilityDetector: AccessibilityDetector by lazy {
        DefaultAccessibilityDetector(context = context)
    }

    val motionPolicy: MotionPolicy by lazy {
        DefaultMotionPolicy(contentResolver = context.contentResolver)
    }

    val downloadsDir: File by lazy {
        val pub = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
        try {
            if (!pub.exists()) pub.mkdirs()
            if (pub.canWrite()) pub
            else {
                val ext = context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)
                if (ext != null && (ext.exists() || ext.mkdirs()) && ext.canWrite()) ext
                else File(context.filesDir, "downloads").apply { mkdirs() }
            }
        } catch (_: Exception) {
            val ext = context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)
            if (ext != null && (ext.exists() || ext.mkdirs())) ext
            else File(context.filesDir, "downloads").apply { mkdirs() }
        }
    }

    val downloadRepository: DownloadRepository by lazy {
        DefaultDownloadRepository(downloadsDir = downloadsDir)
    }

    val downloader: Downloader by lazy {
        DefaultDownloader()
    }

    val downloadPlugin: DownloadPlugin by lazy {
        DownloadPlugin(
            downloadRepository = downloadRepository,
            downloader = downloader,
            downloadsDir = downloadsDir
        )
    }
}
