package com.example.bubble

import android.content.Context
import android.content.SharedPreferences

object BubblePrefs {
    const val NAME = "BubblePrefs"
    const val APP_BACKGROUND = "app_bg_color"

    const val BUBBLE_RED = "bubble_red"
    const val BUBBLE_GREEN = "bubble_green"
    const val BUBBLE_BLUE = "bubble_blue"
    const val BUBBLE_ALPHA = "bubble_alpha"
    const val BUBBLE_CONTRAST = "bubble_contrast"
    const val BUBBLE_SHARPNESS = "bubble_sharpness"
    const val BUBBLE_BLUR = "bubble_blur"
    const val BUBBLE_SATURATION = "bubble_saturation"
    const val BUBBLE_BRIGHTNESS = "bubble_brightness"
    const val BUBBLE_SIZE = "bubble_size"

    const val DEFAULT_RED = 37
    const val DEFAULT_GREEN = 211
    const val DEFAULT_BLUE = 102
    const val DEFAULT_ALPHA = 100
    const val DEFAULT_CONTRAST = 100
    const val DEFAULT_SHARPNESS = 0
    const val DEFAULT_BLUR = 0
    const val DEFAULT_SATURATION = 100
    const val DEFAULT_BRIGHTNESS = 100
    const val DEFAULT_SIZE = 56

    val BUBBLE_KEYS = setOf(
        BUBBLE_RED,
        BUBBLE_GREEN,
        BUBBLE_BLUE,
        BUBBLE_ALPHA,
        BUBBLE_CONTRAST,
        BUBBLE_SHARPNESS,
        BUBBLE_BLUR,
        BUBBLE_SATURATION,
        BUBBLE_BRIGHTNESS,
        BUBBLE_SIZE
    )

    fun get(context: Context): SharedPreferences =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
}
