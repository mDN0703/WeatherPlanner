package com.example.weathertripplanner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.ui.format.labelRes
import com.example.weathertripplanner.ui.theme.CityMarker
import com.example.weathertripplanner.viewmodel.TripsTab

/** Санауышы бар қойындылар: «Жоспарда 3». Алтауы экранға сыймайды, сондықтан қатар айналады. */
@Composable
fun TripTabs(
    selected: TripsTab,
    counts: Map<TripsTab, Int>,
    onSelect: (TripsTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    ScrollableTabRow(
        selectedTabIndex = selected.ordinal,
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.primary,
        edgePadding = 8.dp,
    ) {
        TripsTab.entries.forEach { tab ->
            Tab(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = { TabLabel(tab, count = counts[tab] ?: 0) },
            )
        }
    }
}

@Composable
private fun TabLabel(tab: TripsTab, count: Int) {
    if (tab == TripsTab.FAVORITES) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_star_filled),
                contentDescription = stringResource(tab.labelRes),
                modifier = Modifier.size(18.dp),
                tint = CityMarker,
            )
            Text(text = count.toString(), maxLines = 1)
        }
    } else {
        Text(
            text = stringResource(R.string.trip_tab_count, stringResource(tab.labelRes), count),
            maxLines = 1,
        )
    }
}
