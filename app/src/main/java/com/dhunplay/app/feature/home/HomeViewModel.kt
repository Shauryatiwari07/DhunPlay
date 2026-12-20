package com.dhunplay.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhunplay.app.data.local.PreferencesManager
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.domain.model.HomeSectionVisibility
import com.dhunplay.app.domain.model.MediaItem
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
    val continueItem: MediaItem? = null,
    val continuePositionMs: Long = 0L,
    val recentlyPlayed: List<MediaItem> = emptyList(),
    val recentLinks: List<RecentLinkEntry> = emptyList(),
    val localTracks: List<MediaItem> = emptyList(),
    val trendingMusic: List<MediaItem> = emptyList(),
    val trendingError: String? = null,
    val isLoadingTrending: Boolean = false,
    val favouriteIds: Set<String> = emptySet(),
    val isYouTubeConfigured: Boolean = false,
    val isSpotifyConnected: Boolean = false,
    val sections: HomeSectionVisibility = HomeSectionVisibility()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val preferencesManager: PreferencesManager,
    private val localMediaProvider: LocalMediaProvider,
    private val youTubeProvider: YouTubeProvider,
    private val spotifyAuthManager: SpotifyAuthManager,
    private val credentials: ProviderCredentials,
    private val playerManager: UnifiedPlayerManager
) : ViewModel() {

    private val _localTracks = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _trending = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _trendingError = MutableStateFlow<String?>(null)
    private val _loadingTrending = MutableStateFlow(false)
    private val _continueItem = MutableStateFlow<MediaItem?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        libraryRepository.observeRecentlyPlayed(10),
        libraryRepository.observeRecentLinks(6),
        libraryRepository.observeFavouriteIds(),
        combine(_localTracks, _trending, _trendingError, _loadingTrending) { l, t, e, load ->
            DiscoveryBundle(l, t, e, load)
        },
        combine(preferencesManager.preferencesFlow, _continueItem, spotifyAuthManager.isConnected) { prefs, cont, spConn ->
            PrefsBundle(prefs, cont, spConn)
        }
    ) { recent, links, favIds, disc, prefsBundle ->
        HomeUiState(
            continueItem = if (prefsBundle.prefs.resumePlayback) prefsBundle.continueItem else null,
            continuePositionMs = prefsBundle.prefs.lastPlayedPositionMs,
            recentlyPlayed = recent,
            recentLinks = links,
            localTracks = disc.local.take(6),
            trendingMusic = disc.trending,
            trendingError = disc.trendingError,
            isLoadingTrending = disc.isLoading,
            favouriteIds = favIds,
            isYouTubeConfigured = credentials.getYouTubeApiKey().isNotBlank(),
            isSpotifyConnected = prefsBundle.spotifyConnected,
            sections = prefsBundle.prefs.homeSections
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        refresh()
        viewModelScope.launch {
            preferencesManager.preferencesFlow.collect { prefs ->
                val id = prefs.lastPlayedMediaId
                _continueItem.value = if (prefs.resumePlayback && !id.isNullOrBlank()) {
                    libraryRepository.getMediaById(id)
                } else null
            }
        }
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
            _trendingError.value = null
            return
        }
        viewModelScope.launch {
            _loadingTrending.value = true
            _trendingError.value = null
            youTubeProvider.fetchTrendingMusic(10)
                .onSuccess { _trending.value = it }
                .onFailure { _trendingError.value = it.message }
            _loadingTrending.value = false
        }
    }

    fun playLocal(item: MediaItem, startPositionMs: Long = 0L) {
        val queue = _localTracks.value.ifEmpty { listOf(item) }
        playerManager.playItem(item, queue, startPositionMs)
    }

    fun toggleFavourite(item: MediaItem) {
        viewModelScope.launch { libraryRepository.toggleFavourite(item) }
    }

    private data class DiscoveryBundle(
        val local: List<MediaItem>,
        val trending: List<MediaItem>,
        val trendingError: String?,
        val isLoading: Boolean
    )

    private data class PrefsBundle(
        val prefs: com.dhunplay.app.domain.model.UserPreferences,
        val continueItem: MediaItem?,
        val spotifyConnected: Boolean
    )
}
