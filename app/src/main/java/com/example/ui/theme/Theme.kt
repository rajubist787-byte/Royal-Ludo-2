package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LudoEmeraldAccent = Color(0xFF10B981)

private val RoyalDarkColorScheme = darkColorScheme(
    primary = RoyalGold400,
    onPrimary = RoyalNavy950,
    primaryContainer = RoyalGold700,
    onPrimaryContainer = RoyalGold200,
    secondary = InfoSky,
    onSecondary = RoyalNavy950,
    secondaryContainer = RoyalNavy700,
    onSecondaryContainer = PearlText,
    tertiary = LudoEmeraldAccent,
    onTertiary = RoyalNavy950,
    background = RoyalNavy950,
    onBackground = PearlText,
    surface = RoyalNavy900,
    onSurface = PearlText,
    surfaceVariant = RoyalNavy850,
    onSurfaceVariant = SlateText,
    surfaceContainerLowest = RoyalNavy950,
    surfaceContainerLow = RoyalNavy900,
    surfaceContainer = RoyalNavy850,
    surfaceContainerHigh = RoyalNavy800,
    surfaceContainerHighest = RoyalNavy700,
    outline = RoyalNavy600,
    outlineVariant = RoyalNavy700,
    error = DangerCrimson,
    onError = Color.White,
    errorContainer = Color(0xFF42151C),
    onErrorContainer = Color(0xFFFFD1D5)
)

private val RoyalLightColorScheme = lightColorScheme(
    primary = RoyalGold600,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFBE9BA),
    onPrimaryContainer = Color(0xFF422C00),
    secondary = RoyalNavy800,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE6FA),
    onSecondaryContainer = RoyalNavy900,
    tertiary = LudoGreenDark,
    onTertiary = Color.White,
    background = IvoryCanvas,
    onBackground = InkNavy,
    surface = IvorySurface,
    onSurface = InkNavy,
    surfaceVariant = IvorySurfaceAlt,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAF7F0),
    surfaceContainer = IvorySurfaceAlt,
    surfaceContainerHigh = Color(0xFFE7DFCB),
    surfaceContainerHighest = Color(0xFFDDD2B9),
    outline = IvoryBorder,
    outlineVariant = Color(0xFFE4DAC4),
    error = LudoRedDark,
    onError = Color.White,
    errorContainer = LudoRedSoft,
    onErrorContainer = Color(0xFF5D0D14)
)

val RoyalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RoyalLudoTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RoyalDarkColorScheme else RoyalLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = RoyalShapes,
        content = content
    )
}
