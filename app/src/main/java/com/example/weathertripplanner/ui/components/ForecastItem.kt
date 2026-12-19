package com.example.weathertripplanner.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.TemperatureUnit
import kotlin.math.roundToInt

/** One day in the 7-day forecast. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForecastItem(
    day: DailyForecast,
    isToday: Boolean,
    temperatureUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.widthIn(min = 48.dp)) {
            Text(
                text = if (isToday) stringResource(R.string.day_today) else formatWeekday(day.date),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = formatDay(day.date),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(day.condition.skyBrush),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(day.condition.iconRes),
                contentDescription = null,
                modifier = Modifier.size(34.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(day.condition.labelRes),
                style = MaterialTheme.typography.bodyMedium,
            )
            // FlowRow moves the wind to the next line if the user has a very large font.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallValue(
                    iconRes = R.drawable.ic_water_drop,
                    description = stringResource(R.string.cd_precipitation_probability),
                    text = day.precipitationProbabilityPercent
                        ?.let { stringResource(R.string.value_percent, it) }
                        ?: stringResource(R.string.value_unknown),
                )
                SmallValue(
                    iconRes = R.drawable.ic_wind,
                    description = stringResource(R.string.cd_wind_speed),
                    text = stringResource(R.string.value_speed, day.windSpeedKmh.roundToInt()),
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = formatTemperature(day.maxTemperatureC, temperatureUnit),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = formatTemperature(day.minTemperatureC, temperatureUnit),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SmallValue(@DrawableRes iconRes: Int, description: String, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            modifier = Modifier.size(13.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
