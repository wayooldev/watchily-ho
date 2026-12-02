package com.watchily.android.ui.library

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clerk.api.Clerk
import com.watchily.android.core.model.ListSummary
import com.watchily.android.core.model.TitleSummary
import com.watchily.android.core.model.WatchStatuses
import com.watchily.android.core.network.WatchilyApi
import com.watchily.android.data.LibrarySnapshotSection
import com.watchily.android.data.LibrarySnapshotStore
import com.watchily.android.data.LibrarySnapshotStore.Companion.mergeStubWithCache
import com.watchily.android.data.LibrarySnapshotStore.Companion.withAvailabilityPolicy
import com.watchily.android.ui.util.toUiMessage
import com.watchily.android.watchilyContainer
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibrarySection(
    val list: ListSummary,
    val titles: List<TitleSummary> = emptyList(),
)

enum class StatusFilter { All, Watching, Finished }
enum class TypeFilter { All, Movie, Series }
enum class TitleSort { Custom, Asc, Desc }

data class LibraryUiState(
    /**
     * True until every list's items request has finished (chrome + skeletons still show).
     * Not a full-screen blocker.
     */
    val loading: Boolean = true,
    /** True while a pull-to-refresh reload is in flight. */
    val refreshing: Boolean = false,
    /** True while posters/sources are still hydrating in the background. */
    val enriching: Boolean = false,
    val sections: List<LibrarySection> = emptyList(),
    /** List ids whose items fetch completed (empty list is a completed fetch). */
    val itemsLoadedListIds: Set<String> = emptySet(),
    val watchStatuses: Map<String, String> = emptyMap(),
    /** titleId → list ids that contain it (for bookmark highlight). */
    val membershipByTitle: Map<String, Set<String>> = emptyMap(),
    val userProviderIds: List<String> = emptyList(),
    val activeProviderIds: Set<String> = emptySet(),
    val statusFilter: StatusFilter = StatusFilter.All,
    val typeFilter: TypeFilter = TypeFilter.All,
    val titleSort: TitleSort = TitleSort.Custom,
    val query: String = "",
    val filtersOpen: Boolean = false,
    val collapsed: Set<String> = emptySet(),
    val newListName: String = "",
    val createListOpen: Boolean = false,
    /** When set, bookmark dialog targets this title. */
    val bookmarkTitleId: String? = null,
    val error: String? = null,
) {
    val totalUniqueTitles: Int
        get() = sections.flatMap { it.titles.map { t -> t.resolvedId() } }.distinct().size

    fun itemsLoadedFor(listId: String): Boolean = listId in itemsLoadedListIds
}

