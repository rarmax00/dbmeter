package com.example.dbmeter

import com.example.dbmeter.audio.DbEstimator
import com.example.dbmeter.audio.ProfileConnectionType
import com.example.dbmeter.audio.SensitivityReference
import kotlin.test.Test
import kotlin.test.assertEquals

class DbEstimatorTest {
    @Test
    fun maxVolumeWithEn50332TestSignalGivesRegulatoryCeiling() {
        // Тестовий сигнал EN 50332 має RMS −10 дБFS; на максимальній гучності — 100 дБ(A)
        assertNear(100f, DbEstimator.estimateDb(0f, null, -10f), 0.001f)
    }

    @Test
    fun louderSignalRaisesLevelOneToOne() {
        assertNear(103f, DbEstimator.estimateDb(0f, null, -7f), 0.001f)
        assertNear(80f, DbEstimator.estimateDb(0f, null, -30f), 0.001f)
    }

    @Test
    fun attenuationLowersLevelOneToOne() {
        assertNear(82f, DbEstimator.estimateDb(-18f, null, -10f), 0.001f)
    }

    @Test
    fun noLiveSignalAssumesTheStandardTestSignal() {
        assertEquals(
            DbEstimator.estimateDb(-12f, null, -10f),
            DbEstimator.estimateDb(-12f, null, null)
        )
    }

    @Test
    fun referenceHeadphoneMatchesTheCeiling() {
        val reference = testProfile(sensitivity = 116.5f, reference = SensitivityReference.PER_VOLT)
        assertNear(100f, DbEstimator.estimateDb(0f, reference, -10f), 0.001f)
    }

    @Test
    fun moreSensitiveHeadphoneIsLouderByTheSameAmount() {
        val loud = testProfile(sensitivity = 126.5f, reference = SensitivityReference.PER_VOLT)
        val quiet = testProfile(sensitivity = 106.5f, reference = SensitivityReference.PER_VOLT)
        assertNear(110f, DbEstimator.estimateDb(0f, loud, -10f), 0.001f, "+10 дБ")
        assertNear(90f, DbEstimator.estimateDb(0f, quiet, -10f), 0.001f, "-10 дБ")
    }

    @Test
    fun phoneIsAVoltageSourceSoDbPerVoltIgnoresImpedance() {
        val low = testProfile(sensitivity = 120f, reference = SensitivityReference.PER_VOLT, impedance = 16f)
        val high = testProfile(sensitivity = 120f, reference = SensitivityReference.PER_VOLT, impedance = 300f)
        assertEquals(
            DbEstimator.estimateDb(0f, low, -10f),
            DbEstimator.estimateDb(0f, high, -10f)
        )
        assertNear(103.5f, DbEstimator.estimateDb(0f, low, -10f), 0.001f)
    }

    @Test
    fun milliwattSpecDependsOnImpedanceThroughVoltageConversion() {
        val at32 = testProfile(sensitivity = 100f, reference = SensitivityReference.PER_MILLIWATT, impedance = 32f)
        val at300 = testProfile(sensitivity = 100f, reference = SensitivityReference.PER_MILLIWATT, impedance = 300f)
        assertNear(98.4485f, DbEstimator.estimateDb(0f, at32, -10f), 0.01f, "32 Ом")
        assertNear(88.7288f, DbEstimator.estimateDb(0f, at300, -10f), 0.01f, "300 Ом")
    }

    @Test
    fun bluetoothProfileDoesNotApplyDriverSpecs() {
        val bluetooth = testProfile(
            connection = ProfileConnectionType.BLUETOOTH,
            sensitivity = 140f,
            reference = SensitivityReference.PER_VOLT
        )
        assertEquals(
            DbEstimator.estimateDb(-20f, null, -10f),
            DbEstimator.estimateDb(-20f, bluetooth, -10f)
        )
    }

    @Test
    fun sensitivityOffsetIsClamped() {
        val extremeHigh = testProfile(sensitivity = 200f, reference = SensitivityReference.PER_VOLT)
        val extremeLow = testProfile(sensitivity = 50f, reference = SensitivityReference.PER_VOLT)
        assertNear(120f, DbEstimator.estimateDb(0f, extremeHigh, -10f), 0.001f, "стеля +20")
        assertNear(80f, DbEstimator.estimateDb(0f, extremeLow, -10f), 0.001f, "підлога -20")
    }

    @Test
    fun attenuationIsClampedAtMinus60() {
        assertEquals(
            DbEstimator.estimateDb(-60f, null, -10f),
            DbEstimator.estimateDb(-100f, null, -10f)
        )
    }

    @Test
    fun signalAdjustmentIsClamped() {
        assertNear(110f, DbEstimator.estimateDb(0f, null, 5f), 0.001f, "верхня межа +10")
        assertNear(60f, DbEstimator.estimateDb(0f, null, -96f), 0.001f, "нижня межа -40")
    }

    @Test
    fun levelNeverGoesNegative() {
        val quiet = testProfile(sensitivity = 50f, reference = SensitivityReference.PER_VOLT)
        assertEquals(0f, DbEstimator.estimateDb(-60f, quiet, -96f))
    }
    @Test
    fun outputLevelProfileReplacesTheCeiling() {
        val usb = testProfile(
            connection = ProfileConnectionType.USB_C,
            sensitivity = 94f,
            reference = SensitivityReference.MAX_OUTPUT_SPL
        )
        assertNear(94f, DbEstimator.estimateDb(0f, usb, -10f), 0.001f)
        assertNear(76f, DbEstimator.estimateDb(-18f, usb, -10f), 0.001f)
    }

    @Test
    fun outputLevelProfileIgnoresImpedance() {
        val a = testProfile(ProfileConnectionType.USB_C, 94f, SensitivityReference.MAX_OUTPUT_SPL, 16f)
        val b = testProfile(ProfileConnectionType.USB_C, 94f, SensitivityReference.MAX_OUTPUT_SPL, 300f)
        assertEquals(DbEstimator.estimateDb(-6f, a, -10f), DbEstimator.estimateDb(-6f, b, -10f))
    }
}