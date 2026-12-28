package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.MapLayer
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.ui.components.GroupedRow
import com.example.weathertripplanner.ui.components.OfflineBanner
import com.example.weathertripplanner.ui.components.RowDivider
import com.example.weathertripplanner.ui.components.SearchField
import com.example.weathertripplanner.ui.components.SegmentedControl
import com.example.weathertripplanner.ui.components.WeatherIcon
import com.example.weathertripplanner.ui.earth.CityThumbnail
import com.example.weathertripplanner.ui.format.formatDateTime
import com.example.weathertripplanner.ui.format.formatDay
import com.example.weathertripplanner.ui.format.formatTemperature
import com.example.weathertripplanner.ui.format.formatWeekday
import com.example.weathertripplanner.ui.format.labelRes
import com.example.weathertripplanner.ui.format.messageRes
import com.example.weathertripplanner.ui.format.windSpeedMetersPerSecond
import com.example.weathertripplanner.ui.map.WorldMap
import com.example.weathertripplanner.ui.map.colorScale
import com.example.weathertripplanner.ui.map.rememberWorldMapState
import com.example.weathertripplanner.ui.theme.Panel
import com.example.weathertripplanner.viewmodel.MapMarker
import com.example.weathertripplanner.viewmodel.MapUiState
import com.example.weathertripplanner.viewmodel.SearchState
import com.example.weathertripplanner.viewmodel.SelectedPlace
import java.time.LocalDate
import kotlinx.coroutines.launch

/** Картадағы әрекеттер. Олар көп болғандықтан, бір жерге жинап берілген. */
class MapActions(
    val onQueryChange: (String) -> Unit,
    val onLayerSelect: (MapLayer) -> Unit,
    val onDaySelect: (daysFromToday: Int) -> Unit,
    val onCitySelect: (City) -> Unit,
    val onPointSelect: (latitude: Double, longitude: Double) -> Unit,
    val onPlaceClose: () -> Unit,
    val onSaveCity: () -> Unit,
    val onOpenForecast: (cityId: String) -> Unit,
    val onPlanTrip: (cityId: String) -> Unit,
    val onRefresh: () -> Unit,
)

/** Синоптиктердің картасы: бүкіл әлемнің ауа райы бір экранда. */
@Composable
fun MapScreen(
    uiState: MapUiState,
    query: String,
    searchState: SearchState,
    temperatureUnit: TemperatureUnit,
    actions: MapActions,
) {
    val mapState = rememberWorldMapState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val showCity: (City) -> Unit = { city ->
        focusManager.clearFocus()
        actions.onCitySelect(city)
        scope.launch { mapState.flyTo(city) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WorldMap(
            state = mapState,
            markers = uiState.markers,
            layer = uiState.layer,
            temperatureUnit = temperatureUnit,
            selectedCity = uiState.selected?.city,
            onCityClick = showCity,
            onPointClick = { latitude, longitude ->
                focusManager.clearFocus()
                actions.onPointSelect(latitude, longitude)
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Панельдер орынды өзара бөліседі, сондықтан ешқашан бірін-бірі жаппайды.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            val isShort = maxHeight < SHORT_SCREEN_HEIGHT
            val buttons: @Composable (Modifier) -> Unit = { buttonsModifier ->
                MapButtons(
                    isLoading = uiState.isLoading,
                    // Биіктігі аз тік экранда батырмалар бір қатарға тұрады.
                    inRow = isShort && maxWidth <= maxHeight,
                    onZoomIn = { scope.launch { mapState.zoomBy(1.8f) } },
                    onZoomOut = { scope.launch { mapState.zoomBy(1 / 1.8f) } },
                    onRefresh = actions.onRefresh,
                    modifier = buttonsModifier,
                )
            }
            val controls = MapControls(uiState, query, searchState, temperatureUnit, actions, showCity)
            if (isShort && maxWidth > maxHeight) {
                WideControls(controls, buttons)
            } else {
                TallControls(controls, isShort, buttons)
            }
        }
    }
}

/** Осыдан аласа экранда (мысалы, бұрылған телефонда) панельдер ықшам орналасады. */
private val SHORT_SCREEN_HEIGHT = 500.dp

/** Картаның үстіндегі панельдерге керек деректер. */
private class MapControls(
    val uiState: MapUiState,
    val query: String,
    val searchState: SearchState,
    val unit: TemperatureUnit,
    val actions: MapActions,
    val showCity: (City) -> Unit,
)

/** Тік экран: іздеу жоғарыда, қалғаны төменде. Орын жетпесе, төменгі бөлік айналдырылады. */
@Composable
private fun TallControls(
    controls: MapControls,
    isShort: Boolean,
    buttons: @Composable (Modifier) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SearchAndLayers(
            controls = controls,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .widthIn(max = MAX_CONTENT_WIDTH),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                .widthIn(max = MAX_CONTENT_WIDTH),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
        ) {
            buttons(Modifier.align(Alignment.End))
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlaceInfo(controls, showIcon = !isShort)
                DaysAndLegend(
                    uiState = controls.uiState,
                    unit = controls.unit,
                    onDaySelect = controls.actions.onDaySelect,
                    showSources = !isShort,
                )
            }
        }
    }
}

