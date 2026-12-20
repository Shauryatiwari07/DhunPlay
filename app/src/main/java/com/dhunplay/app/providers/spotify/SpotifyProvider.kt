package com.dhunplay.app.providers.spotify

import com.dhunplay.app.core.common.sanitizeDisplayText
import com.dhunplay.app.core.network.InMemoryCache
import com.dhunplay.app.data.remote.OEmbedApiService
import com.dhunplay.app.data.remote.SpotifyWebApiService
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
import com.dhunplay.app.providers.ProviderMetadata
import com.dhunplay.app.providers.UrlValidationResult
import com.dhunplay.app.providers.UrlValidator
import java.io.IOException
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpotifyProvider @Inject constructor(
    private val oEmbedApi: OEmbedApiService,
    private val webApi: SpotifyWebApiService,
    private val authManager: SpotifyAuthManager
) : MediaProvider {

    override val type: ProviderType = ProviderType.SPOTIFY

    private val pagedCache = InMemoryCache<String, PagedMediaResult>(defaultTtlMs = 5 * 60 * 1000L)
    private val metadataCache = InMemoryCache<String, ProviderMetadata>(defaultTtlMs = 10 * 60 * 1000L)

    override fun canHandle(url: String): Boolean {
        val result = UrlValidator.validate(url)
        return result is UrlValidationResult.Valid && result.url.provider == ProviderType.SPOTIFY
    }

    override suspend fun resolve(url: String): MediaResult {
        val validation = UrlValidator.validate(url)
        val validated = (validation as? UrlValidationResult.Valid)?.url
            ?: return MediaResult.Unsupported(url, ProviderType.SPOTIFY, ResolutionError.InvalidUrl)

        val detected = MediaTypeDetector.detect(validated)
        if (detected.mediaType == MediaType.UNKNOWN || detected.externalId == null) {
            return MediaResult.Unsupported(
                url = validated.normalized,
                provider = ProviderType.SPOTIFY,
                error = ResolutionError.UnsupportedMedia("Paste a Spotify track, album, playlist, artist, show, or episode link.")
            )
        }

        val metadataResult = getMetadata(validated.normalized)
        val metadata = when (metadataResult) {
            is MetadataFetchResult.Success -> metadataResult.metadata
            is MetadataFetchResult.Error -> {
                return if (metadataResult.error is ResolutionError.PrivateOrUnavailable) {
                    MediaResult.Unavailable(validated.normalized, ProviderType.SPOTIFY, metadataResult.error)
                } else {
                    MediaResult.Failed(validated.normalized, ProviderType.SPOTIFY, metadataResult.error, metadataResult.retryable)
                }
            }
        }

        val item = MediaItem(
            id = "spotify:${detected.mediaType.name.lowercase()}:${metadata.externalId}",
            provider = ProviderType.SPOTIFY,
            externalId = metadata.externalId,
            mediaType = detected.mediaType,
            title = metadata.title,
            artist = metadata.artist,
            album = metadata.album,
            artworkUrl = metadata.artworkUrl,
            durationMs = metadata.durationMs,
            sourceUrl = metadata.canonicalUrl,
            playbackUri = null, // Never extract protected Spotify audio
            description = metadata.description,
            capabilities = PlaybackCapabilities.externalOnly(
                provider = ProviderType.SPOTIFY,
                url = metadata.canonicalUrl,
                summary = "Plays through the official Spotify app. Full track selection requires Spotify Premium eligibility."
            )
        )

        return MediaResult.ExternalOnly(
            media = item,
            reason = if (authManager.hasValidSession()) {
                "Tap Play through Spotify to launch this item in the official Spotify app."
            } else {
                "Preview loaded via Spotify oEmbed. Tap Play through Spotify or sign in via Settings for library & discovery."
            }
        )
    }

    override suspend fun getMetadata(url: String): MetadataFetchResult {
        val validation = UrlValidator.validate(url)
        val validated = (validation as? UrlValidationResult.Valid)?.url
            ?: return MetadataFetchResult.Error(ResolutionError.InvalidUrl, retryable = false)

        val detected = MediaTypeDetector.detect(validated)
        val canonicalUrl = buildCanonicalUrl(detected.mediaType, detected.externalId, validated.normalized)

        metadataCache.get(canonicalUrl)?.let { return MetadataFetchResult.Success(it) }

        // 1. Authenticated Spotify Web API when connected
        val token = authManager.getValidAccessToken()
        if (!token.isNullOrBlank() && detected.externalId != null) {
            val apiMeta = fetchFromWebApi(token, detected.mediaType, detected.externalId, canonicalUrl)
            if (apiMeta != null) {
                metadataCache.put(canonicalUrl, apiMeta)
                return MetadataFetchResult.Success(apiMeta)
            }
        }

        // 2. Public Spotify oEmbed endpoint (no OAuth token needed)
        val oEmbedUrl = "https://open.spotify.com/oembed?url=${URLEncoder.encode(canonicalUrl, "UTF-8")}"
        return try {
            val response = oEmbedApi.fetchOEmbed(oEmbedUrl)
            when {
                response.isSuccessful && response.body() != null -> {
                    val dto = response.body()!!
                    val fallbackId = detected.externalId ?: canonicalUrl.hashCode().toUInt().toString(16)
                    val title = sanitizeDisplayText(dto.title).ifBlank { "Spotify ${detected.mediaType.displayName}" }
                    val artist = sanitizeDisplayText(dto.authorName).ifBlank { "Spotify ${detected.mediaType.displayName}" }
                    val meta = ProviderMetadata(
                        externalId = fallbackId,
                        title = title,
                        artist = artist,
                        artworkUrl = dto.thumbnailUrl,
                        canonicalUrl = canonicalUrl
                    )
                    metadataCache.put(canonicalUrl, meta)
                    MetadataFetchResult.Success(meta)
                }
                response.code() in listOf(400, 404) -> MetadataFetchResult.Error(
                    ResolutionError.PrivateOrUnavailable("This Spotify link may be private, deleted, or unavailable."),
                    retryable = false
                )
                response.code() == 429 -> MetadataFetchResult.Error(ResolutionError.RateLimited, retryable = true)
                else -> MetadataFetchResult.Error(ResolutionError.ProviderUnavailable(ProviderType.SPOTIFY), retryable = true)
            }
        } catch (ex: IOException) {
            MetadataFetchResult.Error(ResolutionError.NetworkError(ex.message), retryable = true)
        }
    }

    override fun getCapabilities(media: MediaItem): PlaybackCapabilities =
        PlaybackCapabilities.externalOnly(
            provider = ProviderType.SPOTIFY,
            url = media.sourceUrl,
            summary = "Plays through the official Spotify app."
        )

    suspend fun search(query: String, limit: Int = 12): Result<List<MediaItem>> =
        searchPaged(query = query, limit = limit).map { it.items }

    suspend fun searchPaged(
        query: String,
        offset: Int = 0,
        limit: Int = 12
    ): Result<PagedMediaResult> {
        val token = authManager.getValidAccessToken()
            ?: return Result.failure(IllegalStateException("Connect your Spotify account in Settings to search Spotify."))

        val cacheKey = "sp_search:${query.lowercase().trim()}:$offset:$limit"
        pagedCache.get(cacheKey)?.let { return Result.success(it.copy(fromCache = true)) }

        return runCatching {
            val response = webApi.search(bearer = "Bearer $token", query = query, limit = limit, offset = offset)
            if (!response.isSuccessful) {
                if (response.code() == 401) authManager.disconnect()
                throw IllegalStateException("Spotify search failed (HTTP ${response.code()}).")
            }
            val body = response.body() ?: return@runCatching PagedMediaResult(emptyList())
            val results = mutableListOf<MediaItem>()

            body.tracks?.items.orEmpty().filterNotNull().forEach { t ->
                val id = t.id ?: return@forEach
                val url = t.externalUrls?.spotify ?: "https://open.spotify.com/track/$id"
                results += MediaItem(
                    id = "spotify:track:$id",
                    provider = ProviderType.SPOTIFY,
                    externalId = id,
                    mediaType = MediaType.TRACK,
                    title = sanitizeDisplayText(t.name),
                    artist = t.artists.mapNotNull { it.name }.joinToString(", ").ifBlank { "Spotify" },
                    album = t.album?.name,
                    artworkUrl = t.album?.images?.firstOrNull()?.url,
                    durationMs = t.durationMs,
                    sourceUrl = url,
                    capabilities = PlaybackCapabilities.externalOnly(ProviderType.SPOTIFY, url)
                )
            }
            body.albums?.items.orEmpty().filterNotNull().forEach { a ->
                val id = a.id ?: return@forEach
                val url = a.externalUrls?.spotify ?: "https://open.spotify.com/album/$id"
                results += MediaItem(
                    id = "spotify:album:$id",
                    provider = ProviderType.SPOTIFY,
                    externalId = id,
                    mediaType = MediaType.ALBUM,
                    title = sanitizeDisplayText(a.name),
                    artist = a.artists.mapNotNull { it.name }.joinToString(", ").ifBlank { "Spotify Album" },
                    artworkUrl = a.images.firstOrNull()?.url,
                    sourceUrl = url,
                    capabilities = PlaybackCapabilities.externalOnly(ProviderType.SPOTIFY, url)
                )
            }
            body.playlists?.items.orEmpty().filterNotNull().forEach { p ->
                val id = p.id ?: return@forEach
                val url = p.externalUrls?.spotify ?: "https://open.spotify.com/playlist/$id"
                results += MediaItem(
                    id = "spotify:playlist:$id",
                    provider = ProviderType.SPOTIFY,
                    externalId = id,
                    mediaType = MediaType.PLAYLIST,
                    title = sanitizeDisplayText(p.name),
                    artist = p.owner?.displayName ?: "Spotify Playlist",
                    artworkUrl = p.images.firstOrNull()?.url,
                    sourceUrl = url,
                    description = p.description,
                    capabilities = PlaybackCapabilities.externalOnly(ProviderType.SPOTIFY, url)
                )
            }
            body.artists?.items.orEmpty().filterNotNull().forEach { ar ->
                val id = ar.id ?: return@forEach
                val url = ar.externalUrls?.spotify ?: "https://open.spotify.com/artist/$id"
                results += MediaItem(
                    id = "spotify:artist:$id",
                    provider = ProviderType.SPOTIFY,
                    externalId = id,
                    mediaType = MediaType.ARTIST,
                    title = sanitizeDisplayText(ar.name),
                    artist = "Artist",
                    artworkUrl = ar.images.firstOrNull()?.url,
                    sourceUrl = url,
                    capabilities = PlaybackCapabilities.externalOnly(ProviderType.SPOTIFY, url)
                )
            }

            val hasMore = !body.tracks?.next.isNullOrBlank() || !body.albums?.next.isNullOrBlank()
            val paged = PagedMediaResult(
                items = results,
                nextPageToken = if (hasMore) (offset + limit).toString() else null,
                hasMore = hasMore
            )
            pagedCache.put(cacheKey, paged)
            paged
        }
    }

    suspend fun getUserPlaylists(): Result<List<MediaItem>> =
        getUserPlaylistsPaged().map { it.items }

    suspend fun getUserPlaylistsPaged(offset: Int = 0, limit: Int = 20): Result<PagedMediaResult> {
        val token = authManager.getValidAccessToken()
            ?: return Result.success(PagedMediaResult(emptyList()))
        val cacheKey = "sp_playlists:$offset:$limit"
        pagedCache.get(cacheKey)?.let { return Result.success(it.copy(fromCache = true)) }

        return runCatching {
            val response = webApi.getUserPlaylists("Bearer $token", limit = limit, offset = offset)
            if (!response.isSuccessful) {
                if (response.code() == 401) authManager.disconnect()
                throw IllegalStateException("Could not load Spotify playlists (HTTP ${response.code()}).")
            }
            val body = response.body()
            val items = body?.items.orEmpty().filterNotNull().mapNotNull { p ->
                val id = p.id ?: return@mapNotNull null
                val url = p.externalUrls?.spotify ?: "https://open.spotify.com/playlist/$id"
                MediaItem(
                    id = "spotify:playlist:$id",
                    provider = ProviderType.SPOTIFY,
                    externalId = id,
                    mediaType = MediaType.PLAYLIST,
                    title = sanitizeDisplayText(p.name),
                    artist = p.owner?.displayName ?: "Spotify Playlist",
                    artworkUrl = p.images.firstOrNull()?.url,
                    sourceUrl = url,
                    description = p.description,
                    capabilities = PlaybackCapabilities.externalOnly(ProviderType.SPOTIFY, url)
                )
            }
            val hasMore = !body?.next.isNullOrBlank()
            val paged = PagedMediaResult(
                items = items,
                nextPageToken = if (hasMore) (offset + limit).toString() else null,
                hasMore = hasMore
            )
            pagedCache.put(cacheKey, paged)
            paged
        }
    }

    suspend fun fetchNewReleases(
        country: String? = null,
        offset: Int = 0,
        limit: Int = 12
    ): Result<PagedMediaResult> {
        val token = authManager.getValidAccessToken()
            ?: return Result.success(PagedMediaResult(emptyList()))
        val cacheKey = "sp_new:${country.orEmpty()}:$offset:$limit"
        pagedCache.get(cacheKey)?.let { return Result.success(it.copy(fromCache = true)) }

        return runCatching {
            val response = webApi.getNewReleases(
                bearer = "Bearer $token",
                country = country,
                limit = limit,
                offset = offset
            )
            if (!response.isSuccessful) {
                if (response.code() == 401) authManager.disconnect()
                throw IllegalStateException("Could not load Spotify new releases (HTTP ${response.code()}).")
            }
            val albums = response.body()?.albums
            val items = albums?.items.orEmpty().filterNotNull().mapNotNull { a ->
                val id = a.id ?: return@mapNotNull null
                val url = a.externalUrls?.spotify ?: "https://open.spotify.com/album/$id"
                MediaItem(
                    id = "spotify:album:$id",
                    provider = ProviderType.SPOTIFY,
                    externalId = id,
                    mediaType = MediaType.ALBUM,
                    title = sanitizeDisplayText(a.name),
                    artist = a.artists.mapNotNull { it.name }.joinToString(", ").ifBlank { "Spotify Release" },
                    artworkUrl = a.images.firstOrNull()?.url,
                    sourceUrl = url,
                    capabilities = PlaybackCapabilities.externalOnly(ProviderType.SPOTIFY, url)
                )
            }
            val hasMore = !albums?.next.isNullOrBlank()
            val paged = PagedMediaResult(
                items = items,
                nextPageToken = if (hasMore) (offset + limit).toString() else null,
                hasMore = hasMore
            )
            pagedCache.put(cacheKey, paged)
            paged
        }
    }

    fun clearCache() {
        pagedCache.clear()
        metadataCache.clear()
    }

    private suspend fun fetchFromWebApi(
        token: String,
        mediaType: MediaType,
        id: String,
        canonicalUrl: String
    ): ProviderMetadata? {
        return runCatching {
            when (mediaType) {
                MediaType.TRACK -> {
                    val res = webApi.getTrack("Bearer $token", id)
                    val dto = if (res.isSuccessful) res.body() else null
                    dto?.let {
                        ProviderMetadata(
                            externalId = id,
                            title = sanitizeDisplayText(it.name),
                            artist = it.artists.mapNotNull { a -> a.name }.joinToString(", ").ifBlank { "Spotify" },
                            album = it.album?.name,
                            artworkUrl = it.album?.images?.firstOrNull()?.url,
                            durationMs = it.durationMs,
                            canonicalUrl = it.externalUrls?.spotify ?: canonicalUrl
                        )
                    }
                }
                MediaType.ALBUM -> {
                    val res = webApi.getAlbum("Bearer $token", id)
                    val dto = if (res.isSuccessful) res.body() else null
                    dto?.let {
                        ProviderMetadata(
                            externalId = id,
                            title = sanitizeDisplayText(it.name),
                            artist = it.artists.mapNotNull { a -> a.name }.joinToString(", ").ifBlank { "Spotify Album" },
                            artworkUrl = it.images.firstOrNull()?.url,
                            canonicalUrl = it.externalUrls?.spotify ?: canonicalUrl
                        )
                    }
                }
                MediaType.PLAYLIST -> {
                    val res = webApi.getPlaylist("Bearer $token", id)
                    val dto = if (res.isSuccessful) res.body() else null
                    dto?.let {
                        ProviderMetadata(
                            externalId = id,
                            title = sanitizeDisplayText(it.name),
                            artist = it.owner?.displayName ?: "Spotify Playlist",
                            artworkUrl = it.images.firstOrNull()?.url,
                            description = it.description,
                            canonicalUrl = it.externalUrls?.spotify ?: canonicalUrl
                        )
                    }
                }
                else -> null
            }
        }.getOrNull()
    }

    private fun buildCanonicalUrl(type: MediaType, id: String?, fallback: String): String {
        if (id == null) return fallback
        val segment = when (type) {
            MediaType.TRACK -> "track"
            MediaType.ALBUM -> "album"
            MediaType.PLAYLIST -> "playlist"
            MediaType.ARTIST -> "artist"
            MediaType.PODCAST -> "show"
            MediaType.EPISODE -> "episode"
            else -> return fallback
        }
        return "https://open.spotify.com/$segment/$id"
    }
}
