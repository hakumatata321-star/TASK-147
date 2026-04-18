package com.eaglepoint.storefront.data.repository

import com.eaglepoint.storefront.data.db.dao.OrderDao
import com.eaglepoint.storefront.data.db.entity.OrderEntity
import com.eaglepoint.storefront.data.db.entity.OrderLineItemEntity
import com.eaglepoint.storefront.domain.model.Order
import com.eaglepoint.storefront.domain.model.OrderLineItem
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class OrderRepositoryTest {

    private lateinit var orderDao: OrderDao
    private lateinit var orderRepository: OrderRepository
    private val testDispatcher = StandardTestDispatcher()

    private val now = System.currentTimeMillis()
    private val orderEntity = OrderEntity(
        id = "order-1", userId = "user-1", cartId = "cart-1",
        subtotal = 100.0, discountAmount = 0.0, couponDiscount = 0.0,
        taxAmount = 8.5, taxRate = 0.085, total = 108.5,
        status = "COMPLETED", createdAt = now, updatedAt = now
    )
    private val lineItemEntity = OrderLineItemEntity(
        id = "li-1", orderId = "order-1", catalogItemId = "cat-1",
        sku = "SKU-001", name = "Jersey", unitPrice = 50.0,
        quantity = 2, lineTotal = 100.0, createdAt = now
    )
    private val testOrder = Order(
        id = "order-1", userId = "user-1", cartId = "cart-1",
        subtotal = 100.0, taxAmount = 8.5, taxRate = 0.085, total = 108.5,
        lineItems = listOf(
            OrderLineItem(
                id = "li-1", orderId = "order-1", catalogItemId = "cat-1",
                sku = "SKU-001", name = "Jersey", unitPrice = 50.0,
                quantity = 2, lineTotal = 100.0, createdAt = now
            )
        ),
        createdAt = now, updatedAt = now
    )

    @BeforeEach
    fun setUp() {
        orderDao = mockk(relaxed = true)
        orderRepository = OrderRepository(orderDao, testDispatcher)
    }

    @Test
    fun `createOrder inserts order and line items`() = runTest(testDispatcher) {
        orderRepository.createOrder(testOrder)

        coVerify { orderDao.insertOrder(any()) }
        coVerify { orderDao.insertLineItems(any()) }
    }

    @Test
    fun `createOrder with no line items does not insert line items`() = runTest(testDispatcher) {
        val orderWithNoItems = testOrder.copy(lineItems = emptyList())

        orderRepository.createOrder(orderWithNoItems)

        coVerify { orderDao.insertOrder(any()) }
        coVerify(exactly = 0) { orderDao.insertLineItems(any()) }
    }

    @Test
    fun `findById returns order with line items`() = runTest(testDispatcher) {
        coEvery { orderDao.findById("order-1") } returns orderEntity
        coEvery { orderDao.getLineItemsByOrderId("order-1") } returns listOf(lineItemEntity)

        val result = orderRepository.findById("order-1")

        assertThat(result).isNotNull()
        assertThat(result!!.id).isEqualTo("order-1")
        assertThat(result.lineItems).hasSize(1)
        assertThat(result.lineItems[0].sku).isEqualTo("SKU-001")
    }

    @Test
    fun `findById returns null when not found`() = runTest(testDispatcher) {
        coEvery { orderDao.findById("missing") } returns null

        val result = orderRepository.findById("missing")

        assertThat(result).isNull()
    }

    @Test
    fun `getByUserId returns flow of orders`() = runTest(testDispatcher) {
        coEvery { orderDao.getByUserId("user-1") } returns flowOf(listOf(orderEntity))
        coEvery { orderDao.getLineItemsByOrderId("order-1") } returns listOf(lineItemEntity)

        val result = orderRepository.getByUserId("user-1").first()

        assertThat(result).hasSize(1)
        assertThat(result[0].userId).isEqualTo("user-1")
    }

    @Test
    fun `getByUserIdList returns list of orders`() = runTest(testDispatcher) {
        coEvery { orderDao.getByUserIdList("user-1") } returns listOf(orderEntity)
        coEvery { orderDao.getLineItemsByOrderId("order-1") } returns emptyList()

        val result = orderRepository.getByUserIdList("user-1")

        assertThat(result).hasSize(1)
    }
}
