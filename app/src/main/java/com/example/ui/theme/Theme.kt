package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val MadrasatiLightColorScheme = lightColorScheme(
    primary = NileBlue,
    onPrimary = Color.White,
    primaryContainer = NileBlueLight,
    onPrimaryContainer = NileBlueOnContainer,
    secondary = EmeraldTeal,
    onSecondary = Color.White,
    secondaryContainer = EmeraldTealLight,
    onSecondaryContainer = EmeraldTealOnContainer,
    tertiary = SunnyAmber,
    onTertiary = SunnyAmberOnContainer,
    tertiaryContainer = SunnyAmberLight,
    onTertiaryContainer = SunnyAmberOnContainer,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceSoft,
    onSurfaceVariant = InkSecondary,
    outline = OutlineSoft,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedBg,
    onErrorContainer = DangerRed
)

private val MadrasatiDarkColorScheme = darkColorScheme(
    primary = SkyBlueGlow,
    onPrimary = NileBlueOnContainer,
    primaryContainer = NileBlueDark,
    onPrimaryContainer = NileBlueLight,
    secondary = MintTealGlow,
    onSecondary = EmeraldTealOnContainer,
    secondaryContainer = EmeraldTealDark,
    onSecondaryContainer = EmeraldTealLight,
    tertiary = GoldAmberGlow,
    onTertiary = SunnyAmberOnContainer,
    tertiaryContainer = Color(0xFF6B4300),
    onTertiaryContainer = SunnyAmberLight,
    background = NightBackground,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightInkMuted,
    outline = Color(0xFF334155),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = DangerRedBg
)

val MadrasatiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MadrasatiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MadrasatiDarkColorScheme else MadrasatiLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MadrasatiTypography,
            shapes = MadrasatiShapes,
            content = content
        )
    }
}
