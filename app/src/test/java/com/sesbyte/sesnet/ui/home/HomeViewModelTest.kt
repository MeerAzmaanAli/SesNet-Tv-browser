package com.sesbyte.sesnet.ui.home

import com.sesbyte.sesnet.data.QuickAccessRepository
import com.sesbyte.sesnet.data.SettingsRepository
import com.sesbyte.sesnet.domain.QuickAccessItem
import com.sesbyte.sesnet.domain.SearchEngine
import com.sesbyte.sesnet.domain.Settings
import com.sesbyte.sesnet.domain.SiteSettings
import com.sesbyte.sesnet.domain.TileRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var fakeQuickAccessRepo: FakeQuickAccessRepository
    private lateinit var fakeSettingsRepo: FakeSettingsRepository
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeQuickAccessRepo = FakeQuickAccessRepository()
        fakeSettingsRepo = FakeSettingsRepository()
        viewModel = HomeViewModel(fakeQuickAccessRepo, fakeSettingsRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_loadsTilesFromRepository() = testScope.runTest {
        val testTiles = listOf(
            QuickAccessItem(id = "1", title = "YouTube", url = "https://www.youtube.com", origin = "https://www.youtube.com", createdAt = 0L),
            QuickAccessItem(id = "2", title = "Google", url = "https://www.google.com", origin = "https://www.google.com", createdAt = 0L)
        )
        fakeQuickAccessRepo.emitTiles(testTiles)
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.tiles.size)
        assertEquals("YouTube", viewModel.uiState.value.tiles[0].title)
    }

    @Test
    fun submitSearch_withUrl_emitsOpenBrowserWithResolvedUrl() = testScope.runTest {
        var receivedEvent: HomeNavigationEvent? = null
        val job = launch {
            receivedEvent = viewModel.navigationEvents.first()
        }

        viewModel.submitSearch("reddit.com")
        advanceUntilIdle()

        assertEquals(HomeNavigationEvent.OpenBrowser("https://reddit.com"), receivedEvent)
        job.cancel()
    }

    @Test
    fun submitSearch_withQuery_emitsOpenBrowserWithSearchEngineUrl() = testScope.runTest {
        var receivedEvent: HomeNavigationEvent? = null
        val job = launch {
            receivedEvent = viewModel.navigationEvents.first()
        }

        fakeSettingsRepo.setSearchEngine(SearchEngine.DUCK_DUCK_GO)
        viewModel.submitSearch("tv news")
        advanceUntilIdle()

        assertEquals(
            HomeNavigationEvent.OpenBrowser("https://duckduckgo.com/?q=tv+news"),
            receivedEvent
        )
        job.cancel()
    }

    @Test
    fun submitSearch_withBlockedScheme_doesNotEmitNavigation() = testScope.runTest {
        var eventEmitted = false
        val job = launch {
            viewModel.navigationEvents.collect {
                eventEmitted = true
            }
        }

        viewModel.submitSearch("javascript:alert(1)")
        advanceUntilIdle()

        assertFalse("Blocked URL must not trigger navigation", eventEmitted)
        job.cancel()
    }

    @Test
    fun onTileClicked_emitsOpenBrowserWithTileUrl() = testScope.runTest {
        var receivedEvent: HomeNavigationEvent? = null
        val job = launch {
            receivedEvent = viewModel.navigationEvents.first()
        }

        val tile = QuickAccessItem(id = "yt", title = "YouTube", url = "https://www.youtube.com", origin = "https://www.youtube.com", createdAt = 0L)
        viewModel.onTileClicked(tile)
        advanceUntilIdle()

        assertEquals(HomeNavigationEvent.OpenBrowser("https://www.youtube.com"), receivedEvent)
        job.cancel()
    }

    @Test
    fun saveTile_withValidData_addsTileAndDismissesDialog() = testScope.runTest {
        viewModel.onAddTileClicked()
        assertTrue(viewModel.uiState.value.showAddTileDialog)

        val result = viewModel.saveTile("GitHub", "https://github.com")
        advanceUntilIdle()

        assertTrue(result is TileRules.ValidationResult.Valid)
        assertFalse(viewModel.uiState.value.showAddTileDialog)
        assertEquals("GitHub", fakeQuickAccessRepo.lastAddedTitle)
    }

    @Test
    fun saveTile_withInvalidUrl_returnsErrorAndKeepsDialog() = testScope.runTest {
        viewModel.onAddTileClicked()
        val result = viewModel.saveTile("Bad", "javascript:alert(1)")
        advanceUntilIdle()

        assertTrue(result is TileRules.ValidationResult.InvalidUrl)
        assertTrue(viewModel.uiState.value.showAddTileDialog)
    }

    @Test
    fun editTile_andSave_updatesTileAndDismissesDialog() = testScope.runTest {
        val tile = QuickAccessItem(id = "1", title = "Old", url = "https://old.com", origin = "https://old.com", createdAt = 0L)
        viewModel.onEditTileClicked(tile)
        assertEquals(tile, viewModel.uiState.value.editingTile)

        val result = viewModel.saveTile("New Title", "https://new.com", editingTileId = "1")
        advanceUntilIdle()

        assertTrue(result is TileRules.ValidationResult.Valid)
        assertNull(viewModel.uiState.value.editingTile)
        assertEquals("1", fakeQuickAccessRepo.lastUpdatedId)
    }

    @Test
    fun deleteTile_andConfirm_removesTileFromRepository() = testScope.runTest {
        val tile = QuickAccessItem(id = "del-1", title = "Del", url = "https://del.com", origin = "https://del.com", createdAt = 0L)
        viewModel.onDeleteTileClicked(tile)
        assertEquals(tile, viewModel.uiState.value.deleteConfirmTile)

        viewModel.onConfirmDelete(tile)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.deleteConfirmTile)
        assertEquals("del-1", fakeQuickAccessRepo.lastRemovedId)
    }

    @Test
    fun moveMode_togglesAndInvokesRepositoryMove() = testScope.runTest {
        val tile = QuickAccessItem(id = "m1", title = "MoveMe", url = "https://move.com", origin = "https://move.com", createdAt = 0L)
        viewModel.onEnterMoveMode(tile)
        assertEquals(tile, viewModel.uiState.value.movingTile)

        viewModel.onMoveTile(0, 2)
        advanceUntilIdle()

        assertEquals(0, fakeQuickAccessRepo.lastFromIndex)
        assertEquals(2, fakeQuickAccessRepo.lastToIndex)

        viewModel.onExitMoveMode()
        assertNull(viewModel.uiState.value.movingTile)
    }

    @Test
    fun onSearchQueryChanged_withMatchingText_updatesSuggestions() = testScope.runTest {
        val testTiles = listOf(
            QuickAccessItem("1", "YouTube", "https://youtube.com", "https://youtube.com", 0L),
            QuickAccessItem("2", "Reddit", "https://reddit.com", "https://reddit.com", 0L)
        )
        fakeQuickAccessRepo.emitTiles(testTiles)
        advanceUntilIdle()

        viewModel.onSearchQueryChanged("you")
        assertEquals(1, viewModel.uiState.value.searchSuggestions.size)
        assertEquals("YouTube", viewModel.uiState.value.searchSuggestions.first().title)

        viewModel.onSearchQueryChanged("")
        assertTrue(viewModel.uiState.value.searchSuggestions.isEmpty())
    }

    @Test
    fun onSuggestionClicked_emitsOpenBrowserEvent() = testScope.runTest {
        var receivedEvent: HomeNavigationEvent? = null
        val job = launch { receivedEvent = viewModel.navigationEvents.first() }
        val tile = QuickAccessItem("1", "YT", "https://yt.com", "https://yt.com", 0L)
        viewModel.onSuggestionClicked(tile)
        advanceUntilIdle()
        assertEquals(HomeNavigationEvent.OpenBrowser("https://yt.com"), receivedEvent)
        job.cancel()
    }

    @Test
    fun onTileFocused_remembersLastFocusedTileId() {
        viewModel.onTileFocused("tile-42")
        assertEquals("tile-42", viewModel.uiState.value.lastFocusedTileId)
    }

    private class FakeQuickAccessRepository : QuickAccessRepository {
        private val _tiles = MutableStateFlow<List<QuickAccessItem>>(emptyList())
        override val tiles: StateFlow<List<QuickAccessItem>> = _tiles.asStateFlow()

        var lastAddedTitle: String? = null
        var lastUpdatedId: String? = null
        var lastRemovedId: String? = null
        var lastFromIndex: Int? = null
        var lastToIndex: Int? = null

        fun emitTiles(newTiles: List<QuickAccessItem>) {
            _tiles.value = newTiles
        }

        override suspend fun addTile(title: String, url: String): TileRules.ValidationResult {
            lastAddedTitle = title
            return TileRules.ValidationResult.Valid
        }

        override suspend fun updateTile(id: String, title: String, url: String): TileRules.ValidationResult {
            lastUpdatedId = id
            return TileRules.ValidationResult.Valid
        }

        override suspend fun removeTile(id: String): Boolean {
            lastRemovedId = id
            return true
        }

        override suspend fun moveTile(fromIndex: Int, toIndex: Int): Boolean {
            lastFromIndex = fromIndex
            lastToIndex = toIndex
            return true
        }

        override fun findByOrigin(origin: String): QuickAccessItem? = null
        override suspend fun flush() {}
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val _settings = MutableStateFlow(Settings())
        override val settings: StateFlow<Settings> = _settings.asStateFlow()
        override val siteSettings: StateFlow<Map<String, SiteSettings>> = MutableStateFlow(emptyMap())

        fun setSearchEngine(engine: SearchEngine) {
            _settings.value = _settings.value.copy(searchEngine = engine)
        }

        override suspend fun updateSettings(transform: (Settings) -> Settings) {
            _settings.value = transform(_settings.value)
        }
        override suspend fun updateSiteSettings(origin: String, transform: (SiteSettings) -> SiteSettings) {}
        override suspend fun clearSiteSettings(origin: String) {}
        override suspend fun clearAllSiteSettings() {}
        override fun getEffectiveSiteSettings(origin: String): SiteSettings = SiteSettings()
        override suspend fun flush() {}
    }
}
