package com.sharjeel.newsapp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

/**
 * Unit tests for CountryUtils.
 * Tests country code lookups and mappings.
 */
@RunWith(JUnit4::class)
class CountryUtilsTest {
    @Test
    fun testAllCountries_isNotEmpty() {
        assertTrue(CountryUtils.allCountries.isNotEmpty())
    }
    @Test
    fun testAllCountries_hasExpectedSize() {
        // There are 195 countries in the list
        assertEquals(195, CountryUtils.allCountries.size)
    }
    @Test
    fun testCountryData_nameAndFlagNotNull() {
        CountryUtils.allCountries.forEach { country ->
            assertNotNull(country.name)
            assertNotNull(country.flag)
            assertTrue(country.name.isNotEmpty())
            assertTrue(country.flag.isNotEmpty())
        }
    }
    @Test
    fun testContainsKnownCountries() {
        val countryNames = CountryUtils.allCountries.map { it.name }.toSet()
        assertTrue(countryNames.contains("United States"))
        assertTrue(countryNames.contains("United Kingdom"))
        assertTrue(countryNames.contains("India"))
        assertTrue(countryNames.contains("Pakistan"))
    }
    @Test
    fun testCountryFlagsAreUnique() {
        val flags = CountryUtils.allCountries.map { it.flag }.toSet()
        assertEquals(CountryUtils.allCountries.size, flags.size)
    }
    @Test
    fun testAllCountryNamesAreUnique() {
        val names = CountryUtils.allCountries.map { it.name }.toSet()
        assertEquals(CountryUtils.allCountries.size, names.size)
    }
}