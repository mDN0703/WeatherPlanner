package com.example.weathertripplanner.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/** Жұлдыздың орны (0..1), өлшемі (dp) және жарықтығы. */
private class Star(val x: Float, val y: Float, val radius: Float, val brightness: Float)

/** Random әрқашан бірдей саннан (seed) басталады, сондықтан жұлдыздар барлық экранда бір орында. */
private val stars: List<Star> = Random(seed = 24).let { random ->
    List(90) {
        Star(
            x = random.nextFloat(),
            y = random.nextFloat(),
            radius = 0.4f + random.nextFloat() * 0.9f,
            brightness = 0.12f + random.nextFloat() * 0.45f,
        )
    }
}

/**
 * Барлық экранның фоны – жұлдызды аспан.
 * drawWithCache градиентті экран өлшемі өзгергенде ғана қайта жасайды.
 */
fun Modifier.spaceBackground(): Modifier = drawWithCache {
    val sky = Brush.verticalGradient(listOf(SpaceTop, SpaceMiddle, SpaceBottom))
    onDrawBehind {
        drawRect(sky)
        stars.forEach { star ->
            drawCircle(
                color = Color.White,
                radius = star.radius.dp.toPx(),
                center = Offset(star.x * size.width, star.y * size.height),
                alpha = star.brightness,
            )
        }
    }
}
