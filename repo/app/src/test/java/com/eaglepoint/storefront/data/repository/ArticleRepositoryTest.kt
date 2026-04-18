package com.eaglepoint.storefront.data.repository

import com.eaglepoint.storefront.data.db.dao.ArticleDao
import com.eaglepoint.storefront.data.db.entity.ArticleEntity
import com.eaglepoint.storefront.domain.model.Article
import com.eaglepoint.storefront.domain.model.CurationStatus
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ArticleRepositoryTest {

    private lateinit var articleDao: ArticleDao
    private lateinit var articleRepository: ArticleRepository
    private val testDispatcher = StandardTestDispatcher()

    private val now = System.currentTimeMillis()
    private val articleEntity = ArticleEntity(
        id = "art-1", sourceRuleId = "src-1", title = "Game Highlights",
        externalUrl = "https://example.com/game1", curationStatus = "PENDING_REVIEW",
        createdAt = now, updatedAt = now
    )
    private val testArticle = Article(
        id = "art-1", sourceRuleId = "src-1", title = "Game Highlights",
        externalUrl = "https://example.com/game1",
        curationStatus = CurationStatus.PENDING_REVIEW,
        createdAt = now, updatedAt = now
    )

    @BeforeEach
    fun setUp() {
        articleDao = mockk(relaxed = true)
        articleRepository = ArticleRepository(articleDao, testDispatcher)
    }

    @Test
    fun `insertAll inserts articles and returns count`() = runTest(testDispatcher) {
        coEvery { articleDao.insertAll(any()) } returns listOf(1L, 2L, 3L)

        val count = articleRepository.insertAll(listOf(testArticle, testArticle, testArticle))

        assertThat(count).isEqualTo(3)
    }

    @Test
    fun `insertAll counts only successful inserts`() = runTest(testDispatcher) {
        coEvery { articleDao.insertAll(any()) } returns listOf(1L, -1L, 3L)

        val count = articleRepository.insertAll(listOf(testArticle, testArticle, testArticle))

        assertThat(count).isEqualTo(2)
    }

    @Test
    fun `findById returns article when found`() = runTest(testDispatcher) {
        coEvery { articleDao.findById("art-1") } returns articleEntity

        val result = articleRepository.findById("art-1")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("Game Highlights")
        assertThat(result.externalUrl).isEqualTo("https://example.com/game1")
    }

    @Test
    fun `findById returns null when not found`() = runTest(testDispatcher) {
        coEvery { articleDao.findById("missing") } returns null

        val result = articleRepository.findById("missing")

        assertThat(result).isNull()
    }

    @Test
    fun `existsByUrl delegates to dao`() = runTest(testDispatcher) {
        coEvery { articleDao.existsByUrl("https://example.com/game1") } returns true

        val result = articleRepository.existsByUrl("https://example.com/game1")

        assertThat(result).isTrue()
    }

    @Test
    fun `getPage returns flow of articles`() = runTest(testDispatcher) {
        every { articleDao.getPage(50, 0) } returns flowOf(listOf(articleEntity))

        val result = articleRepository.getPage().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("art-1")
    }

    @Test
    fun `getSavedArticles returns saved articles`() = runTest(testDispatcher) {
        val savedEntity = articleEntity.copy(isSavedOffline = true)
        every { articleDao.getSavedArticles() } returns flowOf(listOf(savedEntity))

        val result = articleRepository.getSavedArticles().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].isSavedOffline).isTrue()
    }

    @Test
    fun `saveForOffline marks article as saved`() = runTest(testDispatcher) {
        articleRepository.saveForOffline("art-1")

        coVerify { articleDao.saveForOffline("art-1", any()) }
    }

    @Test
    fun `updateCurationStatus delegates to dao`() = runTest(testDispatcher) {
        articleRepository.updateCurationStatus("art-1", CurationStatus.APPROVED, "editor-1")

        coVerify { articleDao.updateCurationStatus("art-1", "APPROVED", "editor-1", any()) }
    }
}
