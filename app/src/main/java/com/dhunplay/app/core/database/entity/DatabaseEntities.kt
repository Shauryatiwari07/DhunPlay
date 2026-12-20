package com.dhunplay.app.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "media_items")
data class MediaEntity(
    @PrimaryKey val id: String,
    val provider: String,
    val externalId: String,
    val mediaType: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val sourceUrl: String,
    val playbackUri: String? = null,
    val description: String? = null,
    val canPlayNatively: Boolean = false,
    val supportsBackgroundAudio: Boolean = false,
    val supportsQueue: Boolean = false,
    val supportsSeeking: Boolean = false,
    val requiresAuth: Boolean = false,
    val externalOpenUrl: String? = null,
    val externalPackageName: String? = null,
    val capabilitySummary: String = "",
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val artworkUrl: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "mediaId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MediaEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("mediaId")]
)
data class PlaylistItemEntity(
    val playlistId: Long,
    val mediaId: String,
    val position: Int = 0,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "favourites",
    foreignKeys = [
        ForeignKey(
            entity = MediaEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class FavouriteEntity(
    @PrimaryKey val mediaId: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playback_history",
    foreignKeys = [
        ForeignKey(
            entity = MediaEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("mediaId"), Index("playedAtMs")]
)
data class PlaybackHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mediaId: String,
    val playedAtMs: Long = System.currentTimeMillis(),
    val actionType: String = "PLAYED"
)

@Entity(
    tableName = "recent_links",
    indices = [Index(value = ["url"], unique = true), Index("openedAtMs")]
)
data class RecentLinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val url: String,
    val provider: String,
    val mediaType: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String? = null,
    val statusLabel: String,
    val openedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "recent_searches",
    indices = [Index("searchedAtMs")]
)
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val searchedAtMs: Long = System.currentTimeMillis()
)
