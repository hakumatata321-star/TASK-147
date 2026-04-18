package com.eaglepoint.storefront.domain.usecase

import com.eaglepoint.storefront.data.repository.OrderRepository
import com.eaglepoint.storefront.domain.model.AuditAction
import com.eaglepoint.storefront.domain.model.Order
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

class GetOrdersUseCaseTest {

    private lateinit var orderRepository: OrderRepository
    private lateinit var sessionManager: SessionManager
    private lateinit var logAuditEvent: LogAuditEventUseCase
    private lateinit var getOrdersUseCase: GetOrdersUseCase

    private val now = System.currentTimeMillis()
    private val testOrder = Order(
        id = "order-1", userId = "user-1", cartId = "cart-1",
        subtotal = 100.0, total = 108.0, createdAt = now, updatedAt = now
    )

    @BeforeEach
    fun setUp() {
        orderRepository = mockk(relaxed = true)
        sessionManager = mockk(relaxed = true)
        logAuditEvent = mockk(relaxed = true)
        getOrdersUseCase = GetOrdersUseCase(orderRepository, sessionManager, logAuditEvent)
    }

    @Test
    fun `getMyOrders uses session user ID`() = runTest {
        every { sessionManager.requireUserId() } returns "user-1"
        every { orderRepository.getByUserId("user-1") } returns flowOf(listOf(testOrder))

        val result = getOrdersUseCase.getMyOrders().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("order-1")
    }

    @Test
    fun `getOrderDetail returns order and logs audit event`() = runTest {
        every { sessionManager.requireUserId() } returns "user-1"
        coEvery { orderRepository.findById("order-1") } returns testOrder

        val result = getOrdersUseCase.getOrderDetail("order-1")

        assertThat(result).isNotNull()
        assertThat(result!!.id).isEqualTo("order-1")
        coVerify {
            logAuditEvent(
                userId = "user-1",
                action = AuditAction.RECEIPT_VIEWED,
                target = "order",
                targetId = "order-1"
            )
        }
    }

    @Test
    fun `getOrderDetail returns null when order not found`() = runTest {
        coEvery { orderRepository.findById("missing") } returns null

        val result = getOrdersUseCase.getOrderDetail("missing")

        assertThat(result).isNull()
    }

    @Test
    fun `getOrderDetail checks ownership`() = runTest {
        every { sessionManager.requireUserId() } returns "user-1"
        coEvery { orderRepository.findById("order-1") } returns testOrder

        getOrdersUseCase.getOrderDetail("order-1")

        coVerify { sessionManager.requireOwnership("user-1") }
    }
}
