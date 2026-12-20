package com.dhunplay.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.dhunplay.app.core.database.dao.FavouriteDao
import com.dhunplay.app.core.database.dao.HistoryDao
import com.dhunplay.app.core.database.dao.MediaDao
import com.dhunplay.app.core.database.dao.PlaylistDao
import com.dhunplay.app.core.database.dao.RecentLinkDao
import com.dhunplay.app.core.database.dao.RecentSearchDao
import com.dhunplay.app.core.database.entity.FavouriteEntity
import com.dhunplay.app.core.database.entity.MediaEntity
import com.dhunplay.app.core.database.entity.PlaybackHistoryEntity
import com.dhunplay.app.core.database.entity.PlaylistEntity
import com.dhunplay.app.core.database.entity.PlaylistItemEntity
import com.dhunplay.app.core.database.entity.RecentLinkEntity
import com.dhunplay.app.core.database.entity.RecentSearchEntity

@Database(
    entities = [
        MediaEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        FavouriteEntity::class,
        PlaybackHistoryEntity::class,
        RecentLinkEntity::class,
        RecentSearchEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class DhunPlayDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun favouriteDao(): FavouriteDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun historyDao(): HistoryDao
    abstract fun recentLinkDao(): RecentLinkDao
    abstract fun recentSearchDao(): RecentSearchDao
}
