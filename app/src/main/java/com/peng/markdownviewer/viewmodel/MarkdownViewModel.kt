package com.peng.markdownviewer.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.ExportPalette
import com.peng.markdownviewer.data.ExportRepository
import com.peng.markdownviewer.data.FileRepository
import com.peng.markdownviewer.data.FileType
import com.peng.markdownviewer.data.HistoryRepository
import com.peng.markdownviewer.data.ShareRepository
import com.peng.markdownviewer.data.db.AppDatabase
import com.peng.markdownviewer.data.db.HistoryDao
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class MarkdownUiState {
    data object Idle : MarkdownUiState()
    data object Loading : MarkdownUiState()
    data class Success(val fileName: String, val content: String) : MarkdownUiState()
    data class PlainText(val fileName: String, val content: String) : MarkdownUiState()
    data class PdfReady(val fileName: String, val uri: Uri) : MarkdownUiState()
    data class Error(val message: String) : MarkdownUiState()
}

sealed class ShareState {
    data object Idle : ShareState()
    data object Processing : ShareState()
    data class SaveSuccess(val uri: Uri) : ShareState()
    data class ShareReady(val uri: Uri) : ShareState()
    data class ShareFileReady(val uri: Uri, val mimeType: String) : ShareState()
    data class Error(val message: String) : ShareState()
}

/** 已保存的阅读进度：滚动像素位置 + 当时滚动容器的最大值。 */
data class ReadingProgress(val position: Int, val maxValue: Int)

