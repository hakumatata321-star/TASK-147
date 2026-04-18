package com.eaglepoint.storefront.domain.usecase

import com.eaglepoint.storefront.data.repository.CartRepository
import com.eaglepoint.storefront.data.repository.CatalogRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class UpdateCartUseCaseTest {

    private lateinit var cartRepository: CartRepository
    private lateinit var catalogRepository: CatalogRepository
    private lateinit var updateCartUseCase: UpdateCartUseCase

    @BeforeEach
    fun setUp() {
        cartRepository = mockk(relaxed = true)
        catalogRepository = mockk(relaxed = true)
        updateCartUseCase = UpdateCartUseCase(cartRepository, catalogRepository)
    }

    @Test
    fun `updateQuantity succeeds when inventory available`() = runTest {
        coEvery { catalogRepository.getAvailableQuantity("cat-1") } returns 10

        val result = updateCartUseCase.updateQuantity("item-1", "cat-1", 3)

        assertThat(result.isSuccess).isTrue()
        coVerify { cartRepository.updateItemQuantity("item-1", 3) }
    }

    @Test
    fun `updateQuantity to 0 removes item`() = runTest {
        val result = updateCartUseCase.updateQuantity("item-1", "cat-1", 0)

        assertThat(result.isSuccess).isTrue()
        coVerify { cartRepository.removeItem("item-1") }
    }

    @Test
    fun `updateQuantity with negative quantity fails`() = runTest {
        val result = updateCartUseCase.updateQuantity("item-1", "cat-1", -1)

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("negative")
    }

    @Test
    fun `updateQuantity fails when insufficient inventory`() = runTest {
        coEvery { catalogRepository.getAvailableQuantity("cat-1") } returns 2

        val result = updateCartUseCase.updateQuantity("item-1", "cat-1", 5)

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("Insufficient inventory")
    }

    @Test
    fun `removeItem removes item from cart`() = runTest {
        val result = updateCartUseCase.removeItem("item-1")

        assertThat(result.isSuccess).isTrue()
        coVerify { cartRepository.removeItem("item-1") }
    }

    @Test
    fun `clearCart clears all items`() = runTest {
        val result = updateCartUseCase.clearCart("cart-1")

        assertThat(result.isSuccess).isTrue()
        coVerify { cartRepository.clearCart("cart-1") }
    }
}
