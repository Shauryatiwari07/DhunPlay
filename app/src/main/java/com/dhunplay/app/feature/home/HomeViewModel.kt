package com.dhunplay.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.RecentLinkEntry
import com.dhunplay.app.playback.UnifiedPlayerManager
import com.dhunplay.app.providers.ProviderCredentials
import com.dhunplay.app.providers.local.LocalMediaProvider
import com.dhunplay.app.providers.spotify.SpotifyAuthManager
import com.dhunplay.app.providers.youtube.YouTubeProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val recentlyPlayed: List<MediaItem> = emptyList(),
    val recentLinks: List<RecentLinkEntry> = emptyList(),
    val localTracks: List<MediaItem> = emptyList(),
    val trendingMusic: List<MediaItem> = emptyList(),
    val trendingMessage: String? = null,
    val isLoadingTrending: Boolean = false,
    val favouriteIds: Set<String> = emptySet(),
    val isYouTubeConfigured: Boolean = false,
    val isSpotifyConnected: Boolean = false,
    val isSpotifyConfigured: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val localMediaProvider: LocalMediaProvider,
    private val youTubeProvider: YouTubeProvider,
    private val spotifyAuthManager: SpotifyAuthManager,
    private val credentials: ProviderCredentials,
    private val playerManager: UnifiedPlayerManager
) : ViewModel() {

    private val _localTracks = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _trending = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _trendingMsg = MutableStateFlow<String?>(null)
    private val _loadingTrending = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        libraryRepository.observeRecentlyPlayed(10),
        libraryRepository.observeRecentLinks(8),
        libraryRepository.observeFavouriteIds(),
        _localTracks,
        combine(_trending, _trendingMsg, _loadingTrending, spotifyAuthManager.isConnected) { trend, msg, load, spConn ->
            TrendingBundle(trend, msg, load, spConn)
        }
    ) { recent, links, favIds, local, bundle ->
        HomeUiState(
            recentlyPlayed = recent,
            recentLinks = links,
            localTracks = local.take(10),
            trendingMusic = bundle.items,
            trendingMessage = bundle.message,
            isLoadingTrending = bundle.isLoading,
            favouriteIds = favIds,
            isYouTubeConfigured = credentials.getYouTubeApiKey().isNotBlank(),
            isSpotifyConnected = bundle.spotifyConnected,
            isSpotifyConfigured = credentials.getSpotifyClientId().isNotBlank()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        refresh()
    }

    fun refresh() {
        refreshLocalTracks()
        refreshTrendingMusic()
    }

    fun refreshLocalTracks() {
        viewModelScope.launch {
            _localTracks.value = localMediaProvider.scanDeviceAudio()
        }
    }

    fun refreshTrendingMusic() {
        if (credentials.getYouTubeApiKey().isBlank()) {
            _trending.value = emptyList()
            _trendingMsg.value = null
            return
        }
        viewModelScope.launch {
            _loadingTrending.value = true
            _trendingMsg.value = null
            youTubeProvider.fetchTrendingMusic(10)
                .onSuccess { _trending.value = it }
                .onFailure { _trendingMsg.value = it.message }
            _loadingTrending.value = false
        }
    }

    fun playLocal(item: MediaItem) {
        val queue = _localTracks.value.ifEmpty { listOf(item) }
        playerManager.playItem(item, queue)
    }

    fun toggleFavourite(item: MediaItem) {
        viewModelScope.launch { libraryRepository.toggleFavourite(item) }
    }

    fun recordExternalOpen(item: MediaItem) {
        viewModelScope.launch { libraryRepository.recordHistory(item, "OPENED_EXTERNAL") }
    }

    fun providerLabel(provider: ProviderType): String = provider.displayName

    private data class TrendingBundle(
        val items: List<MediaItem>,
        val message: String?,
        val isLoading: Boolean,
        val spotifyConnected: Boolean
    )
}
