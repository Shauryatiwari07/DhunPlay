package com.dhunplay.app.providers.local

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.PlaybackCapabilities
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.ResolutionError
import com.dhunplay.app.providers.MediaProvider
import com.dhunplay.app.providers.MetadataFetchResult
import com.dhunplay.app.providers.ProviderMetadata
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalMediaProvider @Inject constructor(
    @ApplicationContext private val context: Context
) : MediaProvider {

    override val type: ProviderType = ProviderType.LOCAL

    override fun canHandle(url: String): Boolean =
        url.startsWith("content://", ignoreCase = true)

    override suspend fun resolve(url: String): MediaResult {
        val metaResult = getMetadata(url)
        return when (metaResult) {
            is MetadataFetchResult.Success -> {
                val meta = metaResult.metadata
                val item = MediaItem(
                    id = "local:${meta.externalId}",
                    provider = ProviderType.LOCAL,
                    externalId = meta.externalId,
                    mediaType = MediaType.TRACK,
                    title = meta.title,
                    artist = meta.artist,
                    album = meta.album,
                    artworkUrl = meta.artworkUrl,
                    durationMs = meta.durationMs,
                    sourceUrl = meta.canonicalUrl,
                    playbackUri = meta.canonicalUrl,
                    capabilities = PlaybackCapabilities.NATIVE_LOCAL
                )
                MediaResult.Playable(item)
            }
            is MetadataFetchResult.Error -> MediaResult.Unavailable(
                url = url,
                provider = ProviderType.LOCAL,
                error = metaResult.error
            )
        }
    }

    override suspend fun getMetadata(url: String): MetadataFetchResult = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(url) }.getOrNull()
            ?: return@withContext MetadataFetchResult.Error(ResolutionError.InvalidUrl, retryable = false)

        return@withContext runCatching {
            var displayName = "Local Audio"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        displayName = cursor.getString(idx)?.substringBeforeLast('.') ?: displayName
                    }
                }
            }
            MetadataFetchResult.Success(
                ProviderMetadata(
                    externalId = url.hashCode().toUInt().toString(16),
                    title = displayName,
                    artist = "Local File",
                    canonicalUrl = url
                )
            )
        }.getOrElse {
            MetadataFetchResult.Error(
                ResolutionError.PrivateOrUnavailable("Could not read this local audio file. Check file permissions."),
                retryable = false
            )
        }
    }

    override fun getCapabilities(media: MediaItem): PlaybackCapabilities = PlaybackCapabilities.NATIVE_LOCAL

    suspend fun scanDeviceAudio(): List<MediaItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<MediaItem>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} >= 10000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                while (cursor.moveToNext()) {
                    val audioId = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Title"
                    val rawArtist = cursor.getString(artistCol)
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                    val rawAlbum = cursor.getString(albumCol)
                    val album = rawAlbum?.takeIf { it.isNotBlank() && it != "<unknown>" }
                    val albumId = cursor.getLong(albumIdCol)
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)

                    val contentUri = ContentUris.withAppendedId(collection, audioId)
                    val artUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumId
                        ).toString()
                    } else null

                    items += MediaItem(
                        id = "local:$audioId",
                        provider = ProviderType.LOCAL,
                        externalId = audioId.toString(),
                        mediaType = MediaType.TRACK,
                        title = title,
                        artist = artist,
                        album = album,
                        artworkUrl = artUri,
                        durationMs = durationMs,
                        sourceUrl = contentUri.toString(),
                        playbackUri = contentUri.toString(),
                        capabilities = PlaybackCapabilities.NATIVE_LOCAL
                    )
                }
            }
        }
        items
    }
}
