package com.eaglepoint.storefront.domain.usecase

import com.eaglepoint.storefront.data.repository.BatchValidationRepository
import com.eaglepoint.storefront.domain.model.BatchValidationStatus
import com.eaglepoint.storefront.domain.model.DataBatchVersion
import com.eaglepoint.storefront.domain.model.ValidationError
import com.eaglepoint.storefront.domain.model.ValidationSeverity
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GetBatchQualityReportUseCaseTest {

    private lateinit var batchValidationRepository: BatchValidationRepository
    private lateinit var getBatchQualityReportUseCase: GetBatchQualityReportUseCase

    private val now = System.currentTimeMillis()
    private val sampleBatch = DataBatchVersion(
        id = "batch-1", batchName = "ingestion_src-1", version = 1,
        sourceRuleId = "src-1", ruleVersion = 1, itemsCount = 100,
        ingestionJobRunId = "run-1", errorCount = 5,
        validationStatus = BatchValidationStatus.FAILED, errorRate = 0.05,
        createdAt = now, updatedAt = now
    )
    private val sampleError = ValidationError(
        id = "err-1", batchVersionId = "batch-1", entityType = "article",
        entityId = "art-1", fieldName = "url", ruleName = "required_field",
        message = "URL is required", severity = ValidationSeverity.ERROR, createdAt = now
    )

    @BeforeEach
    fun setUp() {
        batchValidationRepository = mockk(relaxed = true)
        getBatchQualityReportUseCase = GetBatchQualityReportUseCase(batchValidationRepository)
    }

    @Test
    fun `getRecentBatches returns flow of batches`() = runTest {
        every { batchValidationRepository.getRecentBatches(50, 0) } returns flowOf(listOf(sampleBatch))

        val result = getBatchQualityReportUseCase.getRecentBatches().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("batch-1")
    }

    @Test
    fun `getFailedBatches returns failed batches only`() = runTest {
        every { batchValidationRepository.getFailedBatches(20) } returns flowOf(listOf(sampleBatch))

        val result = getBatchQualityReportUseCase.getFailedBatches().first()

        assertThat(result).hasSize(1)
    }

    @Test
    fun `getBatchesByStatus filters by status`() = runTest {
        every { batchValidationRepository.getBatchesByStatus(BatchValidationStatus.PASSED) } returns flowOf(emptyList())

        val result = getBatchQualityReportUseCase.getBatchesByStatus(BatchValidationStatus.PASSED).first()

        assertThat(result).isEmpty()
    }

    @Test
    fun `getReport returns report with errors`() = runTest {
        coEvery { batchValidationRepository.findBatchById("batch-1") } returns sampleBatch
        coEvery { batchValidationRepository.getErrorsForBatchList("batch-1") } returns listOf(sampleError)

        val report = getBatchQualityReportUseCase.getReport("batch-1")

        assertThat(report).isNotNull()
        assertThat(report!!.batchVersion.id).isEqualTo("batch-1")
        assertThat(report.errorCount).isEqualTo(5)
        assertThat(report.passed).isFalse()
    }

    @Test
    fun `getReport returns null for unknown batch`() = runTest {
        coEvery { batchValidationRepository.findBatchById("unknown") } returns null

        val report = getBatchQualityReportUseCase.getReport("unknown")

        assertThat(report).isNull()
    }

    @Test
    fun `getReport groups errors by rule name`() = runTest {
        val errors = listOf(
            sampleError,
            sampleError.copy(id = "err-2", ruleName = "required_field"),
            sampleError.copy(id = "err-3", ruleName = "url_format")
        )
        coEvery { batchValidationRepository.findBatchById("batch-1") } returns sampleBatch
        coEvery { batchValidationRepository.getErrorsForBatchList("batch-1") } returns errors

        val report = getBatchQualityReportUseCase.getReport("batch-1")

        assertThat(report!!.errorsByRule["required_field"]).isEqualTo(2)
        assertThat(report.errorsByRule["url_format"]).isEqualTo(1)
    }
}
