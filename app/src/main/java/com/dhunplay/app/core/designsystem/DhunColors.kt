package com.dhunplay.app.core.designsystem

import androidx.compose.ui.graphics.Color
import com.dhunplay.app.domain.model.ProviderType

object DhunColors {
    // AMOLED Black & Charcoal Surfaces
    val AmoledBlack = Color(0xFF050508)
    val CharcoalBase = Color(0xFF0D0D14)
    val SurfaceDark = Color(0xFF13131E)
    val SurfaceElevated = Color(0xFF1B1B2A)
    val SurfaceGlass = Color(0xCC161623)
    val BorderSubtle = Color(0xFF28283D)
    val BorderBright = Color(0xFF3E3A5C)

    // Purple / Violet Accent System
    val VioletPrimary = Color(0xFF8B5CF6)
    val VioletBright = Color(0xFFA78BFA)
    val VioletDeep = Color(0xFF5B21B6)
    val VioletGlow = Color(0x337C4DFF)
    val IndigoAccent = Color(0xFF6366F1)

    // Neutrals / Text
    val TextPrimary = Color(0xFFF5F3FF)
    val TextSecondary = Color(0xFFA6A3BC)
    val TextMuted = Color(0xFF6F6C85)

    // Semantic Status
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Error = Color(0xFFEF4444)
    val Info = Color(0xFF60A5FA)

    // Provider Brands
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
