package com.example.weathertripplanner.ui.map

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.MapLayer
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.ui.earth.EarthMap
import com.example.weathertripplanner.ui.earth.EarthTile
import com.example.weathertripplanner.ui.earth.LocalEarthMap
import com.example.weathertripplanner.ui.format.formatTemperature
import com.example.weathertripplanner.ui.format.windSpeedMetersPerSecond
import com.example.weathertripplanner.ui.theme.CityMarker
import com.example.weathertripplanner.ui.theme.SpaceTop
import com.example.weathertripplanner.ui.theme.onPhoto
import com.example.weathertripplanner.viewmodel.MapMarker
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Белгі және оның алдын ала өлшенген екі мәтіні: мәні («−14°») және қаланың аты. */
private class MarkerText(
    val marker: MapMarker,
    val value: TextLayoutResult,
    val name: TextLayoutResult,
)

/** Бір шекара сызығы экранға салуға дайын түрде: x – бойлық, y – ендік (теріс таңбамен). */
private class BorderPath(val line: BorderLine, val path: Path)

private class BorderPaths(val coarse: List<BorderPath>, val fine: List<BorderPath>)

/**
 * Ауа райы картасы. Қабаттар астынан үстіне қарай:
 * NASA суреті -> қараңғылау -> түрлі түсті ауа райы қабаты -> шекаралар -> қалалар.
 *
 * Саусақпен жылжытуға, екі саусақпен немесе екі рет басып жақындатуға болады.
 */
@Composable
fun WorldMap(
    state: WorldMapState,
    markers: List<MapMarker>,
    layer: MapLayer,
    temperatureUnit: TemperatureUnit,
    selectedCity: City?,
    onCityClick: (City) -> Unit,
    onPointClick: (latitude: Double, longitude: Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val earthMap = LocalEarthMap.current
    val world by produceState<ImageBitmap?>(initialValue = null, earthMap) {
        value = earthMap.loadWorldMap().asImageBitmap()
    }
    val tiles = rememberTiles(state, earthMap)
    val borders by rememberBorders(earthMap)
    val weatherColors by rememberWeatherColors(markers, layer)
    val markerTexts = rememberMarkerTexts(markers, layer, temperatureUnit)

    val currentTexts by rememberUpdatedState(markerTexts)
    val currentSelectedId by rememberUpdatedState(selectedCity?.id)
    val currentOnCityClick by rememberUpdatedState(onCityClick)
    val currentOnPointClick by rememberUpdatedState(onPointClick)
    val scope = rememberCoroutineScope()
    val description = stringResource(R.string.cd_map)

    Canvas(
        modifier = modifier
            .clipToBounds()
            .semantics { contentDescription = description }
            .onSizeChanged(state::resize)
            .pointerInput(state) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    state.transform(pan.x, pan.y, zoom, centroid.x, centroid.y)
                }
            }
            .pointerInput(state) {
                detectTapGestures(
                    onDoubleTap = { scope.launch { state.zoomBy(2f) } },
                    onTap = { tap ->
                        val viewport = state.viewport ?: return@detectTapGestures
                        val touched = layoutMarkers(currentTexts, viewport, currentSelectedId)
                            .filter { (_, center) -> (center - tap).getDistance() < TOUCH.toPx() }
                            .minByOrNull { (_, center) -> (center - tap).getDistance() }
                        if (touched != null) {
                            currentOnCityClick(touched.first.marker.city)
                        } else {
                            currentOnPointClick(
                                viewport.latitudeAt(tap.y),
                                viewport.longitudeAt(tap.x),
                            )
                        }
                    },
                )
            },
    ) {
        val viewport = state.viewport ?: return@Canvas

        drawRect(SpaceTop)
        world?.let { drawMapImage(it, viewport, west = -180.0, north = 90.0, degreesHigh = 180.0) }
        if (viewport.camera.zoom >= TILE_ZOOM) {
            tiles.forEach { (tile, image) ->
                drawMapImage(image, viewport, tile.west, tile.north, EarthTile.DEGREES)
            }
        }
        // Түстер мен мәтін анық көрінуі үшін NASA суреті сәл қараңғыланады.
        drawRect(SpaceTop, alpha = 0.45f)
        weatherColors?.let {
            drawMapImage(it, viewport, -180.0, 90.0, degreesHigh = 180.0, alpha = 0.5f)
        }
        borders?.let { drawBorders(it, viewport) }

        val placed = layoutMarkers(markerTexts, viewport, selectedCity?.id)
        placed.forEach { (text, center) ->
            drawMarker(text, center, layer, isSelected = text.marker.city.id == selectedCity?.id)
        }
        if (selectedCity != null && placed.none { it.first.marker.city.id == selectedCity.id }) {
            drawPoint(Offset(viewport.x(selectedCity.longitude), viewport.y(selectedCity.latitude)))
        }
    }
}

// ---------- Деректерді дайындау ----------

