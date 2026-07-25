package com.peng.markdownviewer.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.HistoryRepository
import com.peng.markdownviewer.data.ShareRepository
import com.peng.markdownviewer.data.db.AppDatabase
import com.peng.markdownviewer.data.db.DocumentTagCrossRef
import com.peng.markdownviewer.data.db.HistoryDao
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.data.db.TagDao
import com.peng.markdownviewer.data.db.TagEntity
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DocumentWithTags(
    val document: HistoryEntity,
    val tags: List<TagEntity>,
    /** 全文搜索命中时的上下文摘要（含《》高亮标记），非搜索态为 null */
    val snippet: String? = null,
)

enum class SortMode { TIME, NAME, SIZE }

/** 文档库一次性事件（分享 intent、提示等），由 Screen 收集处理。 */
sealed class LibraryEvent {
    data class ShareFiles(val uris: List<Uri>, val mimeType: String) : LibraryEvent()
    data class Message(val text: String) : LibraryEvent()
}

@OptIn(FlowPreview::class)
class LibraryViewModel(
    application: Application,
    private val historyDao: HistoryDao,
    private val tagDao: TagDao,
    private val repository: HistoryRepository,
    private val shareRepository: ShareRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val searchDebounceMs: Long = 300,
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        AppDatabase.getInstance(application).historyDao(),
        AppDatabase.getInstance(application).tagDao(),
        HistoryRepository(application),
        ShareRepository(application),
    )

    val allTags: StateFlow<List<TagEntity>> = tagDao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTagIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedTagIds: StateFlow<Set<Long>> = _selectedTagIds.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _showFavoritesOnly = MutableStateFlow(false)
    val showFavoritesOnly: StateFlow<Boolean> = _showFavoritesOnly.asStateFlow()

    private val _sortMode = MutableStateFlow(SortMode.TIME)
    val sortMode: StateFlow<SortMode> = _sortMode.asStateFlow()

    // --- 多选模式 ---
    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    val selectionMode: StateFlow<Boolean> = _selectedIds
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _events = MutableSharedFlow<LibraryEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<LibraryEvent> = _events.asSharedFlow()

    private val _tagRefreshTrigger = MutableStateFlow(0L)

    private val baseDocuments = _showFavoritesOnly.flatMapLatest { favOnly ->
        if (favOnly) historyDao.getFavorites() else historyDao.getAll()
    }

    /**
     * 全文搜索结果：docId → snippet。null 表示当前不在搜索态。
     * 中文兼容：不用 FTS MATCH，读全部索引后 Kotlin 侧子串匹配。
     */
    private val searchResults = _searchQuery
        .debounce(searchDebounceMs)
        .map { query ->
            if (query.isBlank()) {
                null
            } else withContext(ioDispatcher) {
                val indexed = historyDao.getAllFtsContent()
                buildMap {
                    for (doc in indexed) {
                        val snippet = findSnippet(doc.content, query)
                        when {
                            snippet != null -> put(doc.docId, snippet)
                            doc.fileName.contains(query, ignoreCase = true) -> put(doc.docId, null)
                        }
                    }
                } as Map<Long, String?>
            }
        }

    val documents: StateFlow<List<DocumentWithTags>> = combine(
        baseDocuments,
        searchResults,
        _selectedTagIds,
        _sortMode,
        _tagRefreshTrigger
    ) { docs, search, tagIds, sort, _ ->
        var filtered = docs
        if (search != null) {
            filtered = filtered.filter { it.id in search.keys }
        }
        val docsWithTags = withContext(ioDispatcher) {
            filtered.map { doc ->
                DocumentWithTags(doc, tagDao.getTagsForDocument(doc.id), search?.get(doc.id))
            }
        }
        val tagFiltered = if (tagIds.isEmpty()) docsWithTags
        else docsWithTags.filter { dwt -> tagIds.all { id -> dwt.tags.any { it.id == id } } }
        when (sort) {
            SortMode.TIME -> tagFiltered.sortedByDescending { it.document.timestamp }
            SortMode.NAME -> tagFiltered.sortedBy { it.document.fileName.lowercase() }
            SortMode.SIZE -> tagFiltered.sortedByDescending { it.document.fileSize }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- 搜索 ---

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /** 截取命中词前后各约 40 字符作为摘要，命中词用《》包裹供 UI 高亮。 */
    private fun findSnippet(content: String, query: String): String? {
        val index = content.indexOf(query, ignoreCase = true)
        if (index < 0) return null
        val start = (index - 40).coerceAtLeast(0)
        val end = (index + query.length + 40).coerceAtMost(content.length)
        val body = content.substring(start, end)
            .replace('\n', ' ')
            .replace(queryRegex(query)) { "《${it.value}》" }
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < content.length) "…" else ""
        return prefix + body + suffix
    }

    private fun queryRegex(query: String) =
        Regex(Regex.escape(query), RegexOption.IGNORE_CASE)

    // --- 筛选与排序 ---

    fun toggleFavoritesFilter() {
        _showFavoritesOnly.value = !_showFavoritesOnly.value
    }

    fun toggleTagFilter(tagId: Long) {
        _selectedTagIds.value = _selectedTagIds.value.toMutableSet().apply {
            if (!add(tagId)) remove(tagId)
        }
    }

    fun setSortMode(mode: SortMode) {
        _sortMode.value = mode
    }

    // --- 多选 ---

    fun toggleSelection(documentId: Long) {
        _selectedIds.value = _selectedIds.value.toMutableSet().apply {
            if (!add(documentId)) remove(documentId)
        }
    }

    fun selectAll() {
        _selectedIds.value = documents.value.map { it.document.id }.toSet()
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    // --- 批量操作 ---

    fun deleteSelected() {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            documents.value
                .filter { it.document.id in ids }
                .forEach { repository.deleteRecord(it.document) }
            clearSelection()
        }
    }

    /** 全部已收藏则批量取消，否则批量收藏。 */
    fun favoriteSelected() {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val selected = documents.value.filter { it.document.id in ids }
            val target = selected.any { !it.document.isFavorited }
            selected.forEach { historyDao.setFavorite(it.document.id, target) }
            clearSelection()
        }
    }

    fun addTagToSelected(tagId: Long) {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { tagDao.insertCrossRef(DocumentTagCrossRef(it, tagId)) }
            _tagRefreshTrigger.value++
        }
    }

    fun removeTagFromSelected(tagId: Long) {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { tagDao.deleteCrossRef(it, tagId) }
            _tagRefreshTrigger.value++
        }
    }

    fun shareSelected() {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val selected = documents.value.filter { it.document.id in ids }
            val sources = selected.map { Uri.parse(it.document.uri) to it.document.fileName }
            shareRepository.copyFilesToCache(sources)
                .onSuccess { uris ->
                    if (uris.isEmpty()) {
                        _events.emit(LibraryEvent.Message("没有可分享的文件"))
                    } else {
                        val mimeType = if (uris.size == 1) {
                            mimeTypeFor(selected.first().document.fileName)
                        } else {
                            "*/*"
                        }
                        _events.emit(LibraryEvent.ShareFiles(uris, mimeType))
                    }
                }
                .onFailure {
                    _events.emit(LibraryEvent.Message(it.message ?: "分享失败"))
                }
            clearSelection()
        }
    }

    private fun mimeTypeFor(fileName: String): String =
        when (fileName.substringAfterLast('.', "").lowercase()) {
            "pdf" -> "application/pdf"
            "txt" -> "text/plain"
            "md", "markdown" -> "text/markdown"
            else -> "*/*"
        }

    // --- 单文档与标签维护 ---

    fun toggleFavorite(documentId: Long) {
        viewModelScope.launch {
            historyDao.toggleFavorite(documentId)
        }
    }

    fun createTag(name: String, color: Int) {
        viewModelScope.launch {
            tagDao.insert(TagEntity(name = name, color = color))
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
