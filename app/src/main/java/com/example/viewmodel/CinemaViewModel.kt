package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AddonTestResult
import com.example.data.model.AppSettings
import com.example.data.model.AspectRatioPreset
import com.example.data.model.CatalogRow
import com.example.data.model.DecoderPreference
import com.example.data.model.DiscoverSort
import com.example.data.model.DiscoverTypeFilter
import com.example.data.model.EpisodeItem
import com.example.data.model.GlassFrostIntensity
import com.example.data.model.HomeLayoutPreset
import com.example.data.model.MediaType
import com.example.data.model.MetaDetail
import com.example.data.model.MetaPreview
import com.example.data.model.MyListItem
import com.example.data.model.PlaybackRequest
import com.example.data.model.PlayerOverlayStyle
import com.example.data.model.PosterCardStyle
import com.example.data.model.QualityPreference
import com.example.data.model.StreamSource
import com.example.data.model.StremioManifest
import com.example.data.model.SubtitleStylePreset
import com.example.data.model.SubtitleTrackItem
import com.example.data.model.WatchHistoryItem
import com.example.data.network.StremioAddonRepository
import com.example.data.prefs.AppPreferencesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RootTab(val label: String) {
    HOME("Home"),
    DISCOVER("Discover"),
    LIBRARY("My List"),
    SETTINGS("Settings")
}

enum class SettingsSection(val label: String) {
    ADDONS("Addons"),
    APPEARANCE("Appearance"),
    PLAYER("Player"),
    PRIVACY("Privacy")
}

sealed interface AppDestination {
    data class Main(val tab: RootTab = RootTab.HOME) : AppDestination
    data class Detail(val preview: MetaPreview) : AppDestination
    data class Player(val request: PlaybackRequest) : AppDestination
}

data class HomeUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val manifest: StremioManifest? = null,
    val heroItem: MetaPreview? = null,
    val catalogRows: List<CatalogRow> = emptyList(),
    val lastRefreshedAt: Long = 0L
)

data class DiscoverUiState(
    val searchQuery: String = "",
    val typeFilter: DiscoverTypeFilter = DiscoverTypeFilter.ALL,
    val selectedGenre: String = "All",
    val selectedLanguage: String = "All",
    val selectedYear: String = "All",
    val sort: DiscoverSort = DiscoverSort.POPULAR,
    val availableGenres: List<String> = DEFAULT_GENRES,
    val remoteResults: List<MetaPreview> = emptyList(),
    val isSearching: Boolean = false,
    val statusNote: String? = null
)

data class DetailUiState(
    val preview: MetaPreview? = null,
    val detail: MetaDetail? = null,
    val isLoadingMeta: Boolean = false,
    val metaError: String? = null,
    val selectedSeason: Int = 1,
    val isLoadingStreams: Boolean = false,
    val streams: List<StreamSource> = emptyList(),
    val externalSubtitles: List<SubtitleTrackItem> = emptyList(),
    val streamError: String? = null,
    val streamPickerEpisode: EpisodeItem? = null,
    val showStreamPicker: Boolean = false
)

val DEFAULT_GENRES = listOf(
    "All", "Action", "Adventure", "Animation", "Comedy", "Crime",
    "Documentary", "Drama", "Family", "Fantasy", "Horror",
    "Mystery", "Romance", "Sci-Fi", "Thriller"
)

val SUPPORTED_LANGUAGES = listOf(
    "All", "English", "Hindi", "Tamil", "Telugu", "Malayalam",
    "Kannada", "Korean", "Japanese", "Spanish", "French", "German", "Italian"
)

val YEAR_FILTERS = listOf(
    "All", "2026", "2025", "2024", "2020s", "2010s", "2000s", "Classic"
)

class CinemaViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = AppPreferencesRepository(application.applicationContext)
    private val addonRepo = StremioAddonRepository()

    val settings: StateFlow<AppSettings> = prefsRepo.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        AppSettings()
    )

    val watchHistory: StateFlow<List<WatchHistoryItem>> = prefsRepo.watchHistoryFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    val myList: StateFlow<List<MyListItem>> = prefsRepo.myListFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    private val _backStack = MutableStateFlow<List<AppDestination>>(listOf(AppDestination.Main(RootTab.HOME)))
    val backStack: StateFlow<List<AppDestination>> = _backStack.asStateFlow()

    val currentDestination: StateFlow<AppDestination> = _backStack.combine(_backStack) { stack, _ ->
        stack.lastOrNull() ?: AppDestination.Main(RootTab.HOME)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppDestination.Main(RootTab.HOME))

    private val _settingsSection = MutableStateFlow(SettingsSection.ADDONS)
    val settingsSection: StateFlow<SettingsSection> = _settingsSection.asStateFlow()

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _discoverState = MutableStateFlow(DiscoverUiState())
    val discoverState: StateFlow<DiscoverUiState> = _discoverState.asStateFlow()

    private val _detailState = MutableStateFlow(DetailUiState())
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    private val _metadataTestResult = MutableStateFlow(AddonTestResult())
    val metadataTestResult: StateFlow<AddonTestResult> = _metadataTestResult.asStateFlow()

    private val _streamTestResult = MutableStateFlow(AddonTestResult())
    val streamTestResult: StateFlow<AddonTestResult> = _streamTestResult.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var searchJob: Job? = null
    private var initialRouteChecked = false
    private var lastLoadedMetadataUrl = ""

    init {
        viewModelScope.launch {
            val initialSettings = prefsRepo.settingsFlow.first()
            addonRepo.updateProxy(initialSettings.httpProxy)
            if (!initialSettings.hasConfiguredAddons && !initialRouteChecked) {
                initialRouteChecked = true
                _settingsSection.value = SettingsSection.ADDONS
                _backStack.value = listOf(AppDestination.Main(RootTab.SETTINGS))
            } else {
                initialRouteChecked = true
                if (initialSettings.metadataManifestUrl.isNotBlank()) {
                    loadHomeCatalogs(forceRefresh = false)
                }
            }

            // React to proxy or metadata manifest URL updates
            prefsRepo.settingsFlow.collect { updated ->
                addonRepo.updateProxy(updated.httpProxy)
                if (updated.metadataManifestUrl.isNotBlank() &&
                    updated.metadataManifestUrl != lastLoadedMetadataUrl
                ) {
                    loadHomeCatalogs(forceRefresh = false)
                }
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun selectTab(tab: RootTab) {
        _backStack.value = listOf(AppDestination.Main(tab))
    }

    fun openSettingsSection(section: SettingsSection) {
        _settingsSection.value = section
        _backStack.value = listOf(AppDestination.Main(RootTab.SETTINGS))
    }

    fun navigateToDetail(preview: MetaPreview) {
        _backStack.update { it + AppDestination.Detail(preview) }
        loadMetaDetail(preview)
    }

    fun navigateToDetailFromHistory(item: WatchHistoryItem) {
        val preview = MetaPreview(
            id = item.id,
            type = item.type,
            name = item.title,
            poster = item.poster,
            background = item.background
        )
        navigateToDetail(preview)
    }

    fun navigateToDetailFromMyList(item: MyListItem) {
        val preview = MetaPreview(
            id = item.id,
            type = item.type,
            name = item.title,
            poster = item.poster,
            background = item.background,
            year = item.year,
            imdbRating = item.imdbRating
        )
        navigateToDetail(preview)
    }

    fun navigateBack(): Boolean {
        val current = _backStack.value
        return if (current.size > 1) {
            _backStack.value = current.dropLast(1)
            true
        } else {
            false
        }
    }

    fun loadHomeCatalogs(forceRefresh: Boolean = false) {
        val manifestUrl = settings.value.metadataManifestUrl.trim()
        if (manifestUrl.isBlank()) {
            _homeState.value = HomeUiState(
                isLoading = false,
                error = null,
                catalogRows = emptyList(),
                heroItem = null
            )
            return
        }

        viewModelScope.launch {
            if (forceRefresh) {
                addonRepo.clearCache()
            }
            _homeState.update { it.copy(isLoading = true, error = null) }

            val manifestResult = addonRepo.fetchManifest(manifestUrl, forceRefresh = forceRefresh)
            manifestResult.onFailure { err ->
                _homeState.update {
                    it.copy(
                        isLoading = false,
                        error = "Could not load Metadata addon: ${err.localizedMessage ?: "Network error"}"
                    )
                }
                return@launch
            }

            val manifest = manifestResult.getOrThrow()
            lastLoadedMetadataUrl = manifestUrl

            // Populate dynamic genre filter options from manifest
            val manifestGenres = manifest.catalogs.flatMap { it.genres }.distinct()
            val mergedGenres = (DEFAULT_GENRES + manifestGenres).distinct()
            _discoverState.update { it.copy(availableGenres = mergedGenres) }

            // Fetch up to 10 browseable catalogs (non-search-required) in parallel
            val browseCatalogs = manifest.catalogs
                .filter { !it.isSearchRequired }
                .filter { it.type.equals("movie", true) || it.type.equals("series", true) }
                .take(10)

            val rows = coroutineScope {
                browseCatalogs.map { cat ->
                    async {
                        val items = addonRepo.fetchCatalog(
                            manifestUrl = manifestUrl,
                            type = cat.type,
                            catalogId = cat.id,
                            catalogDisplayName = cat.name,
                            forceRefresh = forceRefresh
                        ).getOrDefault(emptyList())
                        if (items.isNotEmpty()) {
                            val typeLabel = if (cat.type.equals("series", true)) "Series" else "Movies"
                            val rowTitle = if (cat.name.contains(typeLabel, ignoreCase = true) ||
                                cat.name.contains("Movie", ignoreCase = true) ||
                                cat.name.contains("TV", ignoreCase = true)
                            ) {
                                cat.name
                            } else {
                                "${cat.name} · $typeLabel"
                            }
                            CatalogRow(
                                id = "${cat.type}:${cat.id}",
                                title = rowTitle,
                                type = MediaType.fromApi(cat.type),
                                items = items
                            )
                        } else {
                            null
                        }
                    }
                }.awaitAll().filterNotNull()
            }

            val heroCandidate = rows
                .flatMap { it.items }
                .firstOrNull { !it.background.isNullOrBlank() && it.description.isNotBlank() }
                ?: rows.flatMap { it.items }.firstOrNull { !it.poster.isNullOrBlank() }

            _homeState.value = HomeUiState(
                isLoading = false,
                error = if (rows.isEmpty()) "Manifest loaded (${manifest.name}), but no catalog items were returned." else null,
                manifest = manifest,
                heroItem = heroCandidate,
                catalogRows = rows,
                lastRefreshedAt = System.currentTimeMillis()
            )
        }
    }

    // --- Discover Multi-Filter ---

    fun updateSearchQuery(query: String) {
        _discoverState.update { it.copy(searchQuery = query) }
        triggerRemoteDiscoverFetch()
    }

    fun updateDiscoverType(filter: DiscoverTypeFilter) {
        _discoverState.update { it.copy(typeFilter = filter) }
        triggerRemoteDiscoverFetch()
    }

    fun updateDiscoverGenre(genre: String) {
        _discoverState.update { it.copy(selectedGenre = genre) }
        triggerRemoteDiscoverFetch()
    }

    fun updateDiscoverLanguage(language: String) {
        _discoverState.update { it.copy(selectedLanguage = language) }
    }

    fun updateDiscoverYear(year: String) {
        _discoverState.update { it.copy(selectedYear = year) }
    }

    fun updateDiscoverSort(sort: DiscoverSort) {
        _discoverState.update { it.copy(sort = sort) }
    }

    fun resetDiscoverFilters() {
        _discoverState.update {
            it.copy(
                searchQuery = "",
                typeFilter = DiscoverTypeFilter.ALL,
                selectedGenre = "All",
                selectedLanguage = "All",
                selectedYear = "All",
                sort = DiscoverSort.POPULAR,
                remoteResults = emptyList(),
                statusNote = null
            )
        }
    }

    private fun triggerRemoteDiscoverFetch() {
        searchJob?.cancel()
        val state = _discoverState.value
        val manifest = _homeState.value.manifest
        val manifestUrl = settings.value.metadataManifestUrl.trim()
        if (manifest == null || manifestUrl.isBlank()) return

        val query = state.searchQuery.trim()
        val genre = state.selectedGenre.takeIf { it != "All" }
        if (query.isBlank() && genre == null) {
            _discoverState.update { it.copy(remoteResults = emptyList(), isSearching = false, statusNote = null) }
            return
        }

        searchJob = viewModelScope.launch {
            delay(320L)
            _discoverState.update { it.copy(isSearching = true, statusNote = null) }

            val matchingTypes = when (state.typeFilter) {
                DiscoverTypeFilter.ALL -> listOf("movie", "series")
                DiscoverTypeFilter.MOVIES -> listOf("movie")
                DiscoverTypeFilter.SERIES -> listOf("series")
            }

            val results = coroutineScope {
                matchingTypes.flatMap { mediaType ->
                    val cats = manifest.catalogs.filter { cat ->
                        cat.type.equals(mediaType, true) &&
                            ((query.isNotBlank() && cat.supportsSearch) ||
                                (query.isBlank() && genre != null && (cat.supportsGenre || cat.genres.contains(genre))))
                    }.ifEmpty {
                        manifest.catalogs.filter { it.type.equals(mediaType, true) }.take(1)
                    }.take(2)

                    cats.map { cat ->
                        async {
                            addonRepo.fetchCatalog(
                                manifestUrl = manifestUrl,
                                type = cat.type,
                                catalogId = cat.id,
                                genre = if (query.isBlank()) genre else null,
                                search = query.takeIf { it.isNotBlank() },
                                catalogDisplayName = cat.name
                            ).getOrDefault(emptyList())
                        }
                    }
                }.awaitAll().flatten().distinctBy { "${it.type.apiValue}:${it.id}" }
            }

            _discoverState.update {
                it.copy(
                    remoteResults = results,
                    isSearching = false,
                    statusNote = if (results.isEmpty() && query.isNotBlank()) "No remote matches for \"$query\"" else null
                )
            }
        }
    }

    fun computeFilteredDiscoverItems(): List<MetaPreview> {
        val d = _discoverState.value
        val pool = (d.remoteResults + _homeState.value.catalogRows.flatMap { it.items })
            .distinctBy { "${it.type.apiValue}:${it.id}" }

        val query = d.searchQuery.trim()
        val filtered = pool.filter { item ->
            val typeOk = when (d.typeFilter) {
                DiscoverTypeFilter.ALL -> true
                DiscoverTypeFilter.MOVIES -> item.type == MediaType.MOVIE
                DiscoverTypeFilter.SERIES -> item.type == MediaType.SERIES
            }
            val genreOk = d.selectedGenre == "All" ||
                item.genres.any { it.equals(d.selectedGenre, ignoreCase = true) } ||
                (d.remoteResults.any { it.id == item.id } && d.searchQuery.isBlank())

            val langOk = d.selectedLanguage == "All" ||
                item.languages.any { it.contains(d.selectedLanguage, ignoreCase = true) } ||
                item.description.contains(d.selectedLanguage, ignoreCase = true) ||
                item.catalogName.contains(d.selectedLanguage, ignoreCase = true)

            val yearOk = matchesYearFilter(item.year, d.selectedYear)

            val searchOk = query.isBlank() ||
                item.name.contains(query, ignoreCase = true) ||
                item.description.contains(query, ignoreCase = true) ||
                item.cast.any { it.contains(query, ignoreCase = true) } ||
                d.remoteResults.any { it.id == item.id }

            typeOk && genreOk && langOk && yearOk && searchOk
        }

        return when (d.sort) {
            DiscoverSort.POPULAR -> filtered
            DiscoverSort.RATING -> filtered.sortedByDescending { it.numericRating }
            DiscoverSort.NEWEST -> filtered.sortedByDescending { it.year ?: 0 }
            DiscoverSort.A_TO_Z -> filtered.sortedBy { it.name.lowercase() }
        }
    }

    private fun matchesYearFilter(year: Int?, filter: String): Boolean {
        if (filter == "All") return true
        if (year == null) return false
        return when (filter) {
            "2026" -> year == 2026
            "2025" -> year == 2025
            "2024" -> year == 2024
            "2020s" -> year in 2020..2029
            "2010s" -> year in 2010..2019
            "2000s" -> year in 2000..2009
            "Classic" -> year < 2000
            else -> true
        }
    }

    // --- Detail & Streams ---

    private fun loadMetaDetail(preview: MetaPreview) {
        _detailState.value = DetailUiState(
            preview = preview,
            detail = MetaDetail(preview = preview),
            isLoadingMeta = true
        )

        val manifestUrl = settings.value.metadataManifestUrl.trim()
        if (manifestUrl.isBlank()) {
            _detailState.update { it.copy(isLoadingMeta = false) }
            return
        }

        viewModelScope.launch {
            val result = addonRepo.fetchMetaDetail(manifestUrl, preview.type, preview.id)
            result.onSuccess { detail ->
                val seasons = detail.videos.map { it.season }.filter { it > 0 }.distinct().sorted()
                val resumeSeason = watchHistory.value
                    .firstOrNull { it.id == preview.id && it.type == MediaType.SERIES }
                    ?.season
                val initialSeason = resumeSeason?.takeIf { it in seasons } ?: seasons.firstOrNull() ?: 1

                _detailState.update {
                    it.copy(
                        preview = detail.preview,
                        detail = detail,
                        isLoadingMeta = false,
                        selectedSeason = initialSeason
                    )
                }
            }.onFailure { err ->
                _detailState.update {
                    it.copy(
                        isLoadingMeta = false,
                        metaError = err.localizedMessage
                    )
                }
            }
        }
    }

    fun selectSeason(season: Int) {
        _detailState.update { it.copy(selectedSeason = season) }
    }

    fun openStreamPickerForCurrent(episode: EpisodeItem? = null) {
        val currentPreview = _detailState.value.preview ?: return
        val streamUrls = settings.value.allStreamManifestUrls
        if (streamUrls.isEmpty()) {
            showToast("Configure a Stream Provider Manifest URL in Settings → Addons")
            openSettingsSection(SettingsSection.ADDONS)
            return
        }

        _detailState.update {
            it.copy(
                showStreamPicker = true,
                streamPickerEpisode = episode,
                isLoadingStreams = true,
                streams = emptyList(),
                streamError = null
            )
        }

        viewModelScope.launch {
            val streamsDeferred = async {
                addonRepo.fetchStreams(
                    streamManifestUrls = streamUrls,
                    type = currentPreview.type,
                    mediaId = currentPreview.id,
                    season = episode?.season,
                    episode = episode?.episode,
                    qualityPref = settings.value.defaultQuality
                )
            }
            val subsDeferred = async {
                val allUrls = (listOf(settings.value.metadataManifestUrl) + streamUrls).filter { it.isNotBlank() }
                addonRepo.fetchSubtitles(
                    manifestUrls = allUrls,
                    type = currentPreview.type,
                    mediaId = currentPreview.id,
                    season = episode?.season,
                    episode = episode?.episode
                )
            }

            val resolvedStreams = streamsDeferred.await()
            val resolvedSubs = subsDeferred.await()

            _detailState.update {
                it.copy(
                    isLoadingStreams = false,
                    streams = resolvedStreams,
                    externalSubtitles = resolvedSubs,
                    streamError = if (resolvedStreams.isEmpty()) {
                        "No playable direct/HLS streams were returned by your configured stream addons."
                    } else null
                )
            }
        }
    }

    fun dismissStreamPicker() {
        _detailState.update { it.copy(showStreamPicker = false) }
    }

    /**
     * Quick one-tap Play: resolves streams and launches directly with top-ranked stream,
     * falling back to stream picker if empty.
     */
    fun quickPlay(preview: MetaPreview, episode: EpisodeItem? = null, resumeFromHistory: Boolean = true) {
        val streamUrls = settings.value.allStreamManifestUrls
        if (streamUrls.isEmpty()) {
            showToast("Add a Stream Provider Manifest URL in Settings → Addons")
            openSettingsSection(SettingsSection.ADDONS)
            return
        }

        viewModelScope.launch {
            showToast("Resolving streams for ${preview.name}…")
            var targetEpisode = episode
            var episodesList = _detailState.value.takeIf { it.preview?.id == preview.id }?.detail?.videos.orEmpty()

            if (preview.type == MediaType.SERIES && targetEpisode == null) {
                if (episodesList.isEmpty() && settings.value.metadataManifestUrl.isNotBlank()) {
                    episodesList = addonRepo.fetchMetaDetail(
                        settings.value.metadataManifestUrl,
                        MediaType.SERIES,
                        preview.id
                    ).getOrNull()?.videos.orEmpty()
                }
                val lastWatched = watchHistory.value.firstOrNull { it.id == preview.id && it.type == MediaType.SERIES }
                targetEpisode = if (lastWatched?.season != null && lastWatched.episode != null) {
                    episodesList.firstOrNull { it.season == lastWatched.season && it.episode == lastWatched.episode }
                        ?: EpisodeItem(
                            id = "${preview.id}:${lastWatched.season}:${lastWatched.episode}",
                            title = lastWatched.episodeTitle ?: "Episode ${lastWatched.episode}",
                            season = lastWatched.season,
                            episode = lastWatched.episode
                        )
                } else {
                    episodesList.firstOrNull { it.season > 0 } ?: episodesList.firstOrNull()
                        ?: EpisodeItem("${preview.id}:1:1", "Episode 1", 1, 1)
                }
            }

            val streamsDeferred = async {
                addonRepo.fetchStreams(
                    streamManifestUrls = streamUrls,
                    type = preview.type,
                    mediaId = preview.id,
                    season = targetEpisode?.season,
                    episode = targetEpisode?.episode,
                    qualityPref = settings.value.defaultQuality
                )
            }
            val subsDeferred = async {
                val allUrls = (listOf(settings.value.metadataManifestUrl) + streamUrls).filter { it.isNotBlank() }
                addonRepo.fetchSubtitles(
                    manifestUrls = allUrls,
                    type = preview.type,
                    mediaId = preview.id,
                    season = targetEpisode?.season,
                    episode = targetEpisode?.episode
                )
            }

            val streams = streamsDeferred.await()
            val subs = subsDeferred.await()
            if (streams.isEmpty()) {
                showToast("No playable streams found for ${preview.name}")
                return@launch
            }

            val resumeMs = if (resumeFromHistory) {
                findResumePositionMs(preview.id, preview.type, targetEpisode?.season, targetEpisode?.episode)
            } else 0L

            launchPlayer(
                PlaybackRequest(
                    mediaId = preview.id,
                    mediaType = preview.type,
                    title = preview.name,
                    subtitle = targetEpisode?.let { "S${it.season}:E${it.episode} · ${it.title}" },
                    poster = preview.poster,
                    background = preview.background,
                    season = targetEpisode?.season,
                    episode = targetEpisode?.episode,
                    episodes = episodesList,
                    streams = streams,
                    initialStreamIndex = 0,
                    externalSubtitles = subs,
                    resumePositionMs = resumeMs
                )
            )
        }
    }

    fun launchSelectedStreamFromPicker(streamIndex: Int) {
        val d = _detailState.value
        val preview = d.preview ?: return
        val episode = d.streamPickerEpisode
        val resumeMs = findResumePositionMs(preview.id, preview.type, episode?.season, episode?.episode)
        _detailState.update { it.copy(showStreamPicker = false) }

        launchPlayer(
            PlaybackRequest(
                mediaId = preview.id,
                mediaType = preview.type,
                title = preview.name,
                subtitle = episode?.let { "S${it.season}:E${it.episode} · ${it.title}" },
                poster = preview.poster,
                background = preview.background,
                season = episode?.season,
                episode = episode?.episode,
                episodes = d.detail?.videos.orEmpty(),
                streams = d.streams,
                initialStreamIndex = streamIndex.coerceIn(0, (d.streams.size - 1).coerceAtLeast(0)),
                externalSubtitles = d.externalSubtitles,
                resumePositionMs = resumeMs
            )
        )
    }

    fun switchPlayerEpisode(currentRequest: PlaybackRequest, targetEpisode: EpisodeItem) {
        val streamUrls = settings.value.allStreamManifestUrls
        if (streamUrls.isEmpty()) return

        viewModelScope.launch {
            val streams = addonRepo.fetchStreams(
                streamManifestUrls = streamUrls,
                type = MediaType.SERIES,
                mediaId = currentRequest.mediaId,
                season = targetEpisode.season,
                episode = targetEpisode.episode,
                qualityPref = settings.value.defaultQuality
            )
            val allUrls = (listOf(settings.value.metadataManifestUrl) + streamUrls).filter { it.isNotBlank() }
            val subs = addonRepo.fetchSubtitles(
                manifestUrls = allUrls,
                type = MediaType.SERIES,
                mediaId = currentRequest.mediaId,
                season = targetEpisode.season,
                episode = targetEpisode.episode
            )
            if (streams.isEmpty()) {
                showToast("No streams found for S${targetEpisode.season}:E${targetEpisode.episode}")
                return@launch
            }

            val resumeMs = findResumePositionMs(
                currentRequest.mediaId,
                MediaType.SERIES,
                targetEpisode.season,
                targetEpisode.episode
            )
            val nextReq = currentRequest.copy(
                subtitle = "S${targetEpisode.season}:E${targetEpisode.episode} · ${targetEpisode.title}",
                season = targetEpisode.season,
                episode = targetEpisode.episode,
                streams = streams,
                initialStreamIndex = 0,
                externalSubtitles = subs,
                resumePositionMs = resumeMs
            )
            _backStack.update { stack ->
                if (stack.lastOrNull() is AppDestination.Player) {
                    stack.dropLast(1) + AppDestination.Player(nextReq)
                } else {
                    stack + AppDestination.Player(nextReq)
                }
            }
        }
    }

    private fun launchPlayer(request: PlaybackRequest) {
        _backStack.update { it + AppDestination.Player(request) }
    }

    private fun findResumePositionMs(
        mediaId: String,
        type: MediaType,
        season: Int?,
        episode: Int?
    ): Long {
        val match = watchHistory.value.firstOrNull { item ->
            if (type == MediaType.SERIES) {
                item.id == mediaId && item.season == season && item.episode == episode
            } else {
                item.id == mediaId
            }
        } ?: return 0L
        // If user finished > 94% of the video, restart from beginning
        return if (match.progressFraction > 0.94f) 0L else match.positionMs
    }

    // --- Watch History, Incognito & My List ---

    fun saveWatchProgress(
        request: PlaybackRequest,
        positionMs: Long,
        durationMs: Long
    ) {
        if (settings.value.incognitoMode) return
        if (positionMs < 4_000L || durationMs <= 0L) return

        viewModelScope.launch {
            prefsRepo.saveWatchProgress(
                WatchHistoryItem(
                    id = request.mediaId,
                    type = request.mediaType,
                    title = request.title,
                    poster = request.poster,
                    background = request.background,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    season = request.season,
                    episode = request.episode,
                    episodeTitle = request.subtitle
                )
            )
        }
    }

    fun removeWatchHistoryItem(historyKey: String) {
        viewModelScope.launch {
            prefsRepo.removeWatchHistoryItem(historyKey)
            showToast("Removed from Watch History")
        }
    }

    fun clearAllWatchHistory() {
        viewModelScope.launch {
            prefsRepo.clearAllWatchHistory()
            showToast("Watch History cleared")
        }
    }

    fun toggleIncognitoMode() {
        val next = !settings.value.incognitoMode
        viewModelScope.launch {
            prefsRepo.setIncognitoMode(next)
            showToast(if (next) "Incognito ON — Watch history paused" else "Incognito OFF")
        }
    }

    fun setIncognitoMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setIncognitoMode(enabled)
        }
    }

    fun isInMyList(id: String, type: MediaType): Boolean =
        myList.value.any { it.id == id && it.type == type }

    fun toggleMyList(preview: MetaPreview) {
        viewModelScope.launch {
            val added = prefsRepo.toggleMyList(
                MyListItem(
                    id = preview.id,
                    type = preview.type,
                    title = preview.name,
                    poster = preview.poster,
                    background = preview.background,
                    year = preview.year,
                    imdbRating = preview.imdbRating
                )
            )
            showToast(if (added) "Added to My List" else "Removed from My List")
        }
    }

    // --- Settings Persistence & Testing ---

    fun testMetadataManifest(url: String) {
        viewModelScope.launch {
            _metadataTestResult.value = AddonTestResult(isTesting = true, message = "Testing manifest…")
            val result = addonRepo.fetchManifest(url, forceRefresh = true)
            _metadataTestResult.value = result.fold(
                onSuccess = { m ->
                    AddonTestResult(
                        isTesting = false,
                        success = true,
                        message = "Connected: ${m.name} v${m.version} · ${m.catalogs.size} catalogs"
                    )
                },
                onFailure = { e ->
                    AddonTestResult(
                        isTesting = false,
                        success = false,
                        message = e.localizedMessage ?: "Failed to load manifest.json"
                    )
                }
            )
        }
    }

    fun testStreamManifest(url: String) {
        viewModelScope.launch {
            _streamTestResult.value = AddonTestResult(isTesting = true, message = "Testing stream addon…")
            val result = addonRepo.fetchManifest(url, forceRefresh = true)
            _streamTestResult.value = result.fold(
                onSuccess = { m ->
                    AddonTestResult(
                        isTesting = false,
                        success = true,
                        message = "Connected: ${m.name} v${m.version} · Resources: ${m.resources.joinToString(", ")}"
                    )
                },
                onFailure = { e ->
                    AddonTestResult(
                        isTesting = false,
                        success = false,
                        message = e.localizedMessage ?: "Failed to load manifest.json"
                    )
                }
            )
        }
    }

    fun saveAddonUrls(
        metadataUrl: String,
        streamUrl: String,
        extraStreamUrls: List<String>
    ) {
        viewModelScope.launch {
            prefsRepo.saveManifestUrls(metadataUrl, streamUrl, extraStreamUrls)
            addonRepo.clearCache()
            showToast("Addon configuration saved")
            if (metadataUrl.isNotBlank()) {
                loadHomeCatalogs(forceRefresh = true)
            }
        }
    }

    fun saveHttpProxy(proxy: String) {
        viewModelScope.launch {
            prefsRepo.saveHttpProxy(proxy)
            addonRepo.updateProxy(proxy)
            showToast(if (proxy.isBlank()) "HTTP Proxy cleared" else "HTTP Proxy saved")
        }
    }

    fun updateAppearance(
        homeLayout: HomeLayoutPreset? = null,
        posterStyle: PosterCardStyle? = null,
        frostIntensity: GlassFrostIntensity? = null,
        playerOverlayStyle: PlayerOverlayStyle? = null
    ) {
        viewModelScope.launch {
            prefsRepo.updateAppearance(homeLayout, posterStyle, frostIntensity, playerOverlayStyle)
        }
    }

    fun updatePlayerSettings(
        defaultQuality: QualityPreference? = null,
        defaultAspectRatio: AspectRatioPreset? = null,
        autoHideSeconds: Int? = null,
        autoPlayNextEpisode: Boolean? = null,
        decoderPreference: DecoderPreference? = null,
        subtitleFontScale: Float? = null,
        subtitleBgOpacity: Float? = null,
        subtitlePreset: SubtitleStylePreset? = null
    ) {
        viewModelScope.launch {
            prefsRepo.updatePlayerSettings(
                defaultQuality = defaultQuality,
                defaultAspectRatio = defaultAspectRatio,
                autoHideSeconds = autoHideSeconds,
                autoPlayNextEpisode = autoPlayNextEpisode,
                decoderPreference = decoderPreference,
                subtitleFontScale = subtitleFontScale,
                subtitleBgOpacity = subtitleBgOpacity,
                subtitlePreset = subtitlePreset
            )
        }
    }
}
