package com.peng.markdownviewer.viewmodel

import android.app.Application
import com.peng.markdownviewer.data.HistoryRepository
import com.peng.markdownviewer.data.db.HistoryEntity
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    private lateinit var application: Application
    private lateinit var repository: HistoryRepository
    private lateinit var viewModel: HistoryViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        application = mockk(relaxed = true)
        repository = mockk(relaxed = true)
        every { repository.historyRecords } returns flowOf(emptyList())
        viewModel = HistoryViewModel(application, repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `historyRecords initially empty`() = runTest {
        assertEquals(emptyList<HistoryEntity>(), viewModel.historyRecords.value)
    }

    @Test
    fun `deleteRecord delegates to repository`() = runTest {
        val entity = HistoryEntity(
            id = 1, uri = "content://test", fileName = "test.md",
            contentMd5 = "abc123", fileSize = 100, timestamp = 1000
        )
        coEvery { repository.deleteRecord(entity) } just Runs

        viewModel.deleteRecord(entity)

        coVerify { repository.deleteRecord(entity) }
    }

    @Test
    fun `deleteByUri delegates to repository`() = runTest {
        coEvery { repository.deleteByUri("content://test") } just Runs

        viewModel.deleteByUri("content://test")

        coVerify { repository.deleteByUri("content://test") }
    }

    @Test
    fun `deleteAll delegates to repository`() = runTest {
        coEvery { repository.deleteAll() } just Runs

        viewModel.deleteAll()

        coVerify { repository.deleteAll() }
    }
}
