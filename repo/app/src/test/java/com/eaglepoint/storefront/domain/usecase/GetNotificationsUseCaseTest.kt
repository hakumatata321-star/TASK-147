package com.eaglepoint.storefront.domain.usecase

import com.eaglepoint.storefront.data.repository.NotificationRepository
import com.eaglepoint.storefront.domain.model.Notification
import com.eaglepoint.storefront.domain.model.NotificationEventType
import com.eaglepoint.storefront.domain.model.NotificationStatus
import com.google.common.truth.Truth.assertThat
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class GetNotificationsUseCaseTest {

    private lateinit var notificationRepository: NotificationRepository
    private lateinit var getNotificationsUseCase: GetNotificationsUseCase

    private val now = System.currentTimeMillis()
    private val sampleNotification = Notification(
        id = "notif-1", recipientId = "user-1",
        eventType = NotificationEventType.ORDER_CONFIRMATION,
        title = "Order Confirmed", content = "Your order has been placed.",
        status = NotificationStatus.DELIVERED, isRead = false,
        createdAt = now, updatedAt = now
    )

    @BeforeEach
    fun setUp() {
        notificationRepository = mockk(relaxed = true)
        getNotificationsUseCase = GetNotificationsUseCase(notificationRepository)
    }

    @Test
    fun `getAll returns notifications for recipient`() = runTest {
        every { notificationRepository.getByRecipient("user-1", 50, 0) } returns flowOf(listOf(sampleNotification))

        val result = getNotificationsUseCase.getAll("user-1").first()

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo("notif-1")
    }

    @Test
    fun `getUnread returns only unread notifications`() = runTest {
        every { notificationRepository.getUnreadByRecipient("user-1") } returns flowOf(listOf(sampleNotification))

        val result = getNotificationsUseCase.getUnread("user-1").first()

        assertThat(result).hasSize(1)
        assertThat(result[0].isRead).isFalse()
    }

    @Test
    fun `getUnreadCount returns count flow`() = runTest {
        every { notificationRepository.getUnreadCount("user-1") } returns flowOf(3)

        val result = getNotificationsUseCase.getUnreadCount("user-1").first()

        assertThat(result).isEqualTo(3)
    }

    @Test
    fun `markRead calls repository markRead`() = runTest {
        getNotificationsUseCase.markRead("notif-1")

        coVerify { notificationRepository.markRead("notif-1") }
    }

    @Test
    fun `markAllRead calls repository markAllRead`() = runTest {
        getNotificationsUseCase.markAllRead("user-1")

        coVerify { notificationRepository.markAllRead("user-1") }
    }

    @Test
    fun `getAll with empty result returns empty list`() = runTest {
        every { notificationRepository.getByRecipient("user-2", any(), any()) } returns flowOf(emptyList())

        val result = getNotificationsUseCase.getAll("user-2").first()

        assertThat(result).isEmpty()
    }
}
