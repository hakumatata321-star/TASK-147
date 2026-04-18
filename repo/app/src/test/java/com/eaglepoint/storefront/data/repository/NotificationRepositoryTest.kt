package com.eaglepoint.storefront.data.repository

import com.eaglepoint.storefront.data.db.dao.NotificationDao
import com.eaglepoint.storefront.data.db.dao.NotificationTemplateDao
import com.eaglepoint.storefront.data.db.entity.NotificationEntity
import com.eaglepoint.storefront.domain.model.Notification
import com.eaglepoint.storefront.domain.model.NotificationEventType
import com.eaglepoint.storefront.domain.model.NotificationStatus
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class NotificationRepositoryTest {

    private lateinit var notificationDao: NotificationDao
    private lateinit var templateDao: NotificationTemplateDao
    private lateinit var notificationRepository: NotificationRepository
    private val testDispatcher = StandardTestDispatcher()

    private val now = System.currentTimeMillis()
    private val notifEntity = NotificationEntity(
        id = "notif-1", recipientId = "user-1", templateId = null,
        eventType = NotificationEventType.ORDER_CONFIRMATION.name,
        title = "Order Placed", content = "Your order was placed.",
        status = NotificationStatus.DELIVERED.name,
        retryCount = 0, maxRetries = 3, isRead = false,
        createdAt = now, updatedAt = now
    )
    private val testNotification = Notification(
        id = "notif-1", recipientId = "user-1",
        eventType = NotificationEventType.ORDER_CONFIRMATION,
        title = "Order Placed", content = "Your order was placed.",
        status = NotificationStatus.PENDING,
        createdAt = now, updatedAt = now
    )

    @BeforeEach
    fun setUp() {
        notificationDao = mockk(relaxed = true)
        templateDao = mockk(relaxed = true)
        notificationRepository = NotificationRepository(notificationDao, templateDao, testDispatcher)
    }

    @Test
    fun `insert persists notification`() = runTest(testDispatcher) {
        val entitySlot = slot<NotificationEntity>()
        coEvery { notificationDao.insert(capture(entitySlot)) } returns Unit

        notificationRepository.insert(testNotification)

        assertThat(entitySlot.captured.id).isEqualTo("notif-1")
        assertThat(entitySlot.captured.recipientId).isEqualTo("user-1")
    }

    @Test
    fun `getByRecipient returns flow of notifications`() = runTest(testDispatcher) {
        every { notificationDao.getByRecipient("user-1", 50, 0) } returns flowOf(listOf(notifEntity))

        val result = notificationRepository.getByRecipient("user-1").first()

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("notif-1")
    }

    @Test
    fun `getUnreadByRecipient returns unread notifications`() = runTest(testDispatcher) {
        every { notificationDao.getUnreadByRecipient("user-1") } returns flowOf(listOf(notifEntity))

        val result = notificationRepository.getUnreadByRecipient("user-1").first()

        assertThat(result).hasSize(1)
        assertThat(result[0].isRead).isFalse()
    }

    @Test
    fun `getUnreadCount returns count`() = runTest(testDispatcher) {
        every { notificationDao.getUnreadCount("user-1") } returns flowOf(3)

        val count = notificationRepository.getUnreadCount("user-1").first()

        assertThat(count).isEqualTo(3)
    }

    @Test
    fun `markRead calls dao with correct id`() = runTest(testDispatcher) {
        notificationRepository.markRead("notif-1")

        coVerify { notificationDao.markRead(eq("notif-1"), any()) }
    }

    @Test
    fun `markAllRead calls dao for recipient`() = runTest(testDispatcher) {
        notificationRepository.markAllRead("user-1")

        coVerify { notificationDao.markAllRead(eq("user-1"), any()) }
    }
}
