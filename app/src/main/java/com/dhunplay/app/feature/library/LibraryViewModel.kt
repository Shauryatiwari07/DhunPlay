package com.dhunplay.app.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.domain.model.HistoryEntry
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.Playlist
import com.dhunplay.app.domain.model.RecentLinkEntry
import com.dhunplay.app.playback.UnifiedPlayerManager
import com.dhunplay.app.providers.local.LocalMediaProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryUiState(
    val playlists: List<Playlist> = emptyList(),
    val favourites: List<MediaItem> = emptyList(),
    val favouriteIds: Set<String> = emptySet(),
    val history: List<HistoryEntry> = emptyList(),
    val recentLinks: List<RecentLinkEntry> = emptyList(),
    val localTracks: List<MediaItem> = emptyList(),
    val isScanningLocal: Boolean = false
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val localMediaProvider: LocalMediaProvider,
    private val playerManager: UnifiedPlayerManager
) : ViewModel() {

    private val _localTracks = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _isScanning = MutableStateFlow(false)

    val uiState: StateFlow<LibraryUiState> = combine(
        libraryRepository.observePlaylists(),
        libraryRepository.observeFavourites(),
        libraryRepository.observeHistory(60),
        libraryRepository.observeRecentLinks(40),
        combine(_localTracks, _isScanning) { t, s -> t to s }
    ) { playlists, favs, history, links, localPair ->
        LibraryUiState(
            playlists = playlists,
            favourites = favs,
            favouriteIds = favs.map { it.id }.toSet(),
            history = history,
            recentLinks = links,
            localTracks = localPair.first,
            isScanningLocal = localPair.second
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    init {
        refreshLocalTracks()
    }

    fun refreshLocalTracks() {
        viewModelScope.launch {
            _isScanning.value = true
            _localTracks.value = localMediaProvider.scanDeviceAudio()
            _isScanning.value = false
        }
    }

    fun playPickedLocalUri(uriString: String) {
        viewModelScope.launch {
            val res = localMediaProvider.resolve(uriString)
            if (res is com.dhunplay.app.domain.model.MediaResult.Playable) {
                libraryRepository.saveMedia(res.media)
                playerManager.playItem(res.media)
            }
        }
    }

    fun playMedia(item: MediaItem, contextQueue: List<MediaItem>) {
        playerManager.playItem(item, contextQueue.ifEmpty { listOf(item) })
    }

    fun toggleFavourite(item: MediaItem) {
        viewModelScope.launch { libraryRepository.toggleFavourite(item) }
    }

    fun createPlaylist(name: String, description: String = "") {
        viewModelScope.launch { libraryRepository.createPlaylist(name, description) }
    }

    fun updatePlaylist(id: Long, name: String, description: String) {
        viewModelScope.launch { libraryRepository.updatePlaylist(id, name, description) }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { libraryRepository.deletePlaylist(id) }
    }

    fun addToPlaylist(playlistId: Long, media: MediaItem) {
        viewModelScope.launch { libraryRepository.addToPlaylist(playlistId, media) }
    }

    fun removeFromPlaylist(playlistId: Long, mediaId: String) {
        viewModelScope.launch { libraryRepository.removeFromPlaylist(playlistId, mediaId) }
    }

    fun clearHistory() {
        viewModelScope.launch { libraryRepository.clearHistory() }
    }

    fun clearRecentLinks() {
        viewModelScope.launch { libraryRepository.clearRecentLinks() }
    }

    fun observePlaylistItems(playlistId: Long) = libraryRepository.observePlaylistItems(playlistId)
    fun observePlaylist(playlistId: Long) = libraryRepository.observePlaylist(playlistId)

    fun recordExternalOpen(item: MediaItem) {
        viewModelScope.launch { libraryRepository.recordHistory(item, "OPENED_EXTERNAL") }
    }
}
