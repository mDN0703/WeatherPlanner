package com.example.weathertripplanner.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.logic.TripMove
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.ui.format.labelRes

/** Қолданба өзі ауыстырған сапарлар туралы хабарлама. Жолды басса, сапардың жаңа тізімі ашылады. */
@Composable
fun MovedTripsNotice(
    moves: List<TripMove>,
    onOpenList: (TripList) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GroupedSection(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                moves.take(MAX_ROWS).forEachIndexed { index, move ->
                    if (index > 0) RowDivider()
                    GroupedRow(
                        title = move.cityName,
                        subtitle = stringResource(
                            R.string.trip_moved_to,
                            stringResource(move.to.labelRes),
                        ),
                        modifier = Modifier.clickable { onOpenList(move.to) },
                    )
                }
                if (moves.size > MAX_ROWS) {
                    RowDivider()
                    GroupedRow(
                        title = stringResource(R.string.trip_moved_more, moves.size - MAX_ROWS),
                        titleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            BarIconButton(
                iconRes = R.drawable.ic_clear,
                description = stringResource(R.string.trip_moved_close),
                onClick = onDismiss,
            )
        }
    }
}

/** Хабарлама сапарлар тізімін экраннан ығыстырып жібермеуі керек. */
private const val MAX_ROWS = 3
