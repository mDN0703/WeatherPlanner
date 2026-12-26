package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.ui.components.BarIconButton
import com.example.weathertripplanner.ui.components.BarTextButton
import com.example.weathertripplanner.ui.components.GroupedRow
import com.example.weathertripplanner.ui.components.GroupedSection
import com.example.weathertripplanner.ui.components.LargeTitleScaffold
import com.example.weathertripplanner.ui.components.LoadingView
import com.example.weathertripplanner.ui.components.OfflineBanner
import com.example.weathertripplanner.ui.components.RemoveCityDialog
import com.example.weathertripplanner.ui.components.WeatherCard
import com.example.weathertripplanner.ui.earth.EarthGlobe
import com.example.weathertripplanner.ui.earth.GlobeCity
import com.example.weathertripplanner.ui.format.formatTemperature
import com.example.weathertripplanner.viewmodel.HomeUiState

/** Бірінші экран: айналып тұрған Жер, сақталған қалалар және олардың қазіргі ауа райы. */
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
    onCompareClick: () -> Unit,
) {
    val cities = when (uiState) {
        is HomeUiState.Success -> uiState.cities
        is HomeUiState.Offline -> uiState.cities
        HomeUiState.Loading, HomeUiState.Empty -> emptyList()
    }
    val hasCities = cities.isNotEmpty()

    // rememberSaveable: экран бұрылғаннан кейін де мән сақталады.
    var isEditing by rememberSaveable { mutableStateOf(false) }

    LargeTitleScaffold(
        title = stringResource(R.string.app_name),
        navigationAction = {
            if (hasCities) {
                BarTextButton(
                    text = stringResource(
                        if (isEditing) R.string.action_done else R.string.action_edit,
                    ),
                    onClick = { isEditing = !isEditing },
                    isBold = isEditing,
                )
            }
        },
        actions = {
            if (hasCities) {
                BarIconButton(
                    iconRes = R.drawable.ic_refresh,
                    description = stringResource(R.string.action_refresh),
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                )
            }
            BarIconButton(
                iconRes = R.drawable.ic_add,
                description = stringResource(R.string.action_add_city),
                onClick = onAddCityClick,
            )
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

            HomeUiState.Empty -> EmptyHome(onAddCityClick, contentModifier)

            // Екі күйге бір тармақ: интернет жоғалғанда немесе қосылғанда
            // тізім айналдырылған орнында қалады.
            is HomeUiState.Success, is HomeUiState.Offline -> PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = contentModifier,
            ) {
                CityGrid(
                    cities = cities,
                    offlineReason = (uiState as? HomeUiState.Offline)?.reason,
                    isRefreshing = isRefreshing,
                    isEditing = isEditing,
                    temperatureUnit = temperatureUnit,
                    onCityClick = onCityClick,
                    onRemoveCity = onRemoveCity,
                    onCompareClick = onCompareClick,
                )
            }
        }
    }
}

/** Әзірге қала жоқ: айналып тұрған Жер және қала қосуға шақыру. */
@Composable
private fun EmptyHome(onAddCityClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 32.dp, end = 32.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        HomeGlobe(
            cities = emptyList(),
            temperatureUnit = TemperatureUnit.CELSIUS,
            onCityClick = {},
        )
        Text(
            text = stringResource(R.string.home_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.home_empty_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 340.dp),
        )
        Button(
            onClick = onAddCityClick,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.padding(top = 10.dp),
        ) {
            Text(stringResource(R.string.action_add_city))
        }
    }
}

/** Айналып тұрған Жер. Сақталған қалалар нүктемен белгіленеді. */
@Composable
private fun HomeGlobe(
    cities: List<CityWeather>,
    temperatureUnit: TemperatureUnit,
    onCityClick: (cityId: String) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        EarthGlobe(
            cities = cities.map { it.toGlobeCity(temperatureUnit) },
            description = stringResource(R.string.cd_globe),
            onCityClick = onCityClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
        )
        Text(
            text = stringResource(R.string.home_globe_caption),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 6.dp),
        )
    }
}

private fun CityWeather.toGlobeCity(unit: TemperatureUnit): GlobeCity {
    val temperature = forecast?.let { formatTemperature(it.current.temperatureC, unit) }
    return GlobeCity(
        id = city.id,
        label = listOfNotNull(city.name, temperature).joinToString("  "),
        latitude = city.latitude,
        longitude = city.longitude,
    )
}

/** Телефонда бір баған, планшетте немесе бұрылған телефонда екі не одан көп баған. */
@Composable
private fun CityGrid(
    cities: List<CityWeather>,
    offlineReason: WeatherError?,
    isRefreshing: Boolean,
    isEditing: Boolean,
    temperatureUnit: TemperatureUnit,
    onCityClick: (cityId: String) -> Unit,
    onRemoveCity: (cityId: String) -> Unit,
    onCompareClick: () -> Unit,
) {
    var cityIdToRemove by rememberSaveable { mutableStateOf<String?>(null) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "globe", span = { GridItemSpan(maxLineSpan) }) {
            HomeGlobe(cities, temperatureUnit, onCityClick)
        }
        if (offlineReason != null) {
            item(key = "offline", span = { GridItemSpan(maxLineSpan) }) {
                OfflineBanner(
                    reason = offlineReason,
                    message = stringResource(R.string.offline_saved),
                )
            }
        }
        // Бір қаланы салыстыратын ештеңе жоқ.
        if (cities.size > 1) {
            item(key = "compare", span = { GridItemSpan(maxLineSpan) }) {
                GroupedSection {
                    GroupedRow(
                        title = stringResource(R.string.compare_open),
                        subtitle = stringResource(R.string.compare_open_subtitle),
                        iconRes = R.drawable.ic_compare,
                        modifier = Modifier.clickable(onClick = onCompareClick),
                    )
                }
            }
        }
        items(cities, key = { it.city.id }) { cityWeather ->
            WeatherCard(
                cityWeather = cityWeather,
                temperatureUnit = temperatureUnit,
                isRefreshing = isRefreshing,
                isEditing = isEditing,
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
