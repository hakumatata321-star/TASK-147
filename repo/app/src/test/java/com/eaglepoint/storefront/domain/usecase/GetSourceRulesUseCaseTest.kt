package com.eaglepoint.storefront.domain.usecase

import com.eaglepoint.storefront.data.repository.SourceRuleRepository
import com.eaglepoint.storefront.domain.model.AuditAction
import com.eaglepoint.storefront.domain.model.FeedType
import com.eaglepoint.storefront.domain.model.SourceRule
import com.eaglepoint.storefront.domain.model.UserRole
import com.eaglepoint.storefront.security.SessionManager
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GetSourceRulesUseCaseTest {

    private lateinit var sourceRuleRepository: SourceRuleRepository
    private lateinit var logAuditEvent: LogAuditEventUseCase
    private lateinit var sessionManager: SessionManager
    private lateinit var getSourceRulesUseCase: GetSourceRulesUseCase

    private val now = System.currentTimeMillis()
    private val sampleRule = SourceRule(
        id = "rule-1", name = "Test Source", url = "https://example.com/feed.xml",
        feedType = FeedType.RSS, isActive = true, createdAt = now, updatedAt = now
    )

    @BeforeEach
    fun setUp() {
        sourceRuleRepository = mockk(relaxed = true)
        logAuditEvent = mockk(relaxed = true)
        sessionManager = mockk(relaxed = true)
        every { sessionManager.requireRole() } returns UserRole.ADMIN
        every { sessionManager.requireUserId() } returns "admin-1"
        getSourceRulesUseCase = GetSourceRulesUseCase(sourceRuleRepository, logAuditEvent, sessionManager)
    }

    @Test
    fun `getAll returns flow of all source rules`() = runTest {
        every { sourceRuleRepository.getAll() } returns flowOf(listOf(sampleRule))

        val result = getSourceRulesUseCase.getAll().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("rule-1")
    }

    @Test
    fun `getAllActive returns only active rules`() = runTest {
        every { sourceRuleRepository.getAllActive() } returns flowOf(listOf(sampleRule))

        val result = getSourceRulesUseCase.getAllActive().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].isActive).isTrue()
    }

    @Test
    fun `findById returns source rule when found`() = runTest {
        coEvery { sourceRuleRepository.findById("rule-1") } returns sampleRule

        val result = getSourceRulesUseCase.findById("rule-1")

        assertThat(result).isNotNull()
        assertThat(result!!.name).isEqualTo("Test Source")
    }

    @Test
    fun `findById returns null when not found`() = runTest {
        coEvery { sourceRuleRepository.findById("unknown") } returns null

        val result = getSourceRulesUseCase.findById("unknown")

        assertThat(result).isNull()
    }

    @Test
    fun `deactivate calls repository and logs audit event`() = runTest {
        coEvery { sourceRuleRepository.findById("rule-1") } returns sampleRule

        getSourceRulesUseCase.deactivate("rule-1")

        coVerify { sourceRuleRepository.deactivate("rule-1", any()) }
        coVerify {
            logAuditEvent(
                userId = "admin-1",
                action = AuditAction.SOURCE_RULE_DEACTIVATED,
                target = "source_rule",
                targetId = "rule-1",
                detail = any()
            )
        }
    }

    @Test
    fun `deactivate does nothing when rule not found`() = runTest {
        coEvery { sourceRuleRepository.findById("unknown") } returns null

        getSourceRulesUseCase.deactivate("unknown")

        coVerify(exactly = 0) { sourceRuleRepository.deactivate(any(), any()) }
    }
}
