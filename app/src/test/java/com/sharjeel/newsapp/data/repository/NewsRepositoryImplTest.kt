package com.sharjeel.newsapp.data.repository

import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.sharjeel.newsapp.data.remote.CurrentsApi
import com.sharjeel.newsapp.domain.model.Article
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.ArgumentMatchers.anyMap
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mock
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.doReturn
import org.mockito.Mockito.framework
import org.mockito.Mockito.lenient
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.`when`
import org.mockito.Mockito.withSettings
import org.mockito.MockitoAnnotations

class NewsRepositoryImplTest {

    @Mock
    private lateinit var currentsApi: CurrentsApi

    @Mock
    private lateinit var firestore: FirebaseFirestore

    @Mock
    private lateinit var auth: FirebaseAuth

    @Mock
    private lateinit var generativeModel: GenerativeModel

    @Mock
    private lateinit var usersCollection: CollectionReference

    @Mock
    private lateinit var sourcesCollection: CollectionReference

    @Mock
    private lateinit var reportsCollection: CollectionReference

    @Mock
    private lateinit var userDoc: DocumentReference

    @Mock
    private lateinit var sourceDoc: DocumentReference

    @Mock
    private lateinit var bookmarksCollection: CollectionReference

    @Mock
    private lateinit var bookmarkDoc: DocumentReference

    private lateinit var mocksCloseable: AutoCloseable
    private lateinit var repository: NewsRepositoryImpl

    @Before
    fun setUp() {
        mocksCloseable = MockitoAnnotations.openMocks(this)

        lenient().`when`(firestore.collection("users")).thenReturn(usersCollection)
        lenient().`when`(firestore.collection("sources")).thenReturn(sourcesCollection)
        lenient().`when`(firestore.collection("reports")).thenReturn(reportsCollection)
        lenient().`when`(usersCollection.document(anyString())).thenReturn(userDoc)
        lenient().`when`(sourcesCollection.document(anyString())).thenReturn(sourceDoc)
        lenient().`when`(userDoc.collection("bookmarks")).thenReturn(bookmarksCollection)
        lenient().`when`(bookmarksCollection.document(anyString())).thenReturn(bookmarkDoc)

        repository = NewsRepositoryImpl(
            currentsApi = currentsApi,
            firestore = firestore,
            auth = auth,
            generativeModel = generativeModel
        )
    }

    @After
    fun tearDown() {
        try {
            mocksCloseable.close()
        } catch (_: Throwable) {
        }
        try {
            framework().clearInlineMocks()
        } catch (_: Throwable) {
        }
    }

    private fun stubLoggedInUser(uid: String = "test-user-123") {
        val user = mock(FirebaseUser::class.java)
        `when`(user.uid).thenReturn(uid)
        `when`(auth.currentUser).thenReturn(user)
    }

    private fun anyValue(): Any {
        return ArgumentMatchers.any() ?: ""
    }

    @Test
    fun getAllSources_returnsDefaultSources() = runTest {
        val result = repository.getAllSources()

        assertTrue(result.isSuccess)
        val sources = result.getOrThrow()
        assertEquals(4, sources.size)
        assertTrue(sources.any { it.id == "bbc-news" })
        assertTrue(sources.any { it.id == "cnn" })
        assertTrue(sources.any { it.id == "reuters" })
        assertTrue(sources.any { it.id == "techcrunch" })
    }

    @Test
    fun getMockArticles_returnsDefaultMockArticle() {
        val articles = repository.getMockArticles()

        assertEquals(1, articles.size)
        assertEquals(
            "Global Tech Innovation Summit: The Future of AI and Robotics",
            articles.first().title
        )
    }

    @Test
    fun getDefaultSources_returnsFourSources() {
        val sources = repository.getDefaultSources()
        assertEquals(4, sources.size)
    }

    @Test
    fun followSource_failsWhenUserNotLoggedIn() = runTest {
        `when`(auth.currentUser).thenReturn(null)
        val result = repository.followSource("bbc-news")
        assertTrue(result.isFailure)
    }

    @Test
    fun unfollowSource_failsWhenUserNotLoggedIn() = runTest {
        `when`(auth.currentUser).thenReturn(null)
        val result = repository.unfollowSource("bbc-news")
        assertTrue(result.isFailure)
    }

