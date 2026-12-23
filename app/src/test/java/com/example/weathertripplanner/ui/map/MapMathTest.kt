package com.example.weathertripplanner.ui.map

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Картаның есептеулерін телефонсыз тексереді: орны, жақындату, түстер, белгілер, шекаралар. */
class MapMathTest {

    private val phone = MapViewport(MapCamera(67.0, 40.0, 2.0), width = 1080f, height = 1900f)

    @Test
    fun `screen position is converted to coordinates and back`() {
        assertEquals(540f, phone.x(67.0), 0.01f)
        assertEquals(950f, phone.y(40.0), 0.01f)
        assertEquals(76.9, phone.longitudeAt(phone.x(76.9)), 0.001)
        assertEquals(43.2, phone.latitudeAt(phone.y(43.2)), 0.001)
        assertTrue("солтүстік жоғарыда", phone.y(55.0) < phone.y(40.0))
    }

    @Test
    fun `place under the fingers stays there while zooming`() {
        val longitude = phone.longitudeAt(700f)
        val latitude = phone.latitudeAt(1200f)

        val zoomed = phone.copy(camera = phone.zoomed(1.5f, focusX = 700f, focusY = 1200f))

        assertEquals(700f, zoomed.x(longitude), 0.5f)
        assertEquals(1200f, zoomed.y(latitude), 0.5f)
        assertEquals(3.0, zoomed.camera.zoom, 0.001)
    }

    @Test
    fun `map never leaves the screen empty`() {
        listOf(phone, MapViewport(phone.camera, 2000f, 900f)).forEach { screen ->
            listOf(-1e6f, 1e6f).forEach { far ->
                val moved = screen.copy(camera = screen.moved(far, far))
                assertTrue(moved.x(-180.0) <= 0.5f && moved.x(180.0) >= screen.width - 0.5f)
                assertTrue(moved.y(MapViewport.MAX_LATITUDE) <= 0.5f)
                assertTrue(moved.y(MapViewport.MIN_LATITUDE) >= screen.height - 0.5f)
            }
            assertEquals(MapViewport.MIN_ZOOM, screen.zoomed(0.001f).zoom, 0.0)
            assertEquals(MapViewport.MAX_ZOOM, screen.zoomed(1000f).zoom, 0.0)
        }
    }

    @Test
    fun `colour changes smoothly and stops at the ends`() {
        val scale = ColorScale(0.0 to 0xFF000000.toInt(), 10.0 to 0xFF6400C8.toInt())

        assertEquals(0xFF000000.toInt(), scale.colorAt(-50.0))
        assertEquals(0xFF320064.toInt(), scale.colorAt(5.0))
        assertEquals(0xFF6400C8.toInt(), scale.colorAt(99.0))
    }

    @Test
    fun `weather field has the colour of the nearest city and is empty far away`() {
        val scale = ColorScale(0.0 to 0xFF0000FF.toInt(), 30.0 to 0xFFFF0000.toInt())
        val points = listOf(FieldPoint(50.0, 70.0, 0.0), FieldPoint(10.0, 100.0, 30.0))
        val width = 72
        val pixels = WeatherField.render(points, scale, width, height = 36)
        fun pixel(latitude: Double, longitude: Double): Int {
            val row = ((90 - latitude) / 5).toInt()
            val column = ((longitude + 180) / 5).toInt()
            return pixels[row * width + column]
        }

        val cold = pixel(50.0, 70.0)
        val hot = pixel(10.0, 100.0)
        assertEquals(0xFF, cold ushr 24)
        assertTrue((cold and 0xFF) > 200)
        assertTrue((hot shr 16 and 0xFF) > 200)
        assertEquals("Тынық мұхитта қала жоқ", 0, pixel(-40.0, -120.0) ushr 24)
        assertTrue(WeatherField.render(emptyList(), scale, 4, 2).all { it == 0 })
    }

    @Test
    fun `important markers win and never overlap`() {
        val important = MarkerBox(100f, 100f, 60f, 40f)
        val hidden = MarkerBox(130f, 100f, 60f, 40f)
        val free = MarkerBox(300f, 100f, 60f, 40f)
        val outside = MarkerBox(-200f, 100f, 60f, 40f)

        val placed = MarkerLayout.place(
            boxes = listOf(important, null, hidden, free, outside),
            screenWidth = 500f,
            screenHeight = 500f,
            gap = 4f,
        )

        assertEquals(listOf(0, 3), placed)
    }

    @Test
    fun `border file is read`() {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { data ->
            repeat(2) { section ->
                data.writeShort(1)
                data.writeByte(section)
                data.writeShort(2)
                listOf(7050, 5010, -7050, -5010).forEach { data.writeShort(it) }
            }
        }

        val borders = Borders.read(ByteArrayInputStream(bytes.toByteArray()))

        assertFalse(borders.coarse.single().isDisputed)
        assertTrue(borders.fine.single().isDisputed)
        val line = borders.fine.single()
        assertArrayEquals(floatArrayOf(70.5f, -70.5f), line.longitudes, 0.001f)
        assertArrayEquals(floatArrayOf(50.1f, -50.1f), line.latitudes, 0.001f)
    }
}
