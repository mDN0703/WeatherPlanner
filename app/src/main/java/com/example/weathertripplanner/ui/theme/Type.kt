package com.example.weathertripplanner.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * iPhone қолданбаларындағыдай мәтін өлшемдері, бірақ Material 3 атауларымен.
 * Әр өлшемнің қайда қолданылатыны жанында жазылған.
 */
val AppTypography = Typography(
    displayLarge = style(84.sp, 92.sp, FontWeight.Light, spacing = (-3).sp), // үлкен температура
    displaySmall = style(44.sp, 52.sp, FontWeight.Light, spacing = (-1).sp), // картадағы температура
    headlineMedium = style(34.sp, 41.sp, FontWeight.Bold), // экранның үлкен тақырыбы
    headlineSmall = style(22.sp, 28.sp, FontWeight.Bold), // қала атауы
    titleLarge = style(17.sp, 22.sp, FontWeight.SemiBold), // жоғарғы жолақтағы тақырып
    titleMedium = style(17.sp, 22.sp, FontWeight.SemiBold),
    titleSmall = style(15.sp, 20.sp, FontWeight.SemiBold),
    bodyLarge = style(17.sp, 22.sp, FontWeight.Normal), // негізгі мәтін
    bodyMedium = style(15.sp, 20.sp, FontWeight.Normal),
    bodySmall = style(13.sp, 18.sp, FontWeight.Normal), // қосымша мәтін
    labelLarge = style(15.sp, 20.sp, FontWeight.SemiBold), // батырма
    labelMedium = style(11.sp, 14.sp, FontWeight.Medium), // төменгі мәзір
    labelSmall = style(12.sp, 16.sp, FontWeight.SemiBold), // белгі (chip)
)

private fun style(
    size: TextUnit,
    lineHeight: TextUnit,
    weight: FontWeight,
    spacing: TextUnit = 0.sp,
) = TextStyle(
    fontSize = size,
    lineHeight = lineHeight,
    fontWeight = weight,
    letterSpacing = spacing,
)

/** Фотоның үстіндегі мәтін: ақ түс және жұмсақ көлеңке, сондықтан ол кез келген суретте оқылады. */
fun TextStyle.onPhoto(): TextStyle = copy(
    color = Color.White,
    shadow = Shadow(color = Color(0xB3000000), offset = Offset(0f, 2f), blurRadius = 14f),
)