    @Test
    fun followSource_fallbackHandlesFirestoreFailureInJvm() = runTest {
        stubLoggedInUser()
        mockStatic(FieldValue::class.java, withSettings().lenient()).use { fieldValueMock ->
            val fieldValue = mock(FieldValue::class.java)
            fieldValueMock.`when`<FieldValue> { FieldValue.arrayUnion(ArgumentMatchers.any()) }
                .thenReturn(fieldValue)
            fieldValueMock.`when`<FieldValue> { FieldValue.increment(anyLong()) }
                .thenReturn(fieldValue)

            doReturn(Tasks.forException<Void>(RuntimeException("FieldValue unavailable on JVM")))
                .`when`(userDoc)
                .update(anyString(), ArgumentMatchers.any())

            val result = repository.followSource("bbc-news")
            assertTrue(result.isFailure)
        }
    }

    @Test
    fun unfollowSource_fallbackHandlesFirestoreFailureInJvm() = runTest {
        stubLoggedInUser()
        mockStatic(FieldValue::class.java, withSettings().lenient()).use { fieldValueMock ->
            val fieldValue = mock(FieldValue::class.java)
            fieldValueMock.`when`<FieldValue> { FieldValue.arrayRemove(ArgumentMatchers.any()) }
                .thenReturn(fieldValue)
            fieldValueMock.`when`<FieldValue> { FieldValue.increment(anyLong()) }
                .thenReturn(fieldValue)

            doReturn(Tasks.forException<Void>(RuntimeException("FieldValue unavailable on JVM")))
                .`when`(userDoc)
                .update(anyString(), ArgumentMatchers.any())

            val result = repository.unfollowSource("bbc-news")
            assertTrue(result.isFailure)
        }
    }

    @Test
    fun bookmarkArticle_succeeds() = runTest {
        stubLoggedInUser()
        `when`(bookmarkDoc.set(ArgumentMatchers.any(Article::class.java)))
            .thenReturn(Tasks.forResult(null))

        val article = Article(
            title = "Test Article",
            description = "Test Description",
            content = "Test Content",
            url = "https://example.com/article",
            urlToImage = "https://example.com/image.jpg",
            publishedAt = "2024-01-15T10:30:00Z",
            author = "Test Author",
            sourceName = "Test Source",
            sourceId = "test-source"
        )

        val result = repository.bookmarkArticle(article)
        assertTrue(result.isSuccess)
    }

    @Test
    fun removeBookmark_succeeds() = runTest {
        stubLoggedInUser()
        `when`(bookmarkDoc.delete()).thenReturn(Tasks.forResult(null))

        val result = repository.removeBookmark("https://example.com/article")
        assertTrue(result.isSuccess)
    }

    @Test
    fun isArticleBookmarked_returnsFalseWhenNoUser() = runTest {
        `when`(auth.currentUser).thenReturn(null)
        assertFalse(repository.isArticleBookmarked("https://example.com/article"))
    }

    @Test
    fun isArticleBookmarked_returnsTrueWhenDocExists() = runTest {
        stubLoggedInUser()
        val snapshot = mock(DocumentSnapshot::class.java)
        `when`(snapshot.exists()).thenReturn(true)
        `when`(bookmarkDoc.get()).thenReturn(Tasks.forResult(snapshot))

        assertTrue(repository.isArticleBookmarked("https://example.com/article"))
    }

    @Test
    fun hideArticle_handlesFirestoreFailureInJvm() = runTest {
        stubLoggedInUser()
        mockStatic(FieldValue::class.java, withSettings().lenient()).use { fieldValueMock ->
            fieldValueMock.`when`<FieldValue> { FieldValue.arrayUnion(anyValue()) }
                .thenReturn(mock(FieldValue::class.java))

            doReturn(Tasks.forException<Void>(RuntimeException("FieldValue unavailable on JVM")))
                .`when`(userDoc)
                .update(anyString(), ArgumentMatchers.any())

            val result = repository.hideArticle("https://example.com/article")
            assertTrue(result.isFailure)
        }
    }

