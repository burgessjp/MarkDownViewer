package com.peng.markdownviewer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.HistoryRepository
import com.peng.markdownviewer.data.db.AppDatabase
import com.peng.markdownviewer.data.db.DocumentTagCrossRef
import com.peng.markdownviewer.data.db.HistoryDao
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.data.db.TagDao
import com.peng.markdownviewer.data.db.TagEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DocumentWithTags(
    val document: HistoryEntity,
    val tags: List<TagEntity>
)

enum class SortMode { TIME, NAME, SIZE }

class LibraryViewModel(
    application: Application,
    private val historyDao: HistoryDao,
    private val tagDao: TagDao,
    private val repository: HistoryRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        AppDatabase.getInstance(application).historyDao(),
        AppDatabase.getInstance(application).tagDao(),
        HistoryRepository(application)
    )

    val allTags: StateFlow<List<TagEntity>> = tagDao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTagIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedTagIds: StateFlow<Set<Long>> = _selectedTagIds

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _showFavoritesOnly = MutableStateFlow(false)
    val showFavoritesOnly: StateFlow<Boolean> = _showFavoritesOnly

    private val _sortMode = MutableStateFlow(SortMode.TIME)
    val sortMode: StateFlow<SortMode> = _sortMode

    private val _tagRefreshTrigger = MutableStateFlow(0L)

    private val baseDocuments = _showFavoritesOnly.flatMapLatest { favOnly ->
        if (favOnly) historyDao.getFavorites() else historyDao.getAll()
    }

    val documents: StateFlow<List<DocumentWithTags>> = combine(
        baseDocuments,
        _searchQuery,
        _selectedTagIds,
        _sortMode,
        _tagRefreshTrigger
    ) { docs, query, tagIds, sort, _ ->
        val docsWithTags = withContext(Dispatchers.IO) {
            docs.map { doc ->
                DocumentWithTags(doc, tagDao.getTagsForDocument(doc.id))
            }
        }
        var filtered = if (query.isBlank()) docsWithTags
        else docsWithTags.filter { it.document.fileName.contains(query, ignoreCase = true) }
        if (tagIds.isNotEmpty()) {
            filtered = filtered.filter { dwt ->
                tagIds.all { id -> dwt.tags.any { it.id == id } }
            }
        }
        when (sort) {
            SortMode.TIME -> filtered.sortedByDescending { it.document.timestamp }
            SortMode.NAME -> filtered.sortedBy { it.document.fileName.lowercase() }
            SortMode.SIZE -> filtered.sortedByDescending { it.document.fileSize }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleFavorite(documentId: Long) {
        viewModelScope.launch {
            historyDao.toggleFavorite(documentId)
        }
    }

    fun toggleFavoritesFilter() {
        _showFavoritesOnly.value = !_showFavoritesOnly.value
    }

    fun toggleTagFilter(tagId: Long) {
        _selectedTagIds.value = _selectedTagIds.value.toMutableSet().apply {
            if (!add(tagId)) remove(tagId)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortMode(mode: SortMode) {
        _sortMode.value = mode
    }

    fun addTagToDocument(documentId: Long, tagId: Long) {
        viewModelScope.launch {
            tagDao.insertCrossRef(DocumentTagCrossRef(documentId, tagId))
            _tagRefreshTrigger.value++
        }
    }

    fun removeTagFromDocument(documentId: Long, tagId: Long) {
        viewModelScope.launch {
            tagDao.deleteCrossRef(documentId, tagId)
            _tagRefreshTrigger.value++
        }
    }

    fun createTag(name: String, color: Int) {
        viewModelScope.launch {
            tagDao.insert(TagEntity(name = name, color = color))
        }
    }

    fun updateTag(id: Long, name: String, color: Int) {
        viewModelScope.launch {
            tagDao.update(id, name, color)
        }
    }

    fun deleteTag(tagId: Long) {
        viewModelScope.launch {
            tagDao.deleteIfNotPreset(tagId)
            _tagRefreshTrigger.value++
        }
    }

    fun deleteDocument(entity: HistoryEntity) {
        viewModelScope.launch {
            repository.deleteRecord(entity)
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            repository.deleteAll()
        }
    }
}
