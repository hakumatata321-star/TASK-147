package com.eaglepoint.storefront.domain.usecase

import com.eaglepoint.storefront.data.repository.AuditRepository
import com.eaglepoint.storefront.domain.model.AuditAction
import com.eaglepoint.storefront.domain.model.AuditEvent
import com.eaglepoint.storefront.domain.model.ActorType
import com.eaglepoint.storefront.domain.model.UserRole
import com.eaglepoint.storefront.security.SessionManager
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class GetAuditLogUseCaseTest {

    private lateinit var auditRepository: AuditRepository
    private lateinit var sessionManager: SessionManager
    private lateinit var roleGuard: RoleGuard
    private lateinit var getAuditLogUseCase: GetAuditLogUseCase

    private val now = System.currentTimeMillis()
    private val sampleEvent = AuditEvent(
        id = "evt-1", userId = "user-1", actorType = ActorType.USER,
        action = AuditAction.LOGIN_SUCCESS, target = "auth", timestamp = now
    )

    @BeforeEach
    fun setUp() {
        auditRepository = mockk(relaxed = true)
        sessionManager = mockk(relaxed = true)
        roleGuard = RoleGuard(sessionManager)
        getAuditLogUseCase = GetAuditLogUseCase(auditRepository, roleGuard)
    }

    @Test
    fun `admin can get audit log page`() = runTest {
        every { sessionManager.requireRole() } returns UserRole.ADMIN
        every { auditRepository.getPage(50, 0) } returns flowOf(listOf(sampleEvent))

        val result = getAuditLogUseCase.getPage().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("evt-1")
    }

    @Test
    fun `analyst can get audit log page`() = runTest {
        every { sessionManager.requireRole() } returns UserRole.ANALYST
        every { auditRepository.getPage(50, 0) } returns flowOf(listOf(sampleEvent))

        val result = getAuditLogUseCase.getPage().first()

        assertThat(result).isNotNull()
    }

    @Test
    fun `regular user cannot access audit log`() {
        every { sessionManager.requireRole() } returns UserRole.USER

        assertThrows<SecurityException> {
            getAuditLogUseCase.getPage()
        }
    }

    @Test
    fun `getByAction filters correctly`() = runTest {
        every { sessionManager.requireRole() } returns UserRole.ADMIN
        every { auditRepository.getByAction(AuditAction.LOGIN_SUCCESS) } returns flowOf(listOf(sampleEvent))

        val result = getAuditLogUseCase.getByAction(AuditAction.LOGIN_SUCCESS).first()

        assertThat(result).hasSize(1)
        assertThat(result[0].action).isEqualTo(AuditAction.LOGIN_SUCCESS)
    }

    @Test
    fun `getByDateRange returns events in range`() = runTest {
        every { sessionManager.requireRole() } returns UserRole.ADMIN
        every { auditRepository.getByDateRange(0L, now) } returns flowOf(listOf(sampleEvent))

        val result = getAuditLogUseCase.getByDateRange(0L, now).first()

        assertThat(result).hasSize(1)
    }

    @Test
    fun `editor can access audit log`() = runTest {
        every { sessionManager.requireRole() } returns UserRole.EDITOR
        every { auditRepository.getPage(any(), any()) } returns flowOf(emptyList())

        getAuditLogUseCase.getPage()
    }
}
