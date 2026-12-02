package com.watchily.android.ui.library

import com.watchily.android.core.model.TitleSummary
import com.watchily.android.core.model.WatchStatuses
import com.watchily.android.ui.components.matchPlatform
import com.watchily.android.ui.util.isWatchableType

object LibraryFilters {
    fun providerMatches(providerId: String, sourceName: String): Boolean {
        val id = providerId.lowercase()
        val name = sourceName.lowercase()
        return when {
            "netflix" in id -> "netflix" in name
            "disney" in id -> "disney" in name
            "hbo" in id || "max" in id -> "hbo" in name || "max" in name
            "prime" in id || "amazon" in id -> "prime" in name || "amazon" in name
            "apple" in id -> "apple" in name
            "paramount" in id -> "paramount" in name
            "crunchy" in id -> "crunchy" in name
            else -> name.contains(id.replace('_', ' '))
        }
    }

    fun apply(
        sections: List<LibrarySection>,
        statuses: Map<String, String>,
        statusFilter: StatusFilter,
        typeFilter: TypeFilter,
        titleSort: TitleSort,
        query: String,
        activeProviders: Set<String>,
    ): List<LibrarySection> {
        val q = query.trim().lowercase()
        return sections.mapNotNull { section ->
            var titles = section.titles.filter { title ->
                val status = WatchStatuses.forTitle(title, statuses)
                val statusOk = when (statusFilter) {
                    StatusFilter.All -> true
                    StatusFilter.Watching -> WatchStatuses.isWatching(status)
                    StatusFilter.Finished -> WatchStatuses.isFinished(status)
                }
                val typeOk = when (typeFilter) {
                    TypeFilter.All -> true
                    TypeFilter.Movie -> title.type.equals("movie", ignoreCase = true)
                    TypeFilter.Series -> title.type.equals("series", ignoreCase = true)
                }
                val queryOk = q.isEmpty() || title.resolvedName().lowercase().contains(q)
                // Match web library + detail Watch now:
                // - sources == null → enrich pending, keep visible
                // - sources == [] or no matching sub/free → hide
                // SA often tags Prime/etc. as type "free" (included tier).
                val providerOk = if (activeProviders.isEmpty()) {
                    true
                } else {
                    val sources = title.sources
                    when {
                        sources == null -> true
                        sources.isEmpty() -> false
                        else -> {
                            val watchable = sources.filter { it.isWatchableType() }
                            activeProviders.any { pid ->
                                watchable.any { s ->
                                    val platform = matchPlatform(s.resolvedName())
                                    platform?.id == pid || providerMatches(pid, s.resolvedName())
                                }
                            }
                        }
                    }
                }
                statusOk && typeOk && queryOk && providerOk
            }
            titles = when (titleSort) {
                TitleSort.Custom -> titles
                TitleSort.Asc -> titles.sortedBy { it.resolvedName().lowercase() }
                TitleSort.Desc -> titles.sortedByDescending { it.resolvedName().lowercase() }
            }
            if (q.isNotEmpty() && titles.isEmpty()) null
            else section.copy(titles = titles)
        }
    }

    fun moveByIds(items: List<TitleSummary>, fromId: String, toId: String): List<TitleSummary>? {
        if (fromId == toId) return null
        val from = items.indexOfFirst { it.resolvedId() == fromId }
        val to = items.indexOfFirst { it.resolvedId() == toId }
        if (from < 0 || to < 0) return null
        return items.toMutableList().also { list ->
            val item = list.removeAt(from)
            list.add(to, item)
        }
    }
}
