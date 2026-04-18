package com.eaglepoint.storefront.data.repository

import com.eaglepoint.storefront.data.db.dao.CatalogItemDao
import com.eaglepoint.storefront.data.db.dao.CouponDao
import com.eaglepoint.storefront.data.db.dao.InventorySnapshotDao
import com.eaglepoint.storefront.data.db.dao.PriceRuleDao
import com.eaglepoint.storefront.data.db.dao.TaxRateDao
import com.eaglepoint.storefront.data.db.entity.CatalogItemEntity
import com.eaglepoint.storefront.data.db.entity.CouponEntity
import com.eaglepoint.storefront.data.db.entity.TaxRateEntity
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class CatalogRepositoryTest {

    private lateinit var catalogItemDao: CatalogItemDao
    private lateinit var inventorySnapshotDao: InventorySnapshotDao
    private lateinit var priceRuleDao: PriceRuleDao
    private lateinit var couponDao: CouponDao
    private lateinit var taxRateDao: TaxRateDao
    private lateinit var catalogRepository: CatalogRepository
    private val testDispatcher = StandardTestDispatcher()

    private val now = System.currentTimeMillis()
    private val catalogItemEntity = CatalogItemEntity(
        id = "item-1", sku = "SKU-001", name = "Jersey",
        description = "Team jersey", price = 49.99,
        imageUrl = null, category = "Apparel", isActive = true,
        sourceRuleId = null, batchVersionId = null,
        createdAt = now, updatedAt = now
    )
    private val couponEntity = CouponEntity(
        id = "coupon-1", code = "SAVE10",
        description = "10% off", discountPercent = 10.0,
        discountAmount = null, minOrderAmount = 0.0,
        maxUses = 100, currentUses = 5, isActive = true,
        expiresAt = null, createdAt = now, updatedAt = now
    )

    @BeforeEach
    fun setUp() {
        catalogItemDao = mockk(relaxed = true)
        inventorySnapshotDao = mockk(relaxed = true)
        priceRuleDao = mockk(relaxed = true)
        couponDao = mockk(relaxed = true)
        taxRateDao = mockk(relaxed = true)
        catalogRepository = CatalogRepository(
            catalogItemDao, inventorySnapshotDao, priceRuleDao, couponDao, taxRateDao, testDispatcher
        )
    }

    @Test
    fun `findItemById returns item when found`() = runTest(testDispatcher) {
        coEvery { catalogItemDao.findById("item-1") } returns catalogItemEntity

        val result = catalogRepository.findItemById("item-1")

        assertThat(result).isNotNull()
        assertThat(result!!.sku).isEqualTo("SKU-001")
        assertThat(result.price).isEqualTo(49.99)
    }

    @Test
    fun `findItemById returns null when not found`() = runTest(testDispatcher) {
        coEvery { catalogItemDao.findById("missing") } returns null

        val result = catalogRepository.findItemById("missing")

        assertThat(result).isNull()
    }

    @Test
    fun `findItemBySku returns item when found`() = runTest(testDispatcher) {
        coEvery { catalogItemDao.findBySku("SKU-001") } returns catalogItemEntity

        val result = catalogRepository.findItemBySku("SKU-001")

        assertThat(result).isNotNull()
        assertThat(result!!.id).isEqualTo("item-1")
    }

    @Test
    fun `getActiveItems returns flow of catalog items`() = runTest(testDispatcher) {
        every { catalogItemDao.getActive() } returns flowOf(listOf(catalogItemEntity))

        val result = catalogRepository.getActiveItems().first()

        assertThat(result).hasSize(1)
        assertThat(result[0].name).isEqualTo("Jersey")
    }

    @Test
    fun `getAvailableQuantity returns quantity from dao`() = runTest(testDispatcher) {
        coEvery { inventorySnapshotDao.getAvailableQuantity("item-1") } returns 42

        val qty = catalogRepository.getAvailableQuantity("item-1")

        assertThat(qty).isEqualTo(42)
    }

    @Test
    fun `getAvailableQuantity returns zero when dao returns null`() = runTest(testDispatcher) {
        coEvery { inventorySnapshotDao.getAvailableQuantity("item-x") } returns null

        val qty = catalogRepository.getAvailableQuantity("item-x")

        assertThat(qty).isEqualTo(0)
    }

    @Test
    fun `findCouponByCode returns coupon when found`() = runTest(testDispatcher) {
        coEvery { couponDao.findByCode("SAVE10") } returns couponEntity

        val result = catalogRepository.findCouponByCode("SAVE10")

        assertThat(result).isNotNull()
        assertThat(result!!.code).isEqualTo("SAVE10")
        assertThat(result.discountPercent).isEqualTo(10.0)
    }

    @Test
    fun `findCouponByCode returns null when not found`() = runTest(testDispatcher) {
        coEvery { couponDao.findByCode("EXPIRED") } returns null

        val result = catalogRepository.findCouponByCode("EXPIRED")

        assertThat(result).isNull()
    }

    @Test
    fun `getTaxRate returns rate for known state`() = runTest(testDispatcher) {
        val taxRate = TaxRateEntity(
            id = "tax-1", stateCode = "CA", stateName = "California",
            rate = 0.0725, isActive = true, createdAt = now, updatedAt = now
        )
        coEvery { taxRateDao.findByStateCode("CA") } returns taxRate

        val rate = catalogRepository.getTaxRate("CA")

        assertThat(rate).isEqualTo(0.0725)
    }

    @Test
    fun `getTaxRate returns zero when state not found`() = runTest(testDispatcher) {
        coEvery { taxRateDao.findByStateCode("XX") } returns null

        val rate = catalogRepository.getTaxRate("XX")

        assertThat(rate).isEqualTo(0.0)
    }

    @Test
    fun `incrementCouponUsage delegates to dao`() = runTest(testDispatcher) {
        catalogRepository.incrementCouponUsage("coupon-1")

        coVerify { couponDao.incrementUsage(eq("coupon-1"), any()) }
    }
}
