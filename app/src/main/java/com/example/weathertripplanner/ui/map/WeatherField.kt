package com.example.weathertripplanner.ui.map

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Мәні белгілі нүкте, мысалы қала және оның температурасы. */
class FieldPoint(val latitude: Double, val longitude: Double, val value: Double)

/**
 * Картаның үстіндегі түрлі түсті қабат.
 *
 * Бізде тек қалалардың мәні бар, ал картаның әр нүктесіне түс керек. Сондықтан әр пиксельге
 * айналасындағы қалалардың орташа мәнін аламыз: қала жақын болған сайын оның салмағы артады
 * (inverse distance weighting әдісі). Бұл – шамамен алынған сурет, ауа райы моделі емес.
 * Жақын маңда қала болмаса (мысалы, мұхиттың ортасы), пиксель мөлдір қалады.
 */
object WeatherField {

    /**
     * @return [width] × [height] өлшемді сурет, ARGB пиксельдері.
     * Сурет бүкіл Жерді қамтиды: сол жақ шеті −180°, жоғарғы шеті +90°.
     */
    fun render(points: List<FieldPoint>, scale: ColorScale, width: Int, height: Int): IntArray {
        val pixels = IntArray(width * height)
        if (points.isEmpty()) return pixels

        // Жердегі нүктені үш өлшемді вектормен берсек, арақашықтықты есептеу оңай:
        // ±180° бойлықтың екі жағы да бір-біріне жақын болып шығады.
        val count = points.size
        val px = DoubleArray(count)
        val py = DoubleArray(count)
        val pz = DoubleArray(count)
        points.forEachIndexed { index, point ->
            val lat = Math.toRadians(point.latitude)
            val lon = Math.toRadians(point.longitude)
            px[index] = cos(lat) * cos(lon)
            py[index] = cos(lat) * sin(lon)
            pz[index] = sin(lat)
        }

        for (row in 0 until height) {
            val lat = PI / 2 - (row + 0.5) / height * PI
            val cosLat = cos(lat)
            val z = sin(lat)
            for (column in 0 until width) {
                val lon = (column + 0.5) / width * 2 * PI - PI
                val x = cosLat * cos(lon)
                val y = cosLat * sin(lon)

                var weightSum = 0.0
                var valueSum = 0.0
                var nearest = Double.MAX_VALUE
                for (index in 0 until count) {
                    val dx = x - px[index]
                    val dy = y - py[index]
                    val dz = z - pz[index]
                    // Радиусы 1-ге тең шардағы арақашықтықтың квадраты.
                    val distance = dx * dx + dy * dy + dz * dz
                    if (distance < nearest) nearest = distance
                    val weight = 1 / ((distance + SMOOTHING) * (distance + SMOOTHING))
                    weightSum += weight
                    valueSum += weight * points[index].value
                }

                val opacity = opacity(nearest)
                if (opacity > 0) {
                    val color = scale.colorAt(valueSum / weightSum) and 0xFFFFFF
                    pixels[row * width + column] = (opacity shl 24) or color
                }
            }
        }
        return pixels
    }

    /** Қаланың маңында – толық түс, ал 2200 км-ге дейін бірте-бірте мөлдір болады. */
    private fun opacity(nearestSquared: Double): Int {
        val distance = sqrt(nearestSquared)
        val part = ((FAR - distance) / (FAR - NEAR)).coerceIn(0.0, 1.0)
        // Шеті білінбеуі үшін түзу сызықпен емес, жұмсақ қисықпен азаяды.
        return (part * part * (3 - 2 * part) * 255).toInt()
    }

    private const val EARTH_RADIUS_KM = 6371.0
    private const val NEAR = 500 / EARTH_RADIUS_KM
    private const val FAR = 2200 / EARTH_RADIUS_KM

    /** Қаланың дәл үстінде нөлге бөлмеу үшін және түстер жұмсақ ауысуы үшін. */
    private const val SMOOTHING = 0.0012
}
