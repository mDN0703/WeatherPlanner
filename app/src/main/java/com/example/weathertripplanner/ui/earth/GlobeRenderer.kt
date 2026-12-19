package com.example.weathertripplanner.ui.earth

import com.example.weathertripplanner.domain.logic.SunPosition
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Жердің тегіс картасы: сол жақ шеті −180° бойлық, жоғарғы шеті +90° ендік. */
class EarthTexture(val width: Int, val height: Int, val pixels: IntArray)

/** Глобустағы нүкте. Центр – (0, 0), шеті – 1. [isVisible] жалған болса, нүкте арғы бетте. */
data class GlobePoint(val x: Float, val y: Float, val isVisible: Boolean)

/**
 * NASA-ның тегіс картасынан дөңгелек глобус салады (ортографиялық проекция).
 *
 * Әр пиксель үшін оның Жердегі ендігі мен бойлығын табамыз да, картадан сол жердің түсін аламыз.
 * Глобус айналғанда тек бойлық өзгереді, сондықтан қиын есептеулер (синус, арксинус)
 * бір рет қана, класс жасалғанда орындалады. Кейін әр кадр өте тез салынады.
 *
 * Мұнда Android кластары жоқ, сондықтан есептеуді кәдімгі unit тестпен тексеруге болады.
 */
class GlobeRenderer(
    val size: Int,
    private val day: EarthTexture,
    private val night: EarthTexture,
) {
    private val count = size * size

    /** Картаның қай жолынан түс алу керек. −1 – бұл пиксель глобустан тыс. */
    private val textureRow = IntArray(count)
    private val longitudeOffset = FloatArray(count)
    private val sinLatitude = FloatArray(count)
    private val cosLatitude = FloatArray(count)
    private val sinOffset = FloatArray(count)
    private val cosOffset = FloatArray(count)

    /** 0 – глобустың шеті, 1 – ортасы. Шетінде көгілдір атмосфера көрінеді. */
    private val facing = FloatArray(count)

    /** Мөлдірлік: шеткі пиксельдер жартылай мөлдір, сондықтан шеңбер тегіс көрінеді. */
    private val alpha = IntArray(count)

    init {
        val center = (size - 1) / 2.0
        val radius = size / 2.0 - 1.0
        for (row in 0 until size) {
            for (column in 0 until size) {
                val index = row * size + column
                val x = (column - center) / radius
                val y = (center - row) / radius
                val distance = sqrt(x * x + y * y)
                val coverage = ((1.0 - distance) * radius + 0.5).coerceIn(0.0, 1.0)
                if (coverage == 0.0) {
                    textureRow[index] = -1
                    continue
                }
                val z = sqrt((1.0 - distance * distance).coerceAtLeast(0.0))
                // Глобус бізге қарай сәл еңкейген, сондықтан солтүстік жарты шар жақсырақ көрінеді.
                val sinLat = y * COS_TILT + z * SIN_TILT
                val depth = z * COS_TILT - y * SIN_TILT
                val offset = atan2(x, depth)

                val rowInTexture = (0.5 - asin(sinLat.coerceIn(-1.0, 1.0)) / PI) * day.height
                textureRow[index] = rowInTexture.toInt().coerceIn(0, day.height - 1)
                longitudeOffset[index] = Math.toDegrees(offset).toFloat()
                sinLatitude[index] = sinLat.toFloat()
                cosLatitude[index] = sqrt((1.0 - sinLat * sinLat).coerceAtLeast(0.0)).toFloat()
                sinOffset[index] = sin(offset).toFloat()
                cosOffset[index] = cos(offset).toFloat()
                facing[index] = z.toFloat()
                alpha[index] = (coverage * 255).toInt()
            }
        }
    }

    /**
     * Бір кадрды [output] массивіне салады.
     *
     * @param centerLongitude глобустың ортасында тұрған бойлық.
     * @param sun күннің орны: жарық жақта күндізгі карта, қараңғы жақта қала шамдары көрінеді.
     */
    fun render(centerLongitude: Double, sun: SunPosition, output: IntArray) {
        val sinSun = sin(Math.toRadians(sun.latitude)).toFloat()
        val cosSun = cos(Math.toRadians(sun.latitude)).toFloat()
        val angle = Math.toRadians(centerLongitude - sun.longitude)
        val sinAngle = sin(angle).toFloat()
        val cosAngle = cos(angle).toFloat()
        val columnsPerDegree = day.width / 360f
        val startLongitude = (centerLongitude + 540.0).mod(360.0).toFloat()

        for (index in 0 until count) {
            val row = textureRow[index]
            if (row < 0) {
                output[index] = 0
                continue
            }
            val longitude = startLongitude + longitudeOffset[index] + 360f
            val column = (longitude * columnsPerDegree).toInt() % day.width
            val textureIndex = row * day.width + column

            // Күн сәулесі осы нүктеге қалай түседі: 1 – тік, 0 – көкжиектен, теріс – түн.
            val cosSunDistance = cosOffset[index] * cosAngle - sinOffset[index] * sinAngle
            val light = sinLatitude[index] * sinSun + cosLatitude[index] * cosSun * cosSunDistance
            val daylight = smoothStep((light + 0.12f) / 0.36f)

            output[index] = (alpha[index] shl 24) or mix(
                night = night.pixels[textureIndex],
                day = day.pixels[textureIndex],
                daylight = daylight,
                facing = facing[index],
            )
        }
    }

    private fun mix(night: Int, day: Int, daylight: Float, facing: Float): Int {
        val dayPower = daylight * (0.42f + 0.6f * facing)
        val nightPower = 1f - daylight
        val edge = 1f - facing
        // Атмосфера: шетіне жақындаған сайын көгілдір жарық күшейеді.
        val glow = edge * edge * edge * (0.25f + 0.75f * daylight) * 190f

        val red = channel(day, 16) * dayPower + channel(night, 16) * nightPower + glow * 0.35f
        val green = channel(day, 8) * dayPower + channel(night, 8) * nightPower + glow * 0.65f
        val blue = channel(day, 0) * dayPower + channel(night, 0) * nightPower + glow

        return (red.toInt().coerceAtMost(255) shl 16) or
            (green.toInt().coerceAtMost(255) shl 8) or
            blue.toInt().coerceAtMost(255)
    }

    companion object {
        private const val TILT_DEGREES = 36.0
        private val SIN_TILT = sin(Math.toRadians(TILT_DEGREES))
        private val COS_TILT = cos(Math.toRadians(TILT_DEGREES))

        /** Қаланың глобустағы орнын табады. */
        fun project(latitude: Double, longitude: Double, centerLongitude: Double): GlobePoint {
            val lat = Math.toRadians(latitude)
            val offset = Math.toRadians(longitude - centerLongitude)
            val depth = SIN_TILT * sin(lat) + COS_TILT * cos(lat) * cos(offset)
            return GlobePoint(
                x = (cos(lat) * sin(offset)).toFloat(),
                y = -(COS_TILT * sin(lat) - SIN_TILT * cos(lat) * cos(offset)).toFloat(),
                isVisible = depth > 0.05,
            )
        }

        private fun channel(color: Int, shift: Int): Int = (color shr shift) and 0xFF

        /** 0 мен 1 арасында бірқалыпты өтеді, сондықтан күн мен түннің шекарасы жұмсақ. */
        private fun smoothStep(value: Float): Float {
            val t = value.coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
    }
}
