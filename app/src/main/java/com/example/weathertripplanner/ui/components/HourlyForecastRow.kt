package com.example.weathertripplanner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.HourlyForecast
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.ui.format.formatHour
import com.example.weathertripplanner.ui.format.formatTemperature

/** Келесі 24 сағат. Тізім солға қарай айналдырылады. */
@Composable
fun HourlyForecastRow(
    hours: List<HourlyForecast>,
    temperatureUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
    ) {
        itemsIndexed(hours, key = { _, hour -> hour.time.toString() }) { index, hour ->
            Column(
                modifier = Modifier.widthIn(min = 60.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (index == 0) {
                        stringResource(R.string.details_now)
                    } else {
                        formatHour(hour.time)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                WeatherIcon(condition = hour.condition, isDay = hour.isDay)
                Text(
                    text = formatTemperature(hour.temperatureC, temperatureUnit),
                    style = MaterialTheme.typography.titleMedium,
                )
                // 10%-дан төмен ықтималдық маңызды емес, бірақ биіктік өзгермеуі үшін орны қалады.
                val probability = hour.precipitationProbabilityPercent ?: 0
                Text(
                    text = if (probability >= 10) {
                        stringResource(R.string.value_percent, probability)
                    } else {
                        ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
