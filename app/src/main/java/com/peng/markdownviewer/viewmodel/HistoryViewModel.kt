package com.peng.markdownviewer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.HistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HistoryRepository(application)

    val historyRecords = repository.historyRecords.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun addRecord(fileName: String, uri: String) {
        viewModelScope.launch {
            repository.addRecord(fileName, uri)
        }
    }

    fun removeRecord(uri: String) {
        viewModelScope.launch {
            repository.removeRecord(uri)
        }
    }

    fun clearAll(onCleared: (List<String>) -> Unit = {}) {
        viewModelScope.launch {
            val uris = repository.clearAll()
            onCleared(uris)
        }
    }
}
