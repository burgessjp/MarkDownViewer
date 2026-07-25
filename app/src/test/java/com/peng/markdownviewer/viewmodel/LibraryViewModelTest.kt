package com.peng.markdownviewer.viewmodel

import android.app.Application
import com.peng.markdownviewer.data.HistoryRepository
import com.peng.markdownviewer.data.ShareRepository
import com.peng.markdownviewer.data.db.HistoryDao
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.data.db.HistoryFtsContent
import com.peng.markdownviewer.data.db.TagDao
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {

    private lateinit var application: Application
    private lateinit var historyDao: HistoryDao
    private lateinit var tagDao: TagDao
    private lateinit var repository: HistoryRepository
    private lateinit var shareRepository: ShareRepository
    private lateinit var viewModel: LibraryViewModel
    private val testDispatcher = StandardTestDispatcher()

    private val doc1 = HistoryEntity(
        id = 1, uri = "file:///a.md", fileName = "a.md",
        contentMd5 = "md5_a", timestamp = 1000L
    )
    private val doc2 = HistoryEntity(
        id = 2, uri = "file:///b.md", fileName = "b.md",
        contentMd5 = "md5_b", timestamp = 2000L
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        application = mockk(relaxed = true)
        historyDao = mockk(relaxed = true)
        tagDao = mockk(relaxed = true)
        repository = mockk(relaxed = true)
        shareRepository = mockk(relaxed = true)

        every { historyDao.getAll() } returns flowOf(listOf(doc1, doc2))
        every { historyDao.getFavorites() } returns flowOf(emptyList())
        every { tagDao.getAll() } returns flowOf(emptyList())
        coEvery { tagDao.getTagsForDocument(any()) } returns emptyList()
        coEvery { historyDao.getAllFtsContent() } returns listOf(
            HistoryFtsContent(docId = 1, fileName = "a.md", content = "hello world foo"),
            HistoryFtsContent(docId = 2, fileName = "b.md", content = "nothing here"),
        )

        viewModel = LibraryViewModel(
            application, historyDao, tagDao, repository, shareRepository,
            ioDispatcher = testDispatcher, searchDebounceMs = 0,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `search filters by content and attaches highlighted snippet`() = runTest(testDispatcher) {
        val job = launch { viewModel.documents.collect {} }
        advanceUntilIdle()

        viewModel.setSearchQuery("hello")
        advanceUntilIdle()

        val docs = viewModel.documents.value
        assertEquals(1, docs.size)
        assertEquals(1L, docs[0].document.id)
        assertTrue(docs[0].snippet!!.contains("《hello》"))
        job.cancel()
    }

    @Test
    fun `search matches file name even when content does not match`() = runTest(testDispatcher) {
        val job = launch { viewModel.documents.collect {} }
        advanceUntilIdle()

        viewModel.setSearchQuery("b.md")
        advanceUntilIdle()

        val docs = viewModel.documents.value
        assertEquals(1, docs.size)
        assertEquals(2L, docs[0].document.id)
        assertEquals(null, docs[0].snippet)
        job.cancel()
    }

    @Test
    fun `toggleSelection enters selection mode and clearSelection exits`() = runTest(testDispatcher) {
        val job = launch { viewModel.documents.collect {} }
        val selJob = launch { viewModel.selectionMode.collect {} }
        advanceUntilIdle()

        assertEquals(false, viewModel.selectionMode.value)
        viewModel.toggleSelection(1L)
        advanceUntilIdle()
        assertEquals(true, viewModel.selectionMode.value)
        assertEquals(setOf(1L), viewModel.selectedIds.value)

        viewModel.clearSelection()
        advanceUntilIdle()
        assertEquals(false, viewModel.selectionMode.value)
        job.cancel()
        selJob.cancel()
    }

    @Test
    fun `deleteSelected deletes every selected record and clears selection`() = runTest(testDispatcher) {
        val job = launch { viewModel.documents.collect {} }
        advanceUntilIdle()

        viewModel.toggleSelection(1L)
        viewModel.toggleSelection(2L)
        advanceUntilIdle()
        viewModel.deleteSelected()
        advanceUntilIdle()

        coVerify { repository.deleteRecord(doc1) }
        coVerify { repository.deleteRecord(doc2) }
        assertEquals(emptySet<Long>(), viewModel.selectedIds.value)
        job.cancel()
    }

    @Test
    fun `favoriteSelected favorites all when any is not favorited`() = runTest(testDispatcher) {
        val job = launch { viewModel.documents.collect {} }
        advanceUntilIdle()

        viewModel.toggleSelection(1L)
        viewModel.toggleSelection(2L)
        advanceUntilIdle()
        viewModel.favoriteSelected()
        advanceUntilIdle()

        coVerify { historyDao.setFavorite(1L, true) }
        coVerify { historyDao.setFavorite(2L, true) }
        job.cancel()
    }

    @Test
    fun `addTagToSelected inserts cross ref for each selected doc`() = runTest(testDispatcher) {
        val job = launch { viewModel.documents.collect {} }
        advanceUntilIdle()

        viewModel.toggleSelection(1L)
        viewModel.toggleSelection(2L)
        advanceUntilIdle()
        viewModel.addTagToSelected(9L)
        advanceUntilIdle()

        coVerify { tagDao.insertCrossRef(match { it.documentId == 1L && it.tagId == 9L }) }
        coVerify { tagDao.insertCrossRef(match { it.documentId == 2L && it.tagId == 9L }) }
        job.cancel()
    }
}
