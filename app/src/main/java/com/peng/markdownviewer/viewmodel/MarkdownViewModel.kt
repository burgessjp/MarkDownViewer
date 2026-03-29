package com.peng.markdownviewer.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.FileRepository
import com.peng.markdownviewer.data.FileType
import com.peng.markdownviewer.data.HistoryRepository
import com.peng.markdownviewer.data.ShareRepository
import com.peng.markdownviewer.data.db.AppDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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

class MarkdownViewModel(
    application: Application,
    val fileRepository: FileRepository,
    private val shareRepository: ShareRepository,
    val historyRepository: HistoryRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        FileRepository(application),
        ShareRepository(application),
        HistoryRepository(application)
    )

    private val historyDao = AppDatabase.getInstance(application).historyDao()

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

    fun loadFile(uri: Uri, persisted: Boolean = false) {
        _currentUri.value = uri
        _uriPersisted.value = persisted
        viewModelScope.launch(ioDispatcher) {
            _uiState.value = MarkdownUiState.Loading

            when (fileRepository.getFileType(uri)) {
                FileType.PDF -> {
                    val fileName = fileRepository.getFileDisplayName(uri)
                    _uiState.value = MarkdownUiState.PdfReady(fileName, uri)
                    try {
                        val (md5, fileSize) = fileRepository.computeMd5(uri)
                        val (historyUri, localCachePath) = resolveHistoryUri(uri, fileName, persisted, md5)
                        historyRepository.addOrUpdateRecord(historyUri, fileName, md5, localCachePath, fileSize)
                        val record = historyDao.findByUri(historyUri)
                        _isFavorited.value = record?.isFavorited ?: false
                    } catch (_: Exception) { }
                }
                FileType.PLAIN_TEXT -> {
                    try {
                        val readResult = fileRepository.readContent(uri)
                        val fileName = fileRepository.getFileDisplayName(uri)
                        _uiState.value = MarkdownUiState.PlainText(fileName, readResult.content)
                        try {
                            val (historyUri, localCachePath) = resolveHistoryUri(uri, fileName, persisted, readResult.md5)
                            historyRepository.addOrUpdateRecord(historyUri, fileName, readResult.md5, localCachePath, readResult.fileSize)
                            val record = historyDao.findByUri(historyUri)
                            _isFavorited.value = record?.isFavorited ?: false
                        } catch (_: Exception) { }
                    } catch (e: Exception) {
                        _uiState.value = MarkdownUiState.Error(e.message ?: "读取文件失败")
                    }
                }
                FileType.MARKDOWN -> {
                    try {
                        val readResult = fileRepository.readContent(uri)
                        val fileName = fileRepository.getFileDisplayName(uri)
                        _uiState.value = MarkdownUiState.Success(fileName, readResult.content)
                        try {
                            val (historyUri, localCachePath) = resolveHistoryUri(uri, fileName, persisted, readResult.md5)
                            historyRepository.addOrUpdateRecord(historyUri, fileName, readResult.md5, localCachePath, readResult.fileSize)
                            val record = historyDao.findByUri(historyUri)
                            _isFavorited.value = record?.isFavorited ?: false
                        } catch (_: Exception) { }
                    } catch (e: Exception) {
                        _uiState.value = MarkdownUiState.Error(e.message ?: "读取文件失败")
                    }
                }
            }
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

    fun reset() {
        _uiState.value = MarkdownUiState.Idle
        _currentUri.value = null
        _uriPersisted.value = false
        _isFavorited.value = false
    }

    fun toggleFavorite() {
        viewModelScope.launch {
            val uri = _currentUri.value ?: return@launch
            val record = historyDao.findByUri(uri.toString()) ?: return@launch
            historyDao.toggleFavorite(record.id)
            _isFavorited.value = !_isFavorited.value
        }
    }

    fun saveAsImage(view: View, backgroundColor: Int) {
        if (_shareState.value is ShareState.Processing) return
        val state = _uiState.value
        val fileName = when (state) {
            is MarkdownUiState.Success -> state.fileName
            is MarkdownUiState.PlainText -> state.fileName
            else -> return
        }

        _shareState.value = ShareState.Processing
        val bitmapResult = shareRepository.captureBitmap(view, backgroundColor)

        viewModelScope.launch {
            bitmapResult
                .onSuccess { bitmap ->
                    shareRepository.saveBitmapToGallery(bitmap, fileName)
                        .onSuccess { uri ->
                            _shareState.value = ShareState.SaveSuccess(uri)
                        }
                        .onFailure { error ->
                            _shareState.value = ShareState.Error(error.message ?: "保存失败")
                        }
                    bitmap.recycle()
                }
                .onFailure { error ->
                    _shareState.value = ShareState.Error(error.message ?: "生成图片失败")
                }
        }
    }

    fun shareAsImage(view: View, backgroundColor: Int) {
        if (_shareState.value is ShareState.Processing) return
        val state = _uiState.value
        val fileName = when (state) {
            is MarkdownUiState.Success -> state.fileName
            is MarkdownUiState.PlainText -> state.fileName
            else -> return
        }

        _shareState.value = ShareState.Processing
        val bitmapResult = shareRepository.captureBitmap(view, backgroundColor)

        viewModelScope.launch {
            bitmapResult
                .onSuccess { bitmap ->
                    shareRepository.saveBitmapToCache(bitmap, fileName)
                        .onSuccess { uri ->
                            _shareState.value = ShareState.ShareReady(uri)
                        }
                        .onFailure { error ->
                            _shareState.value = ShareState.Error(error.message ?: "分享失败")
                        }
                    bitmap.recycle()
                }
                .onFailure { error ->
                    _shareState.value = ShareState.Error(error.message ?: "生成图片失败")
                }
        }
    }

    fun shareFile() {
        if (_shareState.value is ShareState.Processing) return
        val uri = _currentUri.value ?: return
        val state = _uiState.value
        val fileName = when (state) {
            is MarkdownUiState.Success -> state.fileName
            is MarkdownUiState.PlainText -> state.fileName
            is MarkdownUiState.PdfReady -> state.fileName
            else -> return
        }
        val mimeType = when (state) {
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

    fun resetShareState() {
        _shareState.value = ShareState.Idle
    }

    fun onPermissionDenied() {
        _shareState.value = ShareState.Error("需要存储权限才能保存图片")
    }

    fun saveAsImage(bitmap: Bitmap) {
        if (_shareState.value is ShareState.Processing) return
        val state = _uiState.value
        val fileName = when (state) {
            is MarkdownUiState.Success -> state.fileName
            is MarkdownUiState.PlainText -> state.fileName
            else -> return
        }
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
        val state = _uiState.value
        val fileName = when (state) {
            is MarkdownUiState.Success -> state.fileName
            is MarkdownUiState.PlainText -> state.fileName
            else -> return
        }
        _shareState.value = ShareState.Processing
        viewModelScope.launch {
            shareRepository.saveBitmapToCache(bitmap, fileName)
                .onSuccess { uri -> _shareState.value = ShareState.ShareReady(uri) }
                .onFailure { error -> _shareState.value = ShareState.Error(error.message ?: "分享失败") }
            bitmap.recycle()
        }
    }
}