/** Бұрылған телефон: сол жақта іздеу мен күндер, оң жақта ауа райы мен батырмалар. */
@Composable
private fun WideControls(controls: MapControls, buttons: @Composable (Modifier) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(0.46f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchAndLayers(controls)
            if (controls.query.isBlank()) {
                DaysAndLegend(
                    uiState = controls.uiState,
                    unit = controls.unit,
                    onDaySelect = controls.actions.onDaySelect,
                    showSources = false,
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(0.54f)
                .align(Alignment.Bottom)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlaceInfo(controls, showIcon = false, extremesInColumn = true)
        }
        buttons(Modifier.align(Alignment.Bottom))
    }
}

/** Қала іздеу және карта қабатын таңдау. */
@Composable
private fun SearchAndLayers(controls: MapControls, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MapPanel {
            SearchField(
                query = controls.query,
                onQueryChange = controls.actions.onQueryChange,
                placeholder = stringResource(R.string.map_search_hint),
            )
        }
        if (controls.query.isNotBlank()) {
            SearchResults(controls.searchState, controls.showCity)
        } else {
            MapPanel {
                SegmentedControl(
                    options = MapLayer.entries,
                    selected = controls.uiState.layer,
                    label = { stringResource(it.labelRes) },
                    onSelect = controls.actions.onLayerSelect,
                )
            }
        }
    }
}

/** Таңдалған жер, ал ол жоқ болса – ең жылы және ең суық қала. */
@Composable
private fun PlaceInfo(
    controls: MapControls,
    showIcon: Boolean,
    extremesInColumn: Boolean = false,
) {
    val uiState = controls.uiState
    if (uiState.error != null) MapOfflineBanner(uiState)
    if (uiState.selected != null) {
        PlaceCard(
            place = uiState.selected,
            daysFromToday = uiState.daysFromToday,
            unit = controls.unit,
            actions = controls.actions,
            // Тар орында қала атауы иконкадан маңызды, ал ауа райы астында сөзбен жазылған.
            showIcon = showIcon,
        )
    } else {
        Extremes(uiState, controls.unit, controls.showCity, inColumn = extremesInColumn)
    }
}

private val MapLayer.labelRes: Int
    get() = when (this) {
        MapLayer.TEMPERATURE -> R.string.map_layer_temperature
        MapLayer.PRECIPITATION -> R.string.map_layer_precipitation
        MapLayer.WIND -> R.string.map_layer_wind
    }

/** Картаның үстіндегі панель. Ол мөлдір емес дерлік, сондықтан мәтін кез келген жерде оқылады. */
@Composable
private fun MapPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = Panel.copy(alpha = 0.94f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(content = content)
    }
}

@Composable
private fun SearchResults(searchState: SearchState, onCityClick: (City) -> Unit) {
    MapPanel {
        Column(
            modifier = Modifier
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            searchState.cities.forEachIndexed { index, city ->
                if (index > 0) RowDivider(startIndent = 76.dp)
                GroupedRow(
                    leading = { CityThumbnail(city) },
                    title = city.name,
                    subtitle = listOfNotNull(city.region, city.country.ifBlank { null })
                        .joinToString(", "),
                    modifier = Modifier.clickable { onCityClick(city) },
                )
            }
            when {
                searchState.isSearching -> GroupedRow(
                    title = stringResource(R.string.search_loading),
                    leading = {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    },
                )

                searchState.error != null -> GroupedRow(
                    title = stringResource(R.string.search_failed),
                )

                searchState.cities.isEmpty() -> GroupedRow(
                    title = stringResource(R.string.search_empty_title),
                    subtitle = stringResource(R.string.search_empty_message),
                )
            }
        }
    }
}

