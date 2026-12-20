package com.example.weathertripplanner.ui.screens

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.logic.Outfit
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.CurrentWeather
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.ui.components.BackButton
import com.example.weathertripplanner.ui.components.BarIconButton
import com.example.weathertripplanner.ui.components.ErrorView
import com.example.weathertripplanner.ui.components.ForecastItem
import com.example.weathertripplanner.ui.components.GroupedSection
import com.example.weathertripplanner.ui.components.HourlyForecastRow
import com.example.weathertripplanner.ui.components.InlineTopBar
import com.example.weathertripplanner.ui.components.LoadingView
import com.example.weathertripplanner.ui.components.OfflineBanner
import com.example.weathertripplanner.ui.components.OutfitAdvice
import com.example.weathertripplanner.ui.components.RowDivider
import com.example.weathertripplanner.ui.components.SectionTitle
import com.example.weathertripplanner.ui.components.SkyBackdrop
import com.example.weathertripplanner.ui.components.SourceLink
import com.example.weathertripplanner.ui.components.SpaceScaffold
import com.example.weathertripplanner.ui.components.WeatherIcon
import com.example.weathertripplanner.ui.format.KAZAKH
import com.example.weathertripplanner.ui.format.formatDateTime
import com.example.weathertripplanner.ui.format.formatTemperature
import com.example.weathertripplanner.ui.format.labelRes
import com.example.weathertripplanner.ui.format.windSpeedMetersPerSecond
import com.example.weathertripplanner.ui.theme.onPhoto
import com.example.weathertripplanner.viewmodel.WeatherUiState
import java.time.LocalDate

/** Бір қаланың қазіргі ауа райы, сағаттық және 7 күндік болжамы. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherDetailsScreen(
    uiState: WeatherUiState,
    outfit: Outfit?,
    isRefreshing: Boolean,
    temperatureUnit: TemperatureUnit,
    onRefresh: () -> Unit,
    onPlanTripClick: () -> Unit,
    onBackClick: () -> Unit,
) {
    val weather = when (uiState) {
        is WeatherUiState.Success -> uiState.weather
        is WeatherUiState.Offline -> uiState.weather
        is WeatherUiState.Error, WeatherUiState.Loading -> null
    }
    val forecast = weather?.forecast

    val listState = rememberLazyListState()

    SpaceScaffold(
        topBar = {
            InlineTopBar(
                title = weather?.city?.name.orEmpty(),
                navigationAction = {
                    BackButton(
                        previousTitle = stringResource(R.string.tab_cities),
                        onClick = onBackClick,
                        color = Color.White,
                    )
                },
                actions = {
                    if (weather != null) {
                        BarIconButton(
                            iconRes = R.drawable.ic_refresh,
                            description = stringResource(R.string.action_refresh),
                            onClick = onRefresh,
                            enabled = !isRefreshing,
                        )
                    }
                },
                actionColor = Color.White,
            )
        },
        backdrop = {
            if (forecast != null) {
                SkyBackdrop(
                    condition = forecast.current.condition,
                    isDay = forecast.isDayNow(),
                    scrollOffset = { listState.headerOffset() },
                )
            }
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

            // Екі күйге бір тармақ: интернет жоғалса да, экран айналдырылған орнында қалады.
            is WeatherUiState.Success, is WeatherUiState.Offline -> PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = contentModifier,
            ) {
                if (weather != null && forecast != null) {
                    WeatherContent(
                        weather = weather,
                        forecast = forecast,
                        outfit = outfit,
                        offlineReason = (uiState as? WeatherUiState.Offline)?.reason,
                        temperatureUnit = temperatureUnit,
                        onPlanTripClick = onPlanTripClick,
                        listState = listState,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherContent(
    weather: CityWeather,
    forecast: Forecast,
    outfit: Outfit?,
    offlineReason: WeatherError?,
    temperatureUnit: TemperatureUnit,
    onPlanTripClick: () -> Unit,
    listState: LazyListState,
) {
    val updatedAt = weather.updatedAt?.let { formatDateTime(it) }.orEmpty()
    val hours = forecast.nextHours()
    val itemModifier = Modifier
        .padding(horizontal = 16.dp)
        .widthIn(max = MAX_CONTENT_WIDTH)
        .fillMaxWidth()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "current") { SkyHeader(forecast, temperatureUnit) }

        if (offlineReason != null) {
            item(key = "offline") {
                OfflineBanner(
                    reason = offlineReason,
                    message = stringResource(R.string.offline_saved_at, updatedAt),
                    modifier = itemModifier,
                )
            }
        }
        if (hours.isNotEmpty()) {
            item(key = "hourly") {
                GroupedSection(
                    title = stringResource(R.string.details_hourly_title),
                    modifier = itemModifier,
                ) {
                    HourlyForecastRow(hours, temperatureUnit)
                }
            }
        }
        item(key = "daily") {
            DailyForecastSection(
                days = forecast.daily,
                today = forecast.today(),
                temperatureUnit = temperatureUnit,
                modifier = itemModifier,
            )
        }
        if (outfit != null) {
            item(key = "outfit") {
                GroupedSection(
                    title = stringResource(R.string.details_outfit_title),
                    modifier = itemModifier,
                ) {
                    OutfitAdvice(outfit = outfit, modifier = Modifier.padding(14.dp))
                }
            }
        }
        item(key = "trip") {
            Button(
                onClick = onPlanTripClick,
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = itemModifier,
            ) {
                Text(stringResource(R.string.action_plan_trip), textAlign = TextAlign.Center)
            }
        }
        item(key = "metrics") {
            CurrentWeatherMetrics(forecast.current, temperatureUnit, itemModifier)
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
                SourceLink(
                    text = stringResource(R.string.open_meteo_attribution),
                    url = stringResource(R.string.open_meteo_url),
                )
            }
        }
    }
}

/** NASA фотосының үстіндегі негізгі мәлімет: иконка, температура және ауа райы. */
@Composable
private fun SkyHeader(forecast: Forecast, unit: TemperatureUnit) {
    val current = forecast.current
    val typography = MaterialTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WeatherIcon(condition = current.condition, size = 84.dp, isDay = forecast.isDayNow())
        Text(
            text = formatTemperature(current.temperatureC, unit),
            style = typography.displayLarge.onPhoto(),
        )
        Text(
            text = stringResource(current.condition.labelRes),
            style = typography.headlineSmall.onPhoto(),
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(
                R.string.details_summary,
                formatTemperature(current.apparentTemperatureC, unit),
            ),
            style = typography.titleSmall.onPhoto(),
            modifier = Modifier.padding(top = 6.dp),
        )
        forecast.todayForecast()?.let { today ->
            Text(
                text = stringResource(
                    R.string.details_max_min,
                    formatTemperature(today.maxTemperatureC, unit),
                    formatTemperature(today.minTemperatureC, unit),
                ),
                style = typography.titleSmall.onPhoto(),
            )
        }
    }
}

/** Тізім жоғарғы шетінен қанша пиксель айналдырылды. Тақырып көрінбей кетсе – өте үлкен сан. */
private fun LazyListState.headerOffset(): Int =
    if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset else Int.MAX_VALUE / 2

@Composable
private fun DailyForecastSection(
    days: List<DailyForecast>,
    today: LocalDate,
    temperatureUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    if (days.isEmpty()) return
    val weekMin = days.minOf { it.minTemperatureC }
    val weekMax = days.maxOf { it.maxTemperatureC }

    GroupedSection(title = stringResource(R.string.details_forecast_title), modifier = modifier) {
        days.forEachIndexed { index, day ->
            if (index > 0) RowDivider(endIndent = 16.dp)
            ForecastItem(
                day = day,
                isToday = day.date == today,
                weekMin = weekMin,
                weekMax = weekMax,
                temperatureUnit = temperatureUnit,
            )
        }
    }
}

@Composable
private fun CurrentWeatherMetrics(
    current: CurrentWeather,
    unit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SectionTitle(stringResource(R.string.details_now_title))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    iconRes = R.drawable.ic_thermometer,
                    label = stringResource(R.string.details_feels_like),
                    value = formatTemperature(current.apparentTemperatureC, unit),
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    iconRes = R.drawable.ic_humidity,
                    label = stringResource(R.string.details_humidity),
                    value = stringResource(R.string.value_percent, current.humidityPercent),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    iconRes = R.drawable.ic_wind,
                    label = stringResource(R.string.details_wind),
                    value = stringResource(
                        R.string.value_speed,
                        windSpeedMetersPerSecond(current.windSpeedKmh),
                    ),
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    iconRes = R.drawable.ic_water_drop,
                    label = stringResource(R.string.details_precipitation),
                    value = stringResource(
                        R.string.value_precipitation,
                        String.format(KAZAKH, "%.1f", current.precipitationMm),
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(text = value, style = MaterialTheme.typography.headlineSmall)
        }
    }
}
