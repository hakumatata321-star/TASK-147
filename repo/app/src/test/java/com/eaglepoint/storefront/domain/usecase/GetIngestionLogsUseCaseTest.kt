package com.eaglepoint.storefront.domain.usecase

import com.eaglepoint.storefront.data.repository.IngestionJobRunRepository
import com.eaglepoint.storefront.domain.model.IngestionJobRun
import com.eaglepoint.storefront.domain.model.IngestionStatus
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GetIngestionLogsUseCaseTest {

    private lateinit var jobRunRepository: IngestionJobRunRepository
    private lateinit var getIngestionLogsUseCase: GetIngestionLogsUseCase

    private val now = System.currentTimeMillis()
    private val sampleRun = IngestionJobRun(
        id = "run-1", sourceRuleId = "src-1", ruleVersion = 1,
        status = IngestionStatus.SUCCESS, itemsParsed = 10, itemsStored = 8,
        startedAt = now, createdAt = now, updatedAt = now
    )

    @BeforeEach
    fun setUp() {
        jobRunRepository = mockk(relaxed = true)
        getIngestionLogsUseCase = GetIngestionLogsUseCase(jobRunRepository)
    }

    @Test
    fun `getAll returns flow of all job runs`() = runTest {
        every { jobRunRepository.getAll(50, 0) } returns flowOf(listOf(sampleRun))

        val result = getIngestionLogsUseCase.getAll().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("run-1")
    }

    @Test
    fun `getBySourceRule returns runs for specific source`() = runTest {
        every { jobRunRepository.getBySourceRule("src-1", 50, 0) } returns flowOf(listOf(sampleRun))

        val result = getIngestionLogsUseCase.getBySourceRule("src-1").first()

        assertThat(result).hasSize(1)
        assertThat(result[0].sourceRuleId).isEqualTo("src-1")
    }

    @Test
    fun `getLatestForSource returns most recent run`() = runTest {
        coEvery { jobRunRepository.getLatestForSource("src-1") } returns sampleRun

        val result = getIngestionLogsUseCase.getLatestForSource("src-1")

        assertThat(result).isNotNull()
        assertThat(result!!.status).isEqualTo(IngestionStatus.SUCCESS)
    }

    @Test
    fun `getLatestForSource returns null when no runs exist`() = runTest {
        coEvery { jobRunRepository.getLatestForSource("unknown") } returns null

        val result = getIngestionLogsUseCase.getLatestForSource("unknown")

        assertThat(result).isNull()
    }

    @Test
    fun `getAll with custom pagination`() = runTest {
        every { jobRunRepository.getAll(10, 20) } returns flowOf(listOf(sampleRun))

        val result = getIngestionLogsUseCase.getAll(10, 20).first()

        assertThat(result).hasSize(1)
    }
}
