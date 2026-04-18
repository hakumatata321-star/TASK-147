package com.eaglepoint.storefront.domain.usecase

import com.eaglepoint.storefront.data.repository.AuthRepository
import com.eaglepoint.storefront.domain.model.AuditAction
import com.eaglepoint.storefront.domain.model.AuthResult
import com.eaglepoint.storefront.domain.model.UserRole
import com.eaglepoint.storefront.domain.validation.InputValidator
import com.eaglepoint.storefront.security.PasswordHasher
import com.eaglepoint.storefront.security.SessionManager
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class CreateUserUseCaseTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var passwordHasher: PasswordHasher
    private lateinit var logAuditEvent: LogAuditEventUseCase
    private lateinit var sessionManager: SessionManager
    private lateinit var createUserUseCase: CreateUserUseCase

    private val testSalt = ByteArray(32) { it.toByte() }
    private val testHash = ByteArray(32) { (it + 50).toByte() }

    @BeforeEach
    fun setUp() {
        authRepository = mockk(relaxed = true)
        passwordHasher = mockk(relaxed = true)
        logAuditEvent = mockk(relaxed = true)
        sessionManager = mockk(relaxed = true)

        every { passwordHasher.generateSalt() } returns testSalt
        every { passwordHasher.hash(any(), any()) } returns testHash

        createUserUseCase = CreateUserUseCase(
            authRepository, passwordHasher, InputValidator(), logAuditEvent, sessionManager
        )
    }

    @Test
    fun `creates user successfully with ADMIN role`() = runTest {
        coEvery { authRepository.findByUsername("newadmin") } returns null

        val result = createUserUseCase("newadmin", "StrongPass1".toCharArray(), UserRole.ADMIN)

        assertThat(result).isInstanceOf(AuthResult.Success::class.java)
        assertThat((result as AuthResult.Success).user.username).isEqualTo("newadmin")
        assertThat(result.user.role).isEqualTo(UserRole.ADMIN)
    }

    @Test
    fun `fails when username already exists`() = runTest {
        val existing = com.eaglepoint.storefront.domain.model.User(
            id = "u-1", username = "existing", passwordHash = testHash,
            passwordSalt = testSalt, role = UserRole.USER,
            createdAt = 1000L, updatedAt = 1000L, isActive = true
        )
        coEvery { authRepository.findByUsername("existing") } returns existing

        val result = createUserUseCase("existing", "StrongPass1".toCharArray())

        assertThat(result).isInstanceOf(AuthResult.Failure::class.java)
        assertThat((result as AuthResult.Failure).reason).contains("already exists")
    }

    @Test
    fun `fails when username is too short`() = runTest {
        val result = createUserUseCase("ab", "StrongPass1".toCharArray())

        assertThat(result).isInstanceOf(AuthResult.Failure::class.java)
        coVerify(exactly = 0) { authRepository.findByUsername(any()) }
    }

    @Test
    fun `fails when password is too weak`() = runTest {
        val result = createUserUseCase("validuser", "short".toCharArray())

        assertThat(result).isInstanceOf(AuthResult.Failure::class.java)
        coVerify(exactly = 0) { authRepository.findByUsername(any()) }
    }

    @Test
    fun `logs USER_CREATED audit event on success`() = runTest {
        coEvery { authRepository.findByUsername("audituser") } returns null

        createUserUseCase("audituser", "StrongPass1".toCharArray())

        coVerify {
            logAuditEvent(
                userId = any(),
                action = AuditAction.USER_CREATED,
                target = "user",
                targetId = any(),
                detail = any()
            )
        }
    }

    @Test
    fun `starts session after user creation`() = runTest {
        coEvery { authRepository.findByUsername("sessionuser") } returns null

        createUserUseCase("sessionuser", "StrongPass1".toCharArray(), UserRole.EDITOR)

        coVerify { sessionManager.startSession(any(), UserRole.EDITOR) }
    }

    @Test
    fun `default role is ADMIN when not specified`() = runTest {
        coEvery { authRepository.findByUsername("defaultrole") } returns null

        val result = createUserUseCase("defaultrole", "StrongPass1".toCharArray())

        assertThat(result).isInstanceOf(AuthResult.Success::class.java)
        assertThat((result as AuthResult.Success).user.role).isEqualTo(UserRole.ADMIN)
    }
}
