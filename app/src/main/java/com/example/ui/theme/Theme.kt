package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GameColorScheme = darkColorScheme(
    primary = SaffronGold,
    onPrimary = ObsidianNight,
    primaryContainer = DeepSaffron,
    onPrimaryContainer = ObsidianNight,
    secondary = NepalCrimson,
    onSecondary = SnowWhite,
    secondaryContainer = CrimsonDark,
    onSecondaryContainer = SnowWhite,
    tertiary = HimalayanBlue,
    onTertiary = SnowWhite,
    background = ObsidianNight,
    onBackground = SnowWhite,
    surface = SlateSurface,
    onSurface = SnowWhite,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = MistGrey,
    outline = SlateBorder,
    error = DangerRed,
    onError = SnowWhite,
)

private val GameShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun NepaliRoyaleTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = GameColorScheme,
        typography = GameTypography,
        shapes = GameShapes,
        content = content,
    )
}
