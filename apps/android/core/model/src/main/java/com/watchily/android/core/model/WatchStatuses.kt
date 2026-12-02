package com.watchily.android.core.model

/**
 * Watch-status helpers shared by library/search tiles and filters.
 *
 * Catalog title IDs (list item / watch-status keys) must stay stable across enrich.
 * Enrich payloads sometimes carry a different `id` than the requested catalog id;
 * [indexEnrichedByRequestId] rebinds them so `statuses[resolvedId()]` keeps working.
 */
object WatchStatuses {
    const val WATCHING = "watching"
    const val FINISHED = "finished"

    /** Matches web `MAX_INTERACTION_BATCH_SIZE` for `/api/watch-status` and membership. */
    const val MAX_BATCH_SIZE = 100

    fun isWatching(status: String?): Boolean =
        status.equals(WATCHING, ignoreCase = true)

    fun isFinished(status: String?): Boolean =
        status.equals(FINISHED, ignoreCase = true)

    /**
     * Resolve status for a title using catalog id, then raw `id` / `titleId` fallbacks.
     */
    fun forTitle(title: TitleSummary, statuses: Map<String, String>): String? {
        if (statuses.isEmpty()) return null
        val resolved = title.resolvedId()
        if (resolved.isNotBlank()) {
            statuses[resolved]?.let { return it }
        }
        title.id?.takeIf { it.isNotBlank() && it != resolved }?.let { key ->
            statuses[key]?.let { return it }
        }
        title.titleId?.takeIf { it.isNotBlank() && it != resolved && it != title.id }?.let { key ->
            statuses[key]?.let { return it }
        }
        return null
    }

    fun TitleSummary.withCatalogId(catalogId: String): TitleSummary {
        if (catalogId.isBlank()) return this
        return copy(id = catalogId, titleId = catalogId)
    }

    /**
     * Map enrich results back onto the request catalog ids.
     * Exact `resolvedId` matches win; remaining responses are paired to missing
     * request ids in order (handles cached payloads whose inner `id` drifted).
     */
    fun indexEnrichedByRequestId(
        requestIds: List<String>,
        titles: List<TitleSummary>,
    ): Map<String, TitleSummary> {
        if (requestIds.isEmpty() || titles.isEmpty()) return emptyMap()
        val requestSet = requestIds.toHashSet()
        val result = LinkedHashMap<String, TitleSummary>()
        val leftover = ArrayList<TitleSummary>()

        for (title in titles) {
            val rid = title.resolvedId()
            if (rid.isNotBlank() && rid in requestSet && rid !in result) {
                result[rid] = title.withCatalogId(rid)
            } else {
                leftover += title
            }
        }

        if (leftover.isNotEmpty()) {
            val missing = requestIds.filter { it !in result }
            for ((id, title) in missing.zip(leftover)) {
                result[id] = title.withCatalogId(id)
            }
        }
        return result
    }
}
