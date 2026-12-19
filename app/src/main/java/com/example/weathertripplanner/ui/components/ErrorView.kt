package com.example.weathertripplanner.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.ui.format.messageRes
import com.example.weathertripplanner.ui.format.titleRes
import com.example.weathertripplanner.ui.theme.GlassStrong
import com.example.weathertripplanner.ui.theme.statusColors

/** Бүкіл экранға хабарлама: сурет, мәтін және қажет болса батырма. Қателер мен бос тізімдерге. */
@Composable
fun MessageView(
    @DrawableRes photoRes: Int,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    buttonText: String? = null,
    onButtonClick: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Porthole(photoRes, modifier = Modifier.padding(bottom = 14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 340.dp),
        )
        if (buttonText != null) {
            Button(
                onClick = onButtonClick,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.padding(top = 12.dp),
            ) {
                Text(buttonText)
            }
        }
    }
}

/** Ғарыш кемесінің дөңгелек терезесі (иллюминатор), сыртында NASA фотосы көрінеді. */
@Composable
private fun Porthole(@DrawableRes photoRes: Int, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(photoRes),
        contentDescription = null,
        modifier = modifier
            .size(200.dp)
            .border(width = 8.dp, color = GlassStrong, shape = CircleShape)
            .padding(8.dp)
            .clip(CircleShape),
        contentScale = ContentScale.Crop,
    )
}

/** Ауа райын жүктеу мүмкін болмаса және сақталған ештеңе болмаса көрсетіледі. */
@Composable
fun ErrorView(error: WeatherError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    // Қала тізімнен жойылған болса, «Қайталап көру» көмектеспейді.
    val canRetry = error != WeatherError.CITY_NOT_SAVED
    MessageView(
        photoRes = R.drawable.sky_clouds,
        title = stringResource(error.titleRes),
        message = stringResource(error.messageRes),
        buttonText = if (canRetry) stringResource(R.string.action_retry) else null,
        onButtonClick = onRetry,
        modifier = modifier,
    )
}

/** Шағын офлайн белгісі. Бұрын сақталған ауа райының үстінде тұрады. */
@Composable
fun OfflineBanner(reason: WeatherError, message: String, modifier: Modifier = Modifier) {
    val titleRes = if (reason == WeatherError.NO_INTERNET) {
        R.string.offline_title
    } else {
        R.string.update_failed_title
    }
    val colors = MaterialTheme.statusColors.fair
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colors.container,
        contentColor = colors.content,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_cloud_off),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(text = message, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
