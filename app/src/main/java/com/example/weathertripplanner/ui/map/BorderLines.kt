package com.example.weathertripplanner.ui.map

import java.io.DataInputStream
import java.io.InputStream

/**
 * Бір шекара сызығы: нүктелердің бойлығы мен ендігі, градуспен.
 * [isDisputed] – даулы немесе нақтыланбаған шекара. Ол картада үзік сызықпен салынады.
 */
class BorderLine(val longitudes: FloatArray, val latitudes: FloatArray, val isDisputed: Boolean) {
    val minLongitude: Float = longitudes.min()
    val maxLongitude: Float = longitudes.max()
    val minLatitude: Float = latitudes.min()
    val maxLatitude: Float = latitudes.max()
}

/** Мемлекеттік шекаралар. [coarse] – алыстан қарауға, [fine] – жақыннан қарауға. */
class Borders(val coarse: List<BorderLine>, val fine: List<BorderLine>) {

    companion object {
        /**
         * res/raw/borders.bin файлын оқиды. Онда координаталар 100-ге көбейтіліп, екі байттық
         * бүтін сан болып жазылған, сондықтан бүкіл әлемнің шекарасы 46 КБ ғана.
         */
        fun read(input: InputStream): Borders = DataInputStream(input.buffered()).use { data ->
            Borders(coarse = data.readLines(), fine = data.readLines())
        }

        private fun DataInputStream.readLines(): List<BorderLine> =
            List(readUnsignedShort()) {
                val isDisputed = readUnsignedByte() == 1
                val count = readUnsignedShort()
                val longitudes = FloatArray(count)
                val latitudes = FloatArray(count)
                for (index in 0 until count) {
                    longitudes[index] = readShort() / 100f
                    latitudes[index] = readShort() / 100f
                }
                BorderLine(longitudes, latitudes, isDisputed)
            }
    }
}
