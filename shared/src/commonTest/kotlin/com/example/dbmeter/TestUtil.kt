package com.example.dbmeter

import com.example.dbmeter.audio.HeadphoneProfile
import com.example.dbmeter.audio.ProfileConnectionType
import com.example.dbmeter.audio.SensitivityReference
import kotlin.math.abs
import kotlin.test.assertTrue

internal fun assertNear(expected: Double, actual: Double, tolerance: Double, label: String = "") {
    assertTrue(
        abs(expected - actual) <= tolerance,
        "$label: очікувалось ≈$expected (±$tolerance), отримано $actual"
    )
}

internal fun assertNear(expected: Float, actual: Float, tolerance: Float, label: String = "") {
    assertNear(expected.toDouble(), actual.toDouble(), tolerance.toDouble(), label)
}

internal fun testProfile(
    connection: ProfileConnectionType = ProfileConnectionType.WIRED_3_5MM,
    sensitivity: Float = 116.5f,
    reference: SensitivityReference = SensitivityReference.PER_VOLT,
    impedance: Float = 32f,
    name: String = "Test",
    id: String = name
): HeadphoneProfile = HeadphoneProfile(
    id = id,
    name = name,
    connectionType = connection,
    sensitivityDb = sensitivity,
    sensitivityReference = reference,
    impedanceOhms = impedance
)