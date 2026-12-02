package com.watchily.android.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchStatusesTest {
    @Test
    fun isFinished_and_isWatching_mapApiValuesToActive() {
        assertTrue(WatchStatuses.isFinished("finished"))
        assertTrue(WatchStatuses.isFinished("FINISHED"))
        assertFalse(WatchStatuses.isFinished("watching"))
        assertFalse(WatchStatuses.isFinished(null))
        assertFalse(WatchStatuses.isFinished(""))

        assertTrue(WatchStatuses.isWatching("watching"))
        assertTrue(WatchStatuses.isWatching("WATCHING"))
        assertFalse(WatchStatuses.isWatching("finished"))
        assertFalse(WatchStatuses.isWatching(null))
    }

    @Test
    fun forTitle_hitsResolvedId() {
        val title = TitleSummary(id = "3179143", titleId = "3179143", name = "Hercules")
        val statuses = mapOf("3179143" to "finished")
        assertEquals("finished", WatchStatuses.forTitle(title, statuses))
        assertTrue(WatchStatuses.isFinished(WatchStatuses.forTitle(title, statuses)))
    }

    @Test
    fun forTitle_fallsBackToTitleIdWhenResolvedIdMissingFromMap() {
        // Bug shape: enrich left a drifted `id` while statuses stayed on catalog titleId.
        val title = TitleSummary(id = "sa-drifted", titleId = "3179143", name = "Hercules")
        val statuses = mapOf("3179143" to "finished")
        assertEquals("finished", WatchStatuses.forTitle(title, statuses))
    }

    @Test
    fun forTitle_returnsNullWhenUnknown() {
        val title = TitleSummary(id = "1", name = "Atlantis")
        assertNull(WatchStatuses.forTitle(title, mapOf("2" to "watching")))
        assertNull(WatchStatuses.forTitle(title, emptyMap()))
    }

    @Test
    fun indexEnrichedByRequestId_preservesCatalogIdsWhenPayloadIdDrifts() {
        val requestIds = listOf("3179143", "999")
        val payloads = listOf(
            TitleSummary(id = "movie/tt0119282", name = "Hercules", year = 1997),
            TitleSummary(id = "999", name = "Other"),
        )
        val mapped = WatchStatuses.indexEnrichedByRequestId(requestIds, payloads)
        assertEquals(setOf("3179143", "999"), mapped.keys)
        assertEquals("3179143", mapped.getValue("3179143").resolvedId())
        assertEquals("Hercules", mapped.getValue("3179143").name)
        assertEquals("999", mapped.getValue("999").resolvedId())
    }

    @Test
    fun indexEnrichedByRequestId_exactMatchKeepsMetadata() {
        val requestIds = listOf("a")
        val payloads = listOf(TitleSummary(id = "a", name = "Keep", year = 2001))
        val mapped = WatchStatuses.indexEnrichedByRequestId(requestIds, payloads)
        assertEquals("a", mapped.getValue("a").resolvedId())
        assertEquals(2001, mapped.getValue("a").year)
    }
}
