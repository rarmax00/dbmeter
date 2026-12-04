package com.example.dbmeter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GaugeMathTest {
    @Test
    fun scaleEndpointsAndMiddle() {
        assertEquals(0f, GaugeMath.fraction(0f))
        assertEquals(1f, GaugeMath.fraction(120f))
        assertNear(0.5f, GaugeMath.fraction(60f), 1e-6f)
    }

    @Test
    fun outOfRangeLevelsAreClamped() {
        assertEquals(0f, GaugeMath.fraction(-10f))
        assertEquals(1f, GaugeMath.fraction(150f))
    }

    @Test
    fun lowLevelsAreNotLostOnTheScale() {
        // Раніше шкала починалась із 30 дБ, і все нижче давало нуль
        assertTrue(GaugeMath.fraction(20f) > 0.15f, "20 дБ має займати помітну частину шкали")
        assertTrue(GaugeMath.fraction(5f) > 0f, "5 дБ не нуль")
        assertNear(1f / 3f, GaugeMath.fraction(40f), 1e-6f, "40 дБ — третина кільця")
    }

    @Test
    fun scaleIsMonotonic() {
        var previous = GaugeMath.fraction(0f)
        for (db in 1..120) {
            val current = GaugeMath.fraction(db.toFloat())
            assertTrue(current >= previous, "шкала не спадає (на $db дБ)")
            previous = current
        }
    }

    @Test
    fun minimumVisibleSweepIsASmallPositiveDot() {
        // товщина 20, радіус 100: (2/100) рад ≈ 1.1459°
        assertNear(1.1459f, GaugeMath.minVisibleSweepDegrees(20f, 100f), 0.001f)
        assertEquals(0f, GaugeMath.minVisibleSweepDegrees(20f, 0f))
    }

    @Test
    fun drawnSweepNeverDropsBelowTheVisibleMinimum() {
        val min = GaugeMath.minVisibleSweepDegrees(20f, 100f)
        assertNear(min, GaugeMath.visibleSweepDegrees(0f, 270f, 20f, 100f), 1e-6f, "нульовий рівень")
        assertNear(min, GaugeMath.visibleSweepDegrees(0.0001f, 270f, 20f, 100f), 1e-6f, "майже нульовий")
        assertNear(135f, GaugeMath.visibleSweepDegrees(0.5f, 270f, 20f, 100f), 1e-4f, "середина шкали")
    }
}