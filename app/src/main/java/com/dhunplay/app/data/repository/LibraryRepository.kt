package com.dhunplay.app.data.repository

import com.dhunplay.app.core.database.DhunPlayDatabase
import com.dhunplay.app.core.database.dao.FavouriteDao
import com.dhunplay.app.core.database.dao.HistoryDao
import com.dhunplay.app.core.database.dao.MediaDao
import com.dhunplay.app.core.database.dao.PlaylistDao
import com.dhunplay.app.core.database.dao.RecentLinkDao
import com.dhunplay.app.core.database.dao.RecentSearchDao
import com.dhunplay.app.core.database.entity.FavouriteEntity
import com.dhunplay.app.core.database.entity.PlaybackHistoryEntity
import com.dhunplay.app.core.database.entity.PlaylistEntity
import com.dhunplay.app.core.database.entity.PlaylistItemEntity
import com.dhunplay.app.core.database.entity.RecentLinkEntity
import com.dhunplay.app.core.database.entity.RecentSearchEntity
import com.dhunplay.app.core.database.toDomain
import com.dhunplay.app.core.database.toEntity
import com.dhunplay.app.domain.model.HistoryEntry
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.Playlist
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.RecentLinkEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryRepository @Inject constructor(
    private val database: DhunPlayDatabase,
    private val mediaDao: MediaDao,
    private val favouriteDao: FavouriteDao,
    private val playlistDao: PlaylistDao,
    private val historyDao: HistoryDao,
    private val recentLinkDao: RecentLinkDao,
    private val recentSearchDao: RecentSearchDao
) {
    fun observeFavourites(): Flow<List<MediaItem>> =
        favouriteDao.observeFavouriteMedia().map { list -> list.map { it.toDomain() } }

    fun observeFavouriteIds(): Flow<Set<String>> =
        favouriteDao.observeFavouriteIds().map { it.toSet() }

    fun observeIsFavourite(mediaId: String): Flow<Boolean> =
        favouriteDao.observeIsFavourite(mediaId)

    suspend fun toggleFavourite(media: MediaItem): Boolean {
        mediaDao.upsertMedia(media.toEntity())
        return if (favouriteDao.isFavourite(media.id)) {
            favouriteDao.removeFavourite(media.id)
            false
        } else {
            favouriteDao.addFavourite(FavouriteEntity(media.id))
            true
        }
    }

    fun observePlaylists(): Flow<List<Playlist>> =
        playlistDao.observePlaylistsWithCount().map { list ->
            list.map { row ->
                Playlist(
                    id = row.playlist.id,
                    name = row.playlist.name,
                    description = row.playlist.description,
                    artworkUrl = row.playlist.artworkUrl,
                    itemCount = row.itemCount,
                    createdAtMs = row.playlist.createdAtMs,
                    updatedAtMs = row.playlist.updatedAtMs
                )
            }
        }

    fun observePlaylistItems(playlistId: Long): Flow<List<MediaItem>> =
        playlistDao.observePlaylistItems(playlistId).map { list -> list.map { it.toDomain() } }

    fun observePlaylist(playlistId: Long): Flow<Playlist?> =
        playlistDao.observePlaylist(playlistId).map { entity ->
            entity?.let {
                Playlist(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    artworkUrl = it.artworkUrl,
                    createdAtMs = it.createdAtMs,
                    updatedAtMs = it.updatedAtMs
                )
            }
        }

    suspend fun createPlaylist(name: String, description: String = ""): Long {
        val now = System.currentTimeMillis()
        return playlistDao.insertPlaylist(
            PlaylistEntity(
                name = name.trim(),
                description = description.trim(),
                createdAtMs = now,
                updatedAtMs = now
            )
        )
    }

    suspend fun updatePlaylist(id: Long, name: String, description: String) {
        playlistDao.updatePlaylist(id, name.trim(), description.trim(), System.currentTimeMillis())
    }

    suspend fun deletePlaylist(id: Long) {
        playlistDao.deletePlaylist(id)
    }

    suspend fun addToPlaylist(playlistId: Long, media: MediaItem) {
        mediaDao.upsertMedia(media.toEntity())
        val pos = playlistDao.nextPosition(playlistId)
        playlistDao.insertPlaylistItem(
            PlaylistItemEntity(
                playlistId = playlistId,
                mediaId = media.id,
                position = pos
            )
        )
        playlistDao.updatePlaylistArtworkIfEmpty(playlistId, media.artworkUrl, System.currentTimeMillis())
    }

    suspend fun removeFromPlaylist(playlistId: Long, mediaId: String) {
        playlistDao.removePlaylistItem(playlistId, mediaId)
    }

    fun observeHistory(limit: Int = 50): Flow<List<HistoryEntry>> =
        historyDao.observeHistory(limit).map { rows ->
            rows.map { row ->
                HistoryEntry(
                    id = row.historyId,
                    media = row.media.toDomain(),
                    playedAtMs = row.playedAtMs,
                    actionType = row.actionType
                )
            }
        }

    fun observeRecentlyPlayed(limit: Int = 15): Flow<List<MediaItem>> =
        historyDao.observeRecentlyPlayed(limit).map { list -> list.map { it.toDomain() } }

    suspend fun recordHistory(media: MediaItem, actionType: String = "PLAYED") {
        mediaDao.upsertMedia(media.toEntity())
        historyDao.insertHistory(
            PlaybackHistoryEntity(
                mediaId = media.id,
                playedAtMs = System.currentTimeMillis(),
                actionType = actionType
            )
        )
    }

    suspend fun clearHistory() = historyDao.clearHistory()

    fun observeRecentLinks(limit: Int = 30): Flow<List<RecentLinkEntry>> =
        recentLinkDao.observeRecentLinks(limit).map { list -> list.map { it.toDomain() } }

    suspend fun recordRecentLink(
        url: String,
        provider: ProviderType,
        mediaType: MediaType,
        title: String,
        subtitle: String,
        artworkUrl: String?,
        statusLabel: String
    ) {
        recentLinkDao.upsertLink(
            RecentLinkEntity(
                url = url,
                provider = provider.name,
                mediaType = mediaType.name,
                title = title,
                subtitle = subtitle,
                artworkUrl = artworkUrl,
                statusLabel = statusLabel,
                openedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteRecentLink(id: Long) = recentLinkDao.deleteLink(id)
    suspend fun clearRecentLinks() = recentLinkDao.clearRecentLinks()

    fun observeSavedByProvider(provider: ProviderType): Flow<List<MediaItem>> =
        mediaDao.observeByProvider(provider.name).map { list -> list.map { it.toDomain() } }

    suspend fun saveMedia(media: MediaItem) = mediaDao.upsertMedia(media.toEntity())

    suspend fun searchSaved(query: String): List<MediaItem> =
        mediaDao.searchSaved(query).map { it.toDomain() }

    fun observeRecentSearches(limit: Int = 15): Flow<List<String>> =
        recentSearchDao.observeRecentSearches(limit)

    suspend fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.isNotBlank()) {
            recentSearchDao.upsertSearch(RecentSearchEntity(query = clean, searchedAtMs = System.currentTimeMillis()))
        }
    }

    suspend fun getMediaById(id: String): MediaItem? =
        mediaDao.getById(id)?.toDomain()

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        database.clearAllTables()
    }

    suspend fun deleteSearch(query: String) = recentSearchDao.deleteSearch(query)
    suspend fun clearRecentSearches() = recentSearchDao.clearRecentSearches()
}
