package com.example.dbmeter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UrlEncodingTest {
    @Test
    fun safeCharactersStayAsIs() {
        assertEquals("AZaz09-_.~", UrlEncoding.encode("AZaz09-_.~"))
    }

    @Test
    fun spacesAndSpecialCharactersAreEscaped() {
        assertEquals("Sony%20MDR-EX15AP", UrlEncoding.encode("Sony MDR-EX15AP"))
        assertEquals("a%26b%3Dc%23d", UrlEncoding.encode("a&b=c#d"))
    }

    @Test
    fun cyrillicIsEncodedAsUtf8() {
        assertEquals("%D0%9F%D1%80%D0%B8%D0%B2%D1%96%D1%82", UrlEncoding.encode("Привіт"))
    }

    @Test
    fun suggestUrlCarriesTemplateTitleAndModel() {
        val url = ProjectLinks.suggestHeadphoneUrl("  Sony MDR-EX15AP  ")
        assertTrue(url.startsWith(ProjectLinks.REPO + "/issues/new?template=add-headphone.yml"))
        assertTrue(url.contains("&title=Add%3A%20Sony%20MDR-EX15AP"))
        assertTrue(url.endsWith("&model=Sony%20MDR-EX15AP"))
    }

    @Test
    fun veryLongModelNamesAreTruncated() {
        val url = ProjectLinks.suggestHeadphoneUrl("x".repeat(500))
        assertTrue(url.length < 300)
    }
}