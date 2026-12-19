package com.example.weathertripplanner.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SpaceColors = darkColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    primaryContainer = AccentContainer,
    onPrimaryContainer = Accent,
    secondaryContainer = AccentContainer,
    onSecondaryContainer = TextWhite,
    background = SpaceTop,
    onBackground = TextWhite,
    surface = SpaceTop,
    onSurface = TextWhite,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = TabBarColor,
    surfaceContainer = Glass,
    surfaceContainerHigh = Panel,
    surfaceContainerHighest = GlassStrong,
    outline = TextMuted,
    outlineVariant = GlassLine,
    error = Destructive,
)

/** Белгілер мен ескертулердің түсі: [container] – фоны, [content] – мәтіні. */
data class StatusColor(val container: Color, val content: Color)

/** Material 3-те жоқ қосымша түстер: жақсы, орташа және нашар күй. */
data class StatusColors(val good: StatusColor, val fair: StatusColor, val poor: StatusColor)

private val SpaceStatusColors = StatusColors(
    good = StatusColor(Color(0xFF134A33), Color(0xFF8CF0B4)),
    fair = StatusColor(Color(0xFF553808), Color(0xFFFFD08A)),
    poor = StatusColor(Color(0xFF601D26), Color(0xFFFFB6B0)),
)

/** Қолданылуы: MaterialTheme.statusColors.good */
@Suppress("UnusedReceiverParameter")
val MaterialTheme.statusColors: StatusColors
    get() = SpaceStatusColors

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp), // іздеу өрісі, белгілер
    medium = RoundedCornerShape(18.dp), // топталған карта
    large = RoundedCornerShape(24.dp), // қала картасы
    extraLarge = RoundedCornerShape(28.dp), // диалог
)

/** Бүкіл қолданбаның тақырыбы. */
@Composable
fun WeatherTripPlannerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SpaceColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
