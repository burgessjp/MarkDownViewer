package com.peng.markdownviewer.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import com.peng.markdownviewer.data.db.HistoryDao
import com.peng.markdownviewer.data.db.HistoryEntity
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.File

class HistoryRepositoryTest {

    private lateinit var dao: HistoryDao
    private lateinit var context: Context
    private lateinit var repository: HistoryRepository

    @Before
    fun setup() {
        dao = mockk(relaxed = true)
        context = mockk(relaxed = true)

        // Mock Uri.parse for releasePermission
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns mockk(relaxed = true)

        // Mock filesDir for deleteAll
        val fakeFilesDir = File(System.getProperty("java.io.tmpdir"), "test_files")
        every { context.filesDir } returns fakeFilesDir

        // Mock contentResolver for releasePermission
        val contentResolver = mockk<ContentResolver>(relaxed = true)
        every { context.contentResolver } returns contentResolver

        repository = HistoryRepository(dao, context)
    }

    @After
    fun tearDown() {
        unmockkStatic(Uri::class)
    }

    @Test
    fun `addOrUpdateRecord inserts new record when MD5 not found`() = runTest {
        coEvery { dao.findByMd5("abc123") } returns null

        repository.addOrUpdateRecord(
            uri = "content://file/test.md",
            fileName = "test.md",
            contentMd5 = "abc123",
            localCachePath = null,
            fileSize = 100
        )

        coVerify { dao.insert(match { it.contentMd5 == "abc123" && it.fileName == "test.md" }) }
        coVerify(exactly = 0) { dao.updateTimestamp(any(), any(), any()) }
    }

    @Test
    fun `addOrUpdateRecord updates timestamp when MD5 already exists`() = runTest {
        val existing = HistoryEntity(
            id = 1, uri = "content://old", fileName = "old.md",
            contentMd5 = "abc123", fileSize = 100, timestamp = 1000
        )
        coEvery { dao.findByMd5("abc123") } returns existing

        repository.addOrUpdateRecord(
            uri = "content://new",
            fileName = "test.md",
            contentMd5 = "abc123",
            localCachePath = null,
            fileSize = 100
        )

        coVerify { dao.updateTimestamp("abc123", "content://new", any()) }
        coVerify(exactly = 0) { dao.insert(any()) }
    }

    @Test
    fun `findByMd5 returns entity when exists`() = runTest {
        val entity = HistoryEntity(
            id = 1, uri = "content://test", fileName = "test.md",
            contentMd5 = "abc123", fileSize = 100, timestamp = 1000
        )
        coEvery { dao.findByMd5("abc123") } returns entity

        val result = repository.findByMd5("abc123")

        assertNotNull(result)
        assertEquals("test.md", result!!.fileName)
    }

    @Test
    fun `findByMd5 returns null when not exists`() = runTest {
        coEvery { dao.findByMd5("nonexistent") } returns null

        val result = repository.findByMd5("nonexistent")

        assertNull(result)
    }

    @Test
    fun `deleteRecord calls dao delete`() = runTest {
        val entity = HistoryEntity(
            id = 1, uri = "content://test", fileName = "test.md",
            contentMd5 = "abc123", fileSize = 100, timestamp = 1000
        )
        coEvery { dao.delete(entity) } just Runs

        repository.deleteRecord(entity)

        coVerify { dao.delete(entity) }
    }

    @Test
    fun `deleteAll calls dao deleteAll`() = runTest {
        coEvery { dao.getAllOnce() } returns emptyList()
        coEvery { dao.deleteAll() } just Runs

        repository.deleteAll()

        coVerify { dao.deleteAll() }
    }

    @Test
    fun `historyRecords exposes dao flow`() = runTest {
        val entities = listOf(
            HistoryEntity(
                id = 1, uri = "content://test", fileName = "test.md",
                contentMd5 = "abc123", fileSize = 100, timestamp = 1000
            )
        )
        coEvery { dao.getAll() } returns flowOf(entities)

        val repo = HistoryRepository(dao, context)
        val result = repo.historyRecords.first()

        assertEquals(1, result.size)
        assertEquals("test.md", result[0].fileName)
    }
}
