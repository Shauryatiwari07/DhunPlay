package com.dhunplay.app.domain.model

data class Playlist(
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val artworkUrl: String? = null,
    val itemCount: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class HistoryEntry(
    val id: Long,
    val media: MediaItem,
    val playedAtMs: Long,
    val actionType: String // "PLAYED" or "OPENED_EXTERNAL"
)

data class RecentLinkEntry(
    val id: Long,
    val url: String,
    val provider: ProviderType,
    val mediaType: MediaType,
    val title: String,
    val subtitle: String,
    val artworkUrl: String?,
    val statusLabel: String,
    val openedAtMs: Long
)

enum class RepeatMode {
    OFF, ALL, ONE
}

data class PlaybackState(
    val currentMedia: MediaItem? = null,
    val queue: List<MediaItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null
) {
    val hasMedia: Boolean get() = currentMedia != null
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class ThemeMode(val displayName: String) {
    AMOLED("AMOLED Black"),
    CHARCOAL("Charcoal Dark"),
    SYSTEM("Follow System")
}

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.AMOLED,
    val dynamicAccents: Boolean = true,
    val reducedAnimations: Boolean = false,
    val autoPlayNext: Boolean = true,
    val defaultPlaybackSpeed: Float = 1.0f,
    val mediaNotificationsEnabled: Boolean = true,
    val clearQueueOnExit: Boolean = false,
    val clipboardHintEnabled: Boolean = true
)

data class SpotifyProfile(
    val id: String,
    val displayName: String,
    val email: String? = null,
    val imageUrl: String? = null,
    val product: String? = null
)

data class ProviderStatus(
    val provider: ProviderType,
    val isConfigured: Boolean,
    val isConnected: Boolean,
    val supportsPreviewWithoutAuth: Boolean,
    val supportsSearch: Boolean,
    val supportsNativePlayback: Boolean,
    val statusMessage: String,
    val setupHint: String? = null
)