/** Карта жақындағанда экрандағы бөліктерді толық сапада жүктейді. */
@Composable
private fun rememberTiles(state: WorldMapState, earthMap: EarthMap): Map<EarthTile, ImageBitmap> {
    val images = remember { mutableStateMapOf<EarthTile, ImageBitmap>() }
    // derivedStateOf: карта жылжыған сайын емес, бөліктер тізімі өзгергенде ғана жүктейміз.
    val needed by remember(state) { derivedStateOf { state.viewport?.visibleTiles().orEmpty() } }

    LaunchedEffect(needed, earthMap) {
        images.keys.filterNot { it in needed }.forEach { images.remove(it) }
        needed.filterNot { it in images }.forEach { tile ->
            images[tile] = earthMap.loadTile(tile).asImageBitmap()
        }
    }
    return images
}

private fun MapViewport.visibleTiles(): Set<EarthTile> {
    if (camera.zoom < TILE_ZOOM) return emptySet()
    fun column(longitude: Double) =
        floor((longitude + 180) / EarthTile.DEGREES).toInt().coerceIn(0, EarthTile.COLUMNS - 1)

    fun row(latitude: Double) =
        floor((90 - latitude) / EarthTile.DEGREES).toInt().coerceIn(0, EarthTile.ROWS - 1)

    val columns = column(longitudeAt(0f))..column(longitudeAt(width))
    val rows = row(latitudeAt(0f))..row(latitudeAt(height))
    return rows.flatMap { row -> columns.map { EarthTile(it, row) } }.toSet()
}

/** Шекаралар екі түрлі дәлдікте: алыстан қарағанда қарапайымы жеткілікті әрі жылдам. */
@Composable
private fun rememberBorders(earthMap: EarthMap): State<BorderPaths?> =
    produceState<BorderPaths?>(initialValue = null, earthMap) {
        val borders = earthMap.loadBorders()
        value = withContext(Dispatchers.Default) {
            BorderPaths(
                coarse = borders.coarse.map { it.toBorderPath() },
                fine = borders.fine.map { it.toBorderPath() },
            )
        }
    }

private fun BorderLine.toBorderPath(): BorderPath {
    val path = Path()
    longitudes.indices.forEach { index ->
        val x = longitudes[index] * MapViewport.STRETCH.toFloat()
        val y = -latitudes[index]
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    return BorderPath(this, path)
}

/** Қалалардың мәнінен түрлі түсті қабат жасайды. Есептеу фондық ағында жүреді. */
@Composable
private fun rememberWeatherColors(
    markers: List<MapMarker>,
    layer: MapLayer,
): State<ImageBitmap?> = produceState<ImageBitmap?>(initialValue = null, markers, layer) {
    value = withContext(Dispatchers.Default) {
        if (markers.isEmpty()) return@withContext null
        val points = markers.map {
            FieldPoint(it.city.latitude, it.city.longitude, it.reading.valueOf(layer))
        }
        val pixels = WeatherField.render(points, layer.colorScale, FIELD_WIDTH, FIELD_HEIGHT)
        Bitmap.createBitmap(pixels, FIELD_WIDTH, FIELD_HEIGHT, Bitmap.Config.ARGB_8888)
            .asImageBitmap()
    }
}

/** Мәтінді өлшеу – баяу жұмыс, сондықтан ол дерек өзгергенде ғана орындалады. */
@Composable
private fun rememberMarkerTexts(
    markers: List<MapMarker>,
    layer: MapLayer,
    unit: TemperatureUnit,
): List<MarkerText> {
    val measurer = rememberTextMeasurer(cacheSize = 512)
    val valueStyle = MaterialTheme.typography.titleSmall.copy(color = Color.White)
    val nameStyle = MaterialTheme.typography.labelSmall.onPhoto()
    val percent = stringResource(R.string.value_percent)
    val speed = stringResource(R.string.value_speed)

    return remember(markers, layer, unit, measurer) {
        markers.map { marker ->
            val reading = marker.reading
            val value = when (layer) {
                MapLayer.TEMPERATURE -> formatTemperature(reading.temperatureC, unit)
                MapLayer.PRECIPITATION -> percent.format(reading.precipitationPercent)
                MapLayer.WIND -> speed.format(windSpeedMetersPerSecond(reading.windKmh))
            }
            MarkerText(
                marker = marker,
                value = measurer.measure(value, valueStyle),
                name = measurer.measure(marker.city.name, nameStyle),
            )
        }
    }
}

/** Экранда орын жеткен белгілер және олардың орны. Салуға да, басуды тануға да керек. */
private fun Density.layoutMarkers(
    allTexts: List<MarkerText>,
    viewport: MapViewport,
    selectedCityId: String?,
): List<Pair<MarkerText, Offset>> {
    // Таңдалған қалаға орын әрқашан бірінші беріледі, сондықтан оның белгісі жоғалып кетпейді.
    val texts = allTexts.sortedByDescending { it.marker.city.id == selectedCityId }
    val maxRank = when {
        viewport.camera.zoom < 1.6 -> 1
        viewport.camera.zoom < 2.8 -> 2
        else -> 3
    }
    val boxes = texts.map { text ->
        val isSelected = text.marker.city.id == selectedCityId
        if (text.marker.rank > maxRank && !isSelected) return@map null
        val pill = pillSize(text)
        MarkerBox(
            centerX = viewport.x(text.marker.city.longitude),
            centerY = viewport.y(text.marker.city.latitude) + text.name.size.height / 2,
            width = max(pill.width, text.name.size.width.toFloat()),
            height = pill.height + text.name.size.height,
        )
    }
    return MarkerLayout.place(boxes, viewport.width, viewport.height, gap = 3.dp.toPx())
        .map { index ->
            val city = texts[index].marker.city
            texts[index] to Offset(viewport.x(city.longitude), viewport.y(city.latitude))
        }
}

private fun Density.pillSize(text: MarkerText) = Size(
    width = text.value.size.width + 14.dp.toPx(),
    height = text.value.size.height + 4.dp.toPx(),
)

// ---------- Салу ----------

/** Суретті картадағы өз орнына салады. Сол жақ жоғарғы бұрышы – [west], [north]. */
private fun DrawScope.drawMapImage(
    image: ImageBitmap,
    viewport: MapViewport,
    west: Double,
    north: Double,
    degreesHigh: Double,
    alpha: Float = 1f,
) {
    val degreesWide = degreesHigh * image.width / image.height
    val left = floor(viewport.x(west)).toInt()
    val top = floor(viewport.y(north)).toInt()
    val right = ceil(viewport.x(west + degreesWide)).toInt()
    val bottom = ceil(viewport.y(north - degreesHigh)).toInt()
    drawImage(
        image = image,
        dstOffset = IntOffset(left, top),
        dstSize = IntSize(right - left, bottom - top),
        alpha = alpha,
        filterQuality = FilterQuality.Low,
    )
}

private fun DrawScope.drawBorders(borders: BorderPaths, viewport: MapViewport) {
    val scale = viewport.pixelsPerLatitude.toFloat()
    val lines = if (viewport.camera.zoom < TILE_ZOOM) borders.coarse else borders.fine
    val west = viewport.longitudeAt(0f)
    val east = viewport.longitudeAt(viewport.width)
    val north = viewport.latitudeAt(0f)
    val south = viewport.latitudeAt(viewport.height)

    // Сызықтар градуспен берілген, сондықтан канваны үлкейтеміз, ал сызықтың енін кішірейтеміз.
    val width = 1.dp.toPx() / scale
    val solid = Stroke(width)
    val dash = 4.dp.toPx() / scale
    val dashed = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))

    withTransform({
        translate(left = viewport.x(0.0), top = viewport.y(0.0))
        scale(scale, scale, pivot = Offset.Zero)
    }) {
        lines.forEach { border ->
            val line = border.line
            val isVisible = line.maxLongitude > west && line.minLongitude < east &&
                line.maxLatitude > south && line.minLatitude < north
            if (isVisible) {
                drawPath(
                    path = border.path,
                    color = Color.White,
                    alpha = 0.5f,
                    style = if (line.isDisputed) dashed else solid,
                )
            }
        }
    }
}

