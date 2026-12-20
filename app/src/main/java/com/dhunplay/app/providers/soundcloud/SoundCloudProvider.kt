package com.dhunplay.app.providers.soundcloud

import com.dhunplay.app.core.common.sanitizeDisplayText
import com.dhunplay.app.data.remote.OEmbedApiService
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
class SoundCloudProvider @Inject constructor(
    private val oEmbedApi: OEmbedApiService
) : MediaProvider {

    override val type: ProviderType = ProviderType.SOUNDCLOUD

    override fun canHandle(url: String): Boolean {
        val result = UrlValidator.validate(url)
        return result is UrlValidationResult.Valid && result.url.provider == ProviderType.SOUNDCLOUD
    }

    override suspend fun resolve(url: String): MediaResult {
        val validation = UrlValidator.validate(url)
        val validated = (validation as? UrlValidationResult.Valid)?.url
            ?: return MediaResult.Unsupported(url, ProviderType.SOUNDCLOUD, ResolutionError.InvalidUrl)

        val detected = MediaTypeDetector.detect(validated)
        if (detected.externalId == null) {
            return MediaResult.Unsupported(
                url = validated.normalized,
                provider = ProviderType.SOUNDCLOUD,
                error = ResolutionError.UnsupportedMedia("Paste a SoundCloud track, playlist/set, or artist link.")
            )
        }

        val metadataResult = getMetadata(validated.normalized)
        val metadata = when (metadataResult) {
            is MetadataFetchResult.Success -> metadataResult.metadata
            is MetadataFetchResult.Error -> {
                return if (metadataResult.error is ResolutionError.PrivateOrUnavailable) {
                    MediaResult.Unavailable(validated.normalized, ProviderType.SOUNDCLOUD, metadataResult.error)
                } else {
                    MediaResult.Failed(validated.normalized, ProviderType.SOUNDCLOUD, metadataResult.error, metadataResult.retryable)
                }
            }
        }

        val mediaType = if (detected.mediaType == MediaType.UNKNOWN) MediaType.TRACK else detected.mediaType
        val item = MediaItem(
            id = "soundcloud:${mediaType.name.lowercase()}:${metadata.externalId}",
            provider = ProviderType.SOUNDCLOUD,
            externalId = metadata.externalId,
            mediaType = mediaType,
            title = metadata.title,
            artist = metadata.artist,
            artworkUrl = metadata.artworkUrl,
            sourceUrl = metadata.canonicalUrl,
            playbackUri = null,
            description = metadata.description,
            capabilities = PlaybackCapabilities.externalOnly(
                provider = ProviderType.SOUNDCLOUD,
                url = metadata.canonicalUrl,
                summary = "Preview fetched via SoundCloud oEmbed. Playback opens in SoundCloud."
            )
        )

        return MediaResult.ExternalOnly(
            media = item,
            reason = "SoundCloud direct streaming requires an authorized partner API client. Open in SoundCloud to listen."
        )
    }

    override suspend fun getMetadata(url: String): MetadataFetchResult {
        val validation = UrlValidator.validate(url)
        val validated = (validation as? UrlValidationResult.Valid)?.url
            ?: return MetadataFetchResult.Error(ResolutionError.InvalidUrl, retryable = false)

        val detected = MediaTypeDetector.detect(validated)
        val oEmbedUrl = "https://soundcloud.com/oembed?format=json&url=${URLEncoder.encode(validated.normalized, "UTF-8")}"

        return try {
            val response = oEmbedApi.fetchOEmbed(oEmbedUrl)
            when {
                response.isSuccessful && response.body() != null -> {
                    val dto = response.body()!!
                    val fallbackId = detected.externalId ?: validated.normalized.hashCode().toUInt().toString(16)
                    MetadataFetchResult.Success(
                        ProviderMetadata(
                            externalId = fallbackId,
                            title = sanitizeDisplayText(dto.title).ifBlank { "SoundCloud Track" },
                            artist = sanitizeDisplayText(dto.authorName).ifBlank { "SoundCloud" },
                            artworkUrl = dto.thumbnailUrl,
                            description = dto.description?.take(240),
                            canonicalUrl = validated.normalized
                        )
                    )
                }
                response.code() in listOf(401, 403, 404) -> MetadataFetchResult.Error(
                    ResolutionError.PrivateOrUnavailable("This SoundCloud item may be private, deleted, or unavailable."),
                    retryable = false
                )
                response.code() == 429 -> MetadataFetchResult.Error(ResolutionError.RateLimited, retryable = true)
                else -> MetadataFetchResult.Error(ResolutionError.ProviderUnavailable(ProviderType.SOUNDCLOUD), retryable = true)
            }
        } catch (ex: IOException) {
            MetadataFetchResult.Error(ResolutionError.NetworkError(ex.message), retryable = true)
        }
    }

    override fun getCapabilities(media: MediaItem): PlaybackCapabilities =
        PlaybackCapabilities.externalOnly(
            provider = ProviderType.SOUNDCLOUD,
            url = media.sourceUrl
        )
}
