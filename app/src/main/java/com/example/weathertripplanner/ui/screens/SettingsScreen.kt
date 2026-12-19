package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.BuildConfig
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.ui.components.OpenMeteoLink
import com.example.weathertripplanner.ui.components.formatDateTime
import com.example.weathertripplanner.worker.BackgroundUpdateStatus
import java.time.Instant

/** Temperature unit, information about the morning update and information about the app. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    temperatureUnit: TemperatureUnit,
    backgroundStatus: BackgroundUpdateStatus,
    lastBackgroundUpdate: Instant?,
    onTemperatureUnitChange: (TemperatureUnit) -> Unit,
    onUpdateNowClick: () -> Unit,
    onBackClick: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsCard(title = stringResource(R.string.settings_temperature_title)) {
                TemperatureUnitSelector(
                    selectedUnit = temperatureUnit,
                    onUnitChange = onTemperatureUnitChange,
                )
            }
            SettingsCard(title = stringResource(R.string.settings_background_title)) {
                BackgroundUpdateInfo(
                    status = backgroundStatus,
                    lastUpdate = lastBackgroundUpdate,
                    onUpdateNowClick = onUpdateNowClick,
                )
            }
            SettingsCard(title = stringResource(R.string.settings_about_title)) {
                Text(
                    text = stringResource(R.string.settings_about_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                InfoRow(
                    label = stringResource(R.string.settings_version),
                    value = BuildConfig.VERSION_NAME,
                )
                OpenMeteoLink()
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun TemperatureUnitSelector(
    selectedUnit: TemperatureUnit,
    onUnitChange: (TemperatureUnit) -> Unit,
) {
    val units = TemperatureUnit.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        units.forEachIndexed { index, unit ->
            SegmentedButton(
                selected = unit == selectedUnit,
                onClick = { onUnitChange(unit) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = units.size),
            ) {
                Text(
                    stringResource(
                        when (unit) {
                            TemperatureUnit.CELSIUS -> R.string.settings_celsius
                            TemperatureUnit.FAHRENHEIT -> R.string.settings_fahrenheit
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun BackgroundUpdateInfo(
    status: BackgroundUpdateStatus,
    lastUpdate: Instant?,
    onUpdateNowClick: () -> Unit,
) {
    Text(
        text = stringResource(R.string.settings_background_message),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    val nextRun = status.nextRun
    InfoRow(
        label = stringResource(R.string.settings_next_update),
        value = when {
            nextRun == null -> stringResource(R.string.settings_not_planned)
            // The time has passed, but Android waits for internet.
            nextRun < Instant.now() -> stringResource(R.string.settings_update_when_online)
            else -> formatDateTime(nextRun)
        },
    )
    InfoRow(
        label = stringResource(R.string.settings_last_update),
        value = lastUpdate?.let(::formatDateTime) ?: stringResource(R.string.settings_never),
    )

    FilledTonalButton(
        onClick = onUpdateNowClick,
        enabled = !status.isRunning && !status.isWaiting,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            stringResource(
                when {
                    status.isRunning -> R.string.settings_update_running
                    status.isWaiting -> R.string.settings_update_waiting
                    else -> R.string.action_update_now
                },
            ),
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
