package com.dhunplay.app.providers.youtube

import com.dhunplay.app.core.common.sanitizeDisplayText
import com.dhunplay.app.core.network.InMemoryCache
import com.dhunplay.app.data.remote.OEmbedApiService
import com.dhunplay.app.data.remote.YouTubeApiService
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.PagedMediaResult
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
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class YouTubeProvider @Inject constructor(
    private val oEmbedApi: OEmbedApiService,
    private val youTubeApi: YouTubeApiService,
    private val credentials: ProviderCredentials
) : MediaProvider {

    override val type: ProviderType = ProviderType.YOUTUBE

    private val pagedCache = InMemoryCache<String, PagedMediaResult>(defaultTtlMs = 5 * 60 * 1000L)
    private val metadataCache = InMemoryCache<String, ProviderMetadata>(defaultTtlMs = 10 * 60 * 1000L)
    private val embeddableCache = InMemoryCache<String, Boolean>(defaultTtlMs = 10 * 60 * 1000L)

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

        val canEmbed = detected.mediaType in setOf(MediaType.VIDEO, MediaType.TRACK, MediaType.PLAYLIST) &&
            (embeddableCache.get(metadata.externalId) ?: true)

        val capabilities = if (canEmbed) {
            PlaybackCapabilities(
                canPlayNatively = false, // Plays via embedded YouTube IFrame Player, NOT Media3
                supportsBackgroundAudio = false,
                supportsQueue = false,
                supportsSeeking = true,
                requiresAuth = false,
                externalOpenUrl = metadata.canonicalUrl,
                externalPackageName = ProviderType.YOUTUBE.officialPackage,
                capabilitySummary = "Plays inside DhunPlay via the official YouTube IFrame Player. Open in YouTube is also available if embedding is blocked."
            )
        } else {
            PlaybackCapabilities.externalOnly(
                provider = ProviderType.YOUTUBE,
                url = metadata.canonicalUrl,
                summary = "This YouTube item cannot be embedded. Open it directly in the official YouTube app."
            )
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
            capabilities = capabilities
        )

        return if (canEmbed) {
            MediaResult.Playable(item)
        } else {
            MediaResult.ExternalOnly(
                media = item,
                reason = "This YouTube item requires the official YouTube app (embedding disabled or channel link)."
            )
        }
    }

    override suspend fun getMetadata(url: String): MetadataFetchResult {
        val validation = UrlValidator.validate(url)
        val validated = (validation as? UrlValidationResult.Valid)?.url
            ?: return MetadataFetchResult.Error(ResolutionError.InvalidUrl, retryable = false)

        val detected = MediaTypeDetector.detect(validated)
        val canonicalUrl = buildCanonicalUrl(detected.mediaType, detected.externalId, validated.normalized)

        metadataCache.get(canonicalUrl)?.let { return MetadataFetchResult.Success(it) }

        // 1. Try YouTube Data API v3 for richer video details + status.embeddable if configured
        val apiKey = credentials.getYouTubeApiKey()
        if (apiKey.isNotBlank() && detected.externalId != null && detected.mediaType in setOf(MediaType.VIDEO, MediaType.TRACK)) {
            val apiResult = runCatching {
                youTubeApi.getVideos(ids = detected.externalId, apiKey = apiKey)
            }.getOrNull()

            if (apiResult != null && apiResult.isSuccessful) {
                val video = apiResult.body()?.items?.firstOrNull()
                if (video != null) {
                    val isEmbeddable = video.status?.embeddable ?: true
                    embeddableCache.put(detected.externalId, isEmbeddable)
                    val snippet = video.snippet
                    val thumb = snippet?.thumbnails?.high?.url
                        ?: snippet?.thumbnails?.medium?.url
                        ?: snippet?.thumbnails?.defaultThumb?.url
                        ?: thumbnailFallback(detected.externalId)
                    val meta = ProviderMetadata(
                        externalId = detected.externalId,
                        title = sanitizeDisplayText(snippet?.title).ifBlank { "YouTube Video" },
                        artist = sanitizeDisplayText(snippet?.channelTitle).ifBlank { "YouTube" },
                        artworkUrl = thumb,
                        durationMs = parseIsoDurationMs(video.contentDetails?.duration),
                        description = snippet?.description?.take(280),
                        canonicalUrl = canonicalUrl
                    )
                    metadataCache.put(canonicalUrl, meta)
                    return MetadataFetchResult.Success(meta)
                }
            }
        }

        // 2. Public oEmbed endpoint (zero API key required!)
        val oEmbedUrl = "https://www.youtube.com/oembed?format=json&url=${URLEncoder.encode(canonicalUrl, "UTF-8")}"
        return try {
            val response = oEmbedApi.fetchOEmbed(oEmbedUrl)
            when {
                response.isSuccessful && response.body() != null -> {
                    val dto = response.body()!!
                    val fallbackId = detected.externalId ?: canonicalUrl.hashCode().toUInt().toString(16)
                    val meta = ProviderMetadata(
                        externalId = fallbackId,
                        title = sanitizeDisplayText(dto.title).ifBlank { "YouTube ${detected.mediaType.displayName}" },
                        artist = sanitizeDisplayText(dto.authorName).ifBlank { "YouTube" },
                        artworkUrl = dto.thumbnailUrl ?: thumbnailFallback(detected.externalId),
                        canonicalUrl = canonicalUrl
                    )
                    metadataCache.put(canonicalUrl, meta)
                    MetadataFetchResult.Success(meta)
                }
                response.code() in listOf(401, 403, 404) -> {
                    if (detected.mediaType == MediaType.ARTIST && detected.externalId != null) {
                        val meta = ProviderMetadata(
                            externalId = detected.externalId,
                            title = detected.externalId,
                            artist = "YouTube Channel",
                            artworkUrl = null,
                            canonicalUrl = canonicalUrl
                        )
                        metadataCache.put(canonicalUrl, meta)
                        MetadataFetchResult.Success(meta)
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

    override fun getCapabilities(media: MediaItem): PlaybackCapabilities = media.capabilities

    fun defaultRegionCode(): String =
        Locale.getDefault().country?.uppercase(Locale.US)?.takeIf { it.length == 2 } ?: "US"

    suspend fun search(query: String, maxResults: Int = 15): Result<List<MediaItem>> =
        searchPaged(query = query, maxResults = maxResults).map { it.items }

    suspend fun searchPaged(
        query: String,
        regionCode: String? = null,
        pageToken: String? = null,
        maxResults: Int = 15
    ): Result<PagedMediaResult> {
        val apiKey = credentials.getYouTubeApiKey()
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("YouTube Data API v3 is not configured in this build. Paste any YouTube link in Link Player to play inside DhunPlay."))
        }
        val region = regionCode ?: defaultRegionCode()
        val cacheKey = "search:$region:${query.lowercase().trim()}:${pageToken.orEmpty()}"
        pagedCache.get(cacheKey)?.let { return Result.success(it.copy(fromCache = true)) }

        return runCatching {
            val response = youTubeApi.search(
                query = query,
                maxResults = maxResults,
                regionCode = region,
                pageToken = pageToken,
                apiKey = apiKey
            )
            if (!response.isSuccessful) {
                throw IllegalStateException(mapHttpError(response.code(), "search"))
            }
            val body = response.body()
            val items = body?.items.orEmpty().mapNotNull { item ->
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
                val canEmbed = mediaType in setOf(MediaType.VIDEO, MediaType.PLAYLIST)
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
                    capabilities = if (canEmbed) {
                        PlaybackCapabilities(
                            canPlayNatively = false,
                            supportsBackgroundAudio = false,
                            supportsQueue = false,
                            supportsSeeking = true,
                            externalOpenUrl = url,
                            externalPackageName = ProviderType.YOUTUBE.officialPackage,
                            capabilitySummary = "Plays inside DhunPlay via official YouTube IFrame Player."
                        )
                    } else {
                        PlaybackCapabilities.externalOnly(ProviderType.YOUTUBE, url)
                    }
                )
            }
            val result = PagedMediaResult(
                items = items,
                nextPageToken = body?.nextPageToken
            )
            pagedCache.put(cacheKey, result)
            result
        }
    }

    suspend fun fetchTrendingMusic(maxResults: Int = 12): Result<List<MediaItem>> =
        fetchChartVideos(videoCategoryId = "10", maxResults = maxResults).map { it.items }

    suspend fun fetchPopularVideos(
        regionCode: String? = null,
        pageToken: String? = null,
        maxResults: Int = 12
    ): Result<PagedMediaResult> =
        fetchChartVideos(regionCode = regionCode, videoCategoryId = null, pageToken = pageToken, maxResults = maxResults)

    suspend fun fetchMusicVideos(
        regionCode: String? = null,
        pageToken: String? = null,
        maxResults: Int = 12
    ): Result<PagedMediaResult> =
        fetchChartVideos(regionCode = regionCode, videoCategoryId = "10", pageToken = pageToken, maxResults = maxResults)

    private suspend fun fetchChartVideos(
        regionCode: String? = null,
        videoCategoryId: String? = null,
        pageToken: String? = null,
        maxResults: Int = 12
    ): Result<PagedMediaResult> {
        val apiKey = credentials.getYouTubeApiKey()
        if (apiKey.isBlank()) {
            return Result.success(PagedMediaResult(emptyList()))
        }
        val region = regionCode ?: defaultRegionCode()
        val cacheKey = "chart:$region:${videoCategoryId ?: "all"}:${pageToken.orEmpty()}"
        pagedCache.get(cacheKey)?.let { return Result.success(it.copy(fromCache = true)) }

        return runCatching {
            val response = youTubeApi.getVideos(
                chart = "mostPopular",
                videoCategoryId = videoCategoryId,
                regionCode = region,
                pageToken = pageToken,
                maxResults = maxResults,
                apiKey = apiKey
            )
            if (!response.isSuccessful) {
                throw IllegalStateException(mapHttpError(response.code(), "discovery"))
            }
            val body = response.body()
            val items = body?.items.orEmpty().mapNotNull { item ->
                val videoId = item.id ?: return@mapNotNull null
                val snippet = item.snippet ?: return@mapNotNull null
                val isEmbeddable = item.status?.embeddable ?: true
                embeddableCache.put(videoId, isEmbeddable)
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
                    capabilities = if (isEmbeddable) {
                        PlaybackCapabilities(
                            canPlayNatively = false,
                            supportsBackgroundAudio = false,
                            supportsQueue = false,
                            supportsSeeking = true,
                            externalOpenUrl = url,
                            externalPackageName = ProviderType.YOUTUBE.officialPackage,
                            capabilitySummary = "Plays inside DhunPlay via official YouTube IFrame Player."
                        )
                    } else {
                        PlaybackCapabilities.externalOnly(
                            ProviderType.YOUTUBE,
                            url,
                            "Owner disabled embedding — open in YouTube."
                        )
                    }
                )
            }
            val result = PagedMediaResult(
                items = items,
                nextPageToken = body?.nextPageToken
            )
            pagedCache.put(cacheKey, result)
            result
        }
    }

    fun clearCache() {
        pagedCache.clear()
        metadataCache.clear()
        embeddableCache.clear()
    }

    private fun mapHttpError(code: Int, action: String): String = when (code) {
        400 -> "Invalid YouTube Data API configuration."
        403 -> "YouTube API quota exceeded or key restricted."
        429 -> "YouTube rate limit reached. Try again shortly."
        else -> "YouTube $action failed (HTTP $code)."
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

    internal fun parseIsoDurationMs(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        val regex = Regex("^PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?$")
        val match = regex.matchEntire(iso) ?: return 0L
        val hours = match.groupValues[1].toLongOrNull() ?: 0L
        val minutes = match.groupValues[2].toLongOrNull() ?: 0L
        val seconds = match.groupValues[3].toLongOrNull() ?: 0L
        return ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L
    }
}
