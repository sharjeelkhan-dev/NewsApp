package com.sharjeel.newsapp.data.repository

import com.sharjeel.newsapp.domain.model.Article
import com.sharjeel.newsapp.domain.model.NewsSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

/**
 * Simple unit tests for NewsRepository functionality.
 * These tests verify the core logic without external dependencies.
 */
@RunWith(JUnit4::class)
class NewsRepositoryTest {
    @Test
    fun testArticleModel() {
        // Test that the Article data class works correctly
        val article = Article(
            title = "Test Title",
            description = "Test Description",
            content = "Test Content",
            url = "https://example.com",
            urlToImage = "https://example.com/image.jpg",
            publishedAt = "2024-01-15T10:30:00Z",
            author = "Test Author",
            sourceName = "Test Source",
            sourceId = "test-source"
        )
        assertEquals("Test Title", article.title)
        assertEquals("Test Description", article.description)
        assertEquals("Test Content", article.content)
        assertEquals("https://example.com", article.url)
        assertEquals("https://example.com/image.jpg", article.urlToImage)
        assertEquals("2024-01-15T10:30:00Z", article.publishedAt)
        assertEquals("Test Author", article.author)
        assertEquals("Test Source", article.sourceName)
        assertEquals("test-source", article.sourceId)
    }
    @Test
    fun testNewsSourceModel() {
        // Test that the NewsSource data class works correctly
        val source = NewsSource(
            id = "test-id",
            name = "Test Source",
            description = "Test description",
            category = "General",
            url = "https://example.com",
            isFollowed = false
        )
        assertEquals("test-id", source.id)
        assertEquals("Test Source", source.name)
        assertEquals("Test description", source.description)
        assertEquals("General", source.category)
        assertEquals("https://example.com", source.url)
        assertFalse(source.isFollowed)
    }
}