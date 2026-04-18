package com.eaglepoint.storefront.data.repository

import com.eaglepoint.storefront.data.db.dao.CartDao
import com.eaglepoint.storefront.data.db.dao.CartLineItemDao
import com.eaglepoint.storefront.data.db.entity.CartEntity
import com.eaglepoint.storefront.data.db.entity.CartLineItemEntity
import com.eaglepoint.storefront.domain.model.Cart
import com.eaglepoint.storefront.domain.model.CartLineItem
import com.eaglepoint.storefront.domain.model.CartStatus
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class CartRepositoryTest {

    private lateinit var cartDao: CartDao
    private lateinit var lineItemDao: CartLineItemDao
    private lateinit var cartRepository: CartRepository
    private val testDispatcher = StandardTestDispatcher()

    private val now = System.currentTimeMillis()
    private val cartEntity = CartEntity(
        id = "cart-1", userId = "user-1", status = "ACTIVE",
        createdAt = now, updatedAt = now
    )
    private val lineItemEntity = CartLineItemEntity(
        id = "item-1", cartId = "cart-1", catalogItemId = "cat-1",
        sku = "SKU-001", name = "Jersey", unitPrice = 49.99, quantity = 2,
        createdAt = now, updatedAt = now
    )

    @BeforeEach
    fun setUp() {
        cartDao = mockk(relaxed = true)
        lineItemDao = mockk(relaxed = true)
        cartRepository = CartRepository(cartDao, lineItemDao, testDispatcher)
    }

    @Test
    fun `getOrCreateCart returns existing cart for user`() = runTest(testDispatcher) {
        coEvery { cartDao.findActiveByUserId("user-1") } returns cartEntity
        coEvery { lineItemDao.getByCartIdList("cart-1") } returns listOf(lineItemEntity)

        val cart = cartRepository.getOrCreateCart("user-1")

        assertThat(cart.id).isEqualTo("cart-1")
        assertThat(cart.items).hasSize(1)
    }

    @Test
    fun `getOrCreateCart creates new cart when none exists`() = runTest(testDispatcher) {
        coEvery { cartDao.findActiveByUserId("user-1") } returns null

        val cart = cartRepository.getOrCreateCart("user-1")

        assertThat(cart).isNotNull()
        assertThat(cart.userId).isEqualTo("user-1")
        coVerify { cartDao.insert(any()) }
    }

    @Test
    fun `getOrCreateCart creates guest cart when userId is null`() = runTest(testDispatcher) {
        val cart = cartRepository.getOrCreateCart(null)

        assertThat(cart.isGuest).isTrue()
        coVerify { cartDao.insert(any()) }
    }

    @Test
    fun `findById returns cart with items`() = runTest(testDispatcher) {
        coEvery { cartDao.findById("cart-1") } returns cartEntity
        coEvery { lineItemDao.getByCartIdList("cart-1") } returns listOf(lineItemEntity)

        val cart = cartRepository.findById("cart-1")

        assertThat(cart).isNotNull()
        assertThat(cart!!.items).hasSize(1)
        assertThat(cart.items[0].sku).isEqualTo("SKU-001")
    }

    @Test
    fun `findById returns null when not found`() = runTest(testDispatcher) {
        coEvery { cartDao.findById("missing") } returns null

        val cart = cartRepository.findById("missing")

        assertThat(cart).isNull()
    }

    @Test
    fun `addItem upserts new line item`() = runTest(testDispatcher) {
        val newItem = CartLineItem(
            id = "item-2", cartId = "cart-1", catalogItemId = "cat-2",
            sku = "SKU-002", name = "Hat", unitPrice = 19.99, quantity = 1,
            createdAt = now, updatedAt = now
        )
        coEvery { lineItemDao.findByCartAndSku("cart-1", "SKU-002") } returns null
        coEvery { cartDao.findById("cart-1") } returns cartEntity

        cartRepository.addItem("cart-1", newItem)

        coVerify { lineItemDao.upsert(any()) }
    }

    @Test
    fun `addItem increments quantity for existing item`() = runTest(testDispatcher) {
        val newItem = CartLineItem(
            id = "item-new", cartId = "cart-1", catalogItemId = "cat-1",
            sku = "SKU-001", name = "Jersey", unitPrice = 49.99, quantity = 1,
            createdAt = now, updatedAt = now
        )
        coEvery { lineItemDao.findByCartAndSku("cart-1", "SKU-001") } returns lineItemEntity
        coEvery { cartDao.findById("cart-1") } returns cartEntity

        cartRepository.addItem("cart-1", newItem)

        coVerify { lineItemDao.updateQuantity("item-1", 3, any()) }
    }

    @Test
    fun `updateStatus changes cart status`() = runTest(testDispatcher) {
        cartRepository.updateStatus("cart-1", CartStatus.CHECKED_OUT)

        coVerify { cartDao.updateStatus("cart-1", "CHECKED_OUT", any()) }
    }

    @Test
    fun `clearCart removes all items`() = runTest(testDispatcher) {
        coEvery { cartDao.findById("cart-1") } returns cartEntity

        cartRepository.clearCart("cart-1")

        coVerify { lineItemDao.deleteAllForCart("cart-1") }
    }
}
