package com.example.weathertripplanner.ui

import com.example.weathertripplanner.domain.logic.SunPosition
import com.example.weathertripplanner.ui.earth.EarthTexture
import com.example.weathertripplanner.ui.earth.GlobeRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Нағыз фотоның орнына түсі белгілі шағын карталар аламыз, сонда нәтижені тексеру оңай. */
class GlobeRendererTest {

    private val size = 101
    private val center = size * size / 2
    private val pixels = IntArray(size * size)

    /** Батыс жарты шар – қызыл, шығыс жарты шар – жасыл. */
    private val day = texture { column -> if (column < WIDTH / 2) RED else GREEN }
    private val night = texture { BLUE }
    private val renderer = GlobeRenderer(size, day, night)

    @Test
    fun `corners are transparent and the center is opaque`() {
        render(centerLongitude = 90.0, sunLongitude = 90.0)

        assertEquals(0, pixels.first())
        assertEquals(0, pixels.last())
        assertEquals(255, pixels[center] ushr 24)
    }

    @Test
    fun `the globe shows the side that faces the viewer`() {
        render(centerLongitude = 90.0, sunLongitude = 90.0)
        assertTrue(green(pixels[center]) > red(pixels[center]))

        render(centerLongitude = -90.0, sunLongitude = -90.0)
        assertTrue(red(pixels[center]) > green(pixels[center]))
    }

    @Test
    fun `any number of full turns gives the same picture`() {
        render(centerLongitude = 75.0, sunLongitude = 60.0)
        val expected = pixels.copyOf()

        render(centerLongitude = 75.0 - 360.0 * 3, sunLongitude = 60.0)

        assertTrue(expected.contentEquals(pixels))
    }

    @Test
    fun `the side turned away from the sun shows the night map`() {
        render(centerLongitude = 90.0, sunLongitude = -90.0)

        assertEquals(0, green(pixels[center]))
        assertTrue(blue(pixels[center]) > 200)
    }

    @Test
    fun `a city on the central longitude is in the middle of the globe`() {
        val almaty = GlobeRenderer.project(43.24, 76.89, centerLongitude = 76.89)

        assertEquals(0f, almaty.x, 0.001f)
        assertTrue(almaty.isVisible)
    }

    @Test
    fun `an eastern city is on the right and a western city is on the left`() {
        val tokyo = GlobeRenderer.project(35.68, 139.65, centerLongitude = 76.89)
        val london = GlobeRenderer.project(51.51, -0.13, centerLongitude = 76.89)

        assertTrue(tokyo.x > 0)
        assertTrue(london.x < 0)
    }

    @Test
    fun `a city on the far side is hidden`() {
        val buenosAires = GlobeRenderer.project(-34.6, -58.4, centerLongitude = 76.89)

        assertFalse(buenosAires.isVisible)
    }

    @Test
    fun `city markers match the drawn map`() {
        // Картада тек бір ақ нүкте бар. Глобуста ол дәл маркер тұрған жерде шығуы керек.
        val column = ((76.89 + 180) / 360 * WIDTH).toInt()
        val row = ((90 - 43.24) / 180 * HEIGHT).toInt()
        val black = 0xFF000000.toInt()
        val map = IntArray(WIDTH * HEIGHT) { black }
        for (y in row - 2..row + 2) for (x in column - 2..column + 2) map[y * WIDTH + x] = -1
        val texture = EarthTexture(WIDTH, HEIGHT, map)

        GlobeRenderer(size, texture, texture).render(60.0, SunPosition(0.0, 60.0), pixels)

        val marker = GlobeRenderer.project(43.24, 76.89, centerLongitude = 60.0)
        val x = ((marker.x + 1) * (size - 1) / 2).toInt()
        val y = ((marker.y + 1) * (size - 1) / 2).toInt()
        assertTrue(red(pixels[y * size + x]) > 100)
    }

    private fun render(centerLongitude: Double, sunLongitude: Double) =
        renderer.render(centerLongitude, SunPosition(0.0, sunLongitude), pixels)

    private fun texture(color: (column: Int) -> Int) =
        EarthTexture(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { index -> color(index % WIDTH) })

    private fun red(color: Int) = (color shr 16) and 0xFF
    private fun green(color: Int) = (color shr 8) and 0xFF
    private fun blue(color: Int) = color and 0xFF

    private companion object {
        const val WIDTH = 360
        const val HEIGHT = 180
        val RED = 0xFFFF0000.toInt()
        val GREEN = 0xFF00FF00.toInt()
        val BLUE = 0xFF0000FF.toInt()
    }
}
