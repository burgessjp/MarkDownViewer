package com.peng.markdownviewer.viewmodel

import android.app.Application
import android.net.Uri
import com.peng.markdownviewer.data.ExportRepository
import com.peng.markdownviewer.data.FileRepository
import com.peng.markdownviewer.data.FileType
import com.peng.markdownviewer.data.HistoryRepository
import com.peng.markdownviewer.data.ReadResult
import com.peng.markdownviewer.data.ShareRepository
import com.peng.markdownviewer.data.db.HistoryDao
import com.peng.markdownviewer.data.db.HistoryEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class MarkdownViewModelTest {

    private lateinit var application: Application
    private lateinit var fileRepository: FileRepository
    private lateinit var shareRepository: ShareRepository
    private lateinit var historyRepository: HistoryRepository
    private lateinit var exportRepository: ExportRepository
    private lateinit var historyDao: HistoryDao
    private lateinit var viewModel: MarkdownViewModel
    private val testDispatcher = StandardTestDispatcher()
    private val testUri: Uri = mockk(relaxed = true)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        // Mock Uri.parse used in resolveHistoryUri
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns mockk(relaxed = true)

        application = mockk(relaxed = true)
        fileRepository = mockk(relaxed = true)
        shareRepository = mockk(relaxed = true)
        historyRepository = mockk(relaxed = true)
        exportRepository = mockk(relaxed = true)
        historyDao = mockk(relaxed = true)
        viewModel = MarkdownViewModel(
            application, fileRepository, shareRepository, historyRepository,
            exportRepository, historyDao = historyDao,
            ioDispatcher = testDispatcher
        )

        every { testUri.toString() } returns "content://test/file.md"
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic(Uri::class)
    }

    @Test
    fun `initial state is Idle`() {
        assertTrue(viewModel.uiState.value is MarkdownUiState.Idle)
    }

    @Test
    fun `loadFile with markdown file transitions to Success`() = runTest(testDispatcher) {
        every { fileRepository.getFileType(testUri) } returns FileType.MARKDOWN
        every { fileRepository.readContent(testUri) } returns ReadResult("# Hello", "md5abc", 7)
        every { fileRepository.getFileDisplayName(testUri) } returns "test.md"
        coEvery { historyRepository.findByMd5(any()) } returns null
        coEvery { historyRepository.addOrUpdateRecord(any(), any(), any(), any(), any(), any()) } returns Unit

        viewModel.loadFile(testUri, persisted = true)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("Expected Success but got $state", state is MarkdownUiState.Success)
        assertEquals("test.md", (state as MarkdownUiState.Success).fileName)
        assertEquals("# Hello", state.content)
    }

    @Test
    fun `loadFile with plain text file transitions to PlainText`() = runTest(testDispatcher) {
        every { fileRepository.getFileType(testUri) } returns FileType.PLAIN_TEXT
        every { fileRepository.readContent(testUri) } returns ReadResult("plain text", "md5def", 10)
        every { fileRepository.getFileDisplayName(testUri) } returns "readme.txt"
        coEvery { historyRepository.addOrUpdateRecord(any(), any(), any(), any(), any(), any()) } returns Unit

        viewModel.loadFile(testUri, persisted = true)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("Expected PlainText but got $state", state is MarkdownUiState.PlainText)
        assertEquals("readme.txt", (state as MarkdownUiState.PlainText).fileName)
    }

    @Test
    fun `loadFile with PDF transitions to PdfReady`() = runTest(testDispatcher) {
        every { fileRepository.getFileType(testUri) } returns FileType.PDF
        every { fileRepository.getFileDisplayName(testUri) } returns "doc.pdf"
        every { fileRepository.computeMd5(testUri) } returns Pair("md5pdf", 1024)
        coEvery { historyRepository.addOrUpdateRecord(any(), any(), any(), any(), any(), any()) } returns Unit

        viewModel.loadFile(testUri, persisted = true)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("Expected PdfReady but got $state", state is MarkdownUiState.PdfReady)
        assertEquals("doc.pdf", (state as MarkdownUiState.PdfReady).fileName)
    }

    @Test
    fun `loadFile with read error transitions to Error`() = runTest(testDispatcher) {
        every { fileRepository.getFileType(testUri) } returns FileType.MARKDOWN
        every { fileRepository.readContent(testUri) } throws RuntimeException("File not found")

        viewModel.loadFile(testUri)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("Expected Error but got $state", state is MarkdownUiState.Error)
        assertEquals("File not found", (state as MarkdownUiState.Error).message)
    }

    @Test
    fun `loadFile records history with correct MD5`() = runTest(testDispatcher) {
        every { fileRepository.getFileType(testUri) } returns FileType.MARKDOWN
        every { fileRepository.readContent(testUri) } returns ReadResult("# Test", "unique_md5", 6)
        every { fileRepository.getFileDisplayName(testUri) } returns "test.md"
        coEvery { historyRepository.findByMd5("unique_md5") } returns null
        coEvery { historyRepository.addOrUpdateRecord(any(), any(), any(), any(), any(), any()) } returns Unit

        viewModel.loadFile(testUri, persisted = true)
        advanceUntilIdle()

        coVerify {
            historyRepository.addOrUpdateRecord(
                uri = "content://test/file.md",
                fileName = "test.md",
                contentMd5 = "unique_md5",
                localCachePath = null,
                fileSize = 6,
                content = "# Test"
            )
        }
    }

    @Test
    fun `reset clears state to Idle`() {
        viewModel.reset()

        assertTrue(viewModel.uiState.value is MarkdownUiState.Idle)
        assertEquals(null, viewModel.currentUri.value)
        assertEquals(false, viewModel.uriPersisted.value)
    }

    @Test
    fun `currentUri is updated on loadFile`() = runTest(testDispatcher) {
        every { fileRepository.getFileType(testUri) } returns FileType.MARKDOWN
        every { fileRepository.readContent(testUri) } returns ReadResult("content", "md5", 7)
        every { fileRepository.getFileDisplayName(testUri) } returns "test.md"
        coEvery { historyRepository.addOrUpdateRecord(any(), any(), any(), any(), any(), any()) } returns Unit

        viewModel.loadFile(testUri, persisted = true)
        advanceUntilIdle()

        assertEquals(testUri, viewModel.currentUri.value)
        assertEquals(true, viewModel.uriPersisted.value)
    }

    @Test
    fun `shareState initial is Idle`() {
        assertTrue(viewModel.shareState.value is ShareState.Idle)
    }

    @Test
    fun `resetShareState sets state to Idle`() {
        viewModel.resetShareState()
        assertTrue(viewModel.shareState.value is ShareState.Idle)
    }

    @Test
    fun `onPermissionDenied sets shareState to Error`() {
        viewModel.onPermissionDenied()
        val state = viewModel.shareState.value
        assertTrue(state is ShareState.Error)
        assertEquals("需要存储权限才能保存图片", (state as ShareState.Error).message)
    }

    private fun stubMarkdownLoad(md5: String) {
        every { fileRepository.getFileType(testUri) } returns FileType.MARKDOWN
        every { fileRepository.readContent(testUri) } returns ReadResult("# Test", md5, 6)
        every { fileRepository.getFileDisplayName(testUri) } returns "test.md"
        coEvery { historyRepository.findByMd5(md5) } returns null
        coEvery { historyRepository.addOrUpdateRecord(any(), any(), any(), any(), any(), any()) } returns Unit
    }

    @Test
    fun `loadFile restores saved reading progress from record`() = runTest(testDispatcher) {
        stubMarkdownLoad("md5_progress")
        coEvery { historyDao.findByUri("content://test/file.md") } returns HistoryEntity(
            id = 7, uri = "content://test/file.md", fileName = "test.md",
            contentMd5 = "md5_progress", timestamp = 1L,
            scrollPosition = 100, contentLength = 1000,
        )

        viewModel.loadFile(testUri, persisted = true)
        advanceUntilIdle()

        assertEquals(ReadingProgress(100, 1000), viewModel.savedProgress.value)
    }

    @Test
    fun `loadFile yields no progress when record has none`() = runTest(testDispatcher) {
        stubMarkdownLoad("md5_no_progress")
        coEvery { historyDao.findByUri("content://test/file.md") } returns HistoryEntity(
            id = 8, uri = "content://test/file.md", fileName = "test.md",
            contentMd5 = "md5_no_progress", timestamp = 1L,
        )

        viewModel.loadFile(testUri, persisted = true)
        advanceUntilIdle()

        assertEquals(null, viewModel.savedProgress.value)
    }

    @Test
    fun `saveReadingProgress persists via repository for current record`() = runTest(testDispatcher) {
        stubMarkdownLoad("md5_save")
        coEvery { historyDao.findByUri("content://test/file.md") } returns HistoryEntity(
            id = 9, uri = "content://test/file.md", fileName = "test.md",
            contentMd5 = "md5_save", timestamp = 1L,
        )

        viewModel.loadFile(testUri, persisted = true)
        advanceUntilIdle()
        viewModel.saveReadingProgress(50, 500)
        advanceUntilIdle()

        coVerify { historyRepository.updateReadingProgress(9L, 50, 500) }
    }

    @Test
    fun `saveReadingProgress ignores invalid max value`() = runTest(testDispatcher) {
        stubMarkdownLoad("md5_save_zero")
        coEvery { historyDao.findByUri("content://test/file.md") } returns HistoryEntity(
            id = 10, uri = "content://test/file.md", fileName = "test.md",
            contentMd5 = "md5_save_zero", timestamp = 1L,
        )

        viewModel.loadFile(testUri, persisted = true)
        advanceUntilIdle()
        viewModel.saveReadingProgress(50, 0)
        advanceUntilIdle()

        coVerify(exactly = 0) { historyRepository.updateReadingProgress(any(), any(), any()) }
    }
}
