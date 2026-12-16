package com.example.weathertripplanner.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.CurrentWeather
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.ui.components.ErrorView
import com.example.weathertripplanner.ui.components.ForecastItem
import com.example.weathertripplanner.ui.components.LoadingView
import com.example.weathertripplanner.ui.components.OfflineBanner
import com.example.weathertripplanner.ui.components.OpenMeteoLink
import com.example.weathertripplanner.ui.components.formatDateTime
import com.example.weathertripplanner.ui.components.formatTemperature
import com.example.weathertripplanner.ui.components.iconRes
import com.example.weathertripplanner.ui.components.labelRes
import com.example.weathertripplanner.ui.components.skyBrush
import com.example.weathertripplanner.viewmodel.WeatherUiState
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

/** Current weather and the 7-day forecast of one city. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherDetailsScreen(
    uiState: WeatherUiState,
    isRefreshing: Boolean,
    temperatureUnit: TemperatureUnit,
    onRefresh: () -> Unit,
    onBackClick: () -> Unit,
) {
    val weather = when (uiState) {
        is WeatherUiState.Success -> uiState.weather
        is WeatherUiState.Offline -> uiState.weather
        is WeatherUiState.Error, WeatherUiState.Loading -> null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = weather?.city?.name.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    if (weather != null) {
                        IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.action_refresh),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (uiState) {
            WeatherUiState.Loading -> LoadingView(
                text = stringResource(R.string.details_loading),
                modifier = contentModifier,
            )

            is WeatherUiState.Error -> ErrorView(
                error = uiState.reason,
                onRetry = onRefresh,
                modifier = contentModifier,
            )

            // One branch for both states, so the list keeps its scroll position
            // when the app goes offline or online.
            is WeatherUiState.Success, is WeatherUiState.Offline -> PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = contentModifier,
            ) {
                if (weather != null) {
                    WeatherContent(
                        weather = weather,
                        offlineReason = (uiState as? WeatherUiState.Offline)?.reason,
                        temperatureUnit = temperatureUnit,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherContent(
    weather: CityWeather,
    offlineReason: WeatherError?,
    temperatureUnit: TemperatureUnit,
) {
    val forecast = weather.forecast ?: return
    val updatedAt = weather.updatedAt?.let(::formatDateTime).orEmpty()
    // "Today" must be today in the city, not on the phone. In Tokyo it can already be tomorrow.
    val today = LocalDate.now(forecast.timeZone)

    // On a tablet the content does not become wider than 640 dp and stays in the center.
    val itemModifier = Modifier
        .widthIn(max = 640.dp)
        .fillMaxWidth()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (offlineReason != null) {
            item(key = "offline") {
                OfflineBanner(
                    reason = offlineReason,
                    message = stringResource(R.string.offline_saved_at, updatedAt),
                    modifier = itemModifier,
                )
            }
        }
        item(key = "current") {
            CurrentWeatherHeader(
                country = weather.city.country,
                forecast = forecast,
                today = today,
                unit = temperatureUnit,
                modifier = itemModifier,
            )
        }
        item(key = "metrics") {
            CurrentWeatherMetrics(current = forecast.current, modifier = itemModifier)
        }
        item(key = "forecast") {
            DailyForecastCard(
                days = forecast.daily,
                today = today,
                temperatureUnit = temperatureUnit,
                modifier = itemModifier,
            )
        }
        item(key = "source") {
            Column(
                modifier = itemModifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.details_updated, updatedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OpenMeteoLink()
            }
        }
    }
}

/** The big colored block at the top. */
@Composable
private fun CurrentWeatherHeader(
    country: String,
    forecast: Forecast,
    today: LocalDate,
    unit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    val current = forecast.current
    val todayForecast = forecast.daily.find { it.date == today }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(current.condition.skyBrush)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = country, style = MaterialTheme.typography.bodyLarge, color = Color.White)
        Image(
            painter = painterResource(current.condition.iconRes),
            contentDescription = null,
            modifier = Modifier
                .padding(top = 8.dp)
                .size(112.dp),
        )
        Text(
            text = formatTemperature(current.temperatureC, unit),
            style = MaterialTheme.typography.displayLarge,
            color = Color.White,
        )
        Text(
            text = stringResource(current.condition.labelRes),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(
                R.string.details_feels_like,
                formatTemperature(current.apparentTemperatureC, unit),
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (todayForecast != null) {
            Text(
                text = stringResource(
                    R.string.high_low,
                    formatTemperature(todayForecast.maxTemperatureC, unit),
                    formatTemperature(todayForecast.minTemperatureC, unit),
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun CurrentWeatherMetrics(current: CurrentWeather, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MetricCard(
            iconRes = R.drawable.ic_humidity,
            label = stringResource(R.string.details_humidity),
            value = stringResource(R.string.value_percent, current.humidityPercent),
            modifier = Modifier.weight(1f),
        )
        MetricCard(
            iconRes = R.drawable.ic_wind,
            label = stringResource(R.string.details_wind),
            value = stringResource(R.string.value_speed, current.windSpeedKmh.roundToInt()),
            modifier = Modifier.weight(1f),
        )
        MetricCard(
            iconRes = R.drawable.ic_water_drop,
            label = stringResource(R.string.details_precipitation),
            value = stringResource(
                R.string.value_precipitation,
                String.format(Locale.ENGLISH, "%.1f", current.precipitationMm),
            ),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MetricCard(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DailyForecastCard(
    days: List<DailyForecast>,
    today: LocalDate,
    temperatureUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Text(
            text = stringResource(R.string.details_forecast_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp),
        )
        days.forEachIndexed { index, day ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            ForecastItem(
                day = day,
                isToday = day.date == today,
                temperatureUnit = temperatureUnit,
            )
        }
    }
}
