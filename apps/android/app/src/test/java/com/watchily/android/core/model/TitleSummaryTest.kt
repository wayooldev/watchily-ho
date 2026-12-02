package com.watchily.android.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TitleSummaryTest {
    @Test
    fun resolvedId_prefersIdThenTitleId() {
        assertEquals("abc", TitleSummary(id = "abc", titleId = "other").resolvedId())
        assertEquals("tid", TitleSummary(titleId = "tid").resolvedId())
        assertEquals("", TitleSummary().resolvedId())
    }

    @Test
    fun resolvedName_prefersNameThenTitle() {
        assertEquals("Dune", TitleSummary(name = "Dune", title = "Other").resolvedName())
        assertEquals("Alt", TitleSummary(title = "Alt").resolvedName())
    }

    @Test
    fun resolvedPoster_prefersPosterUrl() {
        assertEquals(
            "https://cdn/p.jpg",
            TitleSummary(posterUrl = "https://cdn/p.jpg", poster = "legacy").resolvedPoster(),
        )
        assertEquals("legacy", TitleSummary(poster = "legacy").resolvedPoster())
        assertNull(TitleSummary().resolvedPoster())
    }
}
