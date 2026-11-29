package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val GeoMotionColorScheme = darkColorScheme(
    primary = TelemetryCyan,
    onPrimary = StudioObsidian,
    primaryContainer = StudioSurfaceHighlight,
    onPrimaryContainer = TelemetryCyan,
    secondary = RouteAmber,
    onSecondary = StudioObsidian,
    secondaryContainer = StudioSurfaceElevated,
    onSecondaryContainer = RouteAmber,
    tertiary = BeatCoral,
    onTertiary = InkPrimary,
    background = StudioObsidian,
    onBackground = InkPrimary,
    surface = StudioSurface,
    onSurface = InkPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    outline = StrokeSubtle,
    error = BeatCoral,
    onError = InkPrimary
)

val GeoMotionShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GeoMotionTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GeoMotionColorScheme,
        typography = GeoMotionTypography,
        shapes = GeoMotionShapes,
        content = content
    )
}
