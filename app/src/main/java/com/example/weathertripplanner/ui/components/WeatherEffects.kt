package com.example.weathertripplanner.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.weathertripplanner.domain.model.WeatherCondition
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Фотоның үстіндегі қозғалыс: қар жауады, жаңбыр құяды, найзағай жарқылдайды,
 * түнде жұлдыздар жыпылықтайды, күндіз күн сәуле шашады.
 */
@Composable
fun WeatherEffects(condition: WeatherCondition, isDay: Boolean, modifier: Modifier = Modifier) {
    when {
        condition.isSnowy -> Snow(modifier)
        condition.isRainy -> {
            Rain(modifier)
            if (condition.isStormy) Lightning(modifier)
        }
        condition == WeatherCondition.FOG || condition == WeatherCondition.OVERCAST -> Unit
        isDay -> SunGlow(modifier)
        else -> TwinklingStars(modifier)
    }
}

/**
 * Бір қар ұшқыны, тамшы немесе жұлдыз.
 * [x] пен [y] – 0 мен 1 арасындағы орны, [laps] – бір айналымда экраннан неше рет өтеді.
 * [laps] бүтін сан болғандықтан, анимация қайта басталғанда секіріс көрінбейді.
 */
private class Particle(val x: Float, val y: Float, val scale: Float, val laps: Int) {
    /** Жоғарыдан төмен қарай орны. Төменге жеткен бөлшек қайтадан жоғарыдан шығады. */
    fun fall(progress: Float): Float = (y + progress * laps) % 1f
}

private fun createParticles(count: Int, laps: IntRange): List<Particle> {
    val random = Random(seed = count)
    return List(count) {
        Particle(
            x = random.nextFloat(),
            y = random.nextFloat(),
            scale = 0.5f + random.nextFloat() * 0.5f,
            laps = random.nextInt(laps.first, laps.last + 1),
        )
    }
}

private val snowflakes = createParticles(count = 70, laps = 1..3)
private val raindrops = createParticles(count = 90, laps = 3..5)
private val twinkles = createParticles(count = 26, laps = 1..4)

/** Шексіз қайталанатын 0 -> 1 уақыты. */
@Composable
private fun loopProgress(durationMillis: Int): State<Float> =
    rememberInfiniteTransition(label = "weather").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis, easing = LinearEasing)),
        label = "weather progress",
    )

@Composable
private fun Snow(modifier: Modifier) {
    val progress = loopProgress(durationMillis = 18_000)
    Canvas(modifier) {
        // progress.value тек осы жерде оқылады, сондықтан экран емес, тек Canvas қайта салынады.
        snowflakes.forEach { flake ->
            val sway = sin((progress.value * flake.laps * 2 + flake.x) * 2 * PI).toFloat()
            drawCircle(
                color = Color.White,
                radius = 2.6.dp.toPx() * flake.scale,
                center = Offset(
                    x = flake.x * size.width + sway * 10.dp.toPx(),
                    y = flake.fall(progress.value) * size.height,
                ),
                alpha = 0.85f * flake.scale,
            )
        }
    }
}

@Composable
private fun Rain(modifier: Modifier) {
    val progress = loopProgress(durationMillis = 4_000)
    Canvas(modifier) {
        val length = 20.dp.toPx()
        raindrops.forEach { drop ->
            val start = Offset(
                x = drop.x * size.width,
                y = drop.fall(progress.value) * (size.height + length) - length,
            )
            drawLine(
                color = Color(0xFFCFE6FF),
                start = start,
                end = start + Offset(x = -length * 0.18f, y = length * drop.scale),
                strokeWidth = 1.3.dp.toPx(),
                cap = StrokeCap.Round,
                alpha = 0.55f * drop.scale,
            )
        }
    }
}

/** Алты секундта бір рет жұмсақ жарқыл. Көзге ауыр тимеуі үшін ол әлсіз әрі сирек. */
@Composable
private fun Lightning(modifier: Modifier) {
    val flash = rememberInfiniteTransition(label = "lightning").animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 6_000
                0f at 4_000
                0.28f at 4_150
                0f at 4_900
            },
        ),
        label = "lightning flash",
    )
    Canvas(modifier) { drawRect(color = Color(0xFFDCE6FF), alpha = flash.value) }
}

@Composable
private fun TwinklingStars(modifier: Modifier) {
    val progress = loopProgress(durationMillis = 12_000)
    Canvas(modifier) {
        twinkles.forEach { star ->
            val wave = sin((progress.value * star.laps + star.y) * 2 * PI).toFloat()
            drawCircle(
                color = Color.White,
                radius = 1.5.dp.toPx() * star.scale,
                // Жұлдыздар тек суреттің жоғарғы бөлігінде, төменде Жер көрінеді.
                center = Offset(star.x * size.width, star.y * size.height * 0.4f),
                alpha = 0.5f + 0.45f * wave,
            )
        }
    }
}

@Composable
private fun SunGlow(modifier: Modifier) {
    val breathing = rememberInfiniteTransition(label = "sun").animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(4_000), RepeatMode.Reverse),
        label = "sun size",
    )
    Canvas(modifier) {
        // Жарық экрандағы үлкен күн иконкасының артынан шашырайды.
        val sun = Offset(size.width / 2, size.height * 0.3f)
        val radius = size.width * 0.62f * breathing.value
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color(0xA6FFE3A0),
                0.3f to Color(0x4DFFD98A),
                1f to Color.Transparent,
                center = sun,
                radius = radius,
            ),
            radius = radius,
            center = sun,
        )
    }
}
