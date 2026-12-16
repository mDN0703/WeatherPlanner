package com.example.weathertripplanner.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.domain.model.WeatherError

/** A full-screen message with an icon and an optional button. Used for errors and empty lists. */
@Composable
fun MessageView(
    @DrawableRes iconRes: Int,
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
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = 8.dp)
                .size(112.dp)
                .clip(CircleShape)
                .background(WeatherCondition.CLEAR.skyBrush),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(72.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 360.dp),
        )
        if (buttonText != null) {
            Button(onClick = onButtonClick, modifier = Modifier.padding(top = 12.dp)) {
                Text(buttonText)
            }
        }
    }
}

/** Shown when the weather could not be loaded and there is nothing saved. */
@Composable
fun ErrorView(error: WeatherError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    // "Try again" cannot help if the city was removed from the list.
    val canRetry = error != WeatherError.CITY_NOT_SAVED
    MessageView(
        iconRes = R.drawable.ic_weather_unknown,
        title = stringResource(error.titleRes),
        message = stringResource(error.messageRes),
        buttonText = if (canRetry) stringResource(R.string.action_retry) else null,
        onButtonClick = onRetry,
        modifier = modifier,
    )
}

/** The small offline indicator. It is shown above the weather that was saved earlier. */
@Composable
fun OfflineBanner(reason: WeatherError, message: String, modifier: Modifier = Modifier) {
    val titleRes = if (reason == WeatherError.NO_INTERNET) {
        R.string.offline_title
    } else {
        R.string.update_failed_title
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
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

@get:StringRes
private val WeatherError.titleRes: Int
    get() = when (this) {
        WeatherError.NO_INTERNET -> R.string.error_no_internet_title
        WeatherError.TIMEOUT -> R.string.error_timeout_title
        WeatherError.SERVER -> R.string.error_server_title
        WeatherError.INVALID_DATA -> R.string.error_invalid_data_title
        WeatherError.CITY_NOT_SAVED -> R.string.error_city_not_saved_title
        WeatherError.UNKNOWN -> R.string.error_unknown_title
    }

@get:StringRes
private val WeatherError.messageRes: Int
    get() = when (this) {
        WeatherError.NO_INTERNET -> R.string.error_no_internet_message
        WeatherError.TIMEOUT -> R.string.error_timeout_message
        WeatherError.SERVER -> R.string.error_server_message
        WeatherError.INVALID_DATA -> R.string.error_invalid_data_message
        WeatherError.CITY_NOT_SAVED -> R.string.error_city_not_saved_message
        WeatherError.UNKNOWN -> R.string.error_unknown_message
    }
