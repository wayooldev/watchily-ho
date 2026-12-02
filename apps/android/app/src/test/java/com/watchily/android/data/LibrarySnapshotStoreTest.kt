package com.watchily.android.data

import com.watchily.android.core.model.TitleSource
import com.watchily.android.core.model.TitleSummary
import com.watchily.android.data.LibrarySnapshotStore.Companion.mergeStubWithCache
import com.watchily.android.data.LibrarySnapshotStore.Companion.withAvailabilityPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibrarySnapshotStoreTest {
    @Test
    fun mergeStubWithCache_keepsPosterAndClearsSources() {
        val cached = TitleSummary(
            id = "42",
            name = "Kingdom",
            poster = "https://img.example/poster.jpg",
            year = 2019,
            sources = listOf(TitleSource(name = "Prime Video", type = "free")),
        )
        val merged = mergeStubWithCache("42", "series", cached)
        assertEquals("Kingdom", merged.resolvedName())
        assertEquals("https://img.example/poster.jpg", merged.resolvedPoster())
        assertEquals(2019, merged.year)
        assertNull(merged.sources)
    }

    @Test
    fun withAvailabilityPolicy_stripsSourcesWhenRevalidating() {
        val snap = LibrarySnapshot(
            userId = "user_1",
            countryCode = "MX",
            savedAtEpochMs = System.currentTimeMillis(),
            sections = listOf(
                LibrarySnapshotSection(
                    list = com.watchily.android.core.model.ListSummary(id = "l1", name = "Watchlist"),
                    titles = listOf(
                        TitleSummary(
                            id = "1",
                            name = "Hercules",
                            sources = listOf(TitleSource(name = "Disney+", type = "sub")),
                        ),
                    ),
                ),
            ),
        )
        val painted = snap.withAvailabilityPolicy(revalidateAvailability = true)
        assertNull(painted.sections.single().titles.single().sources)
    }

    @Test
    fun withAvailabilityPolicy_keepsFreshSourcesWhenNotRevalidating() {
        val snap = LibrarySnapshot(
            userId = "user_1",
            countryCode = "MX",
            savedAtEpochMs = System.currentTimeMillis(),
            sections = listOf(
                LibrarySnapshotSection(
                    list = com.watchily.android.core.model.ListSummary(id = "l1", name = "Watchlist"),
                    titles = listOf(
                        TitleSummary(
                            id = "1",
                            name = "Hercules",
                            sources = listOf(TitleSource(name = "Disney+", type = "sub")),
                        ),
                    ),
                ),
            ),
        )
        val painted = snap.withAvailabilityPolicy(revalidateAvailability = false)
        assertEquals(1, painted.sections.single().titles.single().sources?.size)
    }

    @Test
    fun withAvailabilityPolicy_stripsStaleAvailabilityByTtl() {
        val snap = LibrarySnapshot(
            userId = "user_1",
            countryCode = "MX",
            savedAtEpochMs = 0L,
            sections = listOf(
                LibrarySnapshotSection(
                    list = com.watchily.android.core.model.ListSummary(id = "l1", name = "Watchlist"),
                    titles = listOf(
                        TitleSummary(
                            id = "1",
                            name = "Old",
                            sources = listOf(TitleSource(name = "Netflix", type = "sub")),
                        ),
                    ),
                ),
            ),
        )
        val painted = snap.withAvailabilityPolicy(
            revalidateAvailability = false,
            nowMs = LibrarySnapshotStore.AVAILABILITY_TTL_MS + 1,
        )
        assertTrue(painted.sections.single().titles.single().sources == null)
    }
}
