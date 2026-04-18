package com.eaglepoint.storefront.data.repository

import com.eaglepoint.storefront.data.db.dao.DataBatchVersionDao
import com.eaglepoint.storefront.data.db.dao.DataLineageDao
import com.eaglepoint.storefront.data.db.dao.IngestionJobRunDao
import com.eaglepoint.storefront.data.db.entity.IngestionJobRunEntity
import com.eaglepoint.storefront.domain.model.BatchValidationStatus
import com.eaglepoint.storefront.domain.model.IngestionJobRun
import com.eaglepoint.storefront.domain.model.IngestionStatus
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

class IngestionJobRunRepositoryTest {

    private lateinit var jobRunDao: IngestionJobRunDao
    private lateinit var batchVersionDao: DataBatchVersionDao
    private lateinit var dataLineageDao: DataLineageDao
    private lateinit var ingestionJobRunRepository: IngestionJobRunRepository
    private val testDispatcher = StandardTestDispatcher()

    private val now = System.currentTimeMillis()
    private val jobRunEntity = IngestionJobRunEntity(
        id = "run-1", sourceRuleId = "src-1", ruleVersion = 1,
        status = "SUCCESS", itemsParsed = 100, itemsStored = 95,
        failureReason = null, attemptNumber = 1, batchVersionId = "batch-1",
        startedAt = now - 60_000L, completedAt = now,
        createdAt = now - 60_000L, updatedAt = now
    )
    private val testRun = IngestionJobRun(
        id = "run-1", sourceRuleId = "src-1", ruleVersion = 1,
        status = IngestionStatus.SUCCESS, itemsParsed = 100, itemsStored = 95,
        failureReason = null, attemptNumber = 1, batchVersionId = "batch-1",
        startedAt = now - 60_000L, completedAt = now,
        createdAt = now - 60_000L, updatedAt = now
    )

    @BeforeEach
    fun setUp() {
        jobRunDao = mockk(relaxed = true)
        batchVersionDao = mockk(relaxed = true)
        dataLineageDao = mockk(relaxed = true)
        ingestionJobRunRepository = IngestionJobRunRepository(
            jobRunDao, batchVersionDao, dataLineageDao, testDispatcher
        )
    }

    @Test
    fun `createRun inserts entity into dao`() = runTest(testDispatcher) {
        ingestionJobRunRepository.createRun(testRun)

        coVerify { jobRunDao.insert(any()) }
    }

    @Test
    fun `updateRun updates entity in dao`() = runTest(testDispatcher) {
        ingestionJobRunRepository.updateRun(testRun)

        coVerify { jobRunDao.update(any()) }
    }

    @Test
    fun `getAll returns flow of job runs`() = runTest(testDispatcher) {
        every { jobRunDao.getAll(50, 0) } returns flowOf(listOf(jobRunEntity))

        val result = ingestionJobRunRepository.getAll().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("run-1")
        assertThat(result[0].status).isEqualTo(IngestionStatus.SUCCESS)
    }

    @Test
    fun `getBySourceRule returns filtered flow`() = runTest(testDispatcher) {
        every { jobRunDao.getBySourceRule("src-1", 50, 0) } returns flowOf(listOf(jobRunEntity))

        val result = ingestionJobRunRepository.getBySourceRule("src-1").first()

        assertThat(result).hasSize(1)
        assertThat(result[0].sourceRuleId).isEqualTo("src-1")
    }

    @Test
    fun `getLatestForSource returns most recent run`() = runTest(testDispatcher) {
        coEvery { jobRunDao.getLatestForSource("src-1") } returns jobRunEntity

        val result = ingestionJobRunRepository.getLatestForSource("src-1")

        assertThat(result).isNotNull()
        assertThat(result!!.itemsStored).isEqualTo(95)
    }

    @Test
    fun `getLatestForSource returns null when none exists`() = runTest(testDispatcher) {
        coEvery { jobRunDao.getLatestForSource("src-x") } returns null

        val result = ingestionJobRunRepository.getLatestForSource("src-x")

        assertThat(result).isNull()
    }

    @Test
    fun `countFailuresSince delegates to dao`() = runTest(testDispatcher) {
        coEvery { jobRunDao.countFailuresSince("src-1", any()) } returns 3

        val count = ingestionJobRunRepository.countFailuresSince("src-1", now - 3600_000L)

        assertThat(count).isEqualTo(3)
    }

    @Test
    fun `createBatchVersion returns batch with PENDING status`() = runTest(testDispatcher) {
        coEvery { batchVersionDao.getMaxVersion("src-1", "ingestion_src-1") } returns 2

        val batch = ingestionJobRunRepository.createBatchVersion(
            sourceRuleId = "src-1", ruleVersion = 1,
            itemsCount = 50, ingestionJobRunId = "run-1"
        )

        assertThat(batch.version).isEqualTo(3)
        assertThat(batch.validationStatus).isEqualTo(BatchValidationStatus.PENDING)
        assertThat(batch.sourceRuleId).isEqualTo("src-1")
        coVerify { batchVersionDao.insert(any()) }
    }
}
