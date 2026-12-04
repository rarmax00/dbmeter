package com.example.dbmeter

import com.example.dbmeter.audio.SafeListening
import kotlin.test.Test
import kotlin.test.assertTrue

class SafeListeningTest {
    private fun hoursToFullAllowance(levelDb: Float): Double =
        SafeListening.WEEKLY_ALLOWANCE_SECONDS / SafeListening.doseWeightPerSecond(levelDb) / 3600.0

    @Test
    fun referenceLevelHasUnitWeight() {
        assertNear(1.0, SafeListening.doseWeightPerSecond(80f), 1e-9, "вага 80 дБ")
    }

    @Test
    fun adultAllowanceIs40HoursAt80Db() {
        assertNear(40.0, hoursToFullAllowance(80f), 1e-6, "80 дБ")
    }

    @Test
    fun whoTableEveryThreeDecibelsHalvesTheTime() {
        // Таблиця ВООЗ/МСЕ (H.870): 83 дБ — 20 год, 86 — 10 год, 89 — 5 год, 92 — 2.5 год
        assertNear(20.0, hoursToFullAllowance(83f), 0.2, "83 дБ")
        assertNear(10.0, hoursToFullAllowance(86f), 0.15, "86 дБ")
        assertNear(5.0, hoursToFullAllowance(89f), 0.1, "89 дБ")
        assertNear(2.5, hoursToFullAllowance(92f), 0.05, "92 дБ")
    }

    @Test
    fun whoTableHighLevelsInMinutes() {
        // ВООЗ: 98 дБ — близько 38 хвилин; 100 дБ — близько 24 хвилин
        assertNear(38.0, hoursToFullAllowance(98f) * 60.0, 0.5, "98 дБ, хв")
        assertNear(24.0, hoursToFullAllowance(100f) * 60.0, 0.01, "100 дБ, хв")
    }

    @Test
    fun percentOfWeeklyAllowance() {
        assertNear(100.0, SafeListening.percentOfWeekly(SafeListening.WEEKLY_ALLOWANCE_SECONDS), 1e-9)
        assertNear(50.0, SafeListening.percentOfWeekly(SafeListening.WEEKLY_ALLOWANCE_SECONDS / 2), 1e-9)
        assertNear(0.0, SafeListening.percentOfWeekly(0.0), 1e-9)
    }

    @Test
    fun fortyHoursAt80DbIsExactlyOneHundredPercent() {
        val doseSeconds = 40.0 * 3600.0 * SafeListening.doseWeightPerSecond(80f)
        assertNear(100.0, SafeListening.percentOfWeekly(doseSeconds), 1e-6)
    }

    @Test
    fun twentyFourMinutesAt100DbIsOneHundredPercent() {
        val doseSeconds = 24.0 * 60.0 * SafeListening.doseWeightPerSecond(100f)
        assertNear(100.0, SafeListening.percentOfWeekly(doseSeconds), 0.01)
    }

    @Test
    fun louderLevelAlwaysMeansMoreDose() {
        var previous = SafeListening.doseWeightPerSecond(0f)
        for (db in 1..130) {
            val current = SafeListening.doseWeightPerSecond(db.toFloat())
            assertTrue(current > previous, "вага має зростати з рівнем (на $db дБ)")
            previous = current
        }
    }
}