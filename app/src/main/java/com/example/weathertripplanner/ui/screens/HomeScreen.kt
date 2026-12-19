package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.ui.components.LoadingView
import com.example.weathertripplanner.ui.components.MessageView
import com.example.weathertripplanner.ui.components.OfflineBanner
import com.example.weathertripplanner.ui.components.RemoveCityDialog
import com.example.weathertripplanner.ui.components.WeatherCard
import com.example.weathertripplanner.viewmodel.HomeUiState

/** The first screen: the list of saved cities with their current weather. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    isRefreshing: Boolean,
    temperatureUnit: TemperatureUnit,
    onRefresh: () -> Unit,
    onCityClick: (cityId: String) -> Unit,
    onRemoveCity: (cityId: String) -> Unit,
    onAddCityClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val cities = when (uiState) {
        is HomeUiState.Success -> uiState.cities
        is HomeUiState.Offline -> uiState.cities
        HomeUiState.Loading, HomeUiState.Empty -> emptyList()
    }
    val hasCities = cities.isNotEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    if (hasCities) {
                        IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.action_refresh),
                            )
                        }
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            if (hasCities) {
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.action_add_city)) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    onClick = onAddCityClick,
                )
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (uiState) {
            HomeUiState.Loading -> LoadingView(
                text = stringResource(R.string.home_loading),
                modifier = contentModifier,
            )

            HomeUiState.Empty -> MessageView(
                iconRes = R.drawable.ic_weather_partly_cloudy,
                title = stringResource(R.string.home_empty_title),
                message = stringResource(R.string.home_empty_message),
                buttonText = stringResource(R.string.action_add_city),
                onButtonClick = onAddCityClick,
                modifier = contentModifier,
            )

            // One branch for both states, so the list keeps its scroll position
            // when the app goes offline or online.
            is HomeUiState.Success, is HomeUiState.Offline -> PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = contentModifier,
            ) {
                CityGrid(
                    cities = cities,
                    offlineReason = (uiState as? HomeUiState.Offline)?.reason,
                    isRefreshing = isRefreshing,
                    temperatureUnit = temperatureUnit,
                    onCityClick = onCityClick,
                    onRemoveCity = onRemoveCity,
                )
            }
        }
    }
}

/** One column on a phone, two or more columns on a tablet or a rotated phone. */
@Composable
private fun CityGrid(
    cities: List<CityWeather>,
    offlineReason: WeatherError?,
    isRefreshing: Boolean,
    temperatureUnit: TemperatureUnit,
    onCityClick: (cityId: String) -> Unit,
    onRemoveCity: (cityId: String) -> Unit,
) {
    // rememberSaveable keeps the dialog open after a screen rotation.
    var cityIdToRemove by rememberSaveable { mutableStateOf<String?>(null) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        modifier = Modifier.fillMaxSize(),
        // The bottom padding leaves space for the "Add city" button.
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (offlineReason != null) {
            item(key = "offline", span = { GridItemSpan(maxLineSpan) }) {
                OfflineBanner(
                    reason = offlineReason,
                    message = stringResource(R.string.offline_saved),
                )
            }
        }
        items(cities, key = { it.city.id }) { cityWeather ->
            WeatherCard(
                cityWeather = cityWeather,
                temperatureUnit = temperatureUnit,
                isRefreshing = isRefreshing,
                onClick = { onCityClick(cityWeather.city.id) },
                onRemoveClick = { cityIdToRemove = cityWeather.city.id },
            )
        }
    }

    val cityToRemove = cities.find { it.city.id == cityIdToRemove }?.city
    if (cityToRemove != null) {
        RemoveCityDialog(
            cityName = cityToRemove.name,
            onConfirm = {
                onRemoveCity(cityToRemove.id)
                cityIdToRemove = null
            },
            onDismiss = { cityIdToRemove = null },
        )
    }
}
