package com.watchily.android.data

import android.content.Context
import android.util.Log
import com.watchily.android.core.model.ListSummary
import com.watchily.android.core.model.TitleSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Last-good library snapshot (PWA-parity: network-first + disk fallback).
 *
 * Persists durable title meta (name, poster, type, year) per user+country.
 * Availability (`sources`) may be stored for offline paint but should be cleared
 * when rehydrating online so enrich refreshes platforms.
 *
 * No Room — versioned JSON under filesDir. Never store JWTs.
 */
class LibrarySnapshotStore(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val mutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val rootDir: File
        get() = File(appContext.filesDir, DIR).also { it.mkdirs() }

    suspend fun read(userId: String, countryCode: String): LibrarySnapshot? =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val file = fileFor(userId, countryCode)
                if (!file.isFile) return@withLock null
                runCatching {
                    json.decodeFromString(LibrarySnapshot.serializer(), file.readText())
                }.onFailure { e ->
                    Log.w(TAG, "snapshot read failed ${file.name}", e)
                    file.delete()
                }.getOrNull()?.takeIf { it.version == VERSION && it.userId == userId }
            }
        }

    suspend fun write(snapshot: LibrarySnapshot) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val file = fileFor(snapshot.userId, snapshot.countryCode)
                val tmp = File(file.parentFile, "${file.name}.tmp")
                runCatching {
                    tmp.writeText(json.encodeToString(LibrarySnapshot.serializer(), snapshot))
                    if (!tmp.renameTo(file)) {
                        tmp.copyTo(file, overwrite = true)
                        tmp.delete()
                    }
                }.onFailure { e ->
                    Log.e(TAG, "snapshot write failed ${file.name}", e)
                    tmp.delete()
                }
            }
        }

    /** Drop all snapshots for [userId] (call on sign-out). */
    suspend fun clearUser(userId: String) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val prefix = sanitize(userId) + "_"
                rootDir.listFiles()
                    ?.filter { it.name.startsWith(prefix) && it.name.endsWith(".json") }
                    ?.forEach { it.delete() }
            }
        }

    suspend fun clearAll() =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                rootDir.listFiles()?.forEach { it.delete() }
            }
        }

    private fun fileFor(userId: String, countryCode: String): File {
        val name = "${sanitize(userId)}_${sanitize(countryCode.uppercase())}.json"
        return File(rootDir, name)
    }

    private fun sanitize(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9._-]"), "_").take(120)

    companion object {
        private const val TAG = "LibrarySnapshot"
        const val VERSION = 1
        private const val DIR = "library_snapshots"

        /** Availability older than this is stripped when preparing for online paint. */
        const val AVAILABILITY_TTL_MS: Long = 6L * 60L * 60L * 1000L

        fun build(
            userId: String,
            countryCode: String,
            sections: List<LibrarySnapshotSection>,
            watchStatuses: Map<String, String>,
            userProviderIds: List<String>,
            nowMs: Long = System.currentTimeMillis(),
        ): LibrarySnapshot =
            LibrarySnapshot(
                version = VERSION,
                userId = userId,
                countryCode = countryCode.uppercase(),
                savedAtEpochMs = nowMs,
                sections = sections.map { section ->
                    section.copy(titles = section.titles.map { it.forSnapshot() })
                },
                watchStatuses = watchStatuses,
                userProviderIds = userProviderIds,
            )

        /**
         * When [revalidateAvailability] is true, clear sources so enrich refreshes
         * platforms while keeping posters/names for instant paint.
         */
        fun LibrarySnapshot.withAvailabilityPolicy(
            revalidateAvailability: Boolean,
            nowMs: Long = System.currentTimeMillis(),
        ): LibrarySnapshot {
            val stale =
                revalidateAvailability ||
                    nowMs - savedAtEpochMs > AVAILABILITY_TTL_MS
            if (!stale) return this
            return copy(
                sections = sections.map { section ->
                    section.copy(titles = section.titles.map { it.copy(sources = null) })
                },
            )
        }

        /** Merge list-item stubs with cached meta (poster/name) before enrich. */
        fun mergeStubWithCache(
            titleId: String,
            titleType: String,
            cache: TitleSummary?,
        ): TitleSummary {
            if (cache == null) {
                return TitleSummary(
                    id = titleId,
                    titleId = titleId,
                    name = "",
                    type = titleType,
                    sources = null,
                )
            }
            return TitleSummary(
                id = titleId,
                titleId = titleId,
                name = cache.resolvedName().ifBlank { cache.name },
                title = cache.title,
                type = titleType.ifBlank { cache.type },
                poster = cache.resolvedPoster() ?: cache.poster,
                posterUrl = cache.posterUrl,
                year = cache.year,
                overview = cache.overview,
                sources = null,
            )
        }

        private fun TitleSummary.forSnapshot(): TitleSummary =
            copy(
                id = resolvedId().ifBlank { id },
                titleId = resolvedId().ifBlank { titleId },
                name = resolvedName().ifBlank { name },
                poster = resolvedPoster() ?: poster,
            )
    }
}

@Serializable
data class LibrarySnapshot(
    val version: Int = LibrarySnapshotStore.VERSION,
    val userId: String,
    val countryCode: String,
    val savedAtEpochMs: Long,
    val sections: List<LibrarySnapshotSection> = emptyList(),
    val watchStatuses: Map<String, String> = emptyMap(),
    val userProviderIds: List<String> = emptyList(),
)

@Serializable
data class LibrarySnapshotSection(
    val list: ListSummary,
    val titles: List<TitleSummary> = emptyList(),
)
