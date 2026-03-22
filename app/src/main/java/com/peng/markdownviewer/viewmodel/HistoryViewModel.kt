package com.peng.markdownviewer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.FileRepository
import com.peng.markdownviewer.data.HistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HistoryRepository(application)
    private val fileRepository = FileRepository(application)

    val historyRecords = repository.historyRecords.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    /** Convenience wrapper: computes a placeholder MD5 from the URI string itself (no re-read). */
    fun addRecord(fileName: String, uri: String) {
        viewModelScope.launch {
            // Use uri string as a stable dedup key via MD5 of the URI bytes
            val md5 = uri.toByteArray().let { bytes ->
                val digest = java.security.MessageDigest.getInstance("MD5")
                digest.update(bytes)
                digest.digest().joinToString("") { "%02x".format(it) }
            }
            repository.addOrUpdateRecord(
                uri = uri,
                fileName = fileName,
                contentMd5 = md5,
                localCachePath = null,
                fileSize = 0L
            )
        }
    }

    fun removeRecord(uri: String) {
        viewModelScope.launch {
            repository.deleteByUri(uri)
        }
    }

    fun clearAll(onCleared: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteAll()
            onCleared()
        }
    }
}
