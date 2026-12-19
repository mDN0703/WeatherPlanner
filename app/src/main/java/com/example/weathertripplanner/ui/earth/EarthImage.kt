package com.example.weathertripplanner.ui.earth

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.domain.model.City

/** [EarthMap] бүкіл қолданбаға біреу. Оны MainActivity береді, ал суреттер осы жерден алады. */
val LocalEarthMap = staticCompositionLocalOf<EarthMap> {
    error("EarthMap берілмеген")
}

/**
 * Қаланың ғарыштан көрінісі: күндіз – жер бедері, түнде – қала шамдары.
 * Қала суреттің дәл ортасында. Сурет дайын болғанда бірқалыпты пайда болады.
 */
@Composable
fun EarthImage(
    city: City,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    degreesWide: Double = 24.0,
    aspectRatio: Double = 2.4,
) {
    val earthMap = LocalEarthMap.current
    val picture = EarthPicture(city.latitude, city.longitude, isDay, degreesWide, aspectRatio)
    val bitmap by produceState(earthMap.cachedPicture(picture), picture) {
        value = earthMap.loadPicture(picture)
    }
    val visibility by animateFloatAsState(if (bitmap == null) 0f else 1f, label = "earth image")

    val image = remember(bitmap) { bitmap?.asImageBitmap() } ?: return
    Image(
        bitmap = image,
        contentDescription = null,
        modifier = modifier.graphicsLayer { alpha = visibility },
        contentScale = ContentScale.Crop,
    )
}

/** Тізімдегі шағын сурет: қаланың маңы ғарыштан. */
@Composable
fun CityThumbnail(city: City, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(46.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        EarthImage(city = city, isDay = true, degreesWide = 9.0, aspectRatio = 1.0)
    }
}
