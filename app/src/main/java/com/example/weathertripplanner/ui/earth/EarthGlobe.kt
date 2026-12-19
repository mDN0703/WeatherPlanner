package com.example.weathertripplanner.ui.earth

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.domain.logic.SunPosition
import com.example.weathertripplanner.ui.theme.CityMarker
import com.example.weathertripplanner.ui.theme.EarthGlow
import com.example.weathertripplanner.ui.theme.SpaceMiddle
import com.example.weathertripplanner.ui.theme.SpaceTop
import java.time.Instant
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Глобустағы бір қала. [label] – қасында шығатын мәтін, мысалы «Алматы −3°». */
data class GlobeCity(
    val id: String,
    val label: String,
    val latitude: Double,
    val longitude: Double,
)

/** Салынып біткен кадр және сол кадрда ортада тұрған бойлық. */
private class GlobeFrame(val image: ImageBitmap, val longitude: Double)

/**
 * NASA суреттерінен жасалған, өз осінен айналатын Жер.
 * Саусақпен сырғытып айналдыруға және қаланың нүктесін басып, оның ауа райын ашуға болады.
 * Күн мен түн дәл қазіргі уақыт бойынша бөлінеді.
 */
@Composable
fun EarthGlobe(
    cities: List<GlobeCity>,
    description: String,
    onCityClick: (cityId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val earthMap = LocalEarthMap.current
    val currentCities by rememberUpdatedState(cities)
    val currentOnCityClick by rememberUpdatedState(onCityClick)

    var longitude by rememberSaveable {
        mutableDoubleStateOf(cities.firstOrNull()?.longitude ?: KAZAKHSTAN_LONGITUDE)
    }
    var isDragging by remember { mutableStateOf(false) }
    var frame by remember { mutableStateOf<GlobeFrame?>(null) }

    // Глобус экраннан кеткенде бұл корутина тоқтайды, сондықтан батарея босқа жұмсалмайды.
    LaunchedEffect(earthMap) {
        val painter = GlobePainter(earthMap.loadGlobe())
        var previousTime = withFrameMillis { it }
        while (true) {
            val time = withFrameMillis { it }
            val elapsed = (time - previousTime).coerceAtMost(100)
            previousTime = time
            if (!isDragging) longitude -= elapsed * DEGREES_PER_MILLISECOND
            frame = painter.paint(longitude)
        }
    }

    val pulse by rememberInfiniteTransition(label = "globe").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 2_200, easing = LinearEasing)),
        label = "city pulse",
    )
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.titleSmall.copy(color = Color.White)

    Canvas(
        modifier = modifier
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                ) { change, dragAmount ->
                    change.consume()
                    // Саусақ радиустың ұзындығына жылжыса, глобус бір радианға бұрылады.
                    longitude -= Math.toDegrees((dragAmount / globeRadius(size)).toDouble())
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = globeRadius(size)
                    currentCities
                        .mapNotNull { city ->
                            val point = city.positionOn(longitude) ?: return@mapNotNull null
                            city to (center + point * radius - tap).getDistance()
                        }
                        .filter { (_, distance) -> distance < TOUCH_RADIUS.toPx() }
                        .minByOrNull { (_, distance) -> distance }
                        ?.let { (city, _) -> currentOnCityClick(city.id) }
                }
            },
    ) {
        val radius = globeRadius(IntSize(size.width.roundToInt(), size.height.roundToInt()))
        drawAtmosphere(radius)

        val currentFrame = frame
        if (currentFrame == null) {
            // Карталар ашылғанша глобустың орнында қою көк шар тұрады.
            drawCircle(color = SpaceMiddle, radius = radius)
            return@Canvas
        }

        val side = (radius * 2).roundToInt()
        drawImage(
            image = currentFrame.image,
            dstOffset = IntOffset(
                x = (center.x - radius).roundToInt(),
                y = (center.y - radius).roundToInt(),
            ),
            dstSize = IntSize(side, side),
        )

        val visibleCities = cities.mapNotNull { city ->
            city.positionOn(currentFrame.longitude)?.let { city to it }
        }
        visibleCities.forEach { (_, point) -> drawCityMarker(center + point * radius, pulse) }

        // Мәтіндер бір-бірін жаппауы үшін ортаға ең жақын қаланың ғана аты жазылады.
        visibleCities
            .minByOrNull { (_, point) -> abs(point.x) }
            ?.takeIf { (_, point) -> abs(point.x) < 0.6f }
            ?.let { (city, point) ->
                drawLabel(textMeasurer.measure(city.label, labelStyle), center + point * radius)
            }
    }
}

