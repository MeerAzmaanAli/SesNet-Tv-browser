package com.sesbyte.sesnet.app

import android.app.Application
import com.sesbyte.sesnet.BuildConfig
import com.sesbyte.sesnet.platform.StrictModeHelper

/**
 * TVBrowse application class.
 * Initializes crash logging, StrictMode in debug builds, and asynchronous DataStore loading (4.9, NFR-P5).
 */
class TVBrowseApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            StrictModeHelper.enableStrictMode()
        }
        appContainer = AppContainer(this)
        appContainer.crashLogger.init()
    }
}
