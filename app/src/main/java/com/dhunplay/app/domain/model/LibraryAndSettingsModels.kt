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
    val playWhenReady: Boolean = false,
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
    CHARCOAL("Dark"),
    SYSTEM("System Default")
}

enum class AccentPalette(val displayName: String, val primaryHex: Long, val lightHex: Long, val deepHex: Long) {
    VIOLET("Violet", 0xFF8B5CF6, 0xFFA78BFA, 0xFF5B21B6),
    INDIGO("Indigo", 0xFF6366F1, 0xFF818CF8, 0xFF3730A3),
    EMERALD("Emerald", 0xFF10B981, 0xFF34D399, 0xFF065F46),
    ROSE("Rose", 0xFFF43F5E, 0xFFFB7185, 0xFF9F1239),
    AMBER("Amber", 0xFFF59E0B, 0xFFFBBF24, 0xFF92400E);

    companion object {
        fun fromName(raw: String?): AccentPalette =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: VIOLET
    }
}

enum class UiDensity(val displayName: String) {
    COMFORTABLE("Comfortable"),
    COMPACT("Compact");

    companion object {
        fun fromName(raw: String?): UiDensity =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMFORTABLE
    }
}

enum class LocalSortOrder(val displayName: String) {
    DATE_ADDED("Recently Added"),
    TITLE("Name"),
    ARTIST("Artist"),
    DURATION("Duration")
}

data class HomeSectionVisibility(
    val showContinueListening: Boolean = true,
    val showRecentlyPlayed: Boolean = true,
    val showDiscovery: Boolean = true,
    val showDeviceMusic: Boolean = true,
    val showRecentLinks: Boolean = true
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.AMOLED,
    val accentPalette: AccentPalette = AccentPalette.VIOLET,
    val dynamicArtworkColors: Boolean = true,
    val uiDensity: UiDensity = UiDensity.COMFORTABLE,
    val autoPlayNext: Boolean = true,
    val resumePlayback: Boolean = true,
    val skipSilenceEnabled: Boolean = false,
    val pauseOnHeadphoneDisconnect: Boolean = true,
    val defaultPlaybackSpeed: Float = 1.0f,
    val clearQueueOnExit: Boolean = false,
    val eqPresetIndex: Int = -1,
    val bassBoostStrength: Int = 0, // 0..1000
    val virtualizerStrength: Int = 0, // 0..1000
    val lastPlayedMediaId: String? = null,
    val lastPlayedPositionMs: Long = 0L,
    val homeSections: HomeSectionVisibility = HomeSectionVisibility()
)

data class AudioEffectsStatus(
    val isAttachedToSession: Boolean = false,
    val isEqualizerSupported: Boolean = false,
    val presetNames: List<String> = emptyList(),
    val currentPresetIndex: Int = -1,
    val isBassBoostSupported: Boolean = false,
    val bassBoostStrength: Int = 0,
    val isVirtualizerSupported: Boolean = false,
    val virtualizerStrength: Int = 0
)

data class LocalAudioFile(
    val media: MediaItem,
    val folderName: String,
    val dateAddedSec: Long,
    val sizeBytes: Long = 0L
)

data class LocalGroup(
    val name: String,
    val trackCount: Int,
    val artworkUrl: String? = null,
    val tracks: List<MediaItem> = emptyList()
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
