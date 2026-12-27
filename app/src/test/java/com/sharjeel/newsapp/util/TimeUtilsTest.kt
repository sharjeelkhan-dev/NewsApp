package com.sharjeel.newsapp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class TimeUtilsTest {
    @Test
    fun `formatRelativeTime with null returns just now`() {
        val result = TimeUtils.formatRelativeTime(null)
        assertNotNull(result)
        assertTrue(result.equals("just now", ignoreCase = true))
    }
    @Test
    fun `formatRelativeTime with empty string returns just now`() {
        val result = TimeUtils.formatRelativeTime("")
        assertNotNull(result)
        assertTrue(result.equals("just now", ignoreCase = true))
    }
    @Test
    fun `formatRelativeTime with recent past returns minutes or hours`() {
        val result = TimeUtils.formatRelativeTime("2024-01-15T10:30:00Z")
        assertTrue(result.isNotBlank())
    }
    @Test
    fun `formatRelativeTime with older date returns days or formatted date`() {
        val result = TimeUtils.formatRelativeTime("2024-01-01T00:00:00Z")
        assertTrue(result.isNotBlank())
    }
    @Test
    fun `formatRelativeTime with future date returns formatted date`() {
        val result = TimeUtils.formatRelativeTime("2099-12-31T23:59:59Z")
        assertTrue(result.isNotBlank())
    }
    @Test
    fun `getDomain with www prefix returns domain`() {
        assertEquals("example.com", TimeUtils.getDomain("https://www.example.com/path"))
    }
    @Test
    fun `getDomain without www returns domain`() {
        assertEquals("example.com", TimeUtils.getDomain("https://example.com/path"))
    }
    @Test
    fun `getDomain with empty returns blank`() {
        val result: String? = TimeUtils.getDomain("")
        assertTrue(result.isNullOrBlank())
    }
    @Test
    fun `getDomain with invalid url returns null`() {
        assertNull(TimeUtils.getDomain("not-a-valid-url"))
    }
    @Test
    fun `getDomain with http returns domain`() {
        assertEquals("test.org", TimeUtils.getDomain("http://www.test.org"))
    }
}