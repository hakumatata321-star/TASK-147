package com.eaglepoint.storefront.domain.usecase

import com.eaglepoint.storefront.data.repository.CatalogRepository
import com.eaglepoint.storefront.domain.model.Cart
import com.eaglepoint.storefront.domain.model.PricingResult
import com.eaglepoint.storefront.pricing.PricingEngine
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class CalculatePriceUseCaseTest {

    private lateinit var catalogRepository: CatalogRepository
    private lateinit var pricingEngine: PricingEngine
    private lateinit var calculatePriceUseCase: CalculatePriceUseCase
    private val testDispatcher = StandardTestDispatcher()

    private val now = System.currentTimeMillis()
    private val testCart = Cart(id = "cart-1", items = emptyList(), createdAt = now, updatedAt = now)
    private val expectedResult = PricingResult(
        subtotal = 100.0, discountAmount = 5.0, couponDiscount = 0.0,
        taxAmount = 8.5, taxRate = 0.085, total = 103.5
    )

    @BeforeEach
    fun setUp() {
        catalogRepository = mockk(relaxed = true)
        pricingEngine = mockk(relaxed = true)
        calculatePriceUseCase = CalculatePriceUseCase(catalogRepository, pricingEngine, testDispatcher)
    }

    @Test
    fun `calculates price using active price rules`() = runTest(testDispatcher) {
        coEvery { catalogRepository.getActivePriceRules() } returns emptyList()
        coEvery { catalogRepository.getTaxRate("CA") } returns 0.085
        coEvery { pricingEngine.calculatePrice(testCart, any(), null, 0.085) } returns expectedResult

        val result = calculatePriceUseCase(testCart)

        assertThat(result.total).isEqualTo(103.5)
    }

    @Test
    fun `uses default state CA when none provided`() = runTest(testDispatcher) {
        coEvery { catalogRepository.getActivePriceRules() } returns emptyList()
        coEvery { catalogRepository.getTaxRate(CalculatePriceUseCase.DEFAULT_STATE) } returns 0.08
        coEvery { pricingEngine.calculatePrice(any(), any(), any(), any()) } returns expectedResult

        calculatePriceUseCase(testCart)

        io.mockk.coVerify { catalogRepository.getTaxRate(CalculatePriceUseCase.DEFAULT_STATE) }
    }

    @Test
    fun `uses provided state code for tax rate`() = runTest(testDispatcher) {
        coEvery { catalogRepository.getActivePriceRules() } returns emptyList()
        coEvery { catalogRepository.getTaxRate("TX") } returns 0.0625
        coEvery { pricingEngine.calculatePrice(any(), any(), any(), 0.0625) } returns expectedResult

        calculatePriceUseCase(testCart, "TX")

        io.mockk.coVerify { catalogRepository.getTaxRate("TX") }
    }

    @Test
    fun `fetches coupon when cart has couponId`() = runTest(testDispatcher) {
        val cartWithCoupon = testCart.copy(couponId = "coupon-1")
        coEvery { catalogRepository.getActivePriceRules() } returns emptyList()
        coEvery { catalogRepository.getTaxRate(any()) } returns 0.0
        coEvery { catalogRepository.findCouponById("coupon-1") } returns null
        coEvery { pricingEngine.calculatePrice(any(), any(), null, 0.0) } returns expectedResult

        calculatePriceUseCase(cartWithCoupon)

        io.mockk.coVerify { catalogRepository.findCouponById("coupon-1") }
    }

    @Test
    fun `no coupon fetched when cart has no couponId`() = runTest(testDispatcher) {
        coEvery { catalogRepository.getActivePriceRules() } returns emptyList()
        coEvery { catalogRepository.getTaxRate(any()) } returns 0.0
        coEvery { pricingEngine.calculatePrice(any(), any(), null, 0.0) } returns expectedResult

        calculatePriceUseCase(testCart)

        io.mockk.coVerify(exactly = 0) { catalogRepository.findCouponById(any()) }
    }
}
