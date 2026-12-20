package com.dhunplay.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dhunplay.app.domain.model.ThemeMode

object DhunSpacing {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 24.dp
    val Xxl = 32.dp
    val ScreenHorizontal = 16.dp
    val BottomBarHeight = 72.dp
    val MiniPlayerHeight = 68.dp
}

private val DhunTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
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
        letterSpacing = 0.4.sp
    )
)

@Composable
fun DhunPlayTheme(
    themeMode: ThemeMode = ThemeMode.AMOLED,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useAmoled = when (themeMode) {
        ThemeMode.AMOLED -> true
        ThemeMode.CHARCOAL -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = darkColorScheme(
        primary = DhunColors.VioletPrimary,
        onPrimary = Color.White,
        primaryContainer = DhunColors.VioletDeep,
        onPrimaryContainer = DhunColors.TextPrimary,
        secondary = DhunColors.VioletBright,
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DhunTypography,
        content = content
    )
}
