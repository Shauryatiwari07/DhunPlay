package com.dhunplay.app.di

import android.content.Context
import androidx.room.Room
import com.dhunplay.app.BuildConfig
import com.dhunplay.app.core.database.DhunPlayDatabase
import com.dhunplay.app.core.database.dao.FavouriteDao
import com.dhunplay.app.core.database.dao.HistoryDao
import com.dhunplay.app.core.database.dao.MediaDao
import com.dhunplay.app.core.database.dao.PlaylistDao
import com.dhunplay.app.core.database.dao.RecentLinkDao
import com.dhunplay.app.core.database.dao.RecentSearchDao
import com.dhunplay.app.data.remote.OEmbedApiService
import com.dhunplay.app.data.remote.SpotifyAuthApiService
import com.dhunplay.app.data.remote.SpotifyWebApiService
import com.dhunplay.app.data.remote.YouTubeApiService
import com.dhunplay.app.providers.MediaProvider
import com.dhunplay.app.providers.local.LocalMediaProvider
import com.dhunplay.app.providers.soundcloud.SoundCloudProvider
import com.dhunplay.app.providers.spotify.SpotifyProvider
import com.dhunplay.app.providers.youtube.YouTubeProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DhunPlayDatabase =
        Room.databaseBuilder(
            context,
            DhunPlayDatabase::class.java,
            "dhunplay.db"
        ).fallbackToDestructiveMigration().build()

    @Provides fun provideMediaDao(db: DhunPlayDatabase): MediaDao = db.mediaDao()
    @Provides fun provideFavouriteDao(db: DhunPlayDatabase): FavouriteDao = db.favouriteDao()
    @Provides fun providePlaylistDao(db: DhunPlayDatabase): PlaylistDao = db.playlistDao()
    @Provides fun provideHistoryDao(db: DhunPlayDatabase): HistoryDao = db.historyDao()
    @Provides fun provideRecentLinkDao(db: DhunPlayDatabase): RecentLinkDao = db.recentLinkDao()
    @Provides fun provideRecentSearchDao(db: DhunPlayDatabase): RecentSearchDao = db.recentSearchDao()
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "DhunPlay-Android/${BuildConfig.VERSION_NAME}")
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(request)
            }

        if (BuildConfig.DEBUG) {
            builder.addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactHeader("Authorization")
                }
            )
        }
        return builder.build()
    }

    @Provides
    @Singleton
    fun provideOEmbedApi(client: OkHttpClient): OEmbedApiService =
        Retrofit.Builder()
            .baseUrl("https://www.youtube.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OEmbedApiService::class.java)

    @Provides
    @Singleton
    fun provideYouTubeApi(client: OkHttpClient): YouTubeApiService =
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(YouTubeApiService::class.java)

    @Provides
    @Singleton
    fun provideSpotifyAuthApi(client: OkHttpClient): SpotifyAuthApiService =
        Retrofit.Builder()
            .baseUrl("https://accounts.spotify.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SpotifyAuthApiService::class.java)

    @Provides
    @Singleton
    fun provideSpotifyWebApi(client: OkHttpClient): SpotifyWebApiService =
        Retrofit.Builder()
            .baseUrl("https://api.spotify.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SpotifyWebApiService::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ProviderBindingModule {

    @Binds @IntoSet
    abstract fun bindYouTubeProvider(impl: YouTubeProvider): MediaProvider

    @Binds @IntoSet
    abstract fun bindSpotifyProvider(impl: SpotifyProvider): MediaProvider

    @Binds @IntoSet
    abstract fun bindSoundCloudProvider(impl: SoundCloudProvider): MediaProvider

    @Binds @IntoSet
    abstract fun bindLocalMediaProvider(impl: LocalMediaProvider): MediaProvider
}
