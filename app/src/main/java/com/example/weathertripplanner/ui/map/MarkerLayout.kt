package com.example.weathertripplanner.ui.map

/** Экранға шығарғымыз келетін белгі: ортасы және өлшемі, пиксельмен. */
class MarkerBox(val centerX: Float, val centerY: Float, val width: Float, val height: Float) {

    val left: Float get() = centerX - width / 2
    val right: Float get() = centerX + width / 2
    val top: Float get() = centerY - height / 2
    val bottom: Float get() = centerY + height / 2

    fun touches(other: MarkerBox, gap: Float): Boolean =
        left - gap < other.right && right + gap > other.left &&
            top - gap < other.bottom && bottom + gap > other.top
}

/**
 * Қай белгілерге орын жететінін шешеді.
 *
 * Картада 180-нен астам қала бар. Бәрі бірден жазылса, мәтіндер бір-бірін жауып қалар еді.
 * Сондықтан белгілерді маңыздысынан бастап бір-бірлеп қоямыз, ал орны бос емес белгіні
 * өткізіп жібереміз. Карта жақындаған сайын бос орын көбейіп, жаңа қалалар шығады.
 */
object MarkerLayout {

    /**
     * @param boxes маңыздылығы бойынша сұрыпталған белгілер. null – бұл белгі қазір керек емес.
     * @return орын жеткен белгілердің индекстері.
     */
    fun place(
        boxes: List<MarkerBox?>,
        screenWidth: Float,
        screenHeight: Float,
        gap: Float,
    ): List<Int> {
        val placed = mutableListOf<Int>()
        boxes.forEachIndexed { index, box ->
            if (box == null) return@forEachIndexed
            val isOnScreen = box.right > 0 && box.left < screenWidth &&
                box.bottom > 0 && box.top < screenHeight
            if (isOnScreen && placed.none { box.touches(boxes[it]!!, gap) }) placed += index
        }
        return placed
    }
}
