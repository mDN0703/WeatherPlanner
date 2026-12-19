package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.ui.components.BarTextButton
import com.example.weathertripplanner.ui.components.GroupedRow
import com.example.weathertripplanner.ui.components.GroupedSection
import com.example.weathertripplanner.ui.components.InlineTopBar
import com.example.weathertripplanner.ui.components.RowDivider
import com.example.weathertripplanner.ui.components.SpaceScaffold
import com.example.weathertripplanner.ui.earth.CityThumbnail
import com.example.weathertripplanner.ui.format.formatDateRange
import com.example.weathertripplanner.viewmodel.TripEditUiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Жаңа сапар: қала, күндер және қысқа жазба. */
@Composable
fun TripEditScreen(
    uiState: TripEditUiState,
    onCitySelect: (cityId: String) -> Unit,
    onDatesSelect: (start: LocalDate, end: LocalDate) -> Unit,
    onNoteChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onAddCityClick: () -> Unit,
    onClose: () -> Unit,
) {
    // Сапар сақталған бойда экран жабылады.
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onClose()
    }

    SpaceScaffold(
        topBar = {
            InlineTopBar(
                title = stringResource(R.string.trip_edit_title),
                navigationAction = {
                    BarTextButton(stringResource(R.string.action_cancel), onClose)
                },
                actions = {
                    BarTextButton(
                        text = stringResource(R.string.action_save),
                        onClick = onSaveClick,
                        enabled = uiState.canSave,
                        isBold = true,
                    )
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 32.dp)
                    .widthIn(max = MAX_CONTENT_WIDTH),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                CitySection(uiState.cities, uiState.selectedCityId, onCitySelect, onAddCityClick)
                DatesSection(uiState.startDate, uiState.endDate, onDatesSelect)
                NoteSection(uiState.note, onNoteChange)
            }
        }
    }
}

@Composable
private fun CitySection(
    cities: List<City>?,
    selectedCityId: String?,
    onCitySelect: (cityId: String) -> Unit,
    onAddCityClick: () -> Unit,
) {
    if (cities == null) return
    val hasCities = cities.isNotEmpty()

    GroupedSection(
        title = stringResource(R.string.trip_edit_city),
        footer = if (hasCities) null else stringResource(R.string.trip_edit_no_cities),
    ) {
        cities.forEach { city ->
            val isSelected = city.id == selectedCityId
            GroupedRow(
                leading = { CityThumbnail(city) },
                title = city.name,
                subtitle = city.country,
                modifier = Modifier.selectable(
                    selected = isSelected,
                    role = Role.RadioButton,
                    onClick = { onCitySelect(city.id) },
                ),
                trailing = {
                    if (isSelected) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )
            RowDivider(startIndent = 76.dp)
        }
        GroupedRow(
            title = stringResource(R.string.action_add_city),
            titleColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable(onClick = onAddCityClick),
        )
    }
}

@Composable
private fun DatesSection(
    startDate: LocalDate?,
    endDate: LocalDate?,
    onDatesSelect: (start: LocalDate, end: LocalDate) -> Unit,
) {
    var isDialogOpen by rememberSaveable { mutableStateOf(false) }

    GroupedSection(
        title = stringResource(R.string.trip_edit_dates_title),
        footer = stringResource(R.string.trip_days_footer),
    ) {
        GroupedRow(
            title = stringResource(R.string.trip_edit_dates),
            value = if (startDate != null && endDate != null) {
                formatDateRange(startDate, endDate)
            } else {
                stringResource(R.string.trip_edit_dates_empty)
            },
            modifier = Modifier.clickable { isDialogOpen = true },
        )
    }

    if (isDialogOpen) {
        TripDatesDialog(
            initialStart = startDate,
            initialEnd = endDate,
            onConfirm = { start, end ->
                isDialogOpen = false
                onDatesSelect(start, end)
            },
            onDismiss = { isDialogOpen = false },
        )
    }
}

/** Материал күнтізбесі. Өтіп кеткен күндерді таңдауға болмайды. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripDatesDialog(
    initialStart: LocalDate?,
    initialEnd: LocalDate?,
    onConfirm: (start: LocalDate, end: LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStart?.toUtcMillis(),
        initialSelectedEndDateMillis = initialEnd?.toUtcMillis(),
        selectableDates = FutureDates,
    )
    val start = state.selectedStartDateMillis?.toUtcDate()
    // Бір күн ғана таңдалса, сапар бір күндік болады.
    val end = state.selectedEndDateMillis?.toUtcDate() ?: start

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { if (start != null && end != null) onConfirm(start, end) },
                enabled = start != null,
            ) {
                Text(stringResource(R.string.action_done))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    ) {
        DateRangePicker(
            state = state,
            title = {
                Text(
                    text = stringResource(R.string.trip_edit_dates_dialog),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp, end = 24.dp),
                )
            },
            showModeToggle = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp),
        )
    }
}

@Composable
private fun NoteSection(note: String, onNoteChange: (String) -> Unit) {
    GroupedSection(title = stringResource(R.string.trip_note_title)) {
        TextField(
            value = note,
            onValueChange = onNoteChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.trip_edit_note_hint)) },
            minLines = 2,
            maxLines = 5,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private object FutureDates : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
        utcTimeMillis.toUtcDate() >= LocalDate.now()

    override fun isSelectableYear(year: Int): Boolean = year >= LocalDate.now().year
}

// Күнтізбе күндерді UTC уақытымен, миллисекунд түрінде береді.
private fun Long.toUtcDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

private fun LocalDate.toUtcMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
