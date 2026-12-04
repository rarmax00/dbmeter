package com.example.dbmeter

import com.example.dbmeter.audio.ProfileConnectionType
import com.example.dbmeter.audio.ReferenceHeadphoneSpec
import com.example.dbmeter.audio.ReferenceMerge
import com.example.dbmeter.audio.SensitivityReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReferenceMergeTest {
    private fun spec(
        name: String = "Model A",
        type: ProfileConnectionType = ProfileConnectionType.WIRED_3_5MM,
        sensitivity: Float = 100f,
        impedance: Float = 32f,
        source: String = "test"
    ) = ReferenceHeadphoneSpec(
        name, type, sensitivity, SensitivityReference.PER_MILLIWATT, impedance, source
    )

    @Test
    fun validEntryPasses() {
        assertTrue(ReferenceMerge.isValid(spec()))
    }

    @Test
    fun invalidEntriesAreRejected() {
        assertFalse(ReferenceMerge.isValid(spec(name = " ")), "порожня назва")
        assertFalse(ReferenceMerge.isValid(spec(name = "x".repeat(81))), "задовга назва")
        assertFalse(ReferenceMerge.isValid(spec(sensitivity = 300f)), "чутливість поза межами")
        assertFalse(ReferenceMerge.isValid(spec(sensitivity = 10f)), "чутливість замала")
        assertFalse(ReferenceMerge.isValid(spec(sensitivity = Float.NaN)), "NaN")
        assertFalse(ReferenceMerge.isValid(spec(impedance = 0f)), "нульовий імпеданс")
        assertFalse(ReferenceMerge.isValid(spec(impedance = 5000f)), "завеликий імпеданс")
        assertFalse(ReferenceMerge.isValid(spec(source = "s".repeat(301))), "задовге джерело")
    }

    @Test
    fun downloadedOverridesBundledWithTheSameNameAndType() {
        val bundled = listOf(spec("Model A", sensitivity = 95f), spec("Model B"))
        val downloaded = listOf(spec("model a", sensitivity = 101f))
        val merged = ReferenceMerge.merge(bundled, downloaded)
        assertEquals(2, merged.size)
        assertEquals(101f, merged.first { it.name.equals("model a", ignoreCase = true) }.sensitivityDb)
    }

    @Test
    fun sameNameButDifferentTypeAreDifferentEntries() {
        val merged = ReferenceMerge.merge(
            listOf(spec("Model A", ProfileConnectionType.WIRED_3_5MM)),
            listOf(spec("Model A", ProfileConnectionType.USB_C))
        )
        assertEquals(2, merged.size)
    }

    @Test
    fun countNewCountsOnlyUnseenModels() {
        val before = listOf(spec("Model A"))
        val after = ReferenceMerge.merge(before, listOf(spec("Model A", sensitivity = 99f), spec("Model C")))
        assertEquals(1, ReferenceMerge.countNew(before, after))
    }
}