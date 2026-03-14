package com.peng.markdownviewer.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.FileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class MarkdownUiState {
    data object Idle : MarkdownUiState()
    data object Loading : MarkdownUiState()
    data class Success(val fileName: String, val content: String) : MarkdownUiState()
    data class Error(val message: String) : MarkdownUiState()
}

class MarkdownViewModel(application: Application) : AndroidViewModel(application) {

    private val fileRepository = FileRepository(application)

    private val _uiState = MutableStateFlow<MarkdownUiState>(MarkdownUiState.Idle)
    val uiState: StateFlow<MarkdownUiState> = _uiState.asStateFlow()

    private val _currentUri = MutableStateFlow<Uri?>(null)
    val currentUri: StateFlow<Uri?> = _currentUri.asStateFlow()

    // 当前 URI 是否已持久化权限（false 表示需要复制到本地）
    private val _uriPersisted = MutableStateFlow(false)
    val uriPersisted: StateFlow<Boolean> = _uriPersisted.asStateFlow()

    fun loadFile(uri: Uri, persisted: Boolean = false) {
        _currentUri.value = uri
        _uriPersisted.value = persisted
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = MarkdownUiState.Loading

            fileRepository.readMarkdownFile(uri)
                .onSuccess { file ->
                    _uiState.value = MarkdownUiState.Success(file.fileName, file.content)
                }
                .onFailure { error ->
                    _uiState.value = MarkdownUiState.Error(
                        error.message ?: "读取文件失败"
                    )
                }
        }
    }

    fun reset() {
        _uiState.value = MarkdownUiState.Idle
        _currentUri.value = null
        _uriPersisted.value = false
    }
}