/** Түрлі түсті белгі: ішінде мәні, астында қаланың аты. */
private fun DrawScope.drawMarker(
    text: MarkerText,
    center: Offset,
    layer: MapLayer,
    isSelected: Boolean,
) {
    val marker = text.marker
    val pill = pillSize(text)
    val topLeft = center - Offset(pill.width / 2, pill.height / 2)
    val corner = CornerRadius(pill.height / 2)

    drawRoundRect(
        color = Color(layer.colorScale.colorAt(marker.reading.valueOf(layer))),
        topLeft = topLeft,
        size = pill,
        cornerRadius = corner,
    )
    // Пайдаланушының өз қалалары сары жиекпен, ал таңдалған қала ақ жиекпен белгіленеді.
    val border = when {
        isSelected -> Color.White
        marker.rank == 0 -> CityMarker
        else -> null
    }
    if (border != null) {
        drawRoundRect(
            color = border,
            topLeft = topLeft,
            size = pill,
            cornerRadius = corner,
            style = Stroke(width = 2.dp.toPx()),
        )
    }
    drawText(
        textLayoutResult = text.value,
        topLeft = center - Offset(text.value.size.width / 2f, text.value.size.height / 2f),
    )
    drawText(
        textLayoutResult = text.name,
        topLeft = center + Offset(-text.name.size.width / 2f, pill.height / 2),
    )
}

/** Картадан басылған, бірақ белгісі жоқ жер. */
private fun DrawScope.drawPoint(center: Offset) {
    drawCircle(SpaceTop, radius = 8.dp.toPx(), center = center, alpha = 0.7f)
    drawCircle(Color.White, radius = 6.dp.toPx(), center = center)
    drawCircle(CityMarker, radius = 4.dp.toPx(), center = center)
}

/** Осы жақындықтан бастап толық сапалы бөліктер жүктеледі. */
private const val TILE_ZOOM = 2.0

private const val FIELD_WIDTH = 240
private const val FIELD_HEIGHT = 120

/** Саусақ белгіден осыдан алыс тисе, қала емес, картадағы нүкте таңдалады. */
private val TOUCH = 28.dp