    @Test
    fun blockSource_handlesFirestoreFailureInJvm() = runTest {
        stubLoggedInUser()
        mockStatic(FieldValue::class.java, withSettings().lenient()).use { fieldValueMock ->
            fieldValueMock.`when`<FieldValue> { FieldValue.arrayUnion(anyValue()) }
                .thenReturn(mock(FieldValue::class.java))

            doReturn(Tasks.forException<Void>(RuntimeException("FieldValue unavailable on JVM")))
                .`when`(userDoc)
                .update(anyString(), ArgumentMatchers.any())

            val result = repository.blockSource("bbc-news")
            assertTrue(result.isFailure)
        }
    }

    @Test
    fun reportArticle_succeeds() = runTest {
        stubLoggedInUser()
        mockStatic(FieldValue::class.java, withSettings().lenient()).use { fieldValueMock ->
            fieldValueMock.`when`<FieldValue> { FieldValue.serverTimestamp() }
                .thenReturn(mock(FieldValue::class.java))

            `when`(reportsCollection.add(anyMap<String, Any>()))
                .thenReturn(Tasks.forResult(mock(DocumentReference::class.java)))

            val result = repository.reportArticle("https://example.com/article", "Spam")
            assertTrue(result.isSuccess)
        }
    }

    @Test
    fun flowGetters_returnFlowWhenLoggedOut() {
        lenient().`when`(auth.currentUser).thenReturn(null)

        val followed: Flow<List<String>> = repository.getFollowedSources()
        val bookmarked: Flow<List<Article>> = repository.getBookmarkedArticles()
        val hidden: Flow<List<String>> = repository.getHiddenArticles()
        val blocked: Flow<List<String>> = repository.getBlockedSources()

        assertNotNull(followed)
        assertNotNull(bookmarked)
        assertNotNull(hidden)
        assertNotNull(blocked)
    }

    @Test
    fun summarizeArticle_returnsFailureOnError() = runTest {
        doAnswer { throw RuntimeException("AI error") }
            .`when`(generativeModel)
            .generateContent(anyString())

        val result = repository.summarizeArticle("Article text")
        assertTrue(result.isFailure)
    }

    @Test
    fun translateArticle_returnsFailureOnError() = runTest {
        doAnswer { throw RuntimeException("AI error") }
            .`when`(generativeModel)
            .generateContent(anyString())

        val result = repository.translateArticle("Article text", "Urdu")
        assertTrue(result.isFailure)
    }

    @Test
    fun analyzeSentiment_returnsFailureOnError() = runTest {
        doAnswer { throw RuntimeException("AI error") }
            .`when`(generativeModel)
            .generateContent(anyString())

        val result = repository.analyzeSentiment("Article text")
        assertTrue(result.isFailure)
    }

    @Test
    fun enhanceHeadline_returnsFailureOnError() = runTest {
        doAnswer { throw RuntimeException("AI error") }
            .`when`(generativeModel)
            .generateContent(anyString())

        val result = repository.enhanceHeadline("Original headline")
        assertTrue(result.isFailure)
    }

    @Test
    fun summarizeArticle_returnsSuccessWhenResponseMocked() = runTest {
        val response = mock(GenerateContentResponse::class.java)
        `when`(response.text).thenReturn("• Point 1\n• Point 2\n• Point 3")
        `when`(generativeModel.generateContent(anyString())).thenReturn(response)

        val result = repository.summarizeArticle("Article text")
        assertTrue(result.isSuccess)
        assertEquals("• Point 1\n• Point 2\n• Point 3", result.getOrNull())
    }

    @Test
    fun getTopHeadlines_fallsBackToMockOnApiError() = runTest {
        mockStatic(Log::class.java, withSettings().lenient()).use {
            doAnswer { throw RuntimeException("Network down") }
                .`when`(currentsApi)
                .getLatestNews(anyString(), anyString())

            val result = repository.getTopHeadlines(null)
            assertTrue(result.isSuccess)
            assertEquals(1, result.getOrThrow().size)
        }
    }

    @Test
    fun getNewsBySource_returnsFailureOnApiError() = runTest {
        doAnswer { throw RuntimeException("Network down") }
            .`when`(currentsApi)
            .searchNews(anyString(), anyString(), anyString())

        val result = repository.getNewsBySource("bbc-news")
        assertTrue(result.isFailure)
    }
}