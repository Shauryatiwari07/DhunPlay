package com.dhunplay.app.playback

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.MediaMetadata
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.PlaybackCapabilities
import com.dhunplay.app.domain.model.ProviderType

object MediaSessionManager {

    private const val EXTRA_PROVIDER = "dhunplay_provider"
    private const val EXTRA_EXTERNAL_ID = "dhunplay_external_id"
    private const val EXTRA_MEDIA_TYPE = "dhunplay_media_type"
    private const val EXTRA_SOURCE_URL = "dhunplay_source_url"
    private const val EXTRA_DURATION_MS = "dhunplay_duration_ms"

    fun toMedia3Item(item: MediaItem): Media3Item? {
        val uriString = item.playbackUri ?: return null
        val extras = Bundle().apply {
            putString(EXTRA_PROVIDER, item.provider.name)
            putString(EXTRA_EXTERNAL_ID, item.externalId)
            putString(EXTRA_MEDIA_TYPE, item.mediaType.name)
            putString(EXTRA_SOURCE_URL, item.sourceUrl)
            putLong(EXTRA_DURATION_MS, item.durationMs)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(item.title)
            .setArtist(item.artist)
            .setAlbumTitle(item.album)
            .setArtworkUri(item.artworkUrl?.let { runCatching { Uri.parse(it) }.getOrNull() })
            .setExtras(extras)
            .build()

        return Media3Item.Builder()
            .setMediaId(item.id)
            .setUri(Uri.parse(uriString))
            .setMediaMetadata(metadata)
            .build()
    }

    fun fromMedia3Item(media3: Media3Item?): MediaItem? {
        media3 ?: return null
        val meta = media3.mediaMetadata
        val extras = meta.extras
        val provider = ProviderType.fromName(extras?.getString(EXTRA_PROVIDER) ?: ProviderType.LOCAL.name)
        val externalId = extras?.getString(EXTRA_EXTERNAL_ID) ?: media3.mediaId
        val mediaType = MediaType.fromName(extras?.getString(EXTRA_MEDIA_TYPE) ?: MediaType.TRACK.name)
        val sourceUrl = extras?.getString(EXTRA_SOURCE_URL) ?: media3.localConfiguration?.uri?.toString().orEmpty()
        val durationMs = extras?.getLong(EXTRA_DURATION_MS) ?: 0L

        return MediaItem(
            id = media3.mediaId,
            provider = provider,
            externalId = externalId,
            mediaType = mediaType,
            title = meta.title?.toString() ?: "Unknown Track",
            artist = meta.artist?.toString() ?: "Unknown Artist",
            album = meta.albumTitle?.toString(),
            artworkUrl = meta.artworkUri?.toString(),
            durationMs = durationMs,
            sourceUrl = sourceUrl,
            playbackUri = media3.localConfiguration?.uri?.toString() ?: sourceUrl,
            capabilities = PlaybackCapabilities.NATIVE_LOCAL
        )
    }
}
