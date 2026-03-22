package com.peng.markdownviewer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.HistoryRepository
import com.peng.markdownviewer.data.db.HistoryEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    application: Application,
    private val repository: HistoryRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        HistoryRepository(application)
    )

    val historyRecords = repository.historyRecords.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun deleteRecord(entity: HistoryEntity) {
        viewModelScope.launch {
            repository.deleteRecord(entity)
        }
    }

    fun deleteByUri(uri: String) {
        viewModelScope.launch {
            repository.deleteByUri(uri)
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            repository.deleteAll()
        }
    }
}
