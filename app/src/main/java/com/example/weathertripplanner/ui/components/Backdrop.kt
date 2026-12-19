package com.example.weathertripplanner.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.ui.earth.EarthImage
import com.example.weathertripplanner.ui.format.photoRes
import com.example.weathertripplanner.ui.theme.SpaceTop

/** Ауа райына сай NASA фотосы және оның үстіндегі қар, жаңбыр немесе күн сәулесі. */
@Composable
fun SkyBackdrop(condition: WeatherCondition, isDay: Boolean, scrollOffset: () -> Int) {
    Backdrop(height = 520.dp, scrollOffset = scrollOffset) {
        Image(
            painter = painterResource(condition.photoRes(isDay)),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        PhotoShade()
        WeatherEffects(condition, isDay, Modifier.fillMaxSize())
    }
}

/**
 * Сапар экранының фоны: баратын қаланың ғарыштан көрінісі.
 * Сапар алдағы күндерге жоспарланады, сондықтан мұнда әрқашан күндізгі сурет тұрады.
 */
@Composable
fun EarthBackdrop(city: City, scrollOffset: () -> Int) {
    Backdrop(height = 380.dp, scrollOffset = scrollOffset) {
        EarthImage(
            city = city,
            isDay = true,
            modifier = Modifier.fillMaxSize(),
            degreesWide = 18.0,
            aspectRatio = 1.0,
        )
        PhotoShade()
    }
}

/**
 * Экранның жоғарғы жағындағы сурет. Төмен қарай бірте-бірте жұлдызды аспанға айналады.
 * Тізім айналдырылғанда сурет баяу жылжып, күңгірттенеді (параллакс).
 *
 * [scrollOffset] – функция, сондықтан айналдырғанда экран емес, тек осы қабат жаңарады.
 */
@Composable
private fun Backdrop(
    height: Dp,
    scrollOffset: () -> Int,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                val offset = scrollOffset().toFloat()
                translationY = -offset * 0.35f
                alpha = (1f - offset / size.height).coerceIn(0f, 1f)
                // Offscreen: төмендегі маска тек осы суретке әсер етеді.
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .clipToBounds()
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0.45f to Color.Black,
                        1f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
        content = content,
    )
}

/** Ақ мәтін кез келген фотода анық оқылуы үшін суретті сәл қараңғылаймыз. */
@Composable
private fun PhotoShade() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to SpaceTop.copy(alpha = 0.56f),
                    0.25f to SpaceTop.copy(alpha = 0.34f),
                    0.5f to SpaceTop.copy(alpha = 0.44f),
                    1f to SpaceTop.copy(alpha = 0.54f),
                ),
            ),
    )
}
