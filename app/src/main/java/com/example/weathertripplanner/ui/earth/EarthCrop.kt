package com.example.weathertripplanner.ui.earth

/** Картадан қиып алынатын тіктөртбұрыш, пиксельмен. */
data class EarthCrop(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    companion object {
        /**
         * Қаланың айналасын қиып алады: қала ортада тұрады.
         * Қала картаның шетіне тым жақын болса, тіктөртбұрыш картаның ішіне жылжиды.
         *
         * @param degreesWide қиындының ені, градуспен.
         * @param aspectRatio енінің биіктігіне қатынасы.
         */
        fun around(
            latitude: Double,
            longitude: Double,
            degreesWide: Double,
            aspectRatio: Double,
            mapWidth: Int,
            mapHeight: Int,
        ): EarthCrop {
            val width = (degreesWide / 360.0 * mapWidth).toInt().coerceIn(1, mapWidth)
            val height = (width / aspectRatio).toInt().coerceIn(1, mapHeight)
            val centerX = (longitude + 180.0) / 360.0 * mapWidth
            val centerY = (90.0 - latitude) / 180.0 * mapHeight
            val left = (centerX - width / 2.0).toInt().coerceIn(0, mapWidth - width)
            val top = (centerY - height / 2.0).toInt().coerceIn(0, mapHeight - height)
            return EarthCrop(left, top, left + width, top + height)
        }
    }
}
