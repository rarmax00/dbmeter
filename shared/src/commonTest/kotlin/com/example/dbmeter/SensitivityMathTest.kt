package com.example.dbmeter

import com.example.dbmeter.audio.SensitivityMath
import com.example.dbmeter.audio.SensitivityReference
import kotlin.math.log10
import kotlin.test.Test

class SensitivityMathTest {
    @Test
    fun dbPerVoltStaysUnchanged() {
        val p = testProfile(sensitivity = 120f, reference = SensitivityReference.PER_VOLT, impedance = 32f)
        assertNear(120f, SensitivityMath.toDbSplPerVolt(p), 1e-4f)
    }

    @Test
    fun milliwattToVoltAt32Ohm() {
        // 10·log10(1000/32) = 14.9485 дБ
        val p = testProfile(sensitivity = 100f, reference = SensitivityReference.PER_MILLIWATT, impedance = 32f)
        assertNear(114.9485f, SensitivityMath.toDbSplPerVolt(p), 0.01f)
    }

    @Test
    fun milliwattToVoltAt16And300Ohm() {
        val p16 = testProfile(sensitivity = 100f, reference = SensitivityReference.PER_MILLIWATT, impedance = 16f)
        val p300 = testProfile(sensitivity = 100f, reference = SensitivityReference.PER_MILLIWATT, impedance = 300f)
        assertNear(117.9588f, SensitivityMath.toDbSplPerVolt(p16), 0.01f, "16 Ом")
        assertNear(105.2288f, SensitivityMath.toDbSplPerVolt(p300), 0.01f, "300 Ом")
    }

    @Test
    fun voltAndMilliwattConversionsAreInverse() {
        val volt = testProfile(sensitivity = 120f, reference = SensitivityReference.PER_VOLT, impedance = 32f)
        val mw = SensitivityMath.toDbSplAt1mW(volt)
        assertNear(105.0515f, mw, 0.01f, "120 дБ/В на 32 Ом у дБ/мВт")

        val back = testProfile(sensitivity = mw, reference = SensitivityReference.PER_MILLIWATT, impedance = 32f)
        assertNear(120f, SensitivityMath.toDbSplPerVolt(back), 0.001f, "зворотне перетворення")
    }

    @Test
    fun en50332ReferenceSensitivityGivesCeilingAt150Millivolt() {
        // EN 50332-2: програвач віддає не більше 150 мВ, тож 116.5 дБ/В → 100 дБ(A)
        val spl = 116.5 + 20.0 * log10(0.150)
        assertNear(100.0, spl, 0.05, "116.5 дБ/В при 150 мВ")
    }
}