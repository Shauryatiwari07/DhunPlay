package com.dhunplay.app.providers

import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.ProviderType

data class DetectedMediaInfo(
    val provider: ProviderType,
    val mediaType: MediaType,
    val externalId: String?,
    val isMusicSubtype: Boolean = false
)

object MediaTypeDetector {

    private val SPOTIFY_ID_REGEX = Regex("^[A-Za-z0-9]{10,32}$")
    private val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

    fun detect(url: ValidatedUrl): DetectedMediaInfo {
        return when (url.provider) {
            ProviderType.YOUTUBE -> detectYouTube(url)
            ProviderType.SPOTIFY -> detectSpotify(url)
            ProviderType.SOUNDCLOUD -> detectSoundCloud(url)
            ProviderType.LOCAL -> DetectedMediaInfo(
                provider = ProviderType.LOCAL,
                mediaType = MediaType.TRACK,
                externalId = url.normalized.hashCode().toUInt().toString(16)
            )
            ProviderType.UNKNOWN -> DetectedMediaInfo(
                provider = ProviderType.UNKNOWN,
                mediaType = MediaType.UNKNOWN,
                externalId = null
            )
        }
    }

    private fun detectYouTube(url: ValidatedUrl): DetectedMediaInfo {
        val segments = url.path.split('/').filter { it.isNotBlank() }
        val params = UrlValidator.parseQueryParams(url.query)
        val isMusic = url.host == "music.youtube.com"

        // youtu.be/<id>
        if (url.host == "youtu.be" || url.host == "www.youtu.be") {
            val id = segments.firstOrNull()?.takeIf { YOUTUBE_ID_REGEX.matches(it) }
            return DetectedMediaInfo(
                provider = ProviderType.YOUTUBE,
                mediaType = if (isMusic) MediaType.TRACK else MediaType.VIDEO,
                externalId = id,
                isMusicSubtype = isMusic
            )
        }

        // /playlist?list=...
        if (segments.firstOrNull() == "playlist") {
            val listId = params["list"]?.takeIf { it.isNotBlank() }
            return DetectedMediaInfo(
                provider = ProviderType.YOUTUBE,
                mediaType = MediaType.PLAYLIST,
                externalId = listId,
                isMusicSubtype = isMusic
            )
        }

        // /watch?v=... (with optional list=)
        if (segments.firstOrNull() == "watch") {
            val videoId = params["v"]?.takeIf { YOUTUBE_ID_REGEX.matches(it) }
            if (videoId != null) {
                return DetectedMediaInfo(
                    provider = ProviderType.YOUTUBE,
                    mediaType = if (isMusic) MediaType.TRACK else MediaType.VIDEO,
                    externalId = videoId,
                    isMusicSubtype = isMusic
                )
            }
            val listId = params["list"]?.takeIf { it.isNotBlank() }
            if (listId != null) {
                return DetectedMediaInfo(
                    provider = ProviderType.YOUTUBE,
                    mediaType = MediaType.PLAYLIST,
                    externalId = listId,
                    isMusicSubtype = isMusic
                )
            }
        }

        // /shorts/<id>, /live/<id>, /embed/<id>
        if (segments.size >= 2 && segments[0] in setOf("shorts", "live", "embed")) {
            val id = segments[1].takeIf { YOUTUBE_ID_REGEX.matches(it) }
            return DetectedMediaInfo(
                provider = ProviderType.YOUTUBE,
                mediaType = MediaType.VIDEO,
                externalId = id,
                isMusicSubtype = false
            )
        }

        // /browse/<id> on YouTube Music (album or playlist)
        if (isMusic && segments.size >= 2 && segments[0] == "browse") {
            val browseId = segments[1]
            val type = if (browseId.startsWith("MPRE")) MediaType.ALBUM else MediaType.PLAYLIST
            return DetectedMediaInfo(
                provider = ProviderType.YOUTUBE,
                mediaType = type,
                externalId = browseId,
                isMusicSubtype = true
            )
        }

        // /channel/<id> or /@handle or /c/<name>
        if (segments.isNotEmpty() && (segments[0].startsWith("@") || segments[0] in setOf("channel", "c", "user"))) {
            val id = if (segments[0].startsWith("@")) segments[0] else segments.getOrNull(1)
            return DetectedMediaInfo(
                provider = ProviderType.YOUTUBE,
                mediaType = MediaType.ARTIST,
                externalId = id,
                isMusicSubtype = isMusic
            )
        }

        return DetectedMediaInfo(
            provider = ProviderType.YOUTUBE,
            mediaType = MediaType.UNKNOWN,
            externalId = null,
            isMusicSubtype = isMusic
        )
    }

    private fun detectSpotify(url: ValidatedUrl): DetectedMediaInfo {
        var segments = url.path.split('/').filter { it.isNotBlank() }
        // Strip optional locale prefix like /intl-en/track/...
        if (segments.isNotEmpty() && segments[0].startsWith("intl-")) {
            segments = segments.drop(1)
        }
        // Strip optional /embed prefix
        if (segments.isNotEmpty() && segments[0] == "embed") {
            segments = segments.drop(1)
        }

        if (segments.size < 2) {
            return DetectedMediaInfo(ProviderType.SPOTIFY, MediaType.UNKNOWN, null)
        }

        val kind = segments[0].lowercase()
        val id = segments[1].takeIf { SPOTIFY_ID_REGEX.matches(it) }
        val mediaType = when (kind) {
            "track" -> MediaType.TRACK
            "album" -> MediaType.ALBUM
            "playlist" -> MediaType.PLAYLIST
            "artist" -> MediaType.ARTIST
            "show" -> MediaType.PODCAST
            "episode" -> MediaType.EPISODE
            else -> MediaType.UNKNOWN
        }
        return DetectedMediaInfo(
            provider = ProviderType.SPOTIFY,
            mediaType = mediaType,
            externalId = id
        )
    }

    private fun detectSoundCloud(url: ValidatedUrl): DetectedMediaInfo {
        val segments = url.path.split('/').filter { it.isNotBlank() }
        if (url.host == "on.soundcloud.com") {
            return DetectedMediaInfo(
                provider = ProviderType.SOUNDCLOUD,
                mediaType = MediaType.UNKNOWN,
                externalId = segments.firstOrNull()
            )
        }

        val reserved = setOf("discover", "stream", "feed", "search", "upload", "you", "settings", "charts", "pages")
        if (segments.isEmpty() || segments[0].lowercase() in reserved) {
            return DetectedMediaInfo(ProviderType.SOUNDCLOUD, MediaType.UNKNOWN, null)
        }

        return when {
            segments.size >= 3 && segments[1].equals("sets", ignoreCase = true) -> DetectedMediaInfo(
                provider = ProviderType.SOUNDCLOUD,
                mediaType = MediaType.PLAYLIST,
                externalId = "${segments[0]}/sets/${segments[2]}"
            )
            segments.size >= 2 && segments[1].lowercase() !in setOf("likes", "reposts", "followers", "following", "tracks", "albums") -> DetectedMediaInfo(
                provider = ProviderType.SOUNDCLOUD,
                mediaType = MediaType.TRACK,
                externalId = "${segments[0]}/${segments[1]}"
            )
            segments.size == 1 -> DetectedMediaInfo(
                provider = ProviderType.SOUNDCLOUD,
                mediaType = MediaType.ARTIST,
                externalId = segments[0]
            )
            else -> DetectedMediaInfo(
                provider = ProviderType.SOUNDCLOUD,
                mediaType = MediaType.UNKNOWN,
                externalId = segments.joinToString("/")
            )
        }
    }
}
