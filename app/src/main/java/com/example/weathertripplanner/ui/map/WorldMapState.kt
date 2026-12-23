package com.example.weathertripplanner.ui.map

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntSize
import com.example.weathertripplanner.domain.model.City

/** Картаның қай жері ашық тұрғанын сақтайды. Экран бұрылса да, карта сол орнында қалады. */
@Stable
class WorldMapState(camera: MapCamera) {

    var camera by mutableStateOf(camera)
        private set

    private var size by mutableStateOf(IntSize.Zero)

    /** Экранның өлшемі белгілі болғанша null. */
    val viewport: MapViewport?
        get() = size.takeIf { it.width > 0 && it.height > 0 }
            ?.let { MapViewport(camera, it.width.toFloat(), it.height.toFloat()) }

    fun resize(newSize: IntSize) {
        size = newSize
        viewport?.let { camera = it.limit(camera) }
    }

    /** Саусақтың қимылы: жылжыту және екі саусақпен жақындату. */
    fun transform(panX: Float, panY: Float, zoom: Float, focusX: Float, focusY: Float) {
        val moved = viewport?.moved(panX, panY) ?: return
        camera = moved
        viewport?.let { camera = it.zoomed(zoom, focusX, focusY) }
    }

    suspend fun zoomBy(factor: Float) {
        val target = viewport?.zoomed(factor) ?: return
        flyTo(target, durationMillis = 250)
    }

    /** Қалаға жақындайды. Қала ортадан сәл жоғары тұрады, өйткені төменде оның картасы ашылады. */
    suspend fun flyTo(city: City) {
        val current = viewport ?: return
        val zoom = camera.zoom.coerceAtLeast(CITY_ZOOM)
        val target = current.copy(camera = MapCamera(city.longitude, city.latitude, zoom))
        val shift = current.height * 0.14 / target.pixelsPerLatitude
        val shifted = target.camera.copy(latitude = city.latitude - shift)
        flyTo(target.limit(shifted), durationMillis = 700)
    }

    private suspend fun flyTo(target: MapCamera, durationMillis: Int) {
        val start = camera
        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = tween(durationMillis),
        ) { progress, _ ->
            camera = start.towards(target, progress.toDouble())
        }
    }

    companion object {
        private const val CITY_ZOOM = 2.6

        val Saver = Saver<WorldMapState, DoubleArray>(
            save = { doubleArrayOf(it.camera.longitude, it.camera.latitude, it.camera.zoom) },
            restore = { WorldMapState(MapCamera(it[0], it[1], it[2])) },
        )
    }
}

/** Бірінші ашылғанда картаның ортасында Қазақстан тұрады. */
@Composable
fun rememberWorldMapState(): WorldMapState = rememberSaveable(saver = WorldMapState.Saver) {
    WorldMapState(MapCamera(longitude = 67.0, latitude = 38.0, zoom = 1.0))
}
