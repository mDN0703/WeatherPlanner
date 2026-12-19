package com.example.weathertripplanner.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.ui.format.formatDay
import com.example.weathertripplanner.ui.format.formatTemperature
import com.example.weathertripplanner.ui.format.formatWeekday
import com.example.weathertripplanner.ui.format.labelRes
import com.example.weathertripplanner.ui.format.windSpeedMetersPerSecond
import com.example.weathertripplanner.ui.theme.TemperatureCold
import com.example.weathertripplanner.ui.theme.TemperatureWarm

/** 7 күндік болжамның бір күні. [weekMin] мен [weekMax] температура жолағын салу үшін керек. */
@Composable
fun ForecastItem(
    day: DailyForecast,
    isToday: Boolean,
    weekMin: Double,
    weekMax: Double,
    temperatureUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    val minText = formatTemperature(day.minTemperatureC, temperatureUnit)
    val maxText = formatTemperature(day.maxTemperatureC, temperatureUnit)
    val minDescription = stringResource(R.string.cd_min_temperature, minText)
    val maxDescription = stringResource(R.string.cd_max_temperature, maxText)

    DayRow(day = day, isToday = isToday, modifier = modifier) {
        Column(modifier = Modifier.width(76.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = minText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { contentDescription = minDescription },
                )
                Text(
                    text = maxText,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { contentDescription = maxDescription },
                )
            }
            TemperatureBar(day, weekMin, weekMax, Modifier.padding(top = 4.dp))
        }
    }
}

/** Күннің ортақ бөлігі: күні, иконкасы, ауа райы, жауын-шашын және жел. Оң жағын [trailing] салады. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayRow(
    day: DailyForecast,
    isToday: Boolean,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.widthIn(min = 50.dp)) {
            Text(
                text = if (isToday) stringResource(R.string.day_today) else formatWeekday(day.date),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = formatDay(day.date),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        WeatherIcon(condition = day.condition)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(day.condition.labelRes),
                style = MaterialTheme.typography.bodyMedium,
            )
            // Телефонда қаріп өте үлкен болса, FlowRow желді келесі жолға түсіреді.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallValue(
                    iconRes = R.drawable.ic_water_drop,
                    description = stringResource(R.string.cd_precipitation_probability),
                    text = day.precipitationProbabilityPercent
                        ?.let { stringResource(R.string.value_percent, it) }
                        ?: stringResource(R.string.value_unknown),
                )
                SmallValue(
                    iconRes = R.drawable.ic_wind,
                    description = stringResource(R.string.cd_wind_speed),
                    text = stringResource(
                        R.string.value_speed,
                        windSpeedMetersPerSecond(day.windSpeedKmh),
                    ),
                )
            }
        }
        trailing()
    }
}

/** Сұр жолақ – бүкіл аптаның температурасы, түрлі түсті бөлігі – осы күннің температурасы. */
@Composable
private fun TemperatureBar(
    day: DailyForecast,
    weekMin: Double,
    weekMax: Double,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp),
    ) {
        // Барлық күннің температурасы бірдей болса, нөлге бөлмеу үшін кемінде 1 градус аламыз.
        val weekRange = (weekMax - weekMin).coerceAtLeast(1.0)
        val start = ((day.minTemperatureC - weekMin) / weekRange * size.width).toFloat()
        val end = ((day.maxTemperatureC - weekMin) / weekRange * size.width).toFloat()
        // Жолақ тым қысқа болып кетпейді және оң жақ шетінен шықпайды.
        val barWidth = (end - start).coerceAtLeast(size.height)
        val left = (size.width - barWidth).coerceAtMost(start).coerceAtLeast(0f)
        val radius = CornerRadius(size.height / 2)

        drawRoundRect(color = trackColor, cornerRadius = radius)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(TemperatureCold, TemperatureWarm)),
            topLeft = Offset(left, 0f),
            size = Size(barWidth, size.height),
            cornerRadius = radius,
        )
    }
}

@Composable
private fun SmallValue(@DrawableRes iconRes: Int, description: String, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            modifier = Modifier.size(13.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
