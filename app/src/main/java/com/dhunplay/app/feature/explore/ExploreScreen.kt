package com.dhunplay.app.feature.explore

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dhunplay.app.core.designsystem.DhunArtwork
import com.dhunplay.app.core.designsystem.DhunCard
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunOutlinedButton
import com.dhunplay.app.core.designsystem.DhunPrimaryButton
import com.dhunplay.app.core.designsystem.DhunSpacing
import com.dhunplay.app.core.designsystem.EmptyStateCard
import com.dhunplay.app.core.designsystem.ErrorStateCard
import com.dhunplay.app.core.designsystem.LoadingCard
import com.dhunplay.app.core.designsystem.LocalDhunAccent
import com.dhunplay.app.core.designsystem.MediaItemRow
import com.dhunplay.app.core.designsystem.ProviderBadge
import com.dhunplay.app.core.designsystem.SectionHeader
import com.dhunplay.app.core.designsystem.VideoDiscoveryCard
import com.dhunplay.app.core.designsystem.dhunTextFieldColors
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.data.repository.UnifiedSearchRepository
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.providers.ProviderCredentials
import com.dhunplay.app.providers.spotify.SpotifyAuthManager
import com.dhunplay.app.providers.spotify.SpotifyProvider
import com.dhunplay.app.providers.youtube.YouTubeProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExploreUiState(
    val query: String = "",
    val selectedProvider: ProviderType? = null,
    val regionCode: String = "IN",
    val isOffline: Boolean = false,
    val searchResults: List<MediaItem> = emptyList(),
    val searchNextToken: String? = null,
    val providerNotices: Map<ProviderType, String> = emptyMap(),
    val recentSearches: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val popularVideos: List<MediaItem> = emptyList(),
    val popularNextToken: String? = null,
    val musicVideos: List<MediaItem> = emptyList(),
    val musicNextToken: String? = null,
    val spotifyPlaylists: List<MediaItem> = emptyList(),
    val spotifyNewReleases: List<MediaItem> = emptyList(),
    val discoveryError: String? = null,
    val isYouTubeConfigured: Boolean = false,
    val isSpotifyConfigured: Boolean = false,
    val isSpotifyConnected: Boolean = false,
    val isLoadingDiscovery: Boolean = false,
    val isLoadingMore: Boolean = false,
    val favouriteIds: Set<String> = emptySet()
)

