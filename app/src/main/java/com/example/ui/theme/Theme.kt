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

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFFFFFDF8),
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = SaffronSecondary,
    onSecondary = Color(0xFF2B1800),
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = OnSaffronContainer,
    tertiary = TerracottaTertiary,
    onTertiary = Color(0xFFFFFDF8),
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = WarmAlabaster,
    onBackground = WarmInk,
    surface = WarmAlabaster,
    onSurface = WarmInk,
    surfaceVariant = WarmSurfaceMid,
    onSurfaceVariant = WarmInkMuted,
    surfaceContainerLowest = WarmCardWhite,
    surfaceContainerLow = WarmSurfaceLow,
    surfaceContainer = WarmSurfaceMid,
    surfaceContainerHigh = WarmSurfaceHigh,
    surfaceContainerHighest = Color(0xFFDDD2C1),
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = Color(0xFF410E0B),
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldLight,
    onPrimary = Color(0xFF00382E),
    primaryContainer = EmeraldDark,
    onPrimaryContainer = Color(0xFFB5F0DF),
    secondary = SaffronBright,
    onSecondary = Color(0xFF3E2400),
    secondaryContainer = Color(0xFF5D3800),
    onSecondaryContainer = Color(0xFFFFDEB0),
    tertiary = Color(0xFFFFB4A0),
    onTertiary = Color(0xFF5C1909),
    tertiaryContainer = Color(0xFF7D2E1B),
    onTertiaryContainer = Color(0xFFFFDAD1),
    background = ForestNight,
    onBackground = IvoryText,
    surface = ForestNight,
    onSurface = IvoryText,
    surfaceVariant = ForestSurfaceMid,
    onSurfaceVariant = IvoryMuted,
    surfaceContainerLowest = Color(0xFF0E1B17),
    surfaceContainerLow = ForestSurfaceLow,
    surfaceContainer = ForestSurface,
    surfaceContainerHigh = ForestSurfaceMid,
    surfaceContainerHighest = ForestSurfaceHigh,
    outline = ForestOutline,
    outlineVariant = ForestOutlineVariant,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

val BarakiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BarakiMarketTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    forceRtl: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val layoutDirection = if (forceRtl) LayoutDirection.Rtl else LocalLayoutDirection.current

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BarakiTypography,
            shapes = BarakiShapes,
            content = content,
        )
    }
}
