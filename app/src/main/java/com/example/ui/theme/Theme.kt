package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BotanicalEmerald,
    onPrimary = Color.White,
    primaryContainer = SageMist,
    onPrimaryContainer = BotanicalEmeraldDark,
    secondary = SaffronTerracotta,
    onSecondary = Color.White,
    secondaryContainer = SaffronSoft,
    onSecondaryContainer = Color(0xFF5A2109),
    tertiary = TurmericAmber,
    onTertiary = Color.White,
    tertiaryContainer = TurmericSoft,
    onTertiaryContainer = Color(0xFF4F3400),
    background = AlabasterBg,
    onBackground = InkDark,
    surface = LinenSurface,
    onSurface = InkDark,
    surfaceVariant = SandSurface,
    onSurfaceVariant = InkMuted,
    outline = WarmBorder,
    outlineVariant = Color(0xFFEFE8DD),
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410002),
)

private val DarkColorScheme = darkColorScheme(
    primary = DeepSage,
    onPrimary = Color(0xFF003824),
    primaryContainer = DeepSageContainer,
    onPrimaryContainer = SageMist,
    secondary = WarmPeach,
    onSecondary = Color(0xFF4D1E08),
    secondaryContainer = WarmPeachContainer,
    onSecondaryContainer = SaffronSoft,
    tertiary = Color(0xFFF0C264),
    onTertiary = Color(0xFF422C00),
    tertiaryContainer = Color(0xFF5E4100),
    onTertiaryContainer = TurmericSoft,
    background = EspressoBg,
    onBackground = CreamInk,
    surface = MossSurface,
    onSurface = CreamInk,
    surfaceVariant = MossSurfaceVariant,
    onSurfaceVariant = CreamMuted,
    outline = EspressoBorder,
    outlineVariant = Color(0xFF232E27),
    error = ErrorLight,
    onError = Color(0xFF690005),
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorContainerLight,
)

val PlateLensShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PlateLensTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = PlateLensShapes,
        content = content
    )
}
