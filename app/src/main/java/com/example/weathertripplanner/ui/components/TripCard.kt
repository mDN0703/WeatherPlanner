package com.example.weathertripplanner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.domain.model.TripStatus
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.ui.format.formatDateRange
import com.example.weathertripplanner.ui.format.formatDay
import com.example.weathertripplanner.ui.format.formatWeekday
import com.example.weathertripplanner.ui.theme.onPhoto
import com.example.weathertripplanner.viewmodel.TripItem

/** Сапарлар тізіміндегі бір сапар. Фонында – баратын қаланың ғарыштан көрінісі. */
@Composable
fun TripCard(
    item: TripItem,
    onClick: () -> Unit,
    onMove: (TripList) -> Unit,
    onFavoriteChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trip = item.trip
    val city = trip.destination.city
    val condition = item.bestDay?.condition
        ?: trip.destination.forecast?.current?.condition
        ?: WeatherCondition.PARTLY_CLOUDY
    val typography = MaterialTheme.typography

    PhotoCard(
        city = city,
        isDay = true,
        onClick = onClick,
        modifier = modifier,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, top = 8.dp, end = 8.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = city.name,
                        style = typography.headlineSmall.onPhoto(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatDateRange(trip.startDate, trip.endDate),
                        style = typography.titleSmall.onPhoto(),
                    )
                    Text(
                        text = adviceText(item),
                        style = typography.bodyMedium.onPhoto(),
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    TripStatusChip(item.status)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row {
                        FavoriteButton(isFavorite = trip.isFavorite, onChange = onFavoriteChange)
                        MoveTripMenu(current = trip.list, onMove = onMove)
                    }
                    WeatherIcon(condition = condition, size = 64.dp)
                }
            }
            if (item.suggestVisited) {
                VisitedSuggestion(
                    onAccept = { onMove(TripList.VISITED) },
                    modifier = Modifier.padding(start = 18.dp, end = 8.dp, bottom = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun adviceText(item: TripItem): String {
    val bestDay = item.bestDay
    return when {
        bestDay != null -> stringResource(
            R.string.trip_best_day_short,
            "${formatWeekday(bestDay.date)}, ${formatDay(bestDay.date)}",
        )

        item.needsToWaitForForecast() -> forecastDateText(item.trip)

        else -> stringResource(R.string.trip_no_forecast)
    }
}

/** Сапар 7 күннен алыс болса, болжам қай күні шығатынын айтамыз. */
@Composable
fun forecastDateText(trip: Trip): String =
    stringResource(R.string.trip_forecast_from, formatDay(trip.forecastAvailableFrom()))

private fun TripItem.needsToWaitForForecast(): Boolean =
    status is TripStatus.Upcoming && status.daysLeft >= Trip.FORECAST_DAYS
