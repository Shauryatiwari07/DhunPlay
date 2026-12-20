package com.dhunplay.app.core.designsystem

import androidx.compose.ui.graphics.Color
import com.dhunplay.app.domain.model.ProviderType

object DhunColors {
    // Pure AMOLED & Spotify-inspired flat dark surfaces
    val AmoledBlack = Color(0xFF000000)
    val CharcoalBase = Color(0xFF0E0E11)
    val SurfaceDark = Color(0xFF141419)
    val SurfaceElevated = Color(0xFF1E1E24)
    val SurfacePressed = Color(0xFF282830)
    val BorderSubtle = Color(0xFF23232B)
    val BorderBright = Color(0xFF343440)

    // Default Accent (overridden dynamically by AccentPalette in theme)
    val VioletPrimary = Color(0xFF8B5CF6)
    val VioletBright = Color(0xFFA78BFA)
    val VioletDeep = Color(0xFF5B21B6)
    val VioletGlow = Color(0x248B5CF6)
    val IndigoAccent = Color(0xFF6366F1)

    // Crisp Text Hierarchy
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA7A7B3)
    val TextMuted = Color(0xFF71717A)

    // Semantic Status
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Error = Color(0xFFEF4444)
    val Info = Color(0xFF60A5FA)

    // Provider Brand Colors
    val YouTube = Color(0xFFFF4E45)
    val Spotify = Color(0xFF1ED760)
    val SoundCloud = Color(0xFFFF7700)
    val Local = Color(0xFFA78BFA)

    fun forProvider(provider: ProviderType): Color = when (provider) {
        ProviderType.YOUTUBE -> YouTube
        ProviderType.SPOTIFY -> Spotify
        ProviderType.SOUNDCLOUD -> SoundCloud
        ProviderType.LOCAL -> Local
        ProviderType.UNKNOWN -> TextMuted
    }
}
