package com.example.weathertripplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.ui.components.LoadingView
import com.example.weathertripplanner.ui.components.MessageView
import com.example.weathertripplanner.ui.components.RemoveCityDialog
import com.example.weathertripplanner.viewmodel.CitySearchItem

/** The user searches for a city and adds it to the list or removes it from the list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySearchScreen(
    query: String,
    /** Null means that the list is not ready yet. */
    cities: List<CitySearchItem>?,
    onQueryChange: (String) -> Unit,
    onAddCity: (City) -> Unit,
    onRemoveCity: (cityId: String) -> Unit,
    onBackClick: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.search_title)) },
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
                .consumeWindowInsets(innerPadding)
                // Keeps the list above the keyboard.
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SearchField(query = query, onQueryChange = onQueryChange)

            when {
                cities == null -> LoadingView(text = stringResource(R.string.home_loading))

                cities.isEmpty() -> MessageView(
                    iconRes = R.drawable.ic_weather_unknown,
                    title = stringResource(R.string.search_empty_title),
                    message = stringResource(R.string.search_empty_message),
                )

                else -> CityList(
                    cities = cities,
                    onAddCity = onAddCity,
                    onRemoveCity = onRemoveCity,
                )
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .widthIn(max = 640.dp)
            .fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = stringResource(R.string.action_clear_search),
                    )
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
    )
}

@Composable
private fun CityList(
    cities: List<CitySearchItem>,
    onAddCity: (City) -> Unit,
    onRemoveCity: (cityId: String) -> Unit,
) {
    var cityIdToRemove by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(cities, key = { it.city.id }) { item ->
            CityRow(
                item = item,
                onAddClick = { onAddCity(item.city) },
                onRemoveClick = { cityIdToRemove = item.city.id },
            )
        }
    }

    val cityToRemove = cities.find { it.city.id == cityIdToRemove }?.city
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
    Card(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = city.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = city.country,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                if (item.isSaved) {
                    val description = stringResource(R.string.action_remove_city, city.name)
                    OutlinedButton(
                        onClick = onRemoveClick,
                        modifier = Modifier.semantics { contentDescription = description },
                    ) {
                        Text(stringResource(R.string.action_remove))
                    }
                } else {
                    val description = stringResource(R.string.action_add_named_city, city.name)
                    FilledTonalButton(
                        onClick = onAddClick,
                        modifier = Modifier.semantics { contentDescription = description },
                    ) {
                        Text(stringResource(R.string.action_add))
                    }
                }
            }
        }
    }
}
