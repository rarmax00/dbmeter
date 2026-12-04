package com.example.dbmeter

import com.example.dbmeter.audio.ProfileConnectionType
import com.example.dbmeter.audio.ReferenceHeadphoneSpec
import com.example.dbmeter.audio.ReferenceSearch
import com.example.dbmeter.audio.SensitivityReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReferenceSearchTest {
    private fun spec(name: String, aliases: List<String> = emptyList()) = ReferenceHeadphoneSpec(
        name = name,
        connectionType = ProfileConnectionType.WIRED_3_5MM,
        sensitivityDb = 100f,
        sensitivityReference = SensitivityReference.PER_VOLT,
        impedanceOhms = 32f,
        source = "test",
        aliases = aliases
    )

    private val db = listOf(
        spec("AirPods Pro (2nd generation)", listOf("AirPods Pro 2")),
        spec("KZ EDX PRO"),
        spec("KZ EDX"),
        spec("7Hz Aero"),
        spec("Sennheiser HD 600")
    )

    private fun names(query: String) = ReferenceSearch.search(db, query).map { it.name }

    @Test
    fun blankQueryReturnsNothing() {
        assertTrue(names("").isEmpty())
        assertTrue(names("   ").isEmpty())
        assertTrue(names("()").isEmpty())
    }

    @Test
    fun wordOrderDoesNotMatter() {
        assertEquals("AirPods Pro (2nd generation)", names("pro airpods").first())
    }

    @Test
    fun smallTyposAreTolerated() {
        assertEquals("AirPods Pro (2nd generation)", names("airpds pro").first())
        assertEquals("Sennheiser HD 600", names("senheiser hd 600").first())
    }

    @Test
    fun aliasesAreSearchable() {
        assertEquals("AirPods Pro (2nd generation)", names("airpods pro 2").first())
    }

    @Test
    fun partialWordsMatch() {
        assertEquals("7Hz Aero", names("7hz").first())
        assertTrue(names("senn").contains("Sennheiser HD 600"))
    }

    @Test
    fun exactNameRanksFirst() {
        assertEquals(listOf("KZ EDX", "KZ EDX PRO"), names("kz edx"))
    }

    @Test
    fun everyQueryWordMustMatch() {
        assertEquals(listOf("KZ EDX PRO"), names("kz edx pro"))
        // схожа, але інша модель не пропонується
        assertTrue(names("airpods max").isEmpty())
    }

    @Test
    fun unknownModelReturnsNothing() {
        assertTrue(names("bose qc45").isEmpty())
    }

    @Test
    fun normalizeStripsPunctuationAndCase() {
        assertEquals("airpods pro 2nd generation", ReferenceSearch.normalize("AirPods Pro (2nd generation)"))
    }

    @Test
    fun editDistanceBasics() {
        assertEquals(0, ReferenceSearch.editDistance("abc", "abc"))
        assertEquals(3, ReferenceSearch.editDistance("kitten", "sitting"))
        assertEquals(4, ReferenceSearch.editDistance("", "abcd"))
    }
}