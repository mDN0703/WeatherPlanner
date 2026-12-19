package com.example.weathertripplanner.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.ui.earth.EarthImage
import com.example.weathertripplanner.ui.theme.GlassLine
import com.example.weathertripplanner.ui.theme.SpaceMiddle
import com.example.weathertripplanner.ui.theme.SpaceTop

/** Фонында қаланың ғарыштан көрінісі тұрған карта. Қала да, сапар да осыны қолданады. */
@Composable
fun PhotoCard(
    city: City,
    isDay: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = SpaceMiddle,
            contentColor = Color.White,
        ),
        border = BorderStroke(1.dp, GlassLine),
    ) {
        // matchParentSize: сурет картаның биіктігін өзгертпейді, оны мазмұн анықтайды.
        Box {
            EarthImage(city = city, isDay = isDay, modifier = Modifier.matchParentSize())
            Box(modifier = Modifier.matchParentSize().background(textShade(isDay)))
            content()
        }
    }
}

/** Мәтін тұрған шеттерін қараңғылайды. Түнгі сурет онсыз да қою, сондықтан оған аз көлеңке жетеді. */
private fun textShade(isDay: Boolean): Brush {
    val strength = if (isDay) 1f else 0.7f
    return Brush.horizontalGradient(
        0f to SpaceTop.copy(alpha = 0.72f * strength),
        0.55f to SpaceTop.copy(alpha = 0.26f * strength),
        1f to SpaceTop.copy(alpha = 0.6f * strength),
    )
}
