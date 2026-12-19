package com.example.weathertripplanner.domain.logic

import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Жер бетіндегі күн дәл төбеде тұрған нүкте. Глобуста күн мен түнді салу үшін керек. */
data class SunPosition(val latitude: Double, val longitude: Double) {

    companion object {
        /**
         * Жуық астрономиялық формула, қатесі бір градустан аспайды:
         *  - ендік жыл бойы −23.44°-тан +23.44°-қа дейін өзгереді (жыл мезгілдері);
         *  - бойлық сағатына 15° батысқа жылжиды (Жер өз осінен айналады).
         */
        fun at(time: Instant): SunPosition {
            val utc = time.atOffset(ZoneOffset.UTC)
            val yearAngle = 2 * PI * (utc.dayOfYear - 81) / 365.0

            // Жер орбитасы дәл шеңбер емес, сондықтан күн түсте 16 минутқа дейін ерте не кеш болады.
            val correctionMinutes =
                9.87 * sin(2 * yearAngle) - 7.53 * cos(yearAngle) - 1.5 * sin(yearAngle)
            val hours = utc.hour + utc.minute / 60.0 + correctionMinutes / 60.0

            return SunPosition(
                latitude = EARTH_TILT * sin(yearAngle),
                longitude = (12.0 - hours) * 15.0,
            )
        }

        private const val EARTH_TILT = 23.44
    }
}
