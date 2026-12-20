package com.dhunplay.app.providers.spotify

import com.dhunplay.app.core.common.sanitizeDisplayText
import com.dhunplay.app.data.remote.OEmbedApiService
import com.dhunplay.app.data.remote.SpotifyWebApiService
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.domain.model.MediaType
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
                summary = "Opens directly in Spotify. Direct streaming requires Spotify App Remote / Premium eligibility."
            )
        )

        return if (!authManager.hasValidSession() && detected.mediaType == MediaType.PLAYLIST) {
            MediaResult.ExternalOnly(
                media = item,
                reason = "Preview loaded via Spotify oEmbed. Open in Spotify to play, or connect your account in Settings for library access."
            )
        } else {
            MediaResult.ExternalOnly(
                media = item,
                reason = "Spotify playback is handed off to the official Spotify app to respect licensing & account eligibility."
            )
        }
    }

    override suspend fun getMetadata(url: String): MetadataFetchResult {
        val validation = UrlValidator.validate(url)
        val validated = (validation as? UrlValidationResult.Valid)?.url
            ?: return MetadataFetchResult.Error(ResolutionError.InvalidUrl, retryable = false)

        val detected = MediaTypeDetector.detect(validated)
        val canonicalUrl = buildCanonicalUrl(detected.mediaType, detected.externalId, validated.normalized)

        // 1. Try authenticated Spotify Web API for full metadata when connected
        val token = authManager.getValidAccessToken()
        if (!token.isNullOrBlank() && detected.externalId != null) {
            val apiMeta = fetchFromWebApi(token, detected.mediaType, detected.externalId, canonicalUrl)
            if (apiMeta != null) return MetadataFetchResult.Success(apiMeta)
        }

        // 2. Public Spotify oEmbed endpoint (no OAuth token required!)
        val oEmbedUrl = "https://open.spotify.com/oembed?url=${URLEncoder.encode(canonicalUrl, "UTF-8")}"
        return try {
            val response = oEmbedApi.fetchOEmbed(oEmbedUrl)
            when {
                response.isSuccessful && response.body() != null -> {
                    val dto = response.body()!!
                    val fallbackId = detected.externalId ?: canonicalUrl.hashCode().toUInt().toString(16)
                    val title = sanitizeDisplayText(dto.title).ifBlank { "Spotify ${detected.mediaType.displayName}" }
                    val artist = sanitizeDisplayText(dto.authorName)
                        .ifBlank { "Spotify ${detected.mediaType.displayName}" }
                    MetadataFetchResult.Success(
                        ProviderMetadata(
                            externalId = fallbackId,
                            title = title,
                            artist = artist,
                            artworkUrl = dto.thumbnailUrl,
                            canonicalUrl = canonicalUrl
                        )
                    )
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
            summary = "Opens in the official Spotify app or web player."
        )

    suspend fun search(query: String, limit: Int = 12): Result<List<MediaItem>> {
        val token = authManager.getValidAccessToken()
            ?: return Result.failure(IllegalStateException("Connect your Spotify account in Settings or Spotify Hub to search."))

        return runCatching {
            val response = webApi.search(bearer = "Bearer $token", query = query, limit = limit)
            if (!response.isSuccessful) {
                if (response.code() == 401) authManager.disconnect()
                throw IllegalStateException("Spotify search failed (HTTP ${response.code()}).")
            }
            val body = response.body() ?: return@runCatching emptyList()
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

            results
        }
    }

    suspend fun getUserPlaylists(): Result<List<MediaItem>> {
        val token = authManager.getValidAccessToken()
            ?: return Result.success(emptyList())
        return runCatching {
            val response = webApi.getUserPlaylists("Bearer $token")
            if (!response.isSuccessful) {
                if (response.code() == 401) authManager.disconnect()
                throw IllegalStateException("Could not load Spotify playlists (HTTP ${response.code()}).")
            }
            response.body()?.items.orEmpty().filterNotNull().mapNotNull { p ->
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
        }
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