class LibraryViewModel(
    private val api: WatchilyApi,
    private val app: Application,
) : ViewModel() {
    private val prefs = app.getSharedPreferences("bingely_library", Context.MODE_PRIVATE)
    private val snapshotStore: LibrarySnapshotStore = app.watchilyContainer.librarySnapshotStore
    private val _state = MutableStateFlow(LibraryUiState(collapsed = readCollapsed()))
    val state = _state.asStateFlow()

    private var rawSections: List<LibrarySection> = emptyList()
    private var countryCode: String = prefs.getString(KEY_COUNTRY, "MX") ?: "MX"
    /** Last-good title meta for stub merge (posters/names before enrich). */
    private var titleMetaCache: Map<String, TitleSummary> = emptyMap()

    fun refresh() {
        val s = _state.value
        if (s.refreshing || s.loading) return
        load(isRefresh = true)
    }

    fun load(isRefresh: Boolean = false) {
        viewModelScope.launch {
            var paintedFromSnapshot = false
            _state.update {
                it.copy(
                    // Pull-refresh keeps chrome; indicator comes from [refreshing].
                    loading = !isRefresh && it.sections.isEmpty(),
                    refreshing = isRefresh,
                    enriching = true,
                    error = null,
                    itemsLoadedListIds = if (isRefresh) emptySet() else it.itemsLoadedListIds,
                )
            }
            runCatching {
                val userId = Clerk.user?.id
                if (userId != null) {
                    paintedFromSnapshot = paintFromSnapshotIfPresent(userId, isRefresh)
                }

                val profileDeferred = async { runCatching { api.getProfile() }.getOrNull() }
                val prefsDeferred = async { runCatching { api.getLibraryPrefs() }.getOrNull() }
                val providersDeferred = async { runCatching { api.getProviders() }.getOrNull() }

                // Phase 0 — paint list shells; keep loading=true (initial) so sections show
                // skeletons instead of "no titles yet" until each items fetch completes.
                val lists = api.getLists().lists.sortedBy { it.position ?: 0 }
                rawSections = lists.map { list ->
                    // Keep snapshot titles for a list until its items fetch returns.
                    val prior = rawSections.find { it.list.id == list.id }?.titles.orEmpty()
                    LibrarySection(
                        list = list,
                        titles = if (!isRefresh && prior.isNotEmpty()) prior else emptyList(),
                    )
                }
                _state.update {
                    it.copy(
                        loading = !isRefresh && !paintedFromSnapshot,
                        refreshing = isRefresh,
                        enriching = true,
                        sections = LibraryFilters.apply(
                            rawSections,
                            it.watchStatuses,
                            it.statusFilter,
                            it.typeFilter,
                            it.titleSort,
                            it.query,
                            it.activeProviderIds,
                        ),
                        itemsLoadedListIds = if (paintedFromSnapshot && !isRefresh) {
                            rawSections.map { s -> s.list.id }.toSet()
                        } else {
                            emptySet()
                        },
                    )
                }

                // Phase 1 — fill stubs per list as items arrive (progressive).
                val loadedIds = mutableSetOf<String>()
                coroutineScope {
                    lists.map { list ->
                        async {
                            val items = runCatching { api.getListItems(list.id).items }
                                .getOrDefault(emptyList())
                                .sortedBy { it.position ?: 0 }
                            val titles = items.map { item ->
                                mergeStubWithCache(
                                    titleId = item.titleId,
                                    titleType = item.titleType,
                                    cache = titleMetaCache[item.titleId],
                                )
                            }
                            val section = LibrarySection(list = list, titles = titles)
                            val loadedSnapshot: Set<String>
                            synchronized(this@LibraryViewModel) {
                                rawSections = rawSections.map {
                                    if (it.list.id == list.id) section else it
                                }
                                loadedIds.add(list.id)
                                loadedSnapshot = loadedIds.toSet()
                            }
                            val s = _state.value
                            val membership = membershipFromSections(rawSections)
                            _state.update {
                                it.copy(
                                    membershipByTitle = membership,
                                    itemsLoadedListIds = loadedSnapshot,
                                    sections = LibraryFilters.apply(
                                        rawSections,
                                        s.watchStatuses,
                                        s.statusFilter,
                                        s.typeFilter,
                                        s.titleSort,
                                        s.query,
                                        s.activeProviderIds,
                                    ),
                                )
                            }
                        }
                    }.awaitAll()
                }
                // Items are in — stop pull indicator; enrich may continue in background.
                _state.update { it.copy(loading = false, refreshing = false) }

                countryCode = (profileDeferred.await()?.countryCode ?: countryCode).uppercase()
                prefs.edit().putString(KEY_COUNTRY, countryCode).apply()
                val libraryPrefs = prefsDeferred.await()
                val providers = providersDeferred.await()
                val providerIds = providers?.selectedIds.orEmpty()
                val statusFilter = when (libraryPrefs?.statusFilter) {
                    "watching" -> StatusFilter.Watching
                    "finished" -> StatusFilter.Finished
                    else -> StatusFilter.All
                }
                val titleSort = when (libraryPrefs?.titleSort) {
                    "asc" -> TitleSort.Asc
                    "desc" -> TitleSort.Desc
                    else -> TitleSort.Custom
                }
                val membershipFromLists = membershipFromSections(rawSections)
                val allIds = rawSections.flatMap { it.titles.map { t -> t.resolvedId() } }.distinct()

                _state.update {
                    val active = if (it.activeProviderIds.isEmpty()) providerIds.toSet() else it.activeProviderIds
                    it.copy(
                        membershipByTitle = membershipFromLists,
                        userProviderIds = providerIds,
                        activeProviderIds = active,
                        statusFilter = statusFilter,
                        titleSort = titleSort,
                        sections = LibraryFilters.apply(
                            rawSections,
                            it.watchStatuses,
                            statusFilter,
                            it.typeFilter,
                            titleSort,
                            it.query,
                            active,
                        ),
                    )
                }

                // Phase 2 — statuses + membership in parallel with enrich start.
                val statusesDeferred = async {
                    runCatching { api.getWatchStatuses(allIds).statuses }
                        .onFailure { e ->
                            android.util.Log.e("WatchilyLibrary", "getWatchStatuses failed", e)
                        }
                        .getOrDefault(emptyMap())
                }
                val membershipDeferred = async {
                    runCatching {
                        api.getMembershipBatch(allIds).listIdsByTitle
                            .mapValues { (_, ids) -> ids.toSet() }
                    }.getOrDefault(emptyMap())
                }

                // Kick enrich without waiting for status/membership.
                val enrichJob = async { enrichProgressively(allIds, countryCode) }

                val statuses = statusesDeferred.await()
                val membership = mergeMembership(membershipFromLists, membershipDeferred.await())
                _state.update {
                    it.copy(
                        watchStatuses = statuses,
                        membershipByTitle = membership,
                        sections = LibraryFilters.apply(
                            rawSections,
                            statuses,
                            it.statusFilter,
                            it.typeFilter,
                            it.titleSort,
                            it.query,
                            it.activeProviderIds,
                        ),
                    )
                }
                enrichJob.await()
                persistSnapshot()
            }.onFailure { e ->
                android.util.Log.e("WatchilyLibrary", "load failed", e)
                // Offline-friendly: restore last-known sources if we stripped them for revalidate.
                val userId = Clerk.user?.id
                if (userId != null) {
                    val offline = snapshotStore.read(userId, countryCode)
                        ?.withAvailabilityPolicy(revalidateAvailability = false)
                    if (offline != null && offline.sections.isNotEmpty()) {
                        rawSections = offline.sections.map {
                            LibrarySection(list = it.list, titles = it.titles)
                        }
                        titleMetaCache = offline.sections
                            .flatMap { it.titles }
                            .associateBy { it.resolvedId() }
                            .filterKeys { it.isNotBlank() }
                        val membership = membershipFromSections(rawSections)
                        _state.update {
                            val active =
                                if (it.activeProviderIds.isEmpty()) offline.userProviderIds.toSet()
                                else it.activeProviderIds
                            it.copy(
                                loading = false,
                                refreshing = false,
                                enriching = false,
                                error = null,
                                watchStatuses = offline.watchStatuses.ifEmpty { it.watchStatuses },
                                membershipByTitle = membership,
                                itemsLoadedListIds = offline.sections.map { s -> s.list.id }.toSet(),
                                sections = LibraryFilters.apply(
                                    rawSections,
                                    offline.watchStatuses.ifEmpty { it.watchStatuses },
                                    it.statusFilter,
                                    it.typeFilter,
                                    it.titleSort,
                                    it.query,
                                    active,
                                ),
                            )
                        }
                        return@launch
                    }
                }
                _state.update {
                    val keepContent = it.sections.any { s -> s.titles.isNotEmpty() }
                    it.copy(
                        loading = false,
                        refreshing = false,
                        enriching = false,
                        error = if (keepContent) null else e.toUiMessage(app),
                    )
                }
            }
        }
    }

    private suspend fun paintFromSnapshotIfPresent(userId: String, isRefresh: Boolean): Boolean {
        val snap = snapshotStore.read(userId, countryCode) ?: return false
        titleMetaCache = snap.sections
            .flatMap { it.titles }
            .associateBy { it.resolvedId() }
            .filterKeys { it.isNotBlank() }
        if (isRefresh || snap.sections.isEmpty()) return false

        val forPaint = snap.withAvailabilityPolicy(revalidateAvailability = true)
        rawSections = forPaint.sections.map { LibrarySection(list = it.list, titles = it.titles) }
        val membership = membershipFromSections(rawSections)
        _state.update {
            val active =
                if (it.activeProviderIds.isEmpty()) forPaint.userProviderIds.toSet()
                else it.activeProviderIds
            it.copy(
                loading = false,
                enriching = true,
                watchStatuses = forPaint.watchStatuses.ifEmpty { it.watchStatuses },
                userProviderIds = forPaint.userProviderIds.ifEmpty { it.userProviderIds },
                activeProviderIds = active,
                membershipByTitle = membership,
                itemsLoadedListIds = forPaint.sections.map { s -> s.list.id }.toSet(),
                sections = LibraryFilters.apply(
                    rawSections,
                    forPaint.watchStatuses.ifEmpty { it.watchStatuses },
                    it.statusFilter,
                    it.typeFilter,
                    it.titleSort,
                    it.query,
                    active,
                ),
            )
        }
        return true
    }

    private suspend fun persistSnapshot() {
        val userId = Clerk.user?.id ?: return
        val s = _state.value
        if (rawSections.isEmpty()) return
        val snapshot = LibrarySnapshotStore.build(
            userId = userId,
            countryCode = countryCode,
            sections = rawSections.map { LibrarySnapshotSection(it.list, it.titles) },
            watchStatuses = s.watchStatuses,
            userProviderIds = s.userProviderIds,
        )
        snapshotStore.write(snapshot)
        prefs.edit().putString(KEY_COUNTRY, countryCode).apply()
        titleMetaCache = rawSections
            .flatMap { it.titles }
            .associateBy { it.resolvedId() }
            .filterKeys { it.isNotBlank() }
    }

    private suspend fun enrichProgressively(ids: List<String>, country: String) {
        if (ids.isEmpty()) {
            _state.update { it.copy(enriching = false) }
            return
        }
        // Smaller batches + parallel workers like web (ENRICH_BATCH=8, 2 workers).
        val queue = ids.toMutableList()
        coroutineScope {
            val workers = List(2) {
                async {
                    while (true) {
                        val batch = synchronized(queue) {
                            if (queue.isEmpty()) return@synchronized emptyList()
                            val take = queue.take(8)
                            repeat(take.size) { queue.removeAt(0) }
                            take
                        }
                        if (batch.isEmpty()) break
                        val res = runCatching { api.enrichTitles(batch, country) }.getOrNull()
                        // Rebind to request catalog ids so watchStatuses[resolvedId()] stays valid.
                        val map = WatchStatuses.indexEnrichedByRequestId(
                            batch,
                            res?.titles.orEmpty(),
                        )
                        if (map.isEmpty()) continue
                        rawSections = rawSections.map { section ->
                            section.copy(
                                titles = section.titles.map { t ->
                                    map[t.resolvedId()] ?: t
                                },
                            )
                        }
                        val s = _state.value
                        _state.update {
                            it.copy(
                                sections = LibraryFilters.apply(
                                    rawSections,
                                    s.watchStatuses,
                                    s.statusFilter,
                                    s.typeFilter,
                                    s.titleSort,
                                    s.query,
                                    s.activeProviderIds,
                                ),
                            )
                        }
                    }
                }
            }
            workers.awaitAll()
        }
        _state.update { it.copy(enriching = false) }
    }

    private fun membershipFromSections(sections: List<LibrarySection>): Map<String, Set<String>> {
        val map = mutableMapOf<String, MutableSet<String>>()
        sections.forEach { section ->
            section.titles.forEach { title ->
                val id = title.resolvedId()
                if (id.isNotBlank()) {
                    map.getOrPut(id) { mutableSetOf() }.add(section.list.id)
                }
            }
        }
        return map
    }

    private fun mergeMembership(
        a: Map<String, Set<String>>,
        b: Map<String, Set<String>>,
    ): Map<String, Set<String>> {
        val keys = a.keys + b.keys
        return keys.associateWith { id -> a[id].orEmpty() + b[id].orEmpty() }
    }

    fun onNewListName(v: String) = _state.update { it.copy(newListName = v) }
    fun openCreateList() = _state.update { it.copy(createListOpen = true, newListName = "") }
    fun dismissCreateList() = _state.update { it.copy(createListOpen = false, newListName = "") }
    fun openBookmark(titleId: String) = _state.update { it.copy(bookmarkTitleId = titleId) }
    fun dismissBookmark() = _state.update { it.copy(bookmarkTitleId = null) }
    fun closeFilters() = _state.update { it.copy(filtersOpen = false) }

    /** IME Search/Done: keep filtered results visible and collapse the filter panel. */
    fun submitLibrarySearch() {
        refilter()
        _state.update { it.copy(filtersOpen = false) }
    }

    fun onQuery(v: String) {
        _state.update { it.copy(query = v) }
        refilter()
    }

    fun toggleFilters() = _state.update { it.copy(filtersOpen = !it.filtersOpen) }

    fun setStatusFilter(filter: StatusFilter) {
        _state.update { it.copy(statusFilter = filter) }
        refilter()
        viewModelScope.launch {
            runCatching {
                api.updateLibraryPrefs(
                    statusFilter = when (filter) {
                        StatusFilter.All -> "all"
                        StatusFilter.Watching -> "watching"
                        StatusFilter.Finished -> "finished"
                    },
                    titleSort = null,
                )
            }
        }
    }

    fun setTypeFilter(filter: TypeFilter) {
        _state.update { it.copy(typeFilter = filter) }
        refilter()
    }

    fun setTitleSort(sort: TitleSort) {
        _state.update { it.copy(titleSort = sort) }
        refilter()
        viewModelScope.launch {
            runCatching {
                api.updateLibraryPrefs(
                    statusFilter = null,
                    titleSort = when (sort) {
                        TitleSort.Custom -> "custom"
                        TitleSort.Asc -> "asc"
                        TitleSort.Desc -> "desc"
                    },
                )
            }
        }
    }

    fun toggleProvider(id: String) {
        _state.update {
            val next = it.activeProviderIds.toMutableSet()
            if (!next.add(id)) next.remove(id)
            it.copy(activeProviderIds = next)
        }
        refilter()
    }

    fun selectAllProviders() {
        _state.update { it.copy(activeProviderIds = it.userProviderIds.toSet()) }
        refilter()
    }

    fun toggleCollapsed(listId: String) {
        _state.update {
            val next = it.collapsed.toMutableSet()
            if (!next.add(listId)) next.remove(listId)
            persistCollapsed(next)
            it.copy(collapsed = next)
        }
    }

    fun expandAll() {
        _state.update {
            persistCollapsed(emptySet())
            it.copy(collapsed = emptySet())
        }
    }

    fun collapseAll() {
        val ids = rawSections.map { it.list.id }.toSet()
        persistCollapsed(ids)
        _state.update { it.copy(collapsed = ids) }
    }

    fun createList() {
        val name = _state.value.newListName.trim()
        if (name.isEmpty()) return
        viewModelScope.launch {
            runCatching { api.createList(name) }
                .onSuccess {
                    _state.update { it.copy(newListName = "", createListOpen = false) }
                    load()
                }
                .onFailure { e -> _state.update { it.copy(error = e.message) } }
        }
    }

    fun toggleListMembership(titleId: String, listId: String, add: Boolean) {
        val previous = _state.value.membershipByTitle
        val next = previous.toMutableMap()
        val set = next[titleId].orEmpty().toMutableSet()
        if (add) set.add(listId) else set.remove(listId)
        next[titleId] = set
        _state.update { it.copy(membershipByTitle = next) }
        viewModelScope.launch {
            runCatching {
                if (add) {
                    val type = rawSections.flatMap { it.titles }
                        .firstOrNull { it.resolvedId() == titleId }?.type ?: "movie"
                    api.addListItem(listId, titleId, type)
                } else {
                    api.removeListItem(listId, titleId)
                }
            }.onFailure {
                _state.update { s -> s.copy(membershipByTitle = previous, error = it.message) }
            }.onSuccess {
                if (!add) {
                    val sectionIndex = rawSections.indexOfFirst { it.list.id == listId }
                    if (sectionIndex >= 0) {
                        val section = rawSections[sectionIndex]
                        rawSections = rawSections.toMutableList().also { list ->
                            list[sectionIndex] = section.copy(
                                titles = section.titles.filter { it.resolvedId() != titleId },
                            )
                        }
                        refilter()
                    }
                } else if (add) {
                    // Keep section membership in sync if title already listed elsewhere.
                    rawSections = rawSections
                    refilter()
                }
            }
        }
    }

    fun toggleWatching(titleId: String) {
        val current = _state.value.watchStatuses[titleId]
        setWatchStatus(titleId, if (current == "watching") null else "watching")
    }

    fun toggleFinished(titleId: String) {
        val current = _state.value.watchStatuses[titleId]
        setWatchStatus(titleId, if (current == "finished") null else "finished")
    }

    fun moveList(from: Int, to: Int) {
        if (from == to || from !in rawSections.indices || to !in rawSections.indices) return
        val reordered = rawSections.toMutableList().also { list ->
            val item = list.removeAt(from)
            list.add(to, item)
        }
        rawSections = reordered
        refilter()
        viewModelScope.launch {
            runCatching { api.reorderLists(reordered.map { it.list.id }) }
                .onFailure { e ->
                    _state.update { it.copy(error = e.message) }
                    load()
                }
        }
    }

    fun moveTitleInList(listId: String, fromIndex: Int, toIndex: Int) {
        val displayed = _state.value.sections.find { it.list.id == listId }?.titles ?: return
        if (fromIndex !in displayed.indices || toIndex !in displayed.indices) return
        val fromId = displayed[fromIndex].resolvedId()
        val toId = displayed[toIndex].resolvedId()
        val sectionIndex = rawSections.indexOfFirst { it.list.id == listId }
        if (sectionIndex < 0) return
        val section = rawSections[sectionIndex]
        val titles = LibraryFilters.moveByIds(section.titles, fromId, toId) ?: return
        rawSections = rawSections.toMutableList().also {
            it[sectionIndex] = section.copy(titles = titles)
        }
        refilter()
        viewModelScope.launch {
            runCatching { api.reorderListItems(listId, titles.map { it.resolvedId() }) }
                .onFailure { e ->
                    _state.update { it.copy(error = e.message) }
                    load()
                }
        }
    }

    fun setWatchStatus(titleId: String, status: String?) {
        val previous = _state.value.watchStatuses
        val next = previous.toMutableMap()
        if (status == null) next.remove(titleId) else next[titleId] = status
        _state.update { it.copy(watchStatuses = next) }
        refilter()
        viewModelScope.launch {
            runCatching {
                if (status == null) api.clearWatchStatus(titleId)
                else api.setWatchStatus(titleId, status)
            }.onFailure {
                _state.update { s -> s.copy(watchStatuses = previous, error = it.message) }
                refilter()
            }
        }
    }

    private fun refilter() {
        val s = _state.value
        _state.update {
            it.copy(
                sections = LibraryFilters.apply(
                    rawSections,
                    s.watchStatuses,
                    s.statusFilter,
                    s.typeFilter,
                    s.titleSort,
                    s.query,
                    s.activeProviderIds,
                ),
            )
        }
    }

    private fun readCollapsed(): Set<String> =
        prefs.getStringSet("collapsed", emptySet())?.toSet() ?: emptySet()

    private fun persistCollapsed(ids: Set<String>) {
        prefs.edit().putStringSet("collapsed", ids).apply()
    }

    companion object {
        private const val KEY_COUNTRY = "library_country_code"
    }
}
