package com.example.weathertripplanner.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.logic.DayRating
import com.example.weathertripplanner.domain.model.TripStatus
import com.example.weathertripplanner.ui.theme.StatusColor
import com.example.weathertripplanner.ui.theme.statusColors

/** Шағын түрлі түсті белгі. Мағынасы түспен ғана емес, мәтінмен де беріледі. */
@Composable
private fun StatusChip(text: String, color: StatusColor) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = color.container,
        contentColor = color.content,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun DayRatingChip(rating: DayRating) {
    val colors = MaterialTheme.statusColors
    when (rating) {
        DayRating.GOOD -> StatusChip(stringResource(R.string.rating_good), colors.good)
        DayRating.FAIR -> StatusChip(stringResource(R.string.rating_fair), colors.fair)
        DayRating.POOR -> StatusChip(stringResource(R.string.rating_poor), colors.poor)
    }
}

@Composable
fun TripStatusChip(status: TripStatus) {
    val scheme = MaterialTheme.colorScheme
    val blue = StatusColor(scheme.primaryContainer, scheme.onPrimaryContainer)
    val gray = StatusColor(scheme.surfaceContainerHighest, scheme.onSurfaceVariant)
    when (status) {
        is TripStatus.Upcoming -> StatusChip(
            text = if (status.daysLeft == 1) {
                stringResource(R.string.trip_status_tomorrow)
            } else {
                stringResource(R.string.trip_status_days_left, status.daysLeft)
            },
            color = blue,
        )

        TripStatus.Ongoing -> StatusChip(
            text = stringResource(R.string.trip_status_ongoing),
            color = MaterialTheme.statusColors.good,
        )

        TripStatus.Finished -> StatusChip(
            text = stringResource(R.string.trip_status_finished),
            color = gray,
        )
    }
}
