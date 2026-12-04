package com.example.dbmeter

import com.example.dbmeter.audio.OutputType
import com.example.dbmeter.audio.ProfileConnectionType
import com.example.dbmeter.audio.matchNamedProfile
import com.example.dbmeter.audio.matchProfileForOutput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProfileMatchingTest {
    private val airpods = testProfile(ProfileConnectionType.BLUETOOTH, name = "AirPods Pro 2", id = "bt-airpods")
    private val accentum = testProfile(ProfileConnectionType.BLUETOOTH, name = "Sennheiser Accentum", id = "bt-accentum")
    private val usb = testProfile(ProfileConnectionType.USB_C, name = "1MORE P10", id = "usb-p10")
    private val wired = testProfile(ProfileConnectionType.WIRED_3_5MM, name = "7Hz Aero", id = "wired-aero")
    private val all = listOf(airpods, accentum, usb, wired)

    @Test
    fun savedMappingWinsOverNameGuess() {
        val mapping = mapOf("AirPods Pro 2" to "bt-accentum")
        val result = matchNamedProfile(all, mapping, "AirPods Pro 2", ProfileConnectionType.BLUETOOTH)
        assertEquals("bt-accentum", result?.id)
    }

    @Test
    fun nameGuessIsCaseInsensitiveAndPartial() {
        val result = matchNamedProfile(all, emptyMap(), "sennheiser accentum wireless", ProfileConnectionType.BLUETOOTH)
        assertEquals("bt-accentum", result?.id)
    }

    @Test
    fun deviceNameShorterThanProfileNameStillMatches() {
        val result = matchNamedProfile(all, emptyMap(), "Accentum", ProfileConnectionType.BLUETOOTH)
        assertEquals("bt-accentum", result?.id)
    }

    @Test
    fun staleMappingFallsBackToNameGuess() {
        val mapping = mapOf("AirPods Pro 2" to "deleted-profile-id")
        val result = matchNamedProfile(all, mapping, "AirPods Pro 2", ProfileConnectionType.BLUETOOTH)
        assertEquals("bt-airpods", result?.id)
    }

    @Test
    fun connectionTypeMustMatchForNameGuess() {
        assertNull(matchNamedProfile(all, emptyMap(), "1MORE P10", ProfileConnectionType.BLUETOOTH))
    }

    @Test
    fun missingOrBlankDeviceNameMatchesNothing() {
        assertNull(matchNamedProfile(all, emptyMap(), null, ProfileConnectionType.BLUETOOTH))
        assertNull(matchNamedProfile(all, emptyMap(), "   ", ProfileConnectionType.BLUETOOTH))
    }

    @Test
    fun analogOutputUsesTheSelectedWiredProfile() {
        val chosen = matchProfileForOutput(OutputType.WIRED_ANALOG, all, emptyMap(), null, "wired-aero")
        assertEquals("wired-aero", chosen?.id)
        assertNull(matchProfileForOutput(OutputType.WIRED_ANALOG, all, emptyMap(), null, null))
    }

    @Test
    fun usbAndBluetoothOutputsMatchByDeviceName() {
        assertEquals("usb-p10", matchProfileForOutput(OutputType.WIRED_USB, all, emptyMap(), "1MORE P10", null)?.id)
        assertEquals("bt-airpods", matchProfileForOutput(OutputType.BLUETOOTH, all, emptyMap(), "AirPods Pro 2", null)?.id)
    }

    @Test
    fun speakerHasNoProfile() {
        assertNull(matchProfileForOutput(OutputType.SPEAKER, all, emptyMap(), "AirPods Pro 2", "wired-aero"))
    }
}