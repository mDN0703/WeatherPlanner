package com.example.weathertripplanner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.domain.logic.ClothingItem
import com.example.weathertripplanner.domain.logic.Outfit
import com.example.weathertripplanner.domain.logic.WeatherWarning
import com.example.weathertripplanner.ui.format.iconRes
import com.example.weathertripplanner.ui.format.labelRes
import com.example.weathertripplanner.ui.format.messageRes
import com.example.weathertripplanner.ui.format.titleRes
import com.example.weathertripplanner.ui.theme.statusColors

/** Киім бастан аяққа дейін, дененің бөліктері бойынша топталған. */
@Composable
fun ClothesList(items: List<ClothingItem>, modifier: Modifier = Modifier) {
    val groups = items.groupBy { it.bodyPart }.toSortedMap()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        groups.forEach { (bodyPart, clothes) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Icon(
                        painter = painterResource(bodyPart.iconRes),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(bodyPart.titleRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // stringResource-ты joinToString ішінде шақыруға болмайды, сондықтан алдымен map.
                    val names = clothes.map { stringResource(it.labelRes) }
                    Text(
                        text = names.joinToString(" + "),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
    }
}

/** Киім кеңесі: алдымен ескерту, содан кейін киімдер. */
@Composable
fun OutfitAdvice(outfit: Outfit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        outfit.warnings.forEach { WarningRow(it) }
        ClothesList(outfit.items)
    }
}

@Composable
private fun WarningRow(warning: WeatherWarning) {
    val colors = MaterialTheme.statusColors.fair
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = colors.container,
        contentColor = colors.content,
    ) {
        Text(
            text = stringResource(warning.messageRes),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}
