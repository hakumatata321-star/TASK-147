package com.eaglepoint.storefront.domain.usecase

import com.eaglepoint.storefront.data.repository.AuthRepository
import com.eaglepoint.storefront.domain.model.AuditAction
import com.eaglepoint.storefront.domain.model.User
import com.eaglepoint.storefront.domain.model.UserRole
import com.eaglepoint.storefront.security.PasswordHasher
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ReAuthenticateUseCaseTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var passwordHasher: PasswordHasher
    private lateinit var logAuditEvent: LogAuditEventUseCase
    private lateinit var reAuthenticateUseCase: ReAuthenticateUseCase

    private val testSalt = ByteArray(32) { it.toByte() }
    private val testHash = ByteArray(32) { (it + 100).toByte() }
    private val testUser = User(
        id = "user-1", username = "testuser", passwordHash = testHash,
        passwordSalt = testSalt, role = UserRole.ADMIN,
        createdAt = 1000L, updatedAt = 1000L, isActive = true
    )

    @BeforeEach
    fun setUp() {
        authRepository = mockk(relaxed = true)
        passwordHasher = mockk(relaxed = true)
        logAuditEvent = mockk(relaxed = true)
        reAuthenticateUseCase = ReAuthenticateUseCase(authRepository, passwordHasher, logAuditEvent)
    }

    @Test
    fun `returns true and logs REAUTH_SUCCESS on correct password`() = runTest {
        coEvery { authRepository.findById("user-1") } returns testUser
        coEvery { passwordHasher.verify(any(), testSalt, testHash) } returns true

        val result = reAuthenticateUseCase("user-1", "CorrectPass1".toCharArray())

        assertThat(result).isTrue()
        coVerify {
            logAuditEvent(
                userId = "user-1",
                action = AuditAction.REAUTH_SUCCESS,
                target = "auth"
            )
        }
    }

    @Test
    fun `returns false and logs REAUTH_FAILURE when user not found`() = runTest {
        coEvery { authRepository.findById("unknown") } returns null

        val result = reAuthenticateUseCase("unknown", "AnyPass1".toCharArray())

        assertThat(result).isFalse()
        coVerify {
            logAuditEvent(
                userId = "unknown",
                action = AuditAction.REAUTH_FAILURE,
                target = "auth",
                detail = any()
            )
        }
    }

    @Test
    fun `returns false and logs REAUTH_FAILURE on wrong password`() = runTest {
        coEvery { authRepository.findById("user-1") } returns testUser
        coEvery { passwordHasher.verify(any(), any(), any()) } returns false

        val result = reAuthenticateUseCase("user-1", "WrongPass1".toCharArray())

        assertThat(result).isFalse()
        coVerify {
            logAuditEvent(
                userId = "user-1",
                action = AuditAction.REAUTH_FAILURE,
                target = "auth",
                detail = any()
            )
        }
    }

    @Test
    fun `clears password from memory after use`() = runTest {
        coEvery { authRepository.findById("user-1") } returns testUser
        coEvery { passwordHasher.verify(any(), any(), any()) } returns true

        val password = "StrongPass1".toCharArray()
        reAuthenticateUseCase("user-1", password)

        assertThat(password.all { it == '\u0000' }).isTrue()
    }
}
