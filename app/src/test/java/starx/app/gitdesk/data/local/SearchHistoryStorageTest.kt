package starx.app.gitdesk.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchHistoryStorageTest {

    @Test
    fun recordQuery_ignoresBlankAndTrimsWhitespace() {
        val initial = listOf("compose")
        assertEquals(initial, SearchHistoryStorage.recordQuery(initial, "   ", 10))
        assertEquals(listOf("retrofit", "compose"), SearchHistoryStorage.recordQuery(initial, "  retrofit  ", 10))
    }

    @Test
    fun recordQuery_deduplicatesCaseInsensitivelyAndMovesToFront() {
        val initial = listOf("kotlin", "Compose", "hilt")
        val updated = SearchHistoryStorage.recordQuery(initial, "compose", 10)
        assertEquals(listOf("compose", "kotlin", "hilt"), updated)
    }

    @Test
    fun recordQuery_respectsMaxItemsCap() {
        val initial = listOf("a", "b", "c")
        val updated = SearchHistoryStorage.recordQuery(initial, "d", 3)
        assertEquals(listOf("d", "a", "b"), updated)
    }

    @Test
    fun removeQuery_removesMatchingEntryCaseInsensitively() {
        val initial = listOf("Kotlin", "Rust", "Go")
        val updated = SearchHistoryStorage.removeQuery(initial, "rust")
        assertEquals(listOf("Kotlin", "Go"), updated)
    }

    @Test
    fun filterSuggestions_returnsAllWhenBlankAndMatchesSubstringOtherwise() {
        val history = listOf("Jetpack Compose", "Kotlin Coroutines", "Retrofit")
        assertEquals(history, SearchHistoryStorage.filterSuggestions(history, " "))
        assertEquals(listOf("Jetpack Compose", "Kotlin Coroutines"), SearchHistoryStorage.filterSuggestions(history, "co"))
        assertEquals(emptyList<String>(), SearchHistoryStorage.filterSuggestions(history, "Retrofit"))
    }
}
