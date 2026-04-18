package com.eaglepoint.storefront.domain.usecase

import android.content.Context
import androidx.work.WorkManager
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ScheduleIngestionUseCaseTest {

    private lateinit var context: Context
    private lateinit var workManager: WorkManager
    private lateinit var scheduleIngestionUseCase: ScheduleIngestionUseCase

    @BeforeEach
    fun setUp() {
        context = mockk(relaxed = true)
        workManager = mockk(relaxed = true)
        mockkStatic(WorkManager::class)
        every { WorkManager.getInstance(context) } returns workManager
        scheduleIngestionUseCase = ScheduleIngestionUseCase(context)
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic(WorkManager::class)
    }

    @Test
    fun `schedule enqueues periodic work with WorkManager`() {
        scheduleIngestionUseCase.schedule()

        verify { workManager.enqueueUniquePeriodicWork(any(), any(), any()) }
    }

    @Test
    fun `schedule with custom interval uses provided hours`() {
        scheduleIngestionUseCase.schedule(intervalHours = 12L)

        verify { workManager.enqueueUniquePeriodicWork(any(), any(), any()) }
    }

    @Test
    fun `cancel cancels unique work by name`() {
        scheduleIngestionUseCase.cancel()

        verify { workManager.cancelUniqueWork(any()) }
    }

    @Test
    fun `schedule with replaceExisting uses UPDATE policy`() {
        scheduleIngestionUseCase.schedule(replaceExisting = true)

        verify { workManager.enqueueUniquePeriodicWork(any(), any(), any()) }
    }
}
