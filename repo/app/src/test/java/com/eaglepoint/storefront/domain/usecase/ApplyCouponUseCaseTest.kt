package com.eaglepoint.storefront.domain.usecase

import com.eaglepoint.storefront.data.repository.CartRepository
import com.eaglepoint.storefront.data.repository.CatalogRepository
import com.eaglepoint.storefront.domain.model.Cart
import com.eaglepoint.storefront.domain.model.CartLineItem
import com.eaglepoint.storefront.domain.model.Coupon
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ApplyCouponUseCaseTest {

    private lateinit var cartRepository: CartRepository
    private lateinit var catalogRepository: CatalogRepository
    private lateinit var applyCouponUseCase: ApplyCouponUseCase

    private val now = System.currentTimeMillis()
    private val validCoupon = Coupon(
        id = "coupon-1",
        code = "SAVE10",
        discountPercent = 10.0,
        minOrderAmount = 20.0,
        isActive = true
    )
    private val testItem = CartLineItem(
        id = "item-1", cartId = "cart-1", catalogItemId = "cat-1",
        sku = "SKU-001", name = "Jersey", unitPrice = 50.0, quantity = 1,
        createdAt = now, updatedAt = now
    )
    private val testCart = Cart(
        id = "cart-1", items = listOf(testItem), createdAt = now, updatedAt = now
    )

    @BeforeEach
    fun setUp() {
        cartRepository = mockk(relaxed = true)
        catalogRepository = mockk(relaxed = true)
        applyCouponUseCase = ApplyCouponUseCase(cartRepository, catalogRepository)
    }

    @Test
    fun `apply valid coupon succeeds`() = runTest {
        coEvery { catalogRepository.findCouponByCode("SAVE10") } returns validCoupon
        coEvery { cartRepository.findById("cart-1") } returns testCart

        val result = applyCouponUseCase.apply("cart-1", "SAVE10")

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrNull()?.code).isEqualTo("SAVE10")
        coVerify { cartRepository.setCoupon("cart-1", "coupon-1") }
    }

    @Test
    fun `apply invalid coupon code returns failure`() = runTest {
        coEvery { catalogRepository.findCouponByCode("INVALID") } returns null

        val result = applyCouponUseCase.apply("cart-1", "INVALID")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("Invalid coupon code")
    }

    @Test
    fun `apply expired coupon returns failure`() = runTest {
        val expiredCoupon = validCoupon.copy(expiresAt = now - 1000L)
        coEvery { catalogRepository.findCouponByCode("EXPIRED") } returns expiredCoupon

        val result = applyCouponUseCase.apply("cart-1", "EXPIRED")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("expired")
    }

    @Test
    fun `apply when cart already has coupon returns failure`() = runTest {
        val cartWithCoupon = testCart.copy(couponId = "existing-coupon")
        coEvery { catalogRepository.findCouponByCode("SAVE10") } returns validCoupon
        coEvery { cartRepository.findById("cart-1") } returns cartWithCoupon

        val result = applyCouponUseCase.apply("cart-1", "SAVE10")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("Only one coupon")
    }

    @Test
    fun `apply when minimum order not met returns failure`() = runTest {
        val smallItem = testItem.copy(unitPrice = 5.0)
        val smallCart = testCart.copy(items = listOf(smallItem))
        coEvery { catalogRepository.findCouponByCode("SAVE10") } returns validCoupon
        coEvery { cartRepository.findById("cart-1") } returns smallCart

        val result = applyCouponUseCase.apply("cart-1", "SAVE10")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("minimum")
    }

    @Test
    fun `apply when cart not found returns failure`() = runTest {
        coEvery { catalogRepository.findCouponByCode("SAVE10") } returns validCoupon
        coEvery { cartRepository.findById("missing") } returns null

        val result = applyCouponUseCase.apply("missing", "SAVE10")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("Cart not found")
    }

    @Test
    fun `remove coupon succeeds`() = runTest {
        val result = applyCouponUseCase.remove("cart-1")

        assertThat(result.isSuccess).isTrue()
        coVerify { cartRepository.setCoupon("cart-1", null) }
    }

    @Test
    fun `apply coupon code is trimmed and uppercased`() = runTest {
        coEvery { catalogRepository.findCouponByCode("SAVE10") } returns validCoupon
        coEvery { cartRepository.findById("cart-1") } returns testCart

        applyCouponUseCase.apply("cart-1", "  save10  ")

        coVerify { catalogRepository.findCouponByCode("SAVE10") }
    }
}
