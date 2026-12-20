package com.dhunplay.app.feature.explore

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.dhunplay.app.core.designsystem.DhunCard
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunPrimaryButton
import com.dhunplay.app.core.designsystem.DhunSpacing
import com.dhunplay.app.core.designsystem.EmptyStateCard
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
import com.dhunplay.app.playback.UnifiedPlayerManager
import com.dhunplay.app.providers.ProviderCredentials
import com.dhunplay.app.providers.spotify.SpotifyAuthManager
import com.dhunplay.app.providers.spotify.SpotifyProvider
import com.dhunplay.app.providers.youtube.YouTubeProvider
import dagger.hilt.android.lifecycle.HiltViewModel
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
    val searchResults: List<MediaItem> = emptyList(),
    val providerNotices: Map<ProviderType, String> = emptyMap(),
    val recentSearches: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val youTubeTrending: List<MediaItem> = emptyList(),
    val spotifyPlaylists: List<MediaItem> = emptyList(),
    val isYouTubeConfigured: Boolean = false,
    val isSpotifyConfigured: Boolean = false,
    val isSpotifyConnected: Boolean = false,
    val isLoadingDiscovery: Boolean = false,
    val favouriteIds: Set<String> = emptySet()
)

@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val searchRepository: UnifiedSearchRepository,
    private val libraryRepository: LibraryRepository,
    private val youTubeProvider: YouTubeProvider,
    private val spotifyProvider: SpotifyProvider,
    private val spotifyAuthManager: SpotifyAuthManager,
    private val credentials: ProviderCredentials,
    private val playerManager: UnifiedPlayerManager
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _provider = MutableStateFlow<ProviderType?>(null)
    private val _searchResults = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _notices = MutableStateFlow<Map<ProviderType, String>>(emptyMap())
    private val _searching = MutableStateFlow(false)
    private val _hasSearched = MutableStateFlow(false)
    private val _ytTrending = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _spPlaylists = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _loadingDisc = MutableStateFlow(false)

    val uiState: StateFlow<ExploreUiState> = combine(
        combine(_query, _provider, _searchResults, _notices) { q, p, r, n -> SearchCore(q, p, r, n) },
        combine(_searching, _hasSearched, libraryRepository.observeRecentSearches(10), libraryRepository.observeFavouriteIds()) { s, h, rs, f -> SearchMeta(s, h, rs, f) },
        combine(_ytTrending, _spPlaylists, _loadingDisc, spotifyAuthManager.isConnected) { yt, sp, l, conn -> DiscoveryCore(yt, sp, l, conn) }
    ) { core, meta, disc ->
        ExploreUiState(
            query = core.query,
            selectedProvider = core.provider,
            searchResults = core.results,
            providerNotices = core.notices,
            recentSearches = meta.recentSearches,
            isSearching = meta.isSearching,
            hasSearched = meta.hasSearched,
            youTubeTrending = disc.yt,
            spotifyPlaylists = disc.sp,
            isYouTubeConfigured = credentials.getYouTubeApiKey().isNotBlank(),
            isSpotifyConfigured = credentials.getSpotifyClientId().isNotBlank(),
            isSpotifyConnected = disc.spotifyConnected,
            isLoadingDiscovery = disc.loading,
            favouriteIds = meta.favs
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExploreUiState())

    init {
        loadDiscovery()
    }

    fun loadDiscovery() {
        viewModelScope.launch {
            _loadingDisc.value = true
            if (credentials.getYouTubeApiKey().isNotBlank()) {
                youTubeProvider.fetchTrendingMusic(12).onSuccess { _ytTrending.value = it }
            }
            if (spotifyAuthManager.hasValidSession()) {
                spotifyProvider.getUserPlaylists().onSuccess { _spPlaylists.value = it }
            } else {
                _spPlaylists.value = emptyList()
            }
            _loadingDisc.value = false
        }
    }

    fun onQueryChanged(value: String) {
        _query.value = value
        if (value.isBlank()) {
            _searchResults.value = emptyList()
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
        viewModelScope.launch {
            _searching.value = true
            _hasSearched.value = true
            libraryRepository.recordSearch(target)
            val outcome = searchRepository.search(target, _provider.value)
            _searchResults.value = outcome.items
            _notices.value = outcome.providerMessages
            _searching.value = false
        }
    }

    fun deleteRecentSearch(q: String) {
        viewModelScope.launch { libraryRepository.deleteSearch(q) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { libraryRepository.clearRecentSearches() }
    }

    fun connectSpotify(): Result<Unit> = spotifyAuthManager.startAuthorization()

    fun playLocal(item: MediaItem) {
        val playable = _searchResults.value.filter { it.capabilities.canPlayNatively }
        playerManager.playItem(item, playable.ifEmpty { listOf(item) })
    }

    fun toggleFavourite(item: MediaItem) {
        viewModelScope.launch { libraryRepository.toggleFavourite(item) }
    }

    private data class SearchCore(val query: String, val provider: ProviderType?, val results: List<MediaItem>, val notices: Map<ProviderType, String>)
    private data class SearchMeta(val isSearching: Boolean, val hasSearched: Boolean, val recentSearches: List<String>, val favs: Set<String>)
    private data class DiscoveryCore(val yt: List<MediaItem>, val sp: List<MediaItem>, val loading: Boolean, val spotifyConnected: Boolean)
}

/**
 * Unified Explore destination (combines Search + YouTube/Spotify/SoundCloud discovery).
 * Eliminates duplicate Search and separate provider tab clutter.
 */
@Composable
fun ExploreScreen(
    currentMediaId: String?,
    onOpenPreview: (MediaItem) -> Unit,
    onOpenNowPlaying: () -> Unit,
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DhunSpacing.ScreenHorizontal),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Explore", style = MaterialTheme.typography.headlineMedium, color = DhunColors.TextPrimary)
                IconButton(onClick = viewModel::loadDiscovery) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh discovery", tint = DhunColors.TextSecondary)
                }
            }
        }

        // Single search input inside Explore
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DhunSpacing.ScreenHorizontal)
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

        // Search mode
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
                            Text(
                                text = "${prov.displayName}: $msg",
                                style = MaterialTheme.typography.bodySmall,
                                color = DhunColors.TextSecondary
                            )
                        }
                    }
                }
            }

            if (state.searchResults.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Search,
                        title = "No results found",
                        message = "Try another keyword or paste a direct link in Link Player.",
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
                            if (item.capabilities.canPlayNatively) {
                                viewModel.playLocal(item)
                                onOpenNowPlaying()
                            } else {
                                onOpenPreview(item)
                            }
                        },
                        onToggleFavourite = { viewModel.toggleFavourite(item) },
                        onAddToPlaylist = { onAddToPlaylist(item) }
                    )
                }
            }
        } else {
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

            // YouTube Music Discovery (real API data only)
            val showYt = state.selectedProvider == null || state.selectedProvider == ProviderType.YOUTUBE
            if (showYt) {
                item {
                    SectionHeader(
                        title = "YouTube Music",
                        modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                    )
                }
                when {
                    state.isLoadingDiscovery && state.isYouTubeConfigured -> item {
                        LoadingCard("Loading YouTube discovery...", modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal))
                    }
                    state.youTubeTrending.isNotEmpty() -> {
                        items(state.youTubeTrending, key = { "yt_${it.id}" }) { item ->
                            Box(modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)) {
                                VideoDiscoveryCard(
                                    item = item,
                                    onClick = { onOpenPreview(item) }
                                )
                            }
                        }
                    }
                    else -> item {
                        DhunCard(
                            onClick = onOpenLinkPlayer,
                            modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ProviderBadge(ProviderType.YOUTUBE, compact = true)
                                Text(
                                    "YouTube charts require a developer-configured API key in this build. Paste any YouTube link in Link Player to preview immediately.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DhunColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Spotify Discovery / Account Playlists
            val showSp = state.selectedProvider == null || state.selectedProvider == ProviderType.SPOTIFY
            if (showSp) {
                item {
                    SectionHeader(
                        title = "Spotify",
                        modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                    )
                }
                if (state.isSpotifyConnected && state.spotifyPlaylists.isNotEmpty()) {
                    items(state.spotifyPlaylists, key = { "sp_${it.id}" }) { item ->
                        MediaItemRow(
                            item = item,
                            isFavourite = item.id in state.favouriteIds,
                            onClick = { onOpenPreview(item) },
                            onToggleFavourite = { viewModel.toggleFavourite(item) },
                            onAddToPlaylist = { onAddToPlaylist(item) }
                        )
                    }
                } else {
                    item {
                        DhunCard(modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ProviderBadge(ProviderType.SPOTIFY, compact = true)
                                Text(
                                    when {
                                        state.isSpotifyConnected -> "Connected. Use search above to discover Spotify tracks, albums, and playlists."
                                        state.isSpotifyConfigured -> "Connect your Spotify account to browse your playlists and search Spotify metadata."
                                        else -> "Spotify account sign-in is not preconfigured in this build. Spotify links still preview cleanly in Link Player."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DhunColors.TextSecondary
                                )
                                if (state.isSpotifyConfigured && !state.isSpotifyConnected) {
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

            // SoundCloud availability note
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
                                "SoundCloud search requires authorized partner access. Paste any SoundCloud track, playlist, or artist link in Link Player for previews.",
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
