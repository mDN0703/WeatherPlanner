package com.example.weathertripplanner.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.ui.format.labelRes
import com.example.weathertripplanner.ui.theme.CityMarker
import com.example.weathertripplanner.ui.theme.Panel
import com.example.weathertripplanner.ui.theme.onPhoto

/** Жұлдызша: сапарды «Таңдаулыға» қосады немесе одан алып тастайды. */
@Composable
fun FavoriteButton(isFavorite: Boolean, onChange: (Boolean) -> Unit) {
    IconButton(onClick = { onChange(!isFavorite) }) {
        Icon(
            painter = painterResource(
                if (isFavorite) R.drawable.ic_star_filled else R.drawable.ic_star,
            ),
            contentDescription = stringResource(
                if (isFavorite) R.string.trip_favorite_remove else R.string.trip_favorite_add,
            ),
            modifier = Modifier.size(24.dp),
            tint = if (isFavorite) CityMarker else Color.White,
        )
    }
}

/** «Жылжыту…» мәзірі: сапарды бес тізімнің біріне ауыстырады. Қазіргі тізім белгіленіп тұрады. */
@Composable
fun MoveTripMenu(current: TripList, onMove: (TripList) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { isOpen = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_more),
                contentDescription = stringResource(R.string.trip_move),
                modifier = Modifier.size(24.dp),
                tint = Color.White,
            )
        }
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            containerColor = Panel,
        ) {
            Text(
                text = stringResource(R.string.trip_move),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
            TripList.entries.forEach { list ->
                DropdownMenuItem(
                    text = { Text(stringResource(list.labelRes)) },
                    onClick = {
                        isOpen = false
                        if (list != current) onMove(list)
                    },
                    trailingIcon = {
                        if (list == current) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
            }
        }
    }
}

/** Біткен сапарға арналған ұсыныс. Батырма басылмайынша, сапар орнында қалады. */
@Composable
fun VisitedSuggestion(onAccept: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.trip_suggest_visited),
            style = MaterialTheme.typography.bodyMedium.onPhoto(),
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onAccept) {
            Text(stringResource(R.string.trip_suggest_visited_action))
        }
    }
}
