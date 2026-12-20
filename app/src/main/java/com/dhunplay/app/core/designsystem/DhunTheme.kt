package com.dhunplay.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dhunplay.app.domain.model.AccentPalette
import com.dhunplay.app.domain.model.ThemeMode
import com.dhunplay.app.domain.model.UiDensity

object DhunSpacing {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 24.dp
    val Xxl = 32.dp
    val ScreenHorizontal = 16.dp
    val BottomBarHeight = 64.dp
    val MiniPlayerHeight = 62.dp
}

@Immutable
data class DhunAccentTokens(
    val primary: Color = DhunColors.VioletPrimary,
    val light: Color = DhunColors.VioletBright,
    val deep: Color = DhunColors.VioletDeep,
    val container: Color = DhunColors.VioletGlow
)

@Immutable
data class DhunDensityTokens(
    val rowVerticalPadding: Dp = 8.dp,
    val artworkSize: Dp = 50.dp,
    val sectionGap: Dp = 22.dp
)

val LocalDhunAccent = staticCompositionLocalOf { DhunAccentTokens() }
val LocalDhunDensity = staticCompositionLocalOf { DhunDensityTokens() }

private val DhunTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 19.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    ),
    titleSmall = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp
    )
)

@Composable
fun DhunPlayTheme(
    themeMode: ThemeMode = ThemeMode.AMOLED,
    accentPalette: AccentPalette = AccentPalette.VIOLET,
    uiDensity: UiDensity = UiDensity.COMFORTABLE,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useAmoled = when (themeMode) {
        ThemeMode.AMOLED -> true
        ThemeMode.CHARCOAL -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val primary = Color(accentPalette.primaryHex)
    val light = Color(accentPalette.lightHex)
    val deep = Color(accentPalette.deepHex)
    val accentTokens = DhunAccentTokens(
        primary = primary,
        light = light,
        deep = deep,
        container = primary.copy(alpha = 0.16f)
    )
    val densityTokens = when (uiDensity) {
        UiDensity.COMFORTABLE -> DhunDensityTokens(rowVerticalPadding = 8.dp, artworkSize = 52.dp, sectionGap = 22.dp)
        UiDensity.COMPACT -> DhunDensityTokens(rowVerticalPadding = 5.dp, artworkSize = 44.dp, sectionGap = 16.dp)
    }

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = deep,
        onPrimaryContainer = DhunColors.TextPrimary,
        secondary = light,
        onSecondary = DhunColors.AmoledBlack,
        secondaryContainer = DhunColors.SurfaceElevated,
        onSecondaryContainer = DhunColors.TextPrimary,
        tertiary = DhunColors.IndigoAccent,
        background = if (useAmoled) DhunColors.AmoledBlack else DhunColors.CharcoalBase,
        onBackground = DhunColors.TextPrimary,
        surface = if (useAmoled) DhunColors.CharcoalBase else DhunColors.SurfaceDark,
        onSurface = DhunColors.TextPrimary,
        surfaceVariant = DhunColors.SurfaceElevated,
        onSurfaceVariant = DhunColors.TextSecondary,
        outline = DhunColors.BorderSubtle,
        outlineVariant = DhunColors.BorderBright,
        error = DhunColors.Error,
        onError = Color.White
    )

    CompositionLocalProvider(
        LocalDhunAccent provides accentTokens,
        LocalDhunDensity provides densityTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DhunTypography,
            content = content
        )
    }
}
