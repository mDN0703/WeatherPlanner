package com.example.weathertripplanner.ui

import com.example.weathertripplanner.domain.model.PredefinedCities
import com.example.weathertripplanner.ui.earth.EarthCrop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Қала картасының фонына NASA картасынан дұрыс жер қиып алынатынын тексереміз. */
class EarthCropTest {

    @Test
    fun `the city is in the center of the picture`() {
        PredefinedCities.all.forEach { city ->
            val crop = crop(city.latitude, city.longitude)

            val longitude = (crop.left + crop.right) / 2.0 / WIDTH * 360 - 180
            val latitude = 90 - (crop.top + crop.bottom) / 2.0 / HEIGHT * 180
            assertEquals(city.name, city.longitude, longitude, 0.1)
            assertEquals(city.name, city.latitude, latitude, 0.1)
        }
    }

    @Test
    fun `the picture has the requested width and shape`() {
        val crop = crop(43.24, 76.89)

        assertEquals(24.0 / 360 * WIDTH, (crop.right - crop.left).toDouble(), 1.0)
        assertEquals(2.4, (crop.right - crop.left).toDouble() / (crop.bottom - crop.top), 0.02)
    }

    @Test
    fun `the picture never leaves the map`() {
        // Полюстер мен 180-меридиан – картаның ең шеті.
        val places = listOf(90.0 to 180.0, -90.0 to -180.0, 64.7 to 177.5, -17.7 to 178.1)
        places.forEach { (latitude, longitude) ->
            val crop = crop(latitude, longitude)

            assertTrue(crop.left >= 0 && crop.right <= WIDTH && crop.left < crop.right)
            assertTrue(crop.top >= 0 && crop.bottom <= HEIGHT && crop.top < crop.bottom)
        }
    }

    private fun crop(latitude: Double, longitude: Double) =
        EarthCrop.around(latitude, longitude, 24.0, 2.4, WIDTH, HEIGHT)

    private companion object {
        const val WIDTH = 8192
        const val HEIGHT = 4096
    }
}