@HiltViewModel
class ExploreViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val searchRepository: UnifiedSearchRepository,
    private val libraryRepository: LibraryRepository,
    private val youTubeProvider: YouTubeProvider,
    private val spotifyProvider: SpotifyProvider,
    private val spotifyAuthManager: SpotifyAuthManager,
    private val credentials: ProviderCredentials
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _provider = MutableStateFlow<ProviderType?>(null)
    private val _region = MutableStateFlow(youTubeProvider.defaultRegionCode())
    private val _offline = MutableStateFlow(false)
    private val _searchResults = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _searchNextToken = MutableStateFlow<String?>(null)
    private val _notices = MutableStateFlow<Map<ProviderType, String>>(emptyMap())
    private val _searching = MutableStateFlow(false)
    private val _hasSearched = MutableStateFlow(false)
    private val _popular = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _popularNext = MutableStateFlow<String?>(null)
    private val _music = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _musicNext = MutableStateFlow<String?>(null)
    private val _spPlaylists = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _spNewReleases = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _discError = MutableStateFlow<String?>(null)
    private val _loadingDisc = MutableStateFlow(false)
    private val _loadingMore = MutableStateFlow(false)

    val uiState: StateFlow<ExploreUiState> = combine(
        combine(_query, _provider, _region, _offline) { q, p, r, off -> FilterCore(q, p, r, off) },
        combine(_searchResults, _searchNextToken, _notices, _searching, _hasSearched) { res, tok, n, s, h ->
            SearchCore(res, tok, n, s, h)
        },
        combine(_popular, _popularNext, _music, _musicNext) { pop, popN, mus, musN ->
            YtCore(pop, popN, mus, musN)
        },
        combine(_spPlaylists, _spNewReleases, _discError, _loadingDisc, _loadingMore) { spP, spN, err, ld, lm ->
            SpCore(spP, spN, err, ld, lm)
        },
        combine(libraryRepository.observeRecentSearches(10), libraryRepository.observeFavouriteIds(), spotifyAuthManager.isConnected) { rs, f, conn ->
            MetaCore(rs, f, conn)
        }
    ) { filter, search, yt, sp, meta ->
        ExploreUiState(
            query = filter.query,
            selectedProvider = filter.provider,
            regionCode = filter.region,
            isOffline = filter.offline,
            searchResults = search.results,
            searchNextToken = search.nextToken,
            providerNotices = search.notices,
            recentSearches = meta.recentSearches,
            isSearching = search.searching,
            hasSearched = search.hasSearched,
            popularVideos = yt.popular,
            popularNextToken = yt.popularNext,
            musicVideos = yt.music,
            musicNextToken = yt.musicNext,
            spotifyPlaylists = sp.playlists,
            spotifyNewReleases = sp.newReleases,
            discoveryError = sp.error,
            isYouTubeConfigured = credentials.getYouTubeApiKey().isNotBlank(),
            isSpotifyConfigured = credentials.getSpotifyClientId().isNotBlank(),
            isSpotifyConnected = meta.spotifyConnected,
            isLoadingDiscovery = sp.loadingDisc,
            isLoadingMore = sp.loadingMore,
            favouriteIds = meta.favs
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExploreUiState())

    init {
        loadDiscovery(forceRefresh = false)
    }

    fun selectRegion(code: String) {
        if (_region.value == code) return
        _region.value = code
        loadDiscovery(forceRefresh = false)
    }

    fun loadDiscovery(forceRefresh: Boolean = true) {
        val online = isOnline()
        _offline.value = !online
        if (!online) {
            _discError.value = "You appear to be offline. Local music and saved library remain available."
            return
        }
        if (forceRefresh) {
            youTubeProvider.clearCache()
            spotifyProvider.clearCache()
        }
        viewModelScope.launch {
            _loadingDisc.value = true
            _discError.value = null
            val region = _region.value

            if (credentials.getYouTubeApiKey().isNotBlank()) {
                youTubeProvider.fetchMusicVideos(regionCode = region)
                    .onSuccess {
                        _music.value = it.items
                        _musicNext.value = it.nextPageToken
                    }
                    .onFailure { _discError.value = it.message }

                youTubeProvider.fetchPopularVideos(regionCode = region)
                    .onSuccess {
                        _popular.value = it.items
                        _popularNext.value = it.nextPageToken
                    }
                    .onFailure { if (_discError.value == null) _discError.value = it.message }
            } else {
                _music.value = emptyList()
                _popular.value = emptyList()
            }

            if (spotifyAuthManager.hasValidSession()) {
                spotifyProvider.getUserPlaylistsPaged()
                    .onSuccess { _spPlaylists.value = it.items }
                    .onFailure { if (_discError.value == null) _discError.value = it.message }

                spotifyProvider.fetchNewReleases(country = region)
                    .onSuccess { _spNewReleases.value = it.items }
                    .onFailure { if (_discError.value == null) _discError.value = it.message }
            } else {
                _spPlaylists.value = emptyList()
                _spNewReleases.value = emptyList()
            }
            _loadingDisc.value = false
        }
    }

    fun loadMoreMusic() {
        val token = _musicNext.value ?: return
        if (_loadingMore.value) return
        viewModelScope.launch {
            _loadingMore.value = true
            youTubeProvider.fetchMusicVideos(regionCode = _region.value, pageToken = token)
                .onSuccess { paged ->
                    _music.value = (_music.value + paged.items).distinctBy { it.id }
                    _musicNext.value = paged.nextPageToken
                }
            _loadingMore.value = false
        }
    }

    fun loadMorePopular() {
        val token = _popularNext.value ?: return
        if (_loadingMore.value) return
        viewModelScope.launch {
            _loadingMore.value = true
            youTubeProvider.fetchPopularVideos(regionCode = _region.value, pageToken = token)
                .onSuccess { paged ->
                    _popular.value = (_popular.value + paged.items).distinctBy { it.id }
                    _popularNext.value = paged.nextPageToken
                }
            _loadingMore.value = false
        }
    }

    fun onQueryChanged(value: String) {
        _query.value = value
        if (value.isBlank()) {
            _searchResults.value = emptyList()
            _searchNextToken.value = null
            _notices.value = emptyMap()
            _hasSearched.value = false
        }
    }

    fun selectProvider(provider: ProviderType?) {
        _provider.value = provider
        if (_query.value.isNotBlank()) search()
    }

    fun search(explicit: String? = null) {
        val target = (explicit ?: _query.value).trim()
        if (target.isBlank()) return
        _query.value = target
        _offline.value = !isOnline()
        viewModelScope.launch {
            _searching.value = true
            _hasSearched.value = true
            libraryRepository.recordSearch(target)
            val outcome = searchRepository.search(target, _provider.value)
            _searchResults.value = outcome.items
            _notices.value = outcome.providerMessages
            _searchNextToken.value = if (_provider.value == ProviderType.YOUTUBE && credentials.getYouTubeApiKey().isNotBlank()) {
                youTubeProvider.searchPaged(target, _region.value).getOrNull()?.nextPageToken
            } else null
            _searching.value = false
        }
    }

    fun loadMoreYouTubeSearch() {
        val token = _searchNextToken.value ?: return
        val q = _query.value.trim()
        if (q.isBlank() || _loadingMore.value) return
        viewModelScope.launch {
            _loadingMore.value = true
            youTubeProvider.searchPaged(q, _region.value, pageToken = token)
                .onSuccess { paged ->
                    _searchResults.value = (_searchResults.value + paged.items).distinctBy { it.id }
                    _searchNextToken.value = paged.nextPageToken
                }
            _loadingMore.value = false
        }
    }

    fun deleteRecentSearch(q: String) {
        viewModelScope.launch { libraryRepository.deleteSearch(q) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { libraryRepository.clearRecentSearches() }
    }

    fun connectSpotify(): Result<Unit> = spotifyAuthManager.startAuthorization()

    fun toggleFavourite(item: MediaItem) {
        viewModelScope.launch { libraryRepository.toggleFavourite(item) }
    }

    private fun isOnline(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private data class FilterCore(val query: String, val provider: ProviderType?, val region: String, val offline: Boolean)
    private data class SearchCore(val results: List<MediaItem>, val nextToken: String?, val notices: Map<ProviderType, String>, val searching: Boolean, val hasSearched: Boolean)
    private data class YtCore(val popular: List<MediaItem>, val popularNext: String?, val music: List<MediaItem>, val musicNext: String?)
    private data class SpCore(val playlists: List<MediaItem>, val newReleases: List<MediaItem>, val error: String?, val loadingDisc: Boolean, val loadingMore: Boolean)
    private data class MetaCore(val recentSearches: List<String>, val favs: Set<String>, val spotifyConnected: Boolean)
}

@Composable
fun ExploreScreen(
    currentMediaId: String?,
    onOpenPreview: (MediaItem) -> Unit,
    onPlayRoute: (MediaItem) -> Unit,
    onOpenLinkPlayer: () -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    viewModel: ExploreViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accent = LocalDhunAccent.current
    val context = LocalContext.current

    val providers: List<Pair<String, ProviderType?>> = listOf(
        "All" to null,
        "YouTube" to ProviderType.YOUTUBE,
        "Spotify" to ProviderType.SPOTIFY,
        "SoundCloud" to ProviderType.SOUNDCLOUD,
        "Local" to ProviderType.LOCAL
    )
    val regions = listOf("IN", "US", "GB", "CA", "AU")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = DhunSpacing.ScreenHorizontal),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Explore", style = MaterialTheme.typography.headlineMedium, color = DhunColors.TextPrimary)
                IconButton(onClick = { viewModel.loadDiscovery(forceRefresh = true) }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = DhunColors.TextSecondary)
                }
            }
        }

        // Single Search Input
        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChanged,
                placeholder = { Text("Search songs, artists, videos...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = DhunColors.TextSecondary) },
                trailingIcon = {
                    if (state.query.isNotBlank()) {
                        IconButton(onClick = { viewModel.onQueryChanged("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear", tint = DhunColors.TextSecondary)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.search() }),
                colors = dhunTextFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = DhunSpacing.ScreenHorizontal)
            )
        }

        // Provider filter chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = DhunSpacing.ScreenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(providers) { (label, prov) ->
                    val selected = state.selectedProvider == prov
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectProvider(prov) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.primary,
                            selectedLabelColor = Color.White,
                            containerColor = DhunColors.SurfaceElevated,
                            labelColor = DhunColors.TextSecondary
                        ),
                        border = null
                    )
                }
            }
        }

        if (state.isOffline) {
            item {
                ErrorStateCard(
                    title = "Offline",
                    message = "Connect to the internet for YouTube & Spotify discovery. Local device music still works offline.",
                    retryLabel = "Retry",
                    onRetry = { viewModel.loadDiscovery(forceRefresh = true) },
                    modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                )
            }
        }

        if (state.isSearching) {
            item {
                LoadingCard("Searching...", modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal))
            }
        } else if (state.hasSearched) {
            if (state.providerNotices.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DhunSpacing.ScreenHorizontal)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DhunColors.SurfaceDark)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        state.providerNotices.forEach { (prov, msg) ->
                            Text("${prov.displayName}: $msg", style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
                        }
                    }
                }
            }

            if (state.searchResults.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Search,
                        title = "No results found",
                        message = "Try a different keyword or paste a direct link in Link Player.",
                        actionLabel = "Open Link Player",
                        onActionClick = onOpenLinkPlayer,
                        modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                    )
                }
            } else {
                items(state.searchResults, key = { it.id }) { item ->
                    MediaItemRow(
                        item = item,
                        isFavourite = item.id in state.favouriteIds,
                        isCurrentlyPlaying = item.id == currentMediaId,
                        onClick = {
                            if (item.provider == ProviderType.LOCAL) onPlayRoute(item) else onOpenPreview(item)
                        },
                        onToggleFavourite = { viewModel.toggleFavourite(item) },
                        onAddToPlaylist = { onAddToPlaylist(item) }
                    )
                }
                if (!state.searchNextToken.isNullOrBlank()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = DhunSpacing.ScreenHorizontal)) {
                            DhunOutlinedButton(
                                text = if (state.isLoadingMore) "Loading..." else "Load More Results",
                                onClick = viewModel::loadMoreYouTubeSearch,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        } else {
            // Region selector for charts & discovery
            if (state.isYouTubeConfigured || state.isSpotifyConnected) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = DhunSpacing.ScreenHorizontal),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Region:", style = MaterialTheme.typography.labelMedium, color = DhunColors.TextMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(regions) { code ->
                                FilterChip(
                                    selected = state.regionCode == code,
                                    onClick = { viewModel.selectRegion(code) },
                                    label = { Text(code, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DhunColors.SurfaceElevated,
                                        selectedLabelColor = accent.light,
                                        containerColor = Color.Transparent,
                                        labelColor = DhunColors.TextMuted
                                    ),
                                    border = null
                                )
                            }
                        }
                    }
                }
            }

            if (state.discoveryError != null && !state.isOffline) {
                item {
                    ErrorStateCard(
                        title = "Discovery notice",
                        message = state.discoveryError!!,
                        retryLabel = "Retry",
                        onRetry = { viewModel.loadDiscovery(forceRefresh = true) },
                        modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                    )
                }
            }

            // Recent searches
            if (state.recentSearches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = DhunSpacing.ScreenHorizontal),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Searches", style = MaterialTheme.typography.titleMedium, color = DhunColors.TextPrimary)
                        TextButton(onClick = viewModel::clearRecentSearches) {
                            Text("Clear", color = DhunColors.TextSecondary)
                        }
                    }
                }
                items(state.recentSearches, key = { it }) { q ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.search(q) }
                            .padding(horizontal = DhunSpacing.ScreenHorizontal, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = null, tint = DhunColors.TextMuted, modifier = Modifier.size(18.dp))
                        Text(q, style = MaterialTheme.typography.bodyLarge, color = DhunColors.TextPrimary, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.deleteRecentSearch(q) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remove", tint = DhunColors.TextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // YouTube Sections: Music Videos & Popular on YouTube
            val showYt = state.selectedProvider == null || state.selectedProvider == ProviderType.YOUTUBE
            if (showYt) {
                if (state.isLoadingDiscovery && state.isYouTubeConfigured) {
                    item {
                        LoadingCard("Loading YouTube discovery...", modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal))
                    }
                } else if (state.musicVideos.isNotEmpty() || state.popularVideos.isNotEmpty()) {
                    if (state.musicVideos.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "Music Videos (${state.regionCode})",
                                modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                            )
                        }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = DhunSpacing.ScreenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(state.musicVideos, key = { "ym_${it.id}" }) { item ->
                                    VideoDiscoveryCard(
                                        item = item,
                                        onClick = { onOpenPreview(item) },
                                        modifier = Modifier.width(240.dp)
                                    )
                                }
                            }
                        }
                        if (!state.musicNextToken.isNullOrBlank()) {
                            item {
                                Box(modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)) {
                                    TextButton(onClick = viewModel::loadMoreMusic) {
                                        Text(if (state.isLoadingMore) "Loading..." else "Load more music videos", color = accent.light)
                                    }
                                }
                            }
                        }
                    }

                    if (state.popularVideos.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "Popular on YouTube (${state.regionCode})",
                                modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                            )
                        }
                        items(state.popularVideos, key = { "yp_${it.id}" }) { item ->
                            Box(modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)) {
                                VideoDiscoveryCard(
                                    item = item,
                                    onClick = { onOpenPreview(item) }
                                )
                            }
                        }
                        if (!state.popularNextToken.isNullOrBlank()) {
                            item {
                                Box(modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)) {
                                    DhunOutlinedButton(
                                        text = if (state.isLoadingMore) "Loading..." else "Load More Videos",
                                        onClick = viewModel::loadMorePopular,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        DhunCard(
                            onClick = onOpenLinkPlayer,
                            modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ProviderBadge(ProviderType.YOUTUBE, compact = true)
                                Text(
                                    "YouTube charts require a developer-configured API key in this build. Paste any YouTube link in Link Player to play inside DhunPlay via the official IFrame Player.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DhunColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Spotify Sections: New Releases & User Playlists
            val showSp = state.selectedProvider == null || state.selectedProvider == ProviderType.SPOTIFY
            if (showSp) {
                if (state.isSpotifyConnected && state.spotifyNewReleases.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "New Releases on Spotify",
                            modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                        )
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = DhunSpacing.ScreenHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.spotifyNewReleases, key = { "sn_${it.id}" }) { item ->
                                Column(
                                    modifier = Modifier
                                        .width(136.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenPreview(item) }
                                ) {
                                    DhunArtwork(
                                        url = item.artworkUrl,
                                        contentDescription = item.title,
                                        provider = item.provider,
                                        mediaType = item.mediaType,
                                        modifier = Modifier.size(136.dp),
                                        cornerRadius = 8.dp
                                    )
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                                    Text(item.artist, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                if (state.isSpotifyConnected && state.spotifyPlaylists.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Your Spotify Playlists",
                            modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                        )
                    }
                    items(state.spotifyPlaylists, key = { "sp_${it.id}" }) { item ->
                        MediaItemRow(
                            item = item,
                            isFavourite = item.id in state.favouriteIds,
                            onClick = { onOpenPreview(item) },
                            onToggleFavourite = { viewModel.toggleFavourite(item) },
                            onAddToPlaylist = { onAddToPlaylist(item) }
                        )
                    }
                } else if (!state.isSpotifyConnected) {
                    item {
                        DhunCard(modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ProviderBadge(ProviderType.SPOTIFY, compact = true)
                                Text(
                                    if (state.isSpotifyConfigured) {
                                        "Connect your Spotify account to load your playlists, new releases, and Spotify search."
                                    } else {
                                        "Spotify account sign-in is not configured in this build. Paste any Spotify link in Link Player for previews."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DhunColors.TextSecondary
                                )
                                if (state.isSpotifyConfigured) {
                                    DhunPrimaryButton(
                                        text = "Connect Spotify",
                                        icon = Icons.Rounded.AccountCircle,
                                        containerColor = DhunColors.Spotify,
                                        onClick = {
                                            viewModel.connectSpotify().onFailure {
                                                Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SoundCloud notice
            val showSc = state.selectedProvider == null || state.selectedProvider == ProviderType.SOUNDCLOUD
            if (showSc) {
                item {
                    DhunCard(
                        onClick = onOpenLinkPlayer,
                        modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ProviderBadge(ProviderType.SOUNDCLOUD, compact = true)
                            Text(
                                "SoundCloud discovery requires authorized partner API access. Paste any SoundCloud link in Link Player for previews.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DhunColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
