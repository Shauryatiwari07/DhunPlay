package com.dhunplay.app.domain.model

/** Active playback backend driving the current media item. */
enum class PlaybackEngineType(val label: String) {
    NONE("None"),
    MEDIA3_LOCAL("Media3 Audio"),
    YOUTUBE_IFRAME("YouTube Player"),
    SPOTIFY_APP("Spotify App"),
    EXTERNAL_HANDOFF("External App")
}

/** Provider-aware playback state unifying Media3, YouTube IFrame, and Spotify sessions. */
data class UnifiedPlaybackState(
    val activeEngine: PlaybackEngineType = PlaybackEngineType.NONE,
    val currentMedia: MediaItem? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val canSeek: Boolean = false,
    val canSkip: Boolean = false,
    val embeddingBlocked: Boolean = false,
    val errorMessage: String? = null
) {
    val hasMedia: Boolean get() = currentMedia != null
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

/** Result of routing a MediaItem to its authorized playback backend. */
sealed class PlaybackRouteDecision(
    val engine: PlaybackEngineType,
    val actionLabel: String
) {
    /** Native AndroidX Media3 playback inside PlaybackService (local / authorized audio). */
    data class PlayMedia3Local(val media: MediaItem) : PlaybackRouteDecision(
        engine = PlaybackEngineType.MEDIA3_LOCAL,
        actionLabel = "Play in DhunPlay"
    )

    /** Embedded YouTube IFrame WebView player inside DhunPlay (videos, shorts, music, playlists). */
    data class PlayYouTubeEmbedded(
        val media: MediaItem,
        val videoId: String? = null,
        val playlistId: String? = null
    ) : PlaybackRouteDecision(
        engine = PlaybackEngineType.YOUTUBE_IFRAME,
        actionLabel = "Play in DhunPlay"
    )

    /** Hand off to official installed Spotify app via App Remote / Spotify URI. */
    data class PlayViaSpotify(
        val media: MediaItem,
        val spotifyUri: String,
        val reason: String
    ) : PlaybackRouteDecision(
        engine = PlaybackEngineType.SPOTIFY_APP,
        actionLabel = "Play through Spotify"
    )

    /** Explicit external open when native/embedded playback is not permitted or unsupported. */
    data class OpenExternally(
        val media: MediaItem,
        val url: String,
        val packageName: String?,
        val reason: String
    ) : PlaybackRouteDecision(
        engine = PlaybackEngineType.EXTERNAL_HANDOFF,
        actionLabel = "Open in ${media.provider.displayName}"
    )
}

/** Paginated response wrapper for real provider APIs. */
data class PagedMediaResult(
    val items: List<MediaItem>,
    val nextPageToken: String? = null,
    val hasMore: Boolean = !nextPageToken.isNullOrBlank(),
    val fromCache: Boolean = false
)
