package com.example.weathertripplanner.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Default = Typography()

/** Standard Material 3 text styles with a few changes: light big numbers and bolder titles. */
val AppTypography = Typography(
    displayLarge = Default.displayLarge.copy(
        fontSize = 88.sp,
        lineHeight = 96.sp,
        fontWeight = FontWeight.Light,
        letterSpacing = (-2).sp,
    ),
    displaySmall = Default.displaySmall.copy(
        fontSize = 44.sp,
        lineHeight = 52.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-1).sp,
    ),
    titleLarge = Default.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Default.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = Default.titleSmall.copy(fontWeight = FontWeight.SemiBold),
)
