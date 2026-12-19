package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.ui.components.BackButton
import com.example.weathertripplanner.ui.components.GroupedRow
import com.example.weathertripplanner.ui.components.GroupedSection
import com.example.weathertripplanner.ui.components.InlineTopBar
import com.example.weathertripplanner.ui.components.OfflineBanner
import com.example.weathertripplanner.ui.components.RemoveCityDialog
import com.example.weathertripplanner.ui.components.RowDivider
import com.example.weathertripplanner.ui.components.SearchField
import com.example.weathertripplanner.ui.components.SpaceScaffold
import com.example.weathertripplanner.ui.earth.CityThumbnail
import com.example.weathertripplanner.ui.theme.statusColors
import com.example.weathertripplanner.viewmodel.CitySearchItem
import com.example.weathertripplanner.viewmodel.CitySearchUiState

/** Пайдаланушы қаланы іздейді, тізімге қосады немесе тізімнен алып тастайды. */
@Composable
fun CitySearchScreen(
    query: String,
    uiState: CitySearchUiState,
    onQueryChange: (String) -> Unit,
    onAddCity: (City) -> Unit,
    onRemoveCity: (cityId: String) -> Unit,
    onBackClick: () -> Unit,
) {
    SpaceScaffold(
        topBar = {
            InlineTopBar(
                title = stringResource(R.string.search_title),
                navigationAction = {
                    BackButton(stringResource(R.string.tab_cities), onBackClick)
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                // Тізім пернетақтаның астында қалмайды.
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SearchField(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = stringResource(R.string.search_hint),
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .widthIn(max = MAX_CONTENT_WIDTH),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp)
                    .widthIn(max = MAX_CONTENT_WIDTH),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SearchResults(
                    isSuggestion = query.isBlank(),
                    uiState = uiState,
                    onAddCity = onAddCity,
                    onRemoveCity = onRemoveCity,
                )
            }
        }
    }
}

@Composable
private fun SearchResults(
    isSuggestion: Boolean,
    uiState: CitySearchUiState,
    onAddCity: (City) -> Unit,
    onRemoveCity: (cityId: String) -> Unit,
) {
    var cityIdToRemove by rememberSaveable { mutableStateOf<String?>(null) }

    if (uiState.error != null) {
        OfflineBanner(
            reason = uiState.error,
            message = stringResource(R.string.search_failed),
        )
    }

    if (uiState.items.isNotEmpty()) {
        GroupedSection(
            title = stringResource(
                if (isSuggestion) {
                    R.string.search_section_suggested
                } else {
                    R.string.search_section_results
                },
            ),
            footer = stringResource(R.string.search_footer),
        ) {
            uiState.items.forEachIndexed { index, item ->
                // Сызық суреттің емес, мәтіннің тұсынан басталады.
                if (index > 0) RowDivider(startIndent = 76.dp)
                CityRow(
                    item = item,
                    onAddClick = { onAddCity(item.city) },
                    onRemoveClick = { cityIdToRemove = item.city.id },
                )
            }
        }
    }

    when {
        uiState.isSearching -> SearchingRow()
        uiState.items.isEmpty() && !isSuggestion && uiState.error == null -> NothingFound()
    }

    val cityToRemove = uiState.items.find { it.city.id == cityIdToRemove }?.city
    if (cityToRemove != null) {
        RemoveCityDialog(
            cityName = cityToRemove.name,
            onConfirm = {
                onRemoveCity(cityToRemove.id)
                cityIdToRemove = null
            },
            onDismiss = { cityIdToRemove = null },
        )
    }
}

@Composable
private fun CityRow(item: CitySearchItem, onAddClick: () -> Unit, onRemoveClick: () -> Unit) {
    val city = item.city
    GroupedRow(
        leading = { CityThumbnail(city) },
        title = city.name,
        subtitle = listOfNotNull(city.region, city.country.ifBlank { null }).joinToString(", "),
        trailing = {
            if (item.isSaved) {
                SavedButton(city.name, onRemoveClick)
            } else {
                AddButton(city.name, onAddClick)
            }
        },
    )
}

@Composable
private fun AddButton(cityName: String, onClick: () -> Unit) {
    val description = stringResource(R.string.action_add_named_city, cityName)
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(stringResource(R.string.action_add))
    }
}

/** Қосылған қаланы басса, оны тізімнен жоюға болады. */
@Composable
private fun SavedButton(cityName: String, onClick: () -> Unit) {
    val description = stringResource(R.string.action_remove_city, cityName)
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.statusColors.good.content,
        ),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            modifier = Modifier
                .padding(end = 4.dp)
                .size(18.dp),
        )
        Text(stringResource(R.string.search_saved))
    }
}

@Composable
private fun SearchingRow() {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        Text(
            text = stringResource(R.string.search_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NothingFound() {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.search_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.search_empty_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
