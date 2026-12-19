package com.example.weathertripplanner.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.ui.format.iconRes

/** Ауа райы иконкасы. Қасында әрқашан мәтін болады, сондықтан сипаттама жоқ. */
@Composable
fun WeatherIcon(
    condition: WeatherCondition,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    isDay: Boolean = true,
) {
    Image(
        painter = painterResource(condition.iconRes(isDay)),
        contentDescription = null,
        modifier = modifier.size(size),
    )
}
