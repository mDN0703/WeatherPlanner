package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.logic.CityRank
import com.example.weathertripplanner.domain.logic.ComparePeriod
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.ui.components.BackButton
import com.example.weathertripplanner.ui.components.DayRatingChip
import com.example.weathertripplanner.ui.components.GroupedRow
import com.example.weathertripplanner.ui.components.GroupedSection
import com.example.weathertripplanner.ui.components.InlineTopBar
import com.example.weathertripplanner.ui.components.LoadingView
import com.example.weathertripplanner.ui.components.RowDivider
import com.example.weathertripplanner.ui.components.SegmentedControl
import com.example.weathertripplanner.ui.components.SpaceScaffold
import com.example.weathertripplanner.ui.components.WeatherIcon
import com.example.weathertripplanner.ui.format.formatFullDay
import com.example.weathertripplanner.ui.format.formatTemperature
import com.example.weathertripplanner.ui.format.labelRes
import com.example.weathertripplanner.viewmodel.CompareUiState

/** Сақталған қалалардың қайсысында ауа райы жақсы: бүгін, демалыста немесе 7 күнде. */
@Composable
fun CompareScreen(
    uiState: CompareUiState,
    temperatureUnit: TemperatureUnit,
    onPeriodSelect: (ComparePeriod) -> Unit,
    onCityClick: (cityId: String) -> Unit,
    onBackClick: () -> Unit,
) {
    SpaceScaffold(
        topBar = {
            InlineTopBar(
                title = stringResource(R.string.compare_title),
                navigationAction = {
                    BackButton(
                        previousTitle = stringResource(R.string.tab_cities),
                        onClick = onBackClick,
                    )
                },
            )
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        val result = uiState.result
        if (result == null) {
            LoadingView(text = stringResource(R.string.home_loading), modifier = contentModifier)
            return@SpaceScaffold
        }

        Column(
            modifier = contentModifier.verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 32.dp)
                    .widthIn(max = MAX_CONTENT_WIDTH),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                SegmentedControl(
                    options = ComparePeriod.entries,
                    selected = uiState.period,
                    label = { stringResource(it.labelRes) },
                    onSelect = onPeriodSelect,
                )
                if (result.ranked.isEmpty()) {
                    GroupedSection {
                        GroupedRow(
                            title = stringResource(R.string.compare_empty_title),
                            subtitle = stringResource(R.string.compare_empty_message),
                        )
                    }
                } else {
                    WinnerCard(uiState.winners)
                    RankingSection(result.ranked, uiState.period, temperatureUnit, onCityClick)
                }
                if (result.withoutForecast.isNotEmpty()) {
                    WithoutForecastSection(result.withoutForecast)
                }
            }
        }
    }
}

private val ComparePeriod.labelRes: Int
    get() = when (this) {
        ComparePeriod.TODAY -> R.string.day_today
        ComparePeriod.WEEKEND -> R.string.compare_weekend
        ComparePeriod.WEEK -> R.string.compare_week
    }

@Composable
private fun WinnerCard(winners: List<CityRank>) {
    val first = winners.first()
    GroupedSection {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            WeatherIcon(condition = first.bestDay.condition, size = 56.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (winners.size == 1) R.string.compare_winner else R.string.compare_tie,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = winners.joinToString { it.city.name },
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(R.string.compare_score, first.score),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DayRatingChip(first.rating)
        }
    }
}

@Composable
private fun RankingSection(
    ranked: List<CityRank>,
    period: ComparePeriod,
    temperatureUnit: TemperatureUnit,
    onCityClick: (cityId: String) -> Unit,
) {
    GroupedSection(
        title = stringResource(R.string.compare_all),
        footer = stringResource(R.string.compare_footer),
    ) {
        ranked.forEachIndexed { index, rank ->
            if (index > 0) RowDivider()
            GroupedRow(
                title = rank.city.name,
                subtitle = if (period == ComparePeriod.TODAY) {
                    todayText(rank, temperatureUnit)
                } else {
                    severalDaysText(rank)
                },
                modifier = Modifier.clickable { onCityClick(rank.city.id) },
                leading = { WeatherIcon(condition = rank.bestDay.condition) },
                trailing = {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        DayRatingChip(rank.rating)
                        Text(
                            text = stringResource(R.string.compare_score, rank.score),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun todayText(rank: CityRank, unit: TemperatureUnit): String {
    val day = rank.bestDay
    return stringResource(
        R.string.max_min,
        formatTemperature(day.maxTemperatureC, unit),
        formatTemperature(day.minTemperatureC, unit),
    ) + " · " + stringResource(day.condition.labelRes)
}

@Composable
private fun severalDaysText(rank: CityRank): String =
    stringResource(R.string.compare_good_days, rank.goodDayCount, rank.days.size) + "\n" +
        stringResource(R.string.compare_best_day, formatFullDay(rank.bestDay.date))

@Composable
private fun WithoutForecastSection(cities: List<City>) {
    GroupedSection(
        title = stringResource(R.string.compare_no_forecast_title),
        footer = stringResource(R.string.compare_no_forecast_message),
    ) {
        cities.forEachIndexed { index, city ->
            if (index > 0) RowDivider()
            GroupedRow(title = city.name)
        }
    }
}
