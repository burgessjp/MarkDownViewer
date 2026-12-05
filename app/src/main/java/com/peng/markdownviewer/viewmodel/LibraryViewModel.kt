package com.peng.markdownviewer.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.FolderRepository
import com.peng.markdownviewer.data.HistoryRepository
import com.peng.markdownviewer.data.ShareRepository
import com.peng.markdownviewer.data.db.AppDatabase
import com.peng.markdownviewer.data.db.FolderEntity
import com.peng.markdownviewer.data.db.HistoryDao
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.data.db.LibraryFileEntity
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

/** 文档库列表项：文档 + 全文搜索命中摘要（含《》高亮标记，非搜索态为 null）。 */
data class DocumentMatch(
    val document: HistoryEntity,
    val snippet: String? = null,
)

enum class SortMode { TIME, NAME, SIZE }

/** 文档库一次性事件（分享 intent、提示等），由 Screen 收集处理。 */
sealed class LibraryEvent {
    data class ShareFiles(val uris: List<Uri>, val mimeType: String) : LibraryEvent()
    data class Message(val text: String) : LibraryEvent()
}

/** 文件夹库搜索命中：文件 + 摘要 + 所属文件夹名。 */
data class LibraryFileMatch(
    val file: LibraryFileEntity,
    val snippet: String?,
    val folderName: String,
)

@OptIn(FlowPreview::class)
class LibraryViewModel(
    application: Application,
    private val historyDao: HistoryDao,
    private val repository: HistoryRepository,
    private val shareRepository: ShareRepository,
    private val folderRepository: FolderRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val searchDebounceMs: Long = 300,
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        AppDatabase.getInstance(application).historyDao(),
        HistoryRepository(application),
        ShareRepository(application),
        FolderRepository(application),
    )

    /** 待提交删除（左滑后在 Snackbar 撤销窗口期暂隐，超时后真正落库删除）。 */
    private val _pendingDeletes = MutableStateFlow<Map<Long, HistoryEntity>>(emptyMap())

    /** 继续阅读：最近一本有阅读进度的文档（排除待撤销删除项）。 */
    val lastReading: StateFlow<HistoryEntity?> = combine(
        historyDao.getLastReading(),
        _pendingDeletes,
    ) { doc, pending ->
        doc?.takeIf { it.id !in pending }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** 已挂载的文件夹。 */
    val folders: StateFlow<List<FolderEntity>> = folderRepository.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 文件夹库全部已索引文件（用于每个挂载点的文档计数）。 */
    val libraryFiles: StateFlow<List<LibraryFileEntity>> = folderRepository.allFiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    val documents: StateFlow<List<DocumentMatch>> = combine(
        baseDocuments,
        searchResults,
        _sortMode,
        _pendingDeletes,
    ) { docs, search, sort, pending ->
        var filtered = docs.filterNot { it.id in pending }
        if (search != null) {
            filtered = filtered.filter { it.id in search.keys }
        }
        val matched = filtered.map { DocumentMatch(it, search?.get(it.id)) }
        when (sort) {
            SortMode.TIME -> matched.sortedByDescending { it.document.timestamp }
            SortMode.NAME -> matched.sortedBy { it.document.fileName.lowercase() }
            SortMode.SIZE -> matched.sortedByDescending { it.document.fileSize }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * 文件夹库搜索命中：与 documents（历史记录）并列的第二来源。
     * 名称/相对路径/全文内容均参与匹配（Kotlin 侧子串，兼容中文）。
     */
    val libraryFileMatches: StateFlow<List<LibraryFileMatch>> = combine(
        _searchQuery.debounce(searchDebounceMs),
        folderRepository.allFiles,
        folderRepository.folders,
    ) { query, files, folderList ->
        if (query.isBlank()) {
            emptyList()
        } else withContext(ioDispatcher) {
            val folderNames = folderList.associate { it.id to it.displayName }
            val fts = folderRepository.getAllFtsContent().associateBy { it.docId }
            files.mapNotNull { file ->
                val snippet = fts[file.id]?.content?.let { findSnippet(it, query) }
                when {
                    snippet != null -> LibraryFileMatch(file, snippet, folderNames[file.folderId] ?: "")
                    file.displayName.contains(query, ignoreCase = true) ||
                        file.relativePath.contains(query, ignoreCase = true) ->
                        LibraryFileMatch(file, null, folderNames[file.folderId] ?: "")
                    else -> null
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- 文件夹挂载 ---

    fun mountFolder(treeUri: Uri) {
        viewModelScope.launch(ioDispatcher) {
            try {
                folderRepository.mountFolder(treeUri)
            } catch (e: Exception) {
                _events.emit(LibraryEvent.Message(e.message ?: "挂载文件夹失败"))
            }
        }
    }

    fun unmountFolder(folderId: Long) {
        viewModelScope.launch(ioDispatcher) {
            folderRepository.unmountFolder(folderId)
        }
    }

    /** 回到文档库时刷新文件夹索引（内部有最小间隔节流）。 */
    fun refreshFolders() {
        viewModelScope.launch(ioDispatcher) {
            folderRepository.refreshIfStale()
        }
    }

    /** 手动触发单个文件夹的立即重扫（不受节流限制）。 */
    fun rescanFolder(folderId: Long) {
        viewModelScope.launch(ioDispatcher) {
            try {
                folderRepository.scanFolder(folderId)
                _events.emit(LibraryEvent.Message("已重新扫描"))
            } catch (e: Exception) {
                _events.emit(LibraryEvent.Message(e.message ?: "扫描失败"))
            }
        }
    }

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

    // --- 单文档维护 ---

    fun toggleFavorite(documentId: Long) {
        viewModelScope.launch {
            historyDao.toggleFavorite(documentId)
        }
    }

    fun deleteDocument(entity: HistoryEntity) {
        viewModelScope.launch {
            repository.deleteRecord(entity)
        }
    }

    /** 暂存删除：立即从列表隐藏，等待 Snackbar 撤销窗口结束再提交删除。 */
    fun stageDelete(entity: HistoryEntity) {
        _pendingDeletes.value = _pendingDeletes.value + (entity.id to entity)
    }

    /** 撤销暂存删除：无损恢复显示。 */
    fun cancelPendingDelete(documentId: Long) {
        _pendingDeletes.value = _pendingDeletes.value - documentId
    }

    /** 提交暂存删除：真正从数据库与缓存清理。 */
    fun commitPendingDelete(documentId: Long) {
        val entity = _pendingDeletes.value[documentId] ?: return
        _pendingDeletes.value = _pendingDeletes.value - documentId
        viewModelScope.launch {
            repository.deleteRecord(entity)
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            _pendingDeletes.value = emptyMap()
            repository.deleteAll()
        }
    }
}
