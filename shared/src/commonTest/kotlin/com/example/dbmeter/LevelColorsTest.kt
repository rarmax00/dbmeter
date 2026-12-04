package com.example.dbmeter

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LevelColorsTest {
    private fun maxChannelDelta(a: Color, b: Color): Float =
        maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    @Test
    fun levelColorChangesSmoothlyAcrossTheWholeScale() {
        var db = 30f
        while (db < 120f) {
            val delta = maxChannelDelta(levelColor(db), levelColor(db + 0.5f))
            assertTrue(delta < 0.06f, "різкий стрибок кольору на $db дБ: $delta")
            db += 0.5f
        }
    }

    @Test
    fun quietIsGreenAndLoudIsRed() {
        val quiet = levelColor(40f)
        val loud = levelColor(105f)
        assertTrue(quiet.green > quiet.red, "тихо — зелений")
        assertTrue(loud.red > loud.green, "гучно — червоний")
    }

    @Test
    fun levelColorIsClampedOutsideTheRange() {
        assertEquals(levelColor(40f), levelColor(0f))
        assertEquals(levelColor(110f), levelColor(200f))
    }

    @Test
    fun doseColorChangesSmoothlyFromGreenToRed() {
        var percent = 0.0
        while (percent < 105.0) {
            val delta = maxChannelDelta(doseGradientColor(percent), doseGradientColor(percent + 0.5))
            assertTrue(delta < 0.06f, "різкий стрибок кольору на $percent%: $delta")
            percent += 0.5
        }
        assertTrue(doseGradientColor(0.0).green > doseGradientColor(0.0).red)
        assertTrue(doseGradientColor(100.0).red > doseGradientColor(100.0).green)
    }
}