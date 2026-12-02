package com.watchily.android.ui.library

import com.watchily.android.core.model.ListSummary
import com.watchily.android.core.model.TitleSource
import com.watchily.android.core.model.TitleSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryFiltersTest {
    @Test
    fun providerMatches_netflixVariants() {
        assertTrue(LibraryFilters.providerMatches("netflix", "Netflix"))
        assertTrue(LibraryFilters.providerMatches("netflix_mx", "netflix"))
        assertFalse(LibraryFilters.providerMatches("netflix", "Disney+"))
    }

    @Test
    fun providerMatches_maxAndHbo() {
        assertTrue(LibraryFilters.providerMatches("hbo_max", "Max"))
        assertTrue(LibraryFilters.providerMatches("max", "HBO Max"))
    }

    @Test
    fun apply_filtersByStatusTypeAndQuery() {
        val section = LibrarySection(
            list = ListSummary(id = "l1", name = "Watchlist"),
            titles = listOf(
                TitleSummary(id = "1", name = "Dune", type = "movie"),
                TitleSummary(id = "2", name = "The Bear", type = "series"),
                TitleSummary(id = "3", name = "Dune Part Two", type = "movie"),
            ),
        )
        val statuses = mapOf("1" to "watching", "2" to "finished")

        val watching = LibraryFilters.apply(
            sections = listOf(section),
            statuses = statuses,
            statusFilter = StatusFilter.Watching,
            typeFilter = TypeFilter.All,
            titleSort = TitleSort.Custom,
            query = "",
            activeProviders = emptySet(),
        )
        assertEquals(listOf("1"), watching.single().titles.map { it.resolvedId() })

        val movies = LibraryFilters.apply(
            sections = listOf(section),
            statuses = statuses,
            statusFilter = StatusFilter.All,
            typeFilter = TypeFilter.Movie,
            titleSort = TitleSort.Asc,
            query = "dune",
            activeProviders = emptySet(),
        )
        assertEquals(listOf("1", "3"), movies.single().titles.map { it.resolvedId() })
    }

    @Test
    fun apply_filtersByProvider() {
        val section = LibrarySection(
            list = ListSummary(id = "l1", name = "Watchlist"),
            titles = listOf(
                TitleSummary(
                    id = "1",
                    name = "Only Netflix",
                    sources = listOf(TitleSource(name = "Netflix", type = "sub")),
                ),
                TitleSummary(
                    id = "2",
                    name = "Only Disney",
                    sources = listOf(TitleSource(name = "Disney+", type = "sub")),
                ),
            ),
        )
        val filtered = LibraryFilters.apply(
            sections = listOf(section),
            statuses = emptyMap(),
            statusFilter = StatusFilter.All,
            typeFilter = TypeFilter.All,
            titleSort = TitleSort.Custom,
            query = "",
            activeProviders = setOf("netflix"),
        )
        assertEquals(listOf("1"), filtered.single().titles.map { it.resolvedId() })
    }

    @Test
    fun apply_providerFilter_keepsPendingEnrichAndSubTypes() {
        val section = LibrarySection(
            list = ListSummary(id = "l1", name = "Watchlist"),
            titles = listOf(
                TitleSummary(id = "pending", name = "Kingdom", sources = null),
                TitleSummary(
                    id = "empty",
                    name = "Empty sources",
                    sources = emptyList(),
                ),
                TitleSummary(
                    id = "rent",
                    name = "Rent only",
                    sources = listOf(TitleSource(name = "Netflix", type = "rent")),
                ),
                TitleSummary(
                    id = "sa-sub",
                    name = "SA sub",
                    sources = listOf(TitleSource(name = "Netflix", type = "sub")),
                ),
                TitleSummary(
                    id = "sa-subscription",
                    name = "SA subscription alias",
                    sources = listOf(TitleSource(name = "Netflix", type = "subscription")),
                ),
                TitleSummary(
                    id = "kingdom-free",
                    name = "Kingdom",
                    sources = listOf(
                        TitleSource(providerName = "Prime Video", type = "free"),
                    ),
                ),
            ),
        )
        val filtered = LibraryFilters.apply(
            sections = listOf(section),
            statuses = emptyMap(),
            statusFilter = StatusFilter.All,
            typeFilter = TypeFilter.All,
            titleSort = TitleSort.Custom,
            query = "",
            activeProviders = setOf("netflix", "amazon_prime"),
        )
        assertEquals(
            listOf("pending", "sa-sub", "sa-subscription", "kingdom-free"),
            filtered.single().titles.map { it.resolvedId() },
        )
    }

    @Test
    fun moveByIds_reorders() {
        val titles = listOf(
            TitleSummary(id = "a", name = "A"),
            TitleSummary(id = "b", name = "B"),
            TitleSummary(id = "c", name = "C"),
        )
        val moved = LibraryFilters.moveByIds(titles, "a", "c")!!
        assertEquals(listOf("b", "c", "a"), moved.map { it.resolvedId() })
        assertNull(LibraryFilters.moveByIds(titles, "a", "a"))
        assertNull(LibraryFilters.moveByIds(titles, "missing", "a"))
    }
}
