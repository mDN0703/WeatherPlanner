package com.example.weathertripplanner.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.ui.format.formatTemperature
import com.example.weathertripplanner.ui.format.labelRes
import com.example.weathertripplanner.ui.theme.onPhoto

/**
 * Басты экрандағы бір қала. Фонында – қаланың ғарыштан көрінісі: күндіз – жер бедері,
 * қалада түн болса – қала шамдары.
 * [isEditing] қосулы болса, сол жағында қызыл «жою» батырмасы шығады.
 */
@Composable
fun WeatherCard(
    cityWeather: CityWeather,
    temperatureUnit: TemperatureUnit,
    isRefreshing: Boolean,
    isEditing: Boolean,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val city = cityWeather.city
    val forecast = cityWeather.forecast
    val typography = MaterialTheme.typography

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AnimatedVisibility(visible = isEditing) {
            IconButton(onClick = onRemoveClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_remove),
                    contentDescription = stringResource(R.string.action_remove_city, city.name),
                    modifier = Modifier.size(28.dp),
                    tint = Color.Unspecified,
                )
            }
        }
        PhotoCard(
            city = city,
            isDay = forecast?.isDayNow() ?: true,
            onClick = onClick,
            modifier = Modifier.weight(1f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 124.dp)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = city.name,
                        style = typography.headlineSmall.onPhoto(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = city.country,
                        style = typography.bodyMedium.onPhoto(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            when {
                                forecast != null -> forecast.current.condition.labelRes
                                isRefreshing -> R.string.card_loading
                                else -> R.string.card_no_forecast
                            },
                        ),
                        style = typography.titleSmall.onPhoto(),
                        modifier = Modifier.padding(top = 14.dp),
                    )
                }
                if (forecast != null) {
                    WeatherIcon(
                        condition = forecast.current.condition,
                        size = 58.dp,
                        isDay = forecast.isDayNow(),
                    )
                    CardTemperature(forecast, temperatureUnit)
                } else if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun CardTemperature(forecast: Forecast, unit: TemperatureUnit) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = formatTemperature(forecast.current.temperatureC, unit),
            style = MaterialTheme.typography.displaySmall.onPhoto(),
        )
        // Сақталған болжам ескі болуы мүмкін, сондықтан дәл бүгінгі күнді іздейміз.
        forecast.todayForecast()?.let { today ->
            Text(
                text = stringResource(
                    R.string.max_min,
                    formatTemperature(today.maxTemperatureC, unit),
                    formatTemperature(today.minTemperatureC, unit),
                ),
                style = MaterialTheme.typography.bodyMedium.onPhoto(),
            )
        }
    }
}
