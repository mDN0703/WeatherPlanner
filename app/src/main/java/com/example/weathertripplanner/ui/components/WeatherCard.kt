package com.example.weathertripplanner.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.domain.model.WeatherCondition
import java.time.LocalDate

/** One saved city on the Home screen. */
@Composable
fun WeatherCard(
    cityWeather: CityWeather,
    temperatureUnit: TemperatureUnit,
    isRefreshing: Boolean,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val city = cityWeather.city
    val forecast = cityWeather.forecast
    val condition = forecast?.current?.condition ?: WeatherCondition.UNKNOWN

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(condition.skyBrush)
                .padding(start = 20.dp, top = 12.dp, end = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = city.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(text = city.country, style = MaterialTheme.typography.bodyMedium)
                }
                IconButton(onClick = onRemoveClick) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.action_remove_city, city.name),
                    )
                }
            }
            if (forecast != null) {
                CardWeather(forecast, temperatureUnit)
            } else {
                CardWithoutWeather(isRefreshing)
            }
        }
    }
}

@Composable
private fun CardWeather(forecast: Forecast, unit: TemperatureUnit) {
    val current = forecast.current
    // Saved weather can be a few days old, so we look for the row that really is today.
    val today = forecast.daily.find { it.date == LocalDate.now(forecast.timeZone) }
    Row(
        modifier = Modifier
            .heightIn(min = 64.dp)
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(current.condition.iconRes),
            contentDescription = null,
            modifier = Modifier.size(64.dp),
        )
        Text(
            text = formatTemperature(current.temperatureC, unit),
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = stringResource(current.condition.labelRes),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.End,
            )
            today?.let { day ->
                Text(
                    text = stringResource(
                        R.string.high_low,
                        formatTemperature(day.maxTemperatureC, unit),
                        formatTemperature(day.minTemperatureC, unit),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun CardWithoutWeather(isRefreshing: Boolean) {
    Row(
        modifier = Modifier.heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isRefreshing) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color.White,
                strokeWidth = 2.dp,
            )
        }
        Text(
            text = stringResource(
                if (isRefreshing) R.string.card_loading else R.string.card_no_forecast,
            ),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
