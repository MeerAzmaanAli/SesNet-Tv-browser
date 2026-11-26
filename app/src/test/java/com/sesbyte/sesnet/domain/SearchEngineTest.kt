package com.sesbyte.sesnet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * Unit tests for SearchEngine enum, templates, query URL construction, and resolution (FR-19).
 */
class SearchEngineTest {

    @Test
    fun allSupportedEngines_haveValidDisplayNamesAndTemplates() {
        val engines = SearchEngine.entries
        assertEquals("Must support exactly 3 search engines (DuckDuckGo, Google, Bing)", 3, engines.size)

        for (engine in engines) {
            assertNotNull(engine.displayName)
            assertNotNull(engine.queryTemplate)
            assert(engine.queryTemplate.contains("%s")) {
                "Template for ${engine.name} must contain '%s' placeholder"
            }
        }
    }

    @Test
    fun duckDuckGo_buildQueryUrl() {
        val engine = SearchEngine.DUCK_DUCK_GO
        assertEquals("DuckDuckGo", engine.displayName)
        assertEquals("https://duckduckgo.com/?q=android+tv", engine.buildQueryUrl("android tv"))
        assertEquals("https://duckduckgo.com/?q=kotlin%2B%2B", engine.buildQueryUrl("kotlin++"))
        assertEquals("https://duckduckgo.com/?q=price%3A%24100", engine.buildQueryUrl("price:$100"))
        assertEquals("https://duckduckgo.com/?q=m%C3%BCnchen", engine.buildQueryUrl("münchen"))
    }

    @Test
    fun google_buildQueryUrl() {
        val engine = SearchEngine.GOOGLE
        assertEquals("Google", engine.displayName)
        assertEquals("https://www.google.com/search?q=android+tv", engine.buildQueryUrl("android tv"))
        assertEquals("https://www.google.com/search?q=what+is+time", engine.buildQueryUrl("what is time"))
        assertEquals("https://www.google.com/search?q=100%25", engine.buildQueryUrl("100%"))
    }

    @Test
    fun bing_buildQueryUrl() {
        val engine = SearchEngine.BING
        assertEquals("Bing", engine.displayName)
        assertEquals("https://www.bing.com/search?q=android+tv", engine.buildQueryUrl("android tv"))
        assertEquals("https://www.bing.com/search?q=latest+news", engine.buildQueryUrl("latest news"))
    }

    @Test
    fun fromDisplayName_resolvesCorrectly() {
        assertEquals(SearchEngine.DUCK_DUCK_GO, SearchEngine.fromDisplayName("DuckDuckGo"))
        assertEquals(SearchEngine.DUCK_DUCK_GO, SearchEngine.fromDisplayName("duckduckgo"))
        assertEquals(SearchEngine.GOOGLE, SearchEngine.fromDisplayName("Google"))
        assertEquals(SearchEngine.GOOGLE, SearchEngine.fromDisplayName("google"))
        assertEquals(SearchEngine.BING, SearchEngine.fromDisplayName("Bing"))
        assertEquals(SearchEngine.BING, SearchEngine.fromDisplayName("bing"))

        // Unknown fallback
        assertEquals(SearchEngine.DUCK_DUCK_GO, SearchEngine.fromDisplayName("Yahoo"))
        assertEquals(SearchEngine.DUCK_DUCK_GO, SearchEngine.fromDisplayName(""))
    }

    @Test
    fun fromKey_resolvesCorrectly() {
        assertEquals(SearchEngine.DUCK_DUCK_GO, SearchEngine.fromKey("DUCK_DUCK_GO"))
        assertEquals(SearchEngine.DUCK_DUCK_GO, SearchEngine.fromKey("duck_duck_go"))
        assertEquals(SearchEngine.GOOGLE, SearchEngine.fromKey("GOOGLE"))
        assertEquals(SearchEngine.GOOGLE, SearchEngine.fromKey("google"))
        assertEquals(SearchEngine.BING, SearchEngine.fromKey("BING"))
        assertEquals(SearchEngine.BING, SearchEngine.fromKey("bing"))

        // Unknown fallback
        assertEquals(SearchEngine.DUCK_DUCK_GO, SearchEngine.fromKey("UNKNOWN"))
        assertEquals(SearchEngine.DUCK_DUCK_GO, SearchEngine.fromKey(null))
    }
}
