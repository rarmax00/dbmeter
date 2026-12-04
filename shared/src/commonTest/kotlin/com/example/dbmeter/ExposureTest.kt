package com.example.dbmeter

import com.example.dbmeter.audio.DailyExposure
import com.example.dbmeter.audio.migrated
import com.example.dbmeter.audio.withSample
import kotlin.test.Test
import kotlin.test.assertEquals

class ExposureTest {
    private fun accumulate(vararg parts: Pair<Float?, Double>): DailyExposure =
        parts.fold(DailyExposure()) { acc, (level, seconds) -> acc.withSample(level, seconds) }

    @Test
    fun emptyExposureHasZeroAverage() {
        assertEquals(0f, DailyExposure().averageDb)
    }

    @Test
    fun oneSecondAt80DbAddsOneDoseSecond() {
        val e = DailyExposure().withSample(80f, 1.0)
        assertNear(1.0, e.doseSeconds, 1e-9, "доза")
        assertNear(1.0, e.listeningSeconds, 1e-9, "час")
        assertNear(1.0, e.levelSeconds, 1e-9, "час із відомим рівнем")
        assertEquals(1, e.sampleCount)
        assertEquals(80f, e.peakDb)
    }

    @Test
    fun sampleWithoutLevelOnlyAddsListeningTime() {
        val e = DailyExposure().withSample(null, 2.5)
        assertNear(2.5, e.listeningSeconds, 1e-9)
        assertNear(0.0, e.doseSeconds, 1e-9)
        assertNear(0.0, e.levelSeconds, 1e-9)
        assertEquals(0, e.sampleCount)
    }

    @Test
    fun sampleDurationWeightsTheDose() {
        // 90 дБ дає вагу 10, тож 3 секунди = 30 еквівалентних секунд
        val e = DailyExposure().withSample(90f, 3.0)
        assertNear(30.0, e.doseSeconds, 1e-9)
    }

    @Test
    fun peakKeepsTheMaximum() {
        val e = accumulate(70f to 1.0, 90f to 1.0, 80f to 1.0)
        assertEquals(90f, e.peakDb)
    }

    @Test
    fun constantLevelAverageEqualsThatLevel() {
        val e = accumulate(85f to 100.0)
        assertNear(85f, e.averageDb, 0.01f)
    }

    @Test
    fun leqOfTwoMinutesTenDecibelsApart() {
        // 60 с на 80 дБ + 60 с на 70 дБ: 80 + 10·log10(0.55) ≈ 77.40 (а не 75 — це не просте середнє)
        val e = accumulate(80f to 60.0, 70f to 60.0)
        assertNear(77.40f, e.averageDb, 0.02f)
    }

    @Test
    fun leqForLoudThenMuchQuieterListening() {
        // 40 с на 80 дБ + 60 с на 40 дБ: енергетичне середнє ≈ 76 дБ, просте дало б 56
        val e = accumulate(80f to 40.0, 40f to 60.0)
        assertNear(76.02f, e.averageDb, 0.05f)
    }

    @Test
    fun oldDataWithoutLevelSecondsIsMigrated() {
        val old = DailyExposure(sumDb = 800f, sampleCount = 10, doseSeconds = 10.0)
        val migrated = old.migrated()
        assertNear(10.0, migrated.levelSeconds, 1e-9)
        assertNear(80f, migrated.averageDb, 0.01f)
    }

    @Test
    fun migrationDoesNotTouchNewData() {
        val fresh = DailyExposure().withSample(80f, 5.0)
        assertEquals(fresh, fresh.migrated())
    }
}