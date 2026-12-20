package com.dhunplay.app.providers.youtube

import com.dhunplay.app.core.common.sanitizeDisplayText
import com.dhunplay.app.data.remote.OEmbedApiService
import com.dhunplay.app.data.remote.YouTubeApiService
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.PlaybackCapabilities
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.ResolutionError
import com.dhunplay.app.providers.MediaProvider
import com.dhunplay.app.providers.MediaTypeDetector
import com.dhunplay.app.providers.MetadataFetchResult
import com.dhunplay.app.providers.ProviderCredentials
import com.dhunplay.app.providers.ProviderMetadata
import com.dhunplay.app.providers.UrlValidationResult
import com.dhunplay.app.providers.UrlValidator
import java.io.IOException
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class YouTubeProvider @Inject constructor(
    private val oEmbedApi: OEmbedApiService,
    private val youTubeApi: YouTubeApiService,
    private val credentials: ProviderCredentials
) : MediaProvider {

    override val type: ProviderType = ProviderType.YOUTUBE

    override fun canHandle(url: String): Boolean {
        val result = UrlValidator.validate(url)
        return result is UrlValidationResult.Valid && result.url.provider == ProviderType.YOUTUBE
    }

    override suspend fun resolve(url: String): MediaResult {
        val validation = UrlValidator.validate(url)
        val validated = (validation as? UrlValidationResult.Valid)?.url
            ?: return MediaResult.Unsupported(url, ProviderType.YOUTUBE, ResolutionError.InvalidUrl)

        val detected = MediaTypeDetector.detect(validated)
        if (detected.mediaType == MediaType.UNKNOWN && detected.externalId == null) {
            return MediaResult.Unsupported(
                url = validated.normalized,
                provider = ProviderType.YOUTUBE,
                error = ResolutionError.UnsupportedMedia("Paste a YouTube video, Short, playlist, channel, or YouTube Music link.")
            )
        }

        val metadataResult = getMetadata(validated.normalized)
        val metadata = when (metadataResult) {
            is MetadataFetchResult.Success -> metadataResult.metadata
            is MetadataFetchResult.Error -> {
                return if (metadataResult.error is ResolutionError.PrivateOrUnavailable) {
                    MediaResult.Unavailable(validated.normalized, ProviderType.YOUTUBE, metadataResult.error)
                } else {
                    MediaResult.Failed(validated.normalized, ProviderType.YOUTUBE, metadataResult.error, metadataResult.retryable)
                }
            }
        }

        val item = MediaItem(
            id = "youtube:${detected.mediaType.name.lowercase()}:${metadata.externalId}",
            provider = ProviderType.YOUTUBE,
            externalId = metadata.externalId,
            mediaType = detected.mediaType,
            title = metadata.title,
            artist = metadata.artist,
            artworkUrl = metadata.artworkUrl,
            durationMs = metadata.durationMs,
            sourceUrl = metadata.canonicalUrl,
            playbackUri = null, // Never extract unauthorized audio/video streams
            description = metadata.description,
            capabilities = PlaybackCapabilities.externalOnly(
                provider = ProviderType.YOUTUBE,
                url = metadata.canonicalUrl,
                summary = "Playback opens in official YouTube app/browser. Background audio extraction is intentionally not performed."
            )
        )

        return MediaResult.ExternalOnly(
            media = item,
            reason = "YouTube requires official player playback. Open directly in YouTube to watch or listen."
        )
    }

    override suspend fun getMetadata(url: String): MetadataFetchResult {
        val validation = UrlValidator.validate(url)
        val validated = (validation as? UrlValidationResult.Valid)?.url
            ?: return MetadataFetchResult.Error(ResolutionError.InvalidUrl, retryable = false)

        val detected = MediaTypeDetector.detect(validated)
        val canonicalUrl = buildCanonicalUrl(detected.mediaType, detected.externalId, validated.normalized)

        // 1. Try YouTube Data API v3 for richer video details if an API key is configured
        val apiKey = credentials.getYouTubeApiKey()
        if (apiKey.isNotBlank() && detected.externalId != null && detected.mediaType in setOf(MediaType.VIDEO, MediaType.TRACK)) {
            val apiResult = runCatching {
                youTubeApi.getVideos(ids = detected.externalId, apiKey = apiKey)
            }.getOrNull()

            if (apiResult != null && apiResult.isSuccessful) {
                val video = apiResult.body()?.items?.firstOrNull()
                if (video != null) {
                    val snippet = video.snippet
                    val thumb = snippet?.thumbnails?.high?.url
                        ?: snippet?.thumbnails?.medium?.url
                        ?: snippet?.thumbnails?.defaultThumb?.url
                        ?: thumbnailFallback(detected.externalId)
                    return MetadataFetchResult.Success(
                        ProviderMetadata(
                            externalId = detected.externalId,
                            title = sanitizeDisplayText(snippet?.title).ifBlank { "YouTube Video" },
                            artist = sanitizeDisplayText(snippet?.channelTitle).ifBlank { "YouTube" },
                            artworkUrl = thumb,
                            durationMs = parseIsoDurationMs(video.contentDetails?.duration),
                            description = snippet?.description?.take(280),
                            canonicalUrl = canonicalUrl
                        )
                    )
                }
            }
        }

        // 2. Public oEmbed endpoint (no API key required!)
        val oEmbedUrl = "https://www.youtube.com/oembed?format=json&url=${URLEncoder.encode(canonicalUrl, "UTF-8")}"
        return try {
            val response = oEmbedApi.fetchOEmbed(oEmbedUrl)
            when {
                response.isSuccessful && response.body() != null -> {
                    val dto = response.body()!!
                    val fallbackId = detected.externalId ?: canonicalUrl.hashCode().toUInt().toString(16)
                    MetadataFetchResult.Success(
                        ProviderMetadata(
                            externalId = fallbackId,
                            title = sanitizeDisplayText(dto.title).ifBlank { "YouTube ${detected.mediaType.displayName}" },
                            artist = sanitizeDisplayText(dto.authorName).ifBlank { "YouTube" },
                            artworkUrl = dto.thumbnailUrl ?: thumbnailFallback(detected.externalId),
                            canonicalUrl = canonicalUrl
                        )
                    )
                }
                response.code() in listOf(401, 403, 404) -> {
                    // For channels/playlists without oEmbed, return a graceful limited preview if ID is valid
                    if (detected.mediaType == MediaType.ARTIST && detected.externalId != null) {
                        MetadataFetchResult.Success(
                            ProviderMetadata(
                                externalId = detected.externalId,
                                title = detected.externalId,
                                artist = "YouTube Channel",
                                artworkUrl = null,
                                canonicalUrl = canonicalUrl
                            )
                        )
                    } else {
                        MetadataFetchResult.Error(
                            ResolutionError.PrivateOrUnavailable("This YouTube item may be private, deleted, or embed-restricted."),
                            retryable = false
                        )
                    }
                }
                response.code() == 429 -> MetadataFetchResult.Error(ResolutionError.RateLimited, retryable = true)
                else -> MetadataFetchResult.Error(ResolutionError.ProviderUnavailable(ProviderType.YOUTUBE), retryable = true)
            }
        } catch (ex: IOException) {
            MetadataFetchResult.Error(ResolutionError.NetworkError(ex.message), retryable = true)
        }
    }

    override fun getCapabilities(media: MediaItem): PlaybackCapabilities =
        PlaybackCapabilities.externalOnly(
            provider = ProviderType.YOUTUBE,
            url = media.sourceUrl,
            summary = "Opens in the official YouTube app or browser."
        )

    suspend fun search(query: String, maxResults: Int = 15): Result<List<MediaItem>> {
        val apiKey = credentials.getYouTubeApiKey()
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Add a YouTube Data API v3 key in Settings or local.properties to search YouTube."))
        }
        return runCatching {
            val response = youTubeApi.search(
                query = query,
                maxResults = maxResults,
                apiKey = apiKey
            )
            if (!response.isSuccessful) {
                val msg = when (response.code()) {
                    403 -> "YouTube API quota exceeded or key restricted."
                    400 -> "Invalid YouTube API key."
                    else -> "YouTube search failed (HTTP ${response.code()})."
                }
                throw IllegalStateException(msg)
            }
            response.body()?.items.orEmpty().mapNotNull { item ->
                val id = item.id ?: return@mapNotNull null
                val snippet = item.snippet ?: return@mapNotNull null
                val (mediaType, externalId, url) = when {
                    !id.videoId.isNullOrBlank() -> Triple(MediaType.VIDEO, id.videoId, "https://www.youtube.com/watch?v=${id.videoId}")
                    !id.playlistId.isNullOrBlank() -> Triple(MediaType.PLAYLIST, id.playlistId, "https://www.youtube.com/playlist?list=${id.playlistId}")
                    !id.channelId.isNullOrBlank() -> Triple(MediaType.ARTIST, id.channelId, "https://www.youtube.com/channel/${id.channelId}")
                    else -> return@mapNotNull null
                }
                val thumb = snippet.thumbnails?.high?.url
                    ?: snippet.thumbnails?.medium?.url
                    ?: snippet.thumbnails?.defaultThumb?.url
                MediaItem(
                    id = "youtube:${mediaType.name.lowercase()}:$externalId",
                    provider = ProviderType.YOUTUBE,
                    externalId = externalId,
                    mediaType = mediaType,
                    title = sanitizeDisplayText(snippet.title),
                    artist = sanitizeDisplayText(snippet.channelTitle).ifBlank { "YouTube" },
                    artworkUrl = thumb,
                    sourceUrl = url,
                    description = snippet.description?.take(200),
                    capabilities = PlaybackCapabilities.externalOnly(ProviderType.YOUTUBE, url)
                )
            }
        }
    }

    suspend fun fetchTrendingMusic(maxResults: Int = 12): Result<List<MediaItem>> {
        val apiKey = credentials.getYouTubeApiKey()
        if (apiKey.isBlank()) {
            return Result.success(emptyList())
        }
        return runCatching {
            val response = youTubeApi.getVideos(
                chart = "mostPopular",
                videoCategoryId = "10", // Official YouTube Music category
                maxResults = maxResults,
                apiKey = apiKey
            )
            if (!response.isSuccessful) {
                throw IllegalStateException("Could not load YouTube trending music (HTTP ${response.code()}).")
            }
            response.body()?.items.orEmpty().mapNotNull { item ->
                val videoId = item.id ?: return@mapNotNull null
                val snippet = item.snippet ?: return@mapNotNull null
                val url = "https://www.youtube.com/watch?v=$videoId"
                val thumb = snippet.thumbnails?.high?.url
                    ?: snippet.thumbnails?.medium?.url
                    ?: snippet.thumbnails?.defaultThumb?.url
                MediaItem(
                    id = "youtube:video:$videoId",
                    provider = ProviderType.YOUTUBE,
                    externalId = videoId,
                    mediaType = MediaType.VIDEO,
                    title = sanitizeDisplayText(snippet.title),
                    artist = sanitizeDisplayText(snippet.channelTitle).ifBlank { "YouTube" },
                    artworkUrl = thumb,
                    durationMs = parseIsoDurationMs(item.contentDetails?.duration),
                    sourceUrl = url,
                    capabilities = PlaybackCapabilities.externalOnly(ProviderType.YOUTUBE, url)
                )
            }
        }
    }

    private fun buildCanonicalUrl(type: MediaType, id: String?, fallback: String): String = when {
        id == null -> fallback
        type == MediaType.VIDEO || type == MediaType.TRACK -> "https://www.youtube.com/watch?v=$id"
        type == MediaType.PLAYLIST -> "https://www.youtube.com/playlist?list=$id"
        type == MediaType.ARTIST && id.startsWith("@") -> "https://www.youtube.com/$id"
        type == MediaType.ARTIST -> "https://www.youtube.com/channel/$id"
        else -> fallback
    }

    private fun thumbnailFallback(videoId: String?): String? =
        if (videoId != null && videoId.length == 11) "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" else null

    private fun parseIsoDurationMs(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        val regex = Regex("^PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?$")
        val match = regex.matchEntire(iso) ?: return 0L
        val hours = match.groupValues[1].toLongOrNull() ?: 0L
        val minutes = match.groupValues[2].toLongOrNull() ?: 0L
        val seconds = match.groupValues[3].toLongOrNull() ?: 0L
        return ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L
    }
}
