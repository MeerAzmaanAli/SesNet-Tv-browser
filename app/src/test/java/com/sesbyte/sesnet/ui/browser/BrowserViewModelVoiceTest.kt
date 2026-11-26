package com.sesbyte.sesnet.ui.browser

import com.sesbyte.sesnet.browser.BrowserDialog
import com.sesbyte.sesnet.browser.DefaultBrowserController
import com.sesbyte.sesnet.platform.AppLauncher
import com.sesbyte.sesnet.platform.NativeAppInfo
import com.sesbyte.sesnet.platform.SpeechInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for voice search input in [BrowserViewModel] (T-6.7, FR-13, HFR-18).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BrowserViewModelVoiceTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var controller: DefaultBrowserController
    private lateinit var fakeSpeechInput: FakeSpeechInput
    private lateinit var viewModel: BrowserViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        controller = DefaultBrowserController(
            webViewHolder = null,
            webViewProvider = { null }
        )
        fakeSpeechInput = FakeSpeechInput(isAvailable = true)
        viewModel = BrowserViewModel(
            browserController = controller,
            speechInput = fakeSpeechInput,
            coroutineScope = testScope
        )
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_whenSpeechInputAvailable_setsFlagTrue() {
        assertTrue(viewModel.uiState.value.isVoiceInputAvailable)
        assertFalse(viewModel.uiState.value.isVoiceListening)
    }

    @Test
    fun initialState_whenSpeechInputUnavailable_setsFlagFalse() {
        val unavailableSpeech = FakeSpeechInput(isAvailable = false)
        val vm = BrowserViewModel(
            browserController = controller,
            speechInput = unavailableSpeech,
            coroutineScope = testScope
        )
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(vm.uiState.value.isVoiceInputAvailable)
        assertFalse(vm.uiState.value.isVoiceListening)
    }

    @Test
    fun startVoiceInput_updatesListeningStateToTrue() {
        assertFalse(viewModel.uiState.value.isVoiceListening)

        viewModel.startVoiceInput(onRequestPermission = {})
        assertTrue(viewModel.uiState.value.isVoiceListening)
        assertTrue(fakeSpeechInput.isListening)
    }

    @Test
    fun speechResult_submitsUrlAndStopsListening() = runTest(testDispatcher) {
        viewModel.setOverlayVisible(true)
        viewModel.startVoiceInput(onRequestPermission = {})
        assertTrue(viewModel.uiState.value.isVoiceListening)

        fakeSpeechInput.emitResult("wikipedia.org")
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isVoiceListening)
        assertEquals("https://wikipedia.org", viewModel.uiState.value.currentUrl)
        assertFalse(viewModel.uiState.value.isOverlayVisible)
    }

    @Test
    fun speechError_resetsListeningStateWithoutSubmitting() = runTest(testDispatcher) {
        viewModel.startVoiceInput(onRequestPermission = {})
        assertTrue(viewModel.uiState.value.isVoiceListening)

        fakeSpeechInput.emitError("No speech recognized")
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isVoiceListening)
        assertEquals("", viewModel.uiState.value.currentUrl)
    }

    @Test
    fun stopVoiceInput_cancelsListening() {
        viewModel.startVoiceInput(onRequestPermission = {})
        assertTrue(viewModel.uiState.value.isVoiceListening)

        viewModel.stopVoiceInput()
        assertFalse(viewModel.uiState.value.isVoiceListening)
        assertFalse(fakeSpeechInput.isListening)
    }

    @Test
    fun loadUrl_whenMandatoryHandoffAvailable_launchesAppDirectly() = runTest(testDispatcher) {
        val launcher = FakeTestAppLauncher(
            mapOf("https://netflix.com" to NativeAppInfo("com.netflix.ninja", "Netflix", isMandatoryHandoff = true))
        )
        val vm = BrowserViewModel(
            browserController = controller,
            appLauncher = launcher,
            coroutineScope = testScope
        )

        vm.loadUrl("https://netflix.com")
        testScheduler.advanceUntilIdle()

        assertEquals("com.netflix.ninja", launcher.lastLaunchedPackage)
        assertNull(controller.state.value.url)
    }

    @Test
    fun loadUrl_whenOptionalHandoffAvailable_showsConfirmDialog() = runTest(testDispatcher) {
        val launcher = FakeTestAppLauncher(
            mapOf("https://youtube.com" to NativeAppInfo("com.google.android.youtube.tv", "YouTube", isMandatoryHandoff = false))
        )
        val vm = BrowserViewModel(
            browserController = controller,
            appLauncher = launcher,
            coroutineScope = testScope
        )

        vm.loadUrl("https://youtube.com")
        testScheduler.advanceUntilIdle()

        val dialog = vm.uiState.value.activeDialog as? BrowserDialog.Confirm
        assertNotNull(dialog)
        assertEquals("Open in YouTube app?", dialog?.message)

        dialog?.onConfirm?.invoke()
        testScheduler.advanceUntilIdle()

        assertEquals("com.google.android.youtube.tv", launcher.lastLaunchedPackage)
        assertNull(vm.uiState.value.activeDialog)
    }

    private class FakeTestAppLauncher(
        private val targets: Map<String, NativeAppInfo> = emptyMap()
    ) : AppLauncher {
        var lastLaunchedPackage: String? = null
        var lastLaunchedUrl: String? = null

        override fun getNativeAppForUrl(url: String): NativeAppInfo? = targets[url]

        override fun launchApp(packageName: String, url: String?): Boolean {
            lastLaunchedPackage = packageName
            lastLaunchedUrl = url
            return true
        }
    }

    private class FakeSpeechInput(
        override val isAvailable: Boolean = true
    ) : SpeechInput {
        var isListening = false
        var lastResultCallback: ((String) -> Unit)? = null
        var lastErrorCallback: ((String) -> Unit)? = null

        override fun startListening(onResult: (String) -> Unit, onError: (String) -> Unit) {
            isListening = true
            lastResultCallback = onResult
            lastErrorCallback = onError
        }

        override fun stopListening() {
            isListening = false
        }

        override fun destroy() {
            isListening = false
            lastResultCallback = null
            lastErrorCallback = null
        }

        fun emitResult(text: String) {
            isListening = false
            lastResultCallback?.invoke(text)
        }

        fun emitError(error: String) {
            isListening = false
            lastErrorCallback?.invoke(error)
        }
    }
}
