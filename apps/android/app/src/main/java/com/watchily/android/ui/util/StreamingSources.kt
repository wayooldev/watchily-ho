package com.watchily.android.ui.util

import com.watchily.android.core.model.TitleSource
import com.watchily.android.ui.components.matchPlatform
import com.watchily.android.ui.components.platformById

/** `sub` / SA free-tier (included with service) — not rent/buy. */
fun TitleSource.isWatchableType(): Boolean {
    val type = type.orEmpty().lowercase()
    return type.isEmpty() || type == "sub" || type == "subscription" || type == "free"
}

/**
 * Keep Watch-now sources aligned with web:
 * watchable (`sub`/`free`) only, known brands, optionally limited to the user's providers.
 * Drops rent/buy (e.g. Fandango) and unknown hosts.
 */
fun List<TitleSource>.forWatchNow(userProviderIds: Collection<String> = emptyList()): List<TitleSource> {
    val allowed = userProviderIds.toSet()
    val filtered = filter { source ->
        if (!source.isWatchableType()) return@filter false
        val platform = matchPlatform(source.resolvedName()) ?: return@filter false
        allowed.isEmpty() || platform.id in allowed
    }
    return dedupeByBrand(filtered)
}

private fun dedupeByBrand(sources: List<TitleSource>): List<TitleSource> {
    val best = LinkedHashMap<String, TitleSource>()
    for (source in sources) {
        val platform = matchPlatform(source.resolvedName())
        val key = (platform?.id ?: source.resolvedName().lowercase()) + ":" + (source.type ?: "sub")
        val existing = best[key]
        if (existing == null) {
            best[key] = source
            continue
        }
        val existingVia = existing.resolvedName().contains("via", ignoreCase = true)
        val sourceVia = source.resolvedName().contains("via", ignoreCase = true)
        if (existingVia && !sourceVia) best[key] = source
    }
    return best.values.toList()
}

fun TitleSource.displayBrandLabel(): String =
    matchPlatform(resolvedName())?.label ?: resolvedName()

fun TitleSource.brandPlatform() = matchPlatform(resolvedName())

fun knownPlatformIds(): Set<String> =
    setOf(
        "netflix",
        "disney_plus",
        "hbo_max",
        "amazon_prime",
        "apple_tv_plus",
        "paramount_plus",
        "crunchyroll",
    )

/** True when [providerId] is a supported Watchily brand. */
fun isSupportedProviderId(providerId: String): Boolean =
    platformById(providerId) != null || providerId in knownPlatformIds()
