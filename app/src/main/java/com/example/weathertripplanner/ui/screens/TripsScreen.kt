package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import com.example.weathertripplanner.ui.components.BarIconButton
import com.example.weathertripplanner.ui.components.LargeTitleScaffold
import com.example.weathertripplanner.ui.components.LoadingView
import com.example.weathertripplanner.ui.components.MessageView
import com.example.weathertripplanner.ui.components.TripCard
import com.example.weathertripplanner.viewmodel.TripsUiState

/** Жоспарланған сапарлар тізімі. */
@Composable
fun TripsScreen(
    uiState: TripsUiState,
    onTripClick: (tripId: Long) -> Unit,
    onAddTripClick: () -> Unit,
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

            is TripsUiState.Success -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = contentModifier,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 4.dp,
                    end = 16.dp,
                    bottom = 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uiState.trips, key = { it.trip.id }) { item ->
                    TripCard(item = item, onClick = { onTripClick(item.trip.id) })
                }
            }
        }
    }
}