@Composable
private fun MapButtons(
    isLoading: Boolean,
    inRow: Boolean,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Arrangement.spacedBy(8.dp)
    val content: @Composable () -> Unit = {
        MapButton(R.drawable.ic_add, stringResource(R.string.map_zoom_in), onZoomIn)
        MapButton(R.drawable.ic_minus, stringResource(R.string.map_zoom_out), onZoomOut)
        RefreshButton(isLoading, onRefresh)
    }
    if (inRow) {
        Row(modifier = modifier, horizontalArrangement = spacing) { content() }
    } else {
        Column(modifier = modifier, verticalArrangement = spacing) { content() }
    }
}

@Composable
private fun RefreshButton(isLoading: Boolean, onRefresh: () -> Unit) {
    if (isLoading) {
        Surface(shape = CircleShape, color = Panel.copy(alpha = 0.94f)) {
            CircularProgressIndicator(
                modifier = Modifier
                    .padding(12.dp)
                    .size(24.dp),
                strokeWidth = 2.dp,
            )
        }
    } else {
        MapButton(R.drawable.ic_refresh, stringResource(R.string.action_refresh), onRefresh)
    }
}

@Composable
private fun MapButton(iconRes: Int, description: String, onClick: () -> Unit) {
    Surface(shape = CircleShape, color = Panel.copy(alpha = 0.94f)) {
        IconButton(onClick = onClick) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = description,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Сақталған карта бар болса, оның уақытын айтамыз, әйтпесе бірінші жүктеуге интернет сұраймыз. */
@Composable
private fun MapOfflineBanner(uiState: MapUiState) {
    val error = uiState.error ?: return
    OfflineBanner(
        reason = error,
        message = if (uiState.updatedAt != null) {
            stringResource(R.string.map_offline, formatDateTime(uiState.updatedAt))
        } else {
            stringResource(R.string.map_offline_empty)
        },
    )
}

/** Қазір әлемде ең жылы және ең суық жер. Басылса, карта сол қалаға жылжиды. */
@Composable
private fun Extremes(
    uiState: MapUiState,
    unit: TemperatureUnit,
    onCityClick: (City) -> Unit,
    inColumn: Boolean,
) {
    val warmest = uiState.warmest ?: return
    val coldest = uiState.coldest ?: return
    if (inColumn) {
        ExtremeCard(R.string.map_warmest, warmest, unit, onCityClick)
        ExtremeCard(R.string.map_coldest, coldest, unit, onCityClick)
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ExtremeCard(R.string.map_warmest, warmest, unit, onCityClick, Modifier.weight(1f))
        ExtremeCard(R.string.map_coldest, coldest, unit, onCityClick, Modifier.weight(1f))
    }
}

@Composable
private fun ExtremeCard(
    titleRes: Int,
    marker: MapMarker,
    unit: TemperatureUnit,
    onCityClick: (City) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = { onCityClick(marker.city) },
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = Panel.copy(alpha = 0.94f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = marker.city.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = formatTemperature(marker.reading.temperatureC, unit),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
    }
}

/** Таңдалған жердің ауа райы және ол туралы әрекеттер. */
@Composable
private fun PlaceCard(
    place: SelectedPlace,
    daysFromToday: Int,
    unit: TemperatureUnit,
    actions: MapActions,
    showIcon: Boolean,
) {
    MapPanel {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = place.city.name,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = place.city.country.ifBlank { stringResource(R.string.map_point) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val reading = place.reading
            if (reading != null) {
                if (showIcon) WeatherIcon(condition = reading.condition, size = 44.dp)
                Text(
                    text = formatTemperature(reading.temperatureC, unit),
                    style = MaterialTheme.typography.displaySmall,
                )
            } else if (place.error == null) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
            }
            IconButton(onClick = actions.onPlaceClose) {
                Icon(
                    painter = painterResource(R.drawable.ic_clear),
                    contentDescription = stringResource(R.string.map_close),
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = placeDetails(place, daysFromToday, unit),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
        PlaceActions(place, actions)
    }
}

/** Мысалы: «Ертең: Қар · −9° / −17° · жауын 70% · жел 5 м/с». */
@Composable
private fun placeDetails(place: SelectedPlace, daysFromToday: Int, unit: TemperatureUnit): String {
    val reading = place.reading
    if (reading == null) {
        return stringResource(
            when {
                place.error != null -> place.error.messageRes
                place.forecast != null -> R.string.map_no_day
                else -> R.string.card_loading
            },
        )
    }
    val day = place.forecast?.let { forecast ->
        forecast.daily.find { it.date == forecast.today().plusDays(daysFromToday.toLong()) }
    }
    return listOfNotNull(
        "${dayName(daysFromToday)}: ${stringResource(reading.condition.labelRes)}",
        day?.let {
            stringResource(
                R.string.max_min,
                formatTemperature(it.maxTemperatureC, unit),
                formatTemperature(it.minTemperatureC, unit),
            )
        },
        stringResource(R.string.map_precipitation, reading.precipitationPercent),
        stringResource(R.string.map_wind, windSpeedMetersPerSecond(reading.windKmh)),
    ).joinToString(" · ")
}

@Composable
private fun PlaceActions(place: SelectedPlace, actions: MapActions) {
    val savedId = place.savedCityId
    Row(
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when {
            savedId != null -> {
                Button(onClick = { actions.onOpenForecast(savedId) }) {
                    Text(stringResource(R.string.map_open_forecast))
                }
                TextButton(onClick = { actions.onPlanTrip(savedId) }) {
                    Text(stringResource(R.string.map_plan_trip))
                }
            }

            place.canBeSaved -> Button(onClick = actions.onSaveCity) {
                Text(stringResource(R.string.map_save_city))
            }
        }
    }
}

@Composable
private fun DaysAndLegend(
    uiState: MapUiState,
    unit: TemperatureUnit,
    onDaySelect: (daysFromToday: Int) -> Unit,
    showSources: Boolean,
) {
    MapPanel {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(MAP_DAYS) { day ->
                DayChip(
                    text = dayName(day),
                    isSelected = day == uiState.daysFromToday,
                    onClick = { onDaySelect(day) },
                )
            }
        }
        Legend(uiState.layer, unit)
        if (showSources) {
            Text(
                text = stringResource(R.string.map_sources),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun DayChip(text: String, isSelected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) scheme.primary else scheme.surfaceContainer)
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = if (isSelected) scheme.onPrimary else scheme.onSurface,
            maxLines = 1,
        )
    }
}

/** Түстердің мағынасы: жолақ және оның астындағы сандар. */
@Composable
private fun Legend(layer: MapLayer, unit: TemperatureUnit) {
    val scale = layer.colorScale
    val colors = remember(layer) {
        List(LEGEND_COLORS) { index ->
            val part = index / (LEGEND_COLORS - 1.0)
            Color(scale.colorAt(scale.min + (scale.max - scale.min) * part))
        }
    }
    Column(modifier = Modifier.padding(horizontal = 14.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(colors)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 3.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            repeat(LEGEND_LABELS) { index ->
                val part = index / (LEGEND_LABELS - 1.0)
                Text(
                    text = legendLabel(layer, scale.min + (scale.max - scale.min) * part, unit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun legendLabel(layer: MapLayer, value: Double, unit: TemperatureUnit): String =
    when (layer) {
        MapLayer.TEMPERATURE -> formatTemperature(value, unit)
        MapLayer.PRECIPITATION -> stringResource(R.string.value_percent, value.toInt())
        MapLayer.WIND -> stringResource(R.string.value_speed, windSpeedMetersPerSecond(value))
    }

/** «Қазір», «Ертең», содан кейін «Жм, 18 жел.» */
@Composable
private fun dayName(daysFromToday: Int): String = when (daysFromToday) {
    0 -> stringResource(R.string.details_now)
    1 -> stringResource(R.string.day_tomorrow)
    else -> {
        val date = LocalDate.now().plusDays(daysFromToday.toLong())
        "${formatWeekday(date)}, ${formatDay(date)}"
    }
}

private const val MAP_DAYS = 7
private const val LEGEND_COLORS = 24
private const val LEGEND_LABELS = 5
