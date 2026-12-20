package com.example.weathertripplanner.ui.format

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.logic.BodyPart
import com.example.weathertripplanner.domain.logic.ClothingItem
import com.example.weathertripplanner.domain.logic.WeatherWarning

/* Киім кеңесін мәтін мен иконкаға айналдырады. */

@get:StringRes
val BodyPart.titleRes: Int
    get() = when (this) {
        BodyPart.HEAD -> R.string.body_head
        BodyPart.TOP -> R.string.body_top
        BodyPart.BOTTOM -> R.string.body_bottom
        BodyPart.FEET -> R.string.body_feet
        BodyPart.EXTRA -> R.string.body_extra
    }

@get:DrawableRes
val BodyPart.iconRes: Int
    get() = when (this) {
        BodyPart.HEAD -> R.drawable.ic_hat
        BodyPart.TOP -> R.drawable.ic_jacket
        BodyPart.BOTTOM -> R.drawable.ic_pants
        BodyPart.FEET -> R.drawable.ic_boots
        BodyPart.EXTRA -> R.drawable.ic_umbrella
    }

@get:StringRes
val ClothingItem.labelRes: Int
    get() = when (this) {
        ClothingItem.WARM_HAT -> R.string.clothes_warm_hat
        ClothingItem.LIGHT_HAT -> R.string.clothes_light_hat
        ClothingItem.CAP -> R.string.clothes_cap
        ClothingItem.T_SHIRT -> R.string.clothes_t_shirt
        ClothingItem.LONG_SLEEVE -> R.string.clothes_long_sleeve
        ClothingItem.SWEATER -> R.string.clothes_sweater
        ClothingItem.WARM_SWEATER -> R.string.clothes_warm_sweater
        ClothingItem.LIGHT_JACKET -> R.string.clothes_light_jacket
        ClothingItem.RAINCOAT -> R.string.clothes_raincoat
        ClothingItem.WARM_JACKET -> R.string.clothes_warm_jacket
        ClothingItem.DOWN_JACKET -> R.string.clothes_down_jacket
        ClothingItem.SHORTS -> R.string.clothes_shorts
        ClothingItem.LIGHT_PANTS -> R.string.clothes_light_pants
        ClothingItem.JEANS -> R.string.clothes_jeans
        ClothingItem.WARM_PANTS -> R.string.clothes_warm_pants
        ClothingItem.THERMAL_UNDERWEAR -> R.string.clothes_thermal
        ClothingItem.SANDALS -> R.string.clothes_sandals
        ClothingItem.SNEAKERS -> R.string.clothes_sneakers
        ClothingItem.CLOSED_SHOES -> R.string.clothes_closed_shoes
        ClothingItem.WATERPROOF_BOOTS -> R.string.clothes_waterproof_boots
        ClothingItem.WINTER_BOOTS -> R.string.clothes_winter_boots
        ClothingItem.GLOVES -> R.string.clothes_gloves
        ClothingItem.SCARF -> R.string.clothes_scarf
        ClothingItem.UMBRELLA -> R.string.clothes_umbrella
        ClothingItem.SUNGLASSES -> R.string.clothes_sunglasses
        ClothingItem.SUNSCREEN -> R.string.clothes_sunscreen
        ClothingItem.WATER_BOTTLE -> R.string.clothes_water
    }

@get:StringRes
val WeatherWarning.messageRes: Int
    get() = when (this) {
        WeatherWarning.EXTREME_COLD -> R.string.warning_cold
        WeatherWarning.EXTREME_HEAT -> R.string.warning_heat
        WeatherWarning.STORM -> R.string.warning_storm
        WeatherWarning.STRONG_WIND -> R.string.warning_wind
        WeatherWarning.ICE -> R.string.warning_ice
    }
