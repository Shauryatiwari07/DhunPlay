package com.dhunplay.app.core.database.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dhunplay.app.core.database.entity.FavouriteEntity
import com.dhunplay.app.core.database.entity.MediaEntity
import com.dhunplay.app.core.database.entity.PlaybackHistoryEntity
import com.dhunplay.app.core.database.entity.PlaylistEntity
import com.dhunplay.app.core.database.entity.PlaylistItemEntity
import com.dhunplay.app.core.database.entity.RecentLinkEntity
import com.dhunplay.app.core.database.entity.RecentSearchEntity
import kotlinx.coroutines.flow.Flow

data class PlaylistWithCount(
    @Embedded val playlist: PlaylistEntity,
    val itemCount: Int
)

data class HistoryWithMedia(
    val historyId: Long,
    val playedAtMs: Long,
    val actionType: String,
    @Embedded val media: MediaEntity
)

@Dao
interface MediaDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedia(media: MediaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MediaEntity>)

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MediaEntity?

    @Query("SELECT * FROM media_items WHERE provider = :provider ORDER BY addedAtMs DESC")
    fun observeByProvider(provider: String): Flow<List<MediaEntity>>

    @Query(
        """
        SELECT * FROM media_items
        WHERE title LIKE '%' || :query || '%'
           OR artist LIKE '%' || :query || '%'
           OR COALESCE(album, '') LIKE '%' || :query || '%'
        ORDER BY addedAtMs DESC
        LIMIT 50
        """
    )
    suspend fun searchSaved(query: String): List<MediaEntity>
}

@Dao
interface FavouriteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavourite(favourite: FavouriteEntity)

    @Query("DELETE FROM favourites WHERE mediaId = :mediaId")
    suspend fun removeFavourite(mediaId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favourites WHERE mediaId = :mediaId)")
    fun observeIsFavourite(mediaId: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favourites WHERE mediaId = :mediaId)")
    suspend fun isFavourite(mediaId: String): Boolean

    @Query("SELECT mediaId FROM favourites")
    fun observeFavouriteIds(): Flow<List<String>>

    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN favourites f ON f.mediaId = m.id
        ORDER BY f.createdAtMs DESC
        """
    )
    fun observeFavouriteMedia(): Flow<List<MediaEntity>>
}

@Dao
interface PlaylistDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, description = :description, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun updatePlaylist(id: Long, name: String, description: String, updatedAtMs: Long)

    @Query("UPDATE playlists SET artworkUrl = COALESCE(artworkUrl, :artworkUrl), updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun updatePlaylistArtworkIfEmpty(id: Long, artworkUrl: String?, updatedAtMs: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query(
        """
        SELECT p.*, COUNT(pi.mediaId) AS itemCount
        FROM playlists p
        LEFT JOIN playlist_items pi ON pi.playlistId = p.id
        GROUP BY p.id
        ORDER BY p.updatedAtMs DESC
        """
    )
    fun observePlaylistsWithCount(): Flow<List<PlaylistWithCount>>

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    fun observePlaylist(id: Long): Flow<PlaylistEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistItem(item: PlaylistItemEntity)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun removePlaylistItem(playlistId: Long, mediaId: String)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int

    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN playlist_items pi ON pi.mediaId = m.id
        WHERE pi.playlistId = :playlistId
        ORDER BY pi.position ASC, pi.addedAtMs ASC
        """
    )
    fun observePlaylistItems(playlistId: Long): Flow<List<MediaEntity>>
}

@Dao
interface HistoryDao {
    @Insert
    suspend fun insertHistory(entry: PlaybackHistoryEntity)

    @Query(
        """
        SELECT h.id AS historyId, h.playedAtMs AS playedAtMs, h.actionType AS actionType, m.*
        FROM playback_history h
        INNER JOIN media_items m ON m.id = h.mediaId
        ORDER BY h.playedAtMs DESC
        LIMIT :limit
        """
    )
    fun observeHistory(limit: Int = 50): Flow<List<HistoryWithMedia>>

    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN (
            SELECT mediaId, MAX(playedAtMs) AS lastPlayed
            FROM playback_history
            GROUP BY mediaId
        ) h ON h.mediaId = m.id
        ORDER BY h.lastPlayed DESC
        LIMIT :limit
        """
    )
    fun observeRecentlyPlayed(limit: Int = 15): Flow<List<MediaEntity>>

    @Query("DELETE FROM playback_history")
    suspend fun clearHistory()
}

@Dao
interface RecentLinkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLink(link: RecentLinkEntity)

    @Query("SELECT * FROM recent_links ORDER BY openedAtMs DESC LIMIT :limit")
    fun observeRecentLinks(limit: Int = 30): Flow<List<RecentLinkEntity>>

    @Query("DELETE FROM recent_links WHERE id = :id")
    suspend fun deleteLink(id: Long)

    @Query("DELETE FROM recent_links")
    suspend fun clearRecentLinks()
}

@Dao
interface RecentSearchDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearch(search: RecentSearchEntity)

    @Query("SELECT query FROM recent_searches ORDER BY searchedAtMs DESC LIMIT :limit")
    fun observeRecentSearches(limit: Int = 15): Flow<List<String>>

    @Query("DELETE FROM recent_searches WHERE query = :query")
    suspend fun deleteSearch(query: String)

    @Query("DELETE FROM recent_searches")
    suspend fun clearRecentSearches()
}
