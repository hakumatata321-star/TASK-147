package com.eaglepoint.storefront.data.repository

import com.eaglepoint.storefront.data.db.dao.IngestionAlertDao
import com.eaglepoint.storefront.data.db.entity.IngestionAlertEntity
import com.eaglepoint.storefront.domain.model.IngestionAlert
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class IngestionAlertRepositoryTest {

    private lateinit var alertDao: IngestionAlertDao
    private lateinit var ingestionAlertRepository: IngestionAlertRepository
    private val testDispatcher = StandardTestDispatcher()

    private val now = System.currentTimeMillis()
    private val alertEntity = IngestionAlertEntity(
        id = "alert-1", sourceRuleId = "src-1", sourceName = "ESPN Feed",
        failureCount = 3, message = "Feed returned 404", isAcknowledged = false,
        createdAt = now
    )
    private val testAlert = IngestionAlert(
        id = "alert-1", sourceRuleId = "src-1", sourceName = "ESPN Feed",
        failureCount = 3, message = "Feed returned 404", isAcknowledged = false,
        createdAt = now
    )

    @BeforeEach
    fun setUp() {
        alertDao = mockk(relaxed = true)
        ingestionAlertRepository = IngestionAlertRepository(alertDao, testDispatcher)
    }

    @Test
    fun `create inserts alert entity`() = runTest(testDispatcher) {
        val slot = slot<IngestionAlertEntity>()
        coEvery { alertDao.insert(capture(slot)) } returns Unit

        ingestionAlertRepository.create(testAlert)

        assertThat(slot.captured.id).isEqualTo("alert-1")
        assertThat(slot.captured.sourceRuleId).isEqualTo("src-1")
        assertThat(slot.captured.failureCount).isEqualTo(3)
    }

    @Test
    fun `getUnacknowledged returns flow of unacknowledged alerts`() = runTest(testDispatcher) {
        every { alertDao.getUnacknowledged() } returns flowOf(listOf(alertEntity))

        val result = ingestionAlertRepository.getUnacknowledged().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].isAcknowledged).isFalse()
    }

    @Test
    fun `getAll returns paginated alerts`() = runTest(testDispatcher) {
        every { alertDao.getAll(50, 0) } returns flowOf(listOf(alertEntity))

        val result = ingestionAlertRepository.getAll().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("alert-1")
    }

    @Test
    fun `acknowledge calls dao`() = runTest(testDispatcher) {
        ingestionAlertRepository.acknowledge("alert-1")

        coVerify { alertDao.acknowledge("alert-1") }
    }

    @Test
    fun `getUnacknowledgedCount returns count flow`() = runTest(testDispatcher) {
        every { alertDao.getUnacknowledgedCount() } returns flowOf(5)

        val count = ingestionAlertRepository.getUnacknowledgedCount().first()

        assertThat(count).isEqualTo(5)
    }

    @Test
    fun `hasUnacknowledgedForSource delegates to dao`() = runTest(testDispatcher) {
        coEvery { alertDao.hasUnacknowledgedForSource("src-1") } returns true

        val result = ingestionAlertRepository.hasUnacknowledgedForSource("src-1")

        assertThat(result).isTrue()
    }
}
