package com.eaglepoint.storefront.data.repository

import com.eaglepoint.storefront.data.db.dao.DataBatchVersionDao
import com.eaglepoint.storefront.data.db.dao.ValidationErrorDao
import com.eaglepoint.storefront.data.db.entity.DataBatchVersionEntity
import com.eaglepoint.storefront.data.db.entity.ValidationErrorEntity
import com.eaglepoint.storefront.domain.model.BatchValidationStatus
import com.eaglepoint.storefront.domain.model.DataBatchVersion
import com.eaglepoint.storefront.domain.model.ValidationError
import com.eaglepoint.storefront.domain.model.ValidationSeverity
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

class BatchValidationRepositoryTest {

    private lateinit var batchVersionDao: DataBatchVersionDao
    private lateinit var validationErrorDao: ValidationErrorDao
    private lateinit var batchValidationRepository: BatchValidationRepository
    private val testDispatcher = StandardTestDispatcher()

    private val now = System.currentTimeMillis()
    private val batchEntity = DataBatchVersionEntity(
        id = "batch-1", batchName = "ingestion_src-1", version = 1,
        sourceRuleId = "src-1", ruleVersion = 1, itemsCount = 100,
        ingestionJobRunId = "run-1", errorCount = 5,
        validationStatus = BatchValidationStatus.FAILED.name, errorRate = 0.05,
        createdAt = now, updatedAt = now
    )
    private val sampleBatch = DataBatchVersion(
        id = "batch-1", batchName = "ingestion_src-1", version = 1,
        sourceRuleId = "src-1", ruleVersion = 1, itemsCount = 100,
        ingestionJobRunId = "run-1", errorCount = 5,
        validationStatus = BatchValidationStatus.FAILED, errorRate = 0.05,
        createdAt = now, updatedAt = now
    )
    private val errorEntity = ValidationErrorEntity(
        id = "err-1", batchVersionId = "batch-1", entityType = "article",
        entityId = "art-1", fieldName = "url", ruleName = "required_field",
        message = "URL is required", severity = "ERROR", createdAt = now
    )

    @BeforeEach
    fun setUp() {
        batchVersionDao = mockk(relaxed = true)
        validationErrorDao = mockk(relaxed = true)
        batchValidationRepository = BatchValidationRepository(batchVersionDao, validationErrorDao, testDispatcher)
    }

    @Test
    fun `saveValidationErrors inserts all errors`() = runTest(testDispatcher) {
        val errors = listOf(
            ValidationError(
                id = "err-1", batchVersionId = "batch-1", entityType = "article",
                entityId = "art-1", fieldName = "url", ruleName = "required_field",
                message = "URL required", severity = ValidationSeverity.ERROR, createdAt = now
            )
        )

        batchValidationRepository.saveValidationErrors(errors)

        coVerify { validationErrorDao.insertAll(any()) }
    }

    @Test
    fun `clearErrorsForBatch deletes errors`() = runTest(testDispatcher) {
        batchValidationRepository.clearErrorsForBatch("batch-1")

        coVerify { validationErrorDao.deleteByBatchVersion("batch-1") }
    }

    @Test
    fun `getErrorsForBatch returns flow of errors`() = runTest(testDispatcher) {
        every { validationErrorDao.getByBatchVersion("batch-1") } returns flowOf(listOf(errorEntity))

        val result = batchValidationRepository.getErrorsForBatch("batch-1").first()

        assertThat(result).hasSize(1)
        assertThat(result[0].ruleName).isEqualTo("required_field")
    }

    @Test
    fun `findBatchById returns batch when found`() = runTest(testDispatcher) {
        coEvery { batchVersionDao.findById("batch-1") } returns batchEntity

        val result = batchValidationRepository.findBatchById("batch-1")

        assertThat(result).isNotNull()
        assertThat(result!!.id).isEqualTo("batch-1")
        assertThat(result.validationStatus).isEqualTo(BatchValidationStatus.FAILED)
    }

    @Test
    fun `findBatchById returns null when not found`() = runTest(testDispatcher) {
        coEvery { batchVersionDao.findById("unknown") } returns null

        val result = batchValidationRepository.findBatchById("unknown")

        assertThat(result).isNull()
    }

    @Test
    fun `getRecentBatches returns flow of batches`() = runTest(testDispatcher) {
        every { batchVersionDao.getRecent(50, 0) } returns flowOf(listOf(batchEntity))

        val result = batchValidationRepository.getRecentBatches().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("batch-1")
    }

    @Test
    fun `updateBatchValidation updates existing batch`() = runTest(testDispatcher) {
        coEvery { batchVersionDao.findById("batch-1") } returns batchEntity

        batchValidationRepository.updateBatchValidation(sampleBatch)

        coVerify { batchVersionDao.update(any()) }
    }
}