/** Кадрларды фондық ағында салады. */
private class GlobePainter(private val renderer: GlobeRenderer) {
    private val size = renderer.size
    private val pixels = IntArray(size * size)

    /** Екі сурет кезектеседі: біреуі экранда тұрғанда, екіншісіне келесі кадр салынады. */
    private val bitmaps = List(2) {
        Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    }
    private var nextBitmap = 0

    suspend fun paint(longitude: Double): GlobeFrame = withContext(Dispatchers.Default) {
        renderer.render(longitude, SunPosition.at(Instant.now()), pixels)
        val bitmap = bitmaps[nextBitmap]
        nextBitmap = 1 - nextBitmap
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
        GlobeFrame(bitmap.asImageBitmap(), longitude)
    }
}

/** Шетінде атмосфераның жарығына орын қалады. */
private fun globeRadius(canvas: IntSize): Float = minOf(canvas.width, canvas.height) / 2f * 0.88f

/** Қала арғы бетте болса, null қайтарады. */
private fun GlobeCity.positionOn(centerLongitude: Double): Offset? {
    val point = GlobeRenderer.project(latitude, longitude, centerLongitude)
    return if (point.isVisible) Offset(point.x, point.y) else null
}

private fun DrawScope.drawAtmosphere(radius: Float) {
    val glowRadius = radius * 1.13f
    drawCircle(
        brush = Brush.radialGradient(
            0.84f to EarthGlow.copy(alpha = 0.55f),
            0.90f to EarthGlow.copy(alpha = 0.22f),
            1f to Color.Transparent,
            center = center,
            radius = glowRadius,
        ),
        radius = glowRadius,
    )
}

/** Жарқырап тұрған нүкте және одан тарайтын толқын. */
private fun DrawScope.drawCityMarker(position: Offset, pulse: Float) {
    drawCircle(
        color = CityMarker,
        radius = (4 + 12 * pulse).dp.toPx(),
        center = position,
        alpha = 0.5f * (1f - pulse),
    )
    drawCircle(color = SpaceTop, radius = 5.dp.toPx(), center = position, alpha = 0.6f)
    drawCircle(color = CityMarker, radius = 3.5.dp.toPx(), center = position)
}

/** Қаланың аты нүктенің үстінде тұрады және экраннан шығып кетпейді. */
private fun DrawScope.drawLabel(text: TextLayoutResult, marker: Offset) {
    val paddingX = 10.dp.toPx()
    val paddingY = 5.dp.toPx()
    val box = Size(text.size.width + paddingX * 2, text.size.height + paddingY * 2)
    val topLeft = Offset(
        x = (marker.x - box.width / 2).coerceIn(0f, (size.width - box.width).coerceAtLeast(0f)),
        y = (marker.y - box.height - 12.dp.toPx()).coerceAtLeast(0f),
    )
    drawRoundRect(
        color = SpaceTop,
        topLeft = topLeft,
        size = box,
        cornerRadius = CornerRadius(box.height / 2),
        alpha = 0.78f,
    )
    drawText(text, topLeft = topLeft + Offset(paddingX, paddingY))
}

private const val KAZAKHSTAN_LONGITUDE = 67.0

/** Глобус 100 секундта бір айналады. */
private const val DEGREES_PER_MILLISECOND = 360.0 / 100_000

/** Саусақ нүктеден осыдан алыс тисе, ештеңе ашылмайды. */
private val TOUCH_RADIUS = 30.dp
