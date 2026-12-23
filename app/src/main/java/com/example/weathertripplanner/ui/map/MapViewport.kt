package com.example.weathertripplanner.ui.map

import kotlin.math.max

/** Картаның экрандағы қалпы: ортасында қай жер тұр және қанша есе жақындатылған. */
data class MapCamera(val longitude: Double, val latitude: Double, val zoom: Double) {

    /** Екі қалыптың арасы: картаны бір жерден екіншісіне бірқалыпты жылжытуға керек. */
    fun towards(target: MapCamera, progress: Double): MapCamera = MapCamera(
        longitude = longitude + (target.longitude - longitude) * progress,
        latitude = latitude + (target.latitude - latitude) * progress,
        zoom = zoom + (target.zoom - zoom) * progress,
    )
}

/**
 * Ендік пен бойлықты экрандағы пиксельге және кері айналдырады.
 *
 * NASA картасы – тік бұрышты (equirectangular): әр градустың биіктігі бірдей. Сондықтан есеп
 * қарапайым көбейту мен қосудан тұрады. Бойлық градустарын сәл қысамыз ([STRETCH]),
 * әйтпесе Қазақстан мен Еуропа көлденеңінен созылып көрінер еді.
 *
 * Мұнда Compose пен Android жоқ, сондықтан бұл класты unit тестпен тексеруге болады.
 */
data class MapViewport(val camera: MapCamera, val width: Float, val height: Float) {

    /** Бір ендік градусы неше пиксель. Карта экранды әрқашан толық жауып тұрады. */
    val pixelsPerLatitude: Double = camera.zoom *
        max(height / (MAX_LATITUDE - MIN_LATITUDE), width / (360.0 * STRETCH))

    val pixelsPerLongitude: Double = pixelsPerLatitude * STRETCH

    fun x(longitude: Double): Float =
        (width / 2 + (longitude - camera.longitude) * pixelsPerLongitude).toFloat()

    fun y(latitude: Double): Float =
        (height / 2 - (latitude - camera.latitude) * pixelsPerLatitude).toFloat()

    fun longitudeAt(x: Float): Double = camera.longitude + (x - width / 2) / pixelsPerLongitude

    fun latitudeAt(y: Float): Double = camera.latitude - (y - height / 2) / pixelsPerLatitude

    /** Саусақ [dx], [dy] пиксельге жылжыды. */
    fun moved(dx: Float, dy: Float): MapCamera = limit(
        camera.copy(
            longitude = camera.longitude - dx / pixelsPerLongitude,
            latitude = camera.latitude + dy / pixelsPerLatitude,
        ),
    )

    /** [factor] есе жақындатады. Саусақтардың астындағы жер ([focusX], [focusY]) орнында қалады. */
    fun zoomed(factor: Float, focusX: Float = width / 2, focusY: Float = height / 2): MapCamera {
        val newZoom = (camera.zoom * factor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val scale = newZoom / camera.zoom
        val focusLongitude = longitudeAt(focusX)
        val focusLatitude = latitudeAt(focusY)
        return limit(
            MapCamera(
                longitude = focusLongitude - (focusLongitude - camera.longitude) / scale,
                latitude = focusLatitude - (focusLatitude - camera.latitude) / scale,
                zoom = newZoom,
            ),
        )
    }

    /** Картаның шетінен асып, бос жер көрсетуге жол бермейді. */
    fun limit(target: MapCamera): MapCamera {
        val viewport = MapViewport(target, width, height)
        val halfWidth = width / 2 / viewport.pixelsPerLongitude
        val halfHeight = height / 2 / viewport.pixelsPerLatitude
        return target.copy(
            longitude = limit(target.longitude, -180.0 + halfWidth, 180.0 - halfWidth),
            latitude = limit(target.latitude, MIN_LATITUDE + halfHeight, MAX_LATITUDE - halfHeight),
        )
    }

    /** Есептеу дәлдігіне байланысты min max-тан сәл үлкен болып кетсе, ортасын аламыз. */
    private fun limit(value: Double, min: Double, max: Double): Double =
        if (min >= max) (min + max) / 2 else value.coerceIn(min, max)

    companion object {
        const val STRETCH = 0.8
        const val MIN_ZOOM = 1.0
        const val MAX_ZOOM = 10.0

        /** Антарктида мен Солтүстік полюс картаға кірмейді: ол жақта қала жоқ. */
        const val MIN_LATITUDE = -58.0
        const val MAX_LATITUDE = 84.0
    }
}
