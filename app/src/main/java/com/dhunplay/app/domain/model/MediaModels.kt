package com.dhunplay.app.domain.model

enum class ProviderType(
    val displayName: String,
    val brandColorHex: Long,
    val officialPackage: String? = null
) {
    LOCAL(
        displayName = "Local Device",
        brandColorHex = 0xFFA78BFA,
        officialPackage = null
    ),
    YOUTUBE(
        displayName = "YouTube",
        brandColorHex = 0xFFFF4E45,
        officialPackage = "com.google.android.youtube"
    ),
    SPOTIFY(
        displayName = "Spotify",
        brandColorHex = 0xFF1ED760,
        officialPackage = "com.spotify.music"
    ),
    SOUNDCLOUD(
        displayName = "SoundCloud",
        brandColorHex = 0xFFFF7700,
        officialPackage = "com.soundcloud.android"
    ),
    UNKNOWN(
        displayName = "Unknown",
        brandColorHex = 0xFF9CA3AF,
        officialPackage = null
    );

    companion object {
        fun fromName(raw: String?): ProviderType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNKNOWN
    }
}

enum class MediaType(val displayName: String) {
    TRACK("Track"),
    VIDEO("Video"),
    ALBUM("Album"),
    PLAYLIST("Playlist"),
    ARTIST("Artist"),
    PODCAST("Podcast"),
    EPISODE("Episode"),
    UNKNOWN("Media");

    companion object {
        fun fromName(raw: String?): MediaType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNKNOWN
    }
}

data class PlaybackCapabilities(
    val canPlayNatively: Boolean,
    val supportsBackgroundAudio: Boolean,
    val supportsQueue: Boolean,
    val supportsSeeking: Boolean,
    val requiresAuth: Boolean = false,
    val externalOpenUrl: String? = null,
    val externalPackageName: String? = null,
    val capabilitySummary: String
) {
    companion object {
        val NATIVE_LOCAL = PlaybackCapabilities(
            canPlayNatively = true,
            supportsBackgroundAudio = true,
            supportsQueue = true,
            supportsSeeking = true,
            requiresAuth = false,
            capabilitySummary = "Native playback with background audio, notifications & lock-screen controls"
        )

        fun externalOnly(
            provider: ProviderType,
            url: String,
            summary: String = "Opens in the official ${provider.displayName} app or browser"
        ) = PlaybackCapabilities(
            canPlayNatively = false,
            supportsBackgroundAudio = false,
            supportsQueue = false,
            supportsSeeking = false,
            requiresAuth = false,
            externalOpenUrl = url,
            externalPackageName = provider.officialPackage,
            capabilitySummary = summary
        )
    }
}

data class MediaItem(
    val id: String,
    val provider: ProviderType,
    val externalId: String,
    val mediaType: MediaType,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val sourceUrl: String,
    val playbackUri: String? = null,
    val description: String? = null,
    val capabilities: PlaybackCapabilities,
    val addedAtMs: Long = System.currentTimeMillis()
)

sealed class ResolutionError(val userTitle: String, val userMessage: String) {
    data object InvalidUrl : ResolutionError(
        userTitle = "Invalid link",
        userMessage = "Enter a valid https:// media link or Spotify URI."
    )

    data object UnknownProvider : ResolutionError(
        userTitle = "Unsupported platform",
        userMessage = "DhunPlay currently supports YouTube, Spotify, SoundCloud, and local device audio."
    )

    data class UnsupportedMedia(val detail: String? = null) : ResolutionError(
        userTitle = "Unsupported media type",
        userMessage = detail ?: "This link format is not supported yet."
    )

    data class PrivateOrUnavailable(val detail: String? = null) : ResolutionError(
        userTitle = "Content unavailable",
        userMessage = detail ?: "This content may be private, deleted, or unavailable."
    )

    data class AuthRequired(val provider: ProviderType) : ResolutionError(
        userTitle = "Sign in required",
        userMessage = "Connect your ${provider.displayName} account in Settings to access this item."
    )

    data class RegionRestricted(val detail: String? = null) : ResolutionError(
        userTitle = "Region restricted",
        userMessage = detail ?: "This content is not available in your region."
    )

    data object RateLimited : ResolutionError(
        userTitle = "Rate limit reached",
        userMessage = "The provider temporarily limited requests. Try again shortly."
    )

    data class ProviderUnavailable(val provider: ProviderType) : ResolutionError(
        userTitle = "${provider.displayName} unavailable",
        userMessage = "The provider service is temporarily unreachable. Try again later."
    )

    data class NetworkError(val detail: String? = null) : ResolutionError(
        userTitle = "Network error",
        userMessage = detail ?: "Check your internet connection and try again."
    )

    data class PlaybackNotPermitted(val provider: ProviderType) : ResolutionError(
        userTitle = "External playback only",
        userMessage = "${provider.displayName} does not permit native background audio extraction. Open it in the official app."
    )

    data class Unknown(val detail: String) : ResolutionError(
        userTitle = "Unable to resolve link",
        userMessage = detail
    )
}

sealed class MediaResult {
    data class Playable(val media: MediaItem) : MediaResult()
    data class ExternalOnly(val media: MediaItem, val reason: String) : MediaResult()
    data class AuthenticationRequired(
        val provider: ProviderType,
        val media: MediaItem?,
        val reason: String
    ) : MediaResult()

    data class Unsupported(
        val url: String,
        val provider: ProviderType,
        val error: ResolutionError
    ) : MediaResult()

    data class Unavailable(
        val url: String,
        val provider: ProviderType,
        val error: ResolutionError
    ) : MediaResult()

    data class Failed(
        val url: String,
        val provider: ProviderType,
        val error: ResolutionError,
        val retryable: Boolean = true
    ) : MediaResult()
}
