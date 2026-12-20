package com.dhunplay.app.feature.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.domain.model.HistoryEntry
import com.dhunplay.app.domain.model.LocalAudioFile
import com.dhunplay.app.domain.model.LocalGroup
import com.dhunplay.app.domain.model.LocalSortOrder
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.domain.model.Playlist
import com.dhunplay.app.domain.model.RecentLinkEntry
import com.dhunplay.app.playback.UnifiedPlayerManager
import com.dhunplay.app.providers.local.LocalLibraryOrganizer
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
    val localFiles: List<LocalAudioFile> = emptyList(),
    val localSortOrder: LocalSortOrder = LocalSortOrder.DATE_ADDED,
    val localSearchQuery: String = "",
    val safFolderTracks: List<MediaItem> = emptyList(),
    val isScanningLocal: Boolean = false
) {
    val sortedLocalTracks: List<MediaItem>
        get() {
            val filtered = if (localSearchQuery.isBlank()) localFiles else {
                val q = localSearchQuery.lowercase()
                localFiles.filter {
                    it.media.title.lowercase().contains(q) ||
                        it.media.artist.lowercase().contains(q) ||
                        (it.media.album?.lowercase()?.contains(q) == true) ||
                        it.folderName.lowercase().contains(q)
                }
            }
            return LocalLibraryOrganizer.sortTracks(filtered, localSortOrder).map { it.media }
        }

    val artists: List<LocalGroup> get() = LocalLibraryOrganizer.groupByArtist(localFiles)
    val albums: List<LocalGroup> get() = LocalLibraryOrganizer.groupByAlbum(localFiles)
    val folders: List<LocalGroup> get() = LocalLibraryOrganizer.groupByFolder(localFiles)
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val localMediaProvider: LocalMediaProvider,
    private val playerManager: UnifiedPlayerManager
) : ViewModel() {

    private val _localFiles = MutableStateFlow<List<LocalAudioFile>>(emptyList())
    private val _sortOrder = MutableStateFlow(LocalSortOrder.DATE_ADDED)
    private val _localQuery = MutableStateFlow("")
    private val _safTracks = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _isScanning = MutableStateFlow(false)

    val uiState: StateFlow<LibraryUiState> = combine(
        libraryRepository.observePlaylists(),
        libraryRepository.observeFavourites(),
        libraryRepository.observeHistory(60),
        libraryRepository.observeRecentLinks(40),
        combine(_localFiles, _sortOrder, _localQuery, _safTracks, _isScanning) { f, s, q, saf, scan ->
            LocalBundle(f, s, q, saf, scan)
        }
    ) { playlists, favs, history, links, local ->
        LibraryUiState(
            playlists = playlists,
            favourites = favs,
            favouriteIds = favs.map { it.id }.toSet(),
            history = history,
            recentLinks = links,
            localFiles = local.files,
            localSortOrder = local.sortOrder,
            localSearchQuery = local.query,
            safFolderTracks = local.safTracks,
            isScanningLocal = local.scanning
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    init {
        refreshLocalTracks()
    }

    fun refreshLocalTracks() {
        viewModelScope.launch {
            _isScanning.value = true
            _localFiles.value = localMediaProvider.scanDeviceAudioWithMeta()
            _isScanning.value = false
        }
    }

    fun setSortOrder(order: LocalSortOrder) {
        _sortOrder.value = order
    }

    fun setLocalSearchQuery(query: String) {
        _localQuery.value = query
    }

    fun scanSafFolder(treeUri: Uri) {
        viewModelScope.launch {
            _isScanning.value = true
            _safTracks.value = localMediaProvider.scanSafFolder(treeUri)
            _isScanning.value = false
        }
    }

    fun playPickedLocalUri(uriString: String) {
        viewModelScope.launch {
            val res = localMediaProvider.resolve(uriString)
            if (res is MediaResult.Playable) {
                libraryRepository.saveMedia(res.media)
                playerManager.playItem(res.media)
            }
        }
    }

    fun playMedia(item: MediaItem, contextQueue: List<MediaItem>) {
        playerManager.playItem(item, contextQueue.ifEmpty { listOf(item) })
    }

    fun playAllShuffled(items: List<MediaItem>) {
        playerManager.playShuffled(items)
    }

    fun addAllToQueue(items: List<MediaItem>): Int = playerManager.addAllToQueue(items)

    fun toggleFavourite(item: MediaItem) {
        viewModelScope.launch { libraryRepository.toggleFavourite(item) }
    }

    fun createPlaylist(name: String, description: String = "") {
        viewModelScope.launch { libraryRepository.createPlaylist(name, description) }
    }

    fun createPlaylistWithItems(name: String, items: List<MediaItem>) {
        viewModelScope.launch {
            val id = libraryRepository.createPlaylist(name)
            items.forEach { libraryRepository.addToPlaylist(id, it) }
        }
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

    private data class LocalBundle(
        val files: List<LocalAudioFile>,
        val sortOrder: LocalSortOrder,
        val query: String,
        val safTracks: List<MediaItem>,
        val scanning: Boolean
    )
}
