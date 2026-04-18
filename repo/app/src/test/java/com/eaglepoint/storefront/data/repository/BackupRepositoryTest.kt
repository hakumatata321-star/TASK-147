package com.eaglepoint.storefront.data.repository

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import com.eaglepoint.storefront.data.db.StorefrontDatabase
import com.eaglepoint.storefront.security.ChecksumUtil
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream

class BackupRepositoryTest {

    private lateinit var database: StorefrontDatabase
    private lateinit var context: Context
    private lateinit var contentResolver: ContentResolver
    private lateinit var backupRepository: BackupRepository
    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() {
        database = mockk(relaxed = true)
        contentResolver = mockk(relaxed = true)
        context = mockk(relaxed = true)
        every { context.contentResolver } returns contentResolver
        backupRepository = BackupRepository(database, context, testDispatcher)
    }

    @Test
    fun `verifyBackup returns true when checksum matches`() = runTest(testDispatcher) {
        val testData = "backup content data".toByteArray()
        val uri = mockk<Uri>()
        every { contentResolver.openInputStream(uri) } returns ByteArrayInputStream(testData)

        val expectedChecksum = ChecksumUtil.computeSha256(ByteArrayInputStream(testData))
        val result = backupRepository.verifyBackup(uri, expectedChecksum)

        assertThat(result).isTrue()
    }

    @Test
    fun `verifyBackup returns false when checksum does not match`() = runTest(testDispatcher) {
        val uri = mockk<Uri>()
        every { contentResolver.openInputStream(uri) } returns ByteArrayInputStream("some data".toByteArray())

        val result = backupRepository.verifyBackup(uri, "wrongchecksum")

        assertThat(result).isFalse()
    }

    @Test
    fun `verifyBackup returns false when stream is null`() = runTest(testDispatcher) {
        val uri = mockk<Uri>()
        every { contentResolver.openInputStream(uri) } returns null

        val result = backupRepository.verifyBackup(uri, "anychecksum")

        assertThat(result).isFalse()
    }

    @Test
    fun `readMetadata returns null when stream is null`() = runTest(testDispatcher) {
        val uri = mockk<Uri>()
        every { contentResolver.openInputStream(uri) } returns null

        val result = backupRepository.readMetadata(uri)

        assertThat(result).isNull()
    }

    @Test
    fun `readMetadata returns null on malformed JSON`() = runTest(testDispatcher) {
        val uri = mockk<Uri>()
        every { contentResolver.openInputStream(uri) } returns ByteArrayInputStream("not valid json".toByteArray())

        val result = backupRepository.readMetadata(uri)

        assertThat(result).isNull()
    }
}
