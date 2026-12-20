package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.logic.PackingItem
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.ui.components.BackButton
import com.example.weathertripplanner.ui.components.ClothesList
import com.example.weathertripplanner.ui.components.ConfirmDeleteDialog
import com.example.weathertripplanner.ui.components.DayRatingChip
import com.example.weathertripplanner.ui.components.DayRow
import com.example.weathertripplanner.ui.components.EarthBackdrop
import com.example.weathertripplanner.ui.components.GroupedRow
import com.example.weathertripplanner.ui.components.GroupedSection
import com.example.weathertripplanner.ui.components.InlineTopBar
import com.example.weathertripplanner.ui.components.LoadingView
import com.example.weathertripplanner.ui.components.OfflineBanner
import com.example.weathertripplanner.ui.components.RowDivider
import com.example.weathertripplanner.ui.components.SpaceScaffold
import com.example.weathertripplanner.ui.components.WeatherIcon
import com.example.weathertripplanner.ui.components.forecastDateText
import com.example.weathertripplanner.ui.format.formatDateRange
import com.example.weathertripplanner.ui.format.formatDateTime
import com.example.weathertripplanner.ui.format.formatFullDay
import com.example.weathertripplanner.ui.format.formatTemperature
import com.example.weathertripplanner.ui.format.labelRes
import com.example.weathertripplanner.ui.format.visuals
import com.example.weathertripplanner.ui.theme.onPhoto
import com.example.weathertripplanner.viewmodel.TripDay
import com.example.weathertripplanner.viewmodel.TripDetailsUiState
import java.time.LocalDate

/** Бір сапар: ең жақсы күн, сөмкеге салатын заттар және әр күннің бағасы. */
@Composable
fun TripDetailsScreen(
    uiState: TripDetailsUiState,
    temperatureUnit: TemperatureUnit,
    onDeleteTrip: () -> Unit,
    onBackClick: () -> Unit,
) {
    // Сапар жойылған бойда экран өзі жабылады.
    LaunchedEffect(uiState) {
        if (uiState is TripDetailsUiState.NotFound) onBackClick()
    }

    val destination = (uiState as? TripDetailsUiState.Success)?.trip?.destination
    val scrollState = rememberScrollState()

    SpaceScaffold(
        topBar = {
            InlineTopBar(
                title = "",
                navigationAction = {
                    BackButton(
                        previousTitle = stringResource(R.string.tab_trips),
                        onClick = onBackClick,
                        color = Color.White,
                    )
                },
            )
        },
        backdrop = {
            if (destination != null) {
                EarthBackdrop(
                    city = destination.city,
                    scrollOffset = { scrollState.value },
                )
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (uiState) {
            TripDetailsUiState.Loading, TripDetailsUiState.NotFound -> LoadingView(
                text = stringResource(R.string.trips_loading),
                modifier = contentModifier,
            )

            is TripDetailsUiState.Success -> Column(
                modifier = contentModifier.verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        // Жоғарыда қаланың ғарыштан көрінісіне орын қалады.
                        .padding(start = 16.dp, top = 110.dp, end = 16.dp, bottom = 32.dp)
                        .widthIn(max = MAX_CONTENT_WIDTH),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    TripContent(uiState, temperatureUnit, onDeleteTrip)
                }
            }
        }
    }
}

@Composable
private fun TripContent(
    state: TripDetailsUiState.Success,
    temperatureUnit: TemperatureUnit,
    onDeleteTrip: () -> Unit,
) {
    val trip = state.trip
    val dates = formatDateRange(trip.startDate, trip.endDate)

    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
        Text(
            text = trip.destination.city.name,
            style = MaterialTheme.typography.headlineMedium.onPhoto(),
        )
        Text(text = dates, style = MaterialTheme.typography.titleMedium.onPhoto())
    }

    if (state.offlineReason != null) {
        OfflineBanner(
            reason = state.offlineReason,
            message = stringResource(
                R.string.offline_saved_at,
                trip.destination.updatedAt?.let { formatDateTime(it) }
                    ?: stringResource(R.string.value_unknown),
            ),
        )
    }

    if (state.bestDay != null) {
        BestDayCard(state.bestDay, temperatureUnit)
        if (state.clothes.isNotEmpty()) {
            GroupedSection(title = stringResource(R.string.trip_clothes_title)) {
                ClothesList(items = state.clothes, modifier = Modifier.padding(14.dp))
            }
        }
        PackingSection(state.packingList)
        TripDaysSection(state.days, trip.destination.forecast)
    } else {
        NoForecastCard(trip)
    }

    if (trip.note.isNotBlank()) {
        GroupedSection(title = stringResource(R.string.trip_note_title)) {
            GroupedRow(title = trip.note)
        }
    }

    DeleteTripButton(
        message = stringResource(R.string.trip_delete_message, trip.destination.city.name, dates),
        onDeleteTrip = onDeleteTrip,
    )
}

@Composable
private fun BestDayCard(day: DailyForecast, unit: TemperatureUnit) {
    GroupedSection {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            WeatherIcon(condition = day.condition, size = 56.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.trip_best_day),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formatFullDay(day.date),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(
                        R.string.max_min,
                        formatTemperature(day.maxTemperatureC, unit),
                        formatTemperature(day.minTemperatureC, unit),
                    ) + " · " + stringResource(day.condition.labelRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PackingSection(items: List<PackingItem>) {
    GroupedSection(title = stringResource(R.string.trip_packing_title)) {
        if (items.isEmpty()) {
            GroupedRow(title = stringResource(R.string.trip_packing_empty))
        }
        items.forEachIndexed { index, item ->
            // Сызық иконканың емес, мәтіннің тұсынан басталады.
            if (index > 0) RowDivider(startIndent = 54.dp)
            GroupedRow(
                title = stringResource(item.visuals.titleRes),
                subtitle = stringResource(item.visuals.reasonRes),
                iconRes = item.visuals.iconRes,
            )
        }
    }
}

@Composable
private fun TripDaysSection(days: List<TripDay>, forecast: Forecast?) {
    val today: LocalDate? = forecast?.today()
    GroupedSection(
        title = stringResource(R.string.trip_days_title),
        footer = stringResource(R.string.trip_days_footer),
    ) {
        days.forEachIndexed { index, day ->
            if (index > 0) RowDivider(endIndent = 16.dp)
            DayRow(day = day.forecast, isToday = day.forecast.date == today) {
                DayRatingChip(day.rating)
            }
        }
    }
}

/** Болжам 7 күнге ғана беріледі, сондықтан алыс сапарға кеңес әлі жоқ. */
@Composable
private fun NoForecastCard(trip: Trip) {
    val needsToWait = trip.forecastAvailableFrom() > LocalDate.now()
    GroupedSection(footer = stringResource(R.string.trip_days_footer)) {
        GroupedRow(
            title = if (needsToWait) {
                forecastDateText(trip)
            } else {
                stringResource(R.string.trip_no_forecast)
            },
        )
    }
}

@Composable
private fun DeleteTripButton(message: String, onDeleteTrip: () -> Unit) {
    var isDialogOpen by rememberSaveable { mutableStateOf(false) }

    GroupedSection {
        Text(
            text = stringResource(R.string.trip_delete),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { isDialogOpen = true }
                .heightIn(min = 48.dp)
                .wrapContentHeight(Alignment.CenterVertically),
        )
    }

    if (isDialogOpen) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.trip_delete_title),
            message = message,
            onConfirm = {
                isDialogOpen = false
                onDeleteTrip()
            },
            onDismiss = { isDialogOpen = false },
        )
    }
}
