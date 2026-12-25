package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.BuildConfig
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.ui.components.GroupedRow
import com.example.weathertripplanner.ui.components.GroupedSection
import com.example.weathertripplanner.ui.components.LargeTitleScaffold
import com.example.weathertripplanner.ui.components.RowDivider
import com.example.weathertripplanner.ui.components.SectionTitle
import com.example.weathertripplanner.ui.components.SegmentedControl
import com.example.weathertripplanner.ui.components.SourceLink
import com.example.weathertripplanner.ui.components.TripReminderSection
import com.example.weathertripplanner.ui.format.formatDateTime
import com.example.weathertripplanner.ui.theme.onPhoto
import com.example.weathertripplanner.worker.BackgroundUpdateStatus
import java.time.Instant

/** Температура бірлігі, таңғы жаңарту туралы мәлімет және қолданба туралы мәлімет. */
@Composable
fun SettingsScreen(
    temperatureUnit: TemperatureUnit,
    backgroundStatus: BackgroundUpdateStatus,
    lastBackgroundUpdate: Instant?,
    areTripRemindersEnabled: Boolean,
    onTemperatureUnitChange: (TemperatureUnit) -> Unit,
    onUpdateNowClick: () -> Unit,
    onTripRemindersChange: (Boolean) -> Unit,
    onCheckRemindersClick: () -> Unit,
) {
    LargeTitleScaffold(title = stringResource(R.string.tab_settings)) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 32.dp)
                    .widthIn(max = MAX_CONTENT_WIDTH),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                TemperatureUnitSection(temperatureUnit, onTemperatureUnitChange)
                TripReminderSection(
                    isEnabled = areTripRemindersEnabled,
                    onEnabledChange = onTripRemindersChange,
                    onCheckNowClick = onCheckRemindersClick,
                )
                BackgroundUpdateSection(
                    status = backgroundStatus,
                    lastUpdate = lastBackgroundUpdate,
                    onUpdateNowClick = onUpdateNowClick,
                )
                AboutSection()
            }
        }
    }
}

@Composable
private fun TemperatureUnitSection(
    selectedUnit: TemperatureUnit,
    onUnitChange: (TemperatureUnit) -> Unit,
) {
    Column {
        SectionTitle(stringResource(R.string.settings_temperature_title))
        SegmentedControl(
            options = TemperatureUnit.entries,
            selected = selectedUnit,
            label = { unit ->
                stringResource(
                    when (unit) {
                        TemperatureUnit.CELSIUS -> R.string.settings_celsius
                        TemperatureUnit.FAHRENHEIT -> R.string.settings_fahrenheit
                    },
                )
            },
            onSelect = onUnitChange,
        )
    }
}

@Composable
private fun BackgroundUpdateSection(
    status: BackgroundUpdateStatus,
    lastUpdate: Instant?,
    onUpdateNowClick: () -> Unit,
) {
    val canStart = !status.isRunning && !status.isWaiting
    val nextRun = status.nextRun

    GroupedSection(
        title = stringResource(R.string.settings_background_title),
        footer = stringResource(R.string.settings_background_message),
    ) {
        GroupedRow(
            title = stringResource(R.string.settings_next_update),
            value = when {
                nextRun == null -> stringResource(R.string.settings_not_planned)
                // Уақыты өтіп кетті, бірақ Android интернетті күтіп тұр.
                nextRun < Instant.now() -> stringResource(R.string.settings_update_when_online)
                else -> formatDateTime(nextRun)
            },
        )
        RowDivider()
        GroupedRow(
            title = stringResource(R.string.settings_last_update),
            value = lastUpdate?.let { formatDateTime(it) }
                ?: stringResource(R.string.settings_never),
        )
        RowDivider()
        GroupedRow(
            title = stringResource(
                when {
                    status.isRunning -> R.string.settings_update_running
                    status.isWaiting -> R.string.settings_update_waiting
                    else -> R.string.action_update_now
                },
            ),
            titleColor = if (canStart) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.clickable(enabled = canStart, onClick = onUpdateNowClick),
        )
    }
}

@Composable
private fun AboutSection() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.settings_about_title))
        AboutPhoto()
        SmallText(stringResource(R.string.settings_about_message))
        SourceLink(
            text = stringResource(R.string.open_meteo_attribution),
            url = stringResource(R.string.open_meteo_url),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        SmallText(stringResource(R.string.nasa_credits))
        SourceLink(
            text = stringResource(R.string.nasa_attribution),
            url = stringResource(R.string.nasa_url),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

/** Ғарыштан түсірілген таң: қолданбаның атауы мен нұсқасы осының үстінде жазылған. */
@Composable
private fun AboutPhoto() {
    Box(modifier = Modifier.clip(MaterialTheme.shapes.large)) {
        Image(
            painter = painterResource(R.drawable.sky_sunrise),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, top = 112.dp, end = 18.dp, bottom = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall.onPhoto(),
            )
            Text(
                text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium.onPhoto(),
            )
        }
    }
}

@Composable
private fun SmallText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}