class MarkdownViewModel(
    application: Application,
    val fileRepository: FileRepository,
    private val shareRepository: ShareRepository,
    val historyRepository: HistoryRepository,
    private val exportRepository: ExportRepository,
    private val historyDao: HistoryDao = AppDatabase.getInstance(application).historyDao(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        FileRepository(application),
        ShareRepository(application),
        HistoryRepository(application),
        ExportRepository(application)
    )

    private val _uiState = MutableStateFlow<MarkdownUiState>(MarkdownUiState.Idle)
    val uiState: StateFlow<MarkdownUiState> = _uiState.asStateFlow()

    private val _shareState = MutableStateFlow<ShareState>(ShareState.Idle)
    val shareState: StateFlow<ShareState> = _shareState.asStateFlow()

    private val _currentUri = MutableStateFlow<Uri?>(null)
    val currentUri: StateFlow<Uri?> = _currentUri.asStateFlow()

    private val _isFavorited = MutableStateFlow(false)
    val isFavorited: StateFlow<Boolean> = _isFavorited.asStateFlow()

    // 当前 URI 是否已持久化权限（false 表示需要复制到本地）
    private val _uriPersisted = MutableStateFlow(false)
    val uriPersisted: StateFlow<Boolean> = _uriPersisted.asStateFlow()

    private val _savedProgress = MutableStateFlow<ReadingProgress?>(null)
    val savedProgress: StateFlow<ReadingProgress?> = _savedProgress.asStateFlow()

    private var currentRecordId: Long? = null

    /**
     * 外部 intent 请求打开文件的事件流。AppNavigation 收集后导航到查看器，
     * 修复 App 停在文档库时 onNewIntent 只加载不跳转的问题。
     */
    private val _fileOpenRequests = MutableSharedFlow<Uri>(extraBufferCapacity = 1)
    val fileOpenRequests: SharedFlow<Uri> = _fileOpenRequests.asSharedFlow()

    fun requestOpen(uri: Uri, persisted: Boolean) {
        loadFile(uri, persisted)
        _fileOpenRequests.tryEmit(uri)
    }

    fun loadFile(uri: Uri, persisted: Boolean = false) {
        _currentUri.value = uri
        _uriPersisted.value = persisted
        _savedProgress.value = null
        currentRecordId = null
        viewModelScope.launch(ioDispatcher) {
            _uiState.value = MarkdownUiState.Loading

            when (fileRepository.getFileType(uri)) {
                FileType.PDF -> {
                    val fileName = fileRepository.getFileDisplayName(uri)
                    _uiState.value = MarkdownUiState.PdfReady(fileName, uri)
                    try {
                        val (md5, fileSize) = fileRepository.computeMd5(uri)
                        recordHistory(uri, fileName, persisted, md5, fileSize, content = null)
                    } catch (_: Exception) { }
                }
                FileType.PLAIN_TEXT, FileType.MARKDOWN -> {
                    try {
                        val readResult = fileRepository.readContent(uri)
                        val fileName = fileRepository.getFileDisplayName(uri)
                        _uiState.value = if (fileRepository.getFileType(uri) == FileType.MARKDOWN) {
                            MarkdownUiState.Success(fileName, readResult.content)
                        } else {
                            MarkdownUiState.PlainText(fileName, readResult.content)
                        }
                        try {
                            recordHistory(
                                uri, fileName, persisted,
                                readResult.md5, readResult.fileSize, readResult.content
                            )
                        } catch (_: Exception) { }
                    } catch (e: Exception) {
                        _uiState.value = MarkdownUiState.Error(e.message ?: "读取文件失败")
                    }
                }
            }
        }
    }

    /** 写入历史记录（MD5 去重）、全文索引，并恢复收藏状态与阅读进度。 */
    private suspend fun recordHistory(
        uri: Uri, fileName: String, persisted: Boolean,
        md5: String, fileSize: Long, content: String?
    ) {
        val (historyUri, localCachePath) = resolveHistoryUri(uri, fileName, persisted, md5)
        historyRepository.addOrUpdateRecord(historyUri, fileName, md5, localCachePath, fileSize, content)
        val record = historyDao.findByUri(historyUri)
        _isFavorited.value = record?.isFavorited ?: false
        currentRecordId = record?.id
        _savedProgress.value = record?.let {
            if (it.scrollPosition > 0 && it.contentLength > 0) {
                ReadingProgress(it.scrollPosition, it.contentLength)
            } else null
        }
    }

    private suspend fun resolveHistoryUri(
        uri: Uri, fileName: String, persisted: Boolean, md5: String
    ): Pair<String, String?> {
        if (persisted) return Pair(uri.toString(), null)

        val existing = historyRepository.findByMd5(md5)
        if (existing != null) return Pair(existing.uri, existing.localCachePath)

        return try {
            val localUri = fileRepository.copyToLocal(uri, fileName)
            Pair(localUri.toString(), localUri.path)
        } catch (_: Exception) {
            Pair(uri.toString(), null)
        }
    }

    fun saveReadingProgress(position: Int, maxValue: Int) {
        val id = currentRecordId ?: return
        if (maxValue <= 0) return
        viewModelScope.launch(ioDispatcher) {
            historyRepository.updateReadingProgress(id, position, maxValue)
        }
    }

    fun reset() {
        _uiState.value = MarkdownUiState.Idle
        _currentUri.value = null
        _uriPersisted.value = false
        _isFavorited.value = false
        _savedProgress.value = null
        currentRecordId = null
    }

    fun toggleFavorite() {
        viewModelScope.launch {
            val uri = _currentUri.value ?: return@launch
            val record = historyDao.findByUri(uri.toString()) ?: return@launch
            historyDao.toggleFavorite(record.id)
            _isFavorited.value = !_isFavorited.value
        }
    }

    fun saveAsImage(bitmap: Bitmap) {
        if (_shareState.value is ShareState.Processing) return
        val fileName = currentFileName() ?: return
        _shareState.value = ShareState.Processing
        viewModelScope.launch {
            shareRepository.saveBitmapToGallery(bitmap, fileName)
                .onSuccess { uri -> _shareState.value = ShareState.SaveSuccess(uri) }
                .onFailure { error -> _shareState.value = ShareState.Error(error.message ?: "保存失败") }
            bitmap.recycle()
        }
    }

    fun shareAsImage(bitmap: Bitmap) {
        if (_shareState.value is ShareState.Processing) return
        val fileName = currentFileName() ?: return
        _shareState.value = ShareState.Processing
        viewModelScope.launch {
            shareRepository.saveBitmapToCache(bitmap, fileName)
                .onSuccess { uri -> _shareState.value = ShareState.ShareReady(uri) }
                .onFailure { error -> _shareState.value = ShareState.Error(error.message ?: "分享失败") }
            bitmap.recycle()
        }
    }

    fun shareFile() {
        if (_shareState.value is ShareState.Processing) return
        val uri = _currentUri.value ?: return
        val fileName = currentFileName() ?: return
        val mimeType = when (_uiState.value) {
            is MarkdownUiState.Success -> "text/markdown"
            is MarkdownUiState.PlainText -> "text/plain"
            is MarkdownUiState.PdfReady -> "application/pdf"
            else -> return
        }

        _shareState.value = ShareState.Processing
        viewModelScope.launch {
            shareRepository.copyFileToCache(uri, fileName)
                .onSuccess { cachedUri ->
                    _shareState.value = ShareState.ShareFileReady(cachedUri, mimeType)
                }
                .onFailure { error ->
                    _shareState.value = ShareState.Error(error.message ?: "分享失败")
                }
        }
    }

    /**
     * 构建当前文档的完整 HTML（内联样式跟随阅读主题与排版设置）。
     * MD 走 GFM 渲染，TXT 转义后包 <pre>。PDF 导出复用该产物。
     */
    fun buildHtml(palette: ExportPalette, fontSizeCss: Float, fontFamilyCss: String): String? {
        val state = _uiState.value
        val fileName = currentFileName() ?: return null
        val body = when (state) {
            is MarkdownUiState.Success -> exportRepository.markdownToHtmlBody(state.content)
            is MarkdownUiState.PlainText -> exportRepository.plainTextToHtmlBody(state.content)
            else -> return null
        }
        return exportRepository.buildHtmlDocument(
            title = fileName,
            body = body,
            palette = palette,
            fontSizeCss = fontSizeCss,
            fontFamilyCss = fontFamilyCss,
        )
    }

    /** 导出为 HTML 文件并调起分享。 */
    fun exportAsHtml(palette: ExportPalette, fontSizeCss: Float, fontFamilyCss: String) {
        if (_shareState.value is ShareState.Processing) return
        val fileName = currentFileName() ?: return
        val html = buildHtml(palette, fontSizeCss, fontFamilyCss) ?: return
        _shareState.value = ShareState.Processing
        viewModelScope.launch(ioDispatcher) {
            exportRepository.saveHtmlToCache(html, fileName)
                .onSuccess { uri ->
                    _shareState.value = ShareState.ShareFileReady(uri, "text/html")
                }
                .onFailure { error ->
                    _shareState.value = ShareState.Error(error.message ?: "导出失败")
                }
        }
    }

    private fun currentFileName(): String? = when (val state = _uiState.value) {
        is MarkdownUiState.Success -> state.fileName
        is MarkdownUiState.PlainText -> state.fileName
        is MarkdownUiState.PdfReady -> state.fileName
        else -> null
    }

    fun resetShareState() {
        _shareState.value = ShareState.Idle
    }

    fun onPermissionDenied() {
        _shareState.value = ShareState.Error("需要存储权限才能保存图片")
    }
}
