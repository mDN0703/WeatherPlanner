package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.logic.TripMove
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.ui.components.BarIconButton
import com.example.weathertripplanner.ui.components.LargeTitleScaffold
import com.example.weathertripplanner.ui.components.LoadingView
import com.example.weathertripplanner.ui.components.MessageView
import com.example.weathertripplanner.ui.components.MovedTripsNotice
import com.example.weathertripplanner.ui.components.TripCard
import com.example.weathertripplanner.ui.components.TripTabs
import com.example.weathertripplanner.ui.format.emptyMessageRes
import com.example.weathertripplanner.ui.format.emptyTitleRes
import com.example.weathertripplanner.viewmodel.TripItem
import com.example.weathertripplanner.viewmodel.TripsTab
import com.example.weathertripplanner.viewmodel.TripsUiState

/** Сапарлар бес тізімге бөлінген, әр тізімнің және «Таңдаулының» өз қойындысы бар. */
@Composable
fun TripsScreen(
    uiState: TripsUiState,
    movedTrips: List<TripMove>,
    onTripClick: (tripId: Long) -> Unit,
    onAddTripClick: () -> Unit,
    onTabSelect: (TripsTab) -> Unit,
    onMovedTripsDismiss: () -> Unit,
    onMoveTrip: (tripId: Long, list: TripList) -> Unit,
    onFavoriteChange: (tripId: Long, isFavorite: Boolean) -> Unit,
) {
    LargeTitleScaffold(
        title = stringResource(R.string.tab_trips),
        actions = {
            BarIconButton(
                iconRes = R.drawable.ic_add,
                description = stringResource(R.string.trip_add),
                onClick = onAddTripClick,
            )
        },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (uiState) {
            TripsUiState.Loading -> LoadingView(
                text = stringResource(R.string.trips_loading),
                modifier = contentModifier,
            )

            TripsUiState.Empty -> MessageView(
                photoRes = R.drawable.sky_sunrise,
                title = stringResource(R.string.trips_empty_title),
                message = stringResource(R.string.trips_empty_message),
                buttonText = stringResource(R.string.trip_add),
                onButtonClick = onAddTripClick,
                modifier = contentModifier,
            )

            is TripsUiState.Success -> Column(modifier = contentModifier) {
                TripTabs(
                    selected = uiState.selectedTab,
                    counts = uiState.counts,
                    onSelect = onTabSelect,
                )
                if (movedTrips.isNotEmpty()) {
                    MovedTripsNotice(
                        moves = movedTrips,
                        onOpenList = { list -> onTabSelect(TripsTab.of(list)) },
                        onDismiss = onMovedTripsDismiss,
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp),
                    )
                }
                if (uiState.trips.isEmpty()) {
                    EmptyTab(tab = uiState.selectedTab, onAddTripClick = onAddTripClick)
                } else {
                    TripGrid(
                        trips = uiState.trips,
                        onTripClick = onTripClick,
                        onMoveTrip = onMoveTrip,
                        onFavoriteChange = onFavoriteChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyTab(tab: TripsTab, onAddTripClick: () -> Unit) {
    // Жаңа сапар әрқашан «Жоспарда» тізіміне түседі, сондықтан батырма тек сонда керек.
    val canAdd = tab == TripsTab.PLANNED
    MessageView(
        photoRes = R.drawable.sky_sunrise,
        title = stringResource(tab.emptyTitleRes),
        message = stringResource(tab.emptyMessageRes),
        buttonText = if (canAdd) stringResource(R.string.trip_add) else null,
        onButtonClick = onAddTripClick,
    )
}

@Composable
private fun TripGrid(
    trips: List<TripItem>,
    onTripClick: (tripId: Long) -> Unit,
    onMoveTrip: (tripId: Long, list: TripList) -> Unit,
    onFavoriteChange: (tripId: Long, isFavorite: Boolean) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(trips, key = { it.trip.id }) { item ->
            TripCard(
                item = item,
                onClick = { onTripClick(item.trip.id) },
                onMove = { list -> onMoveTrip(item.trip.id, list) },
                onFavoriteChange = { isFavorite -> onFavoriteChange(item.trip.id, isFavorite) },
            )
        }
    }
}
