package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.BatchWithEntries
import com.example.data.HistoryRepository
import com.example.data.PresetRepository
import com.example.data.RulePresetEntity
import com.example.data.SafFileGateway
import com.example.data.ThemePreferences
import com.example.domain.BatchExecutionState
import com.example.domain.BatchExecutor
import com.example.domain.BatchStatus
import com.example.domain.EntryOutcome
import com.example.domain.FileItem
import com.example.domain.PlannedMove
import com.example.domain.PreviewRow
import com.example.domain.RenameEngine
import com.example.domain.RenameRule
import com.example.domain.RuleJsonCodec
import com.example.domain.SortDirection
import com.example.domain.SortField
import com.example.domain.splitFileName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class RenameUiState(
    val sourceLabel: String = "",
    val sourceTreeUri: String? = null,
    val isMultiPick: Boolean = false,
    val includeSubfolders: Boolean = false,
    val isLoadingFiles: Boolean = false,
    val loadingCount: Int = 0,
    val searchQuery: String = "",
    val sortField: SortField = SortField.NAME,
    val sortDirection: SortDirection = SortDirection.ASC,
    val showOnlyIssues: Boolean = false,
    val files: List<FileItem> = emptyList(),
    val rules: List<RenameRule> = emptyList(),
    val filteredPreviews: List<PreviewRow> = emptyList(),
    val totalFiles: Int = 0,
    val selectedCount: Int = 0,
    val changedCount: Int = 0,
    val issueCount: Int = 0,
    val swapCount: Int = 0,
    val rulesExpanded: Boolean = true,
    val executionState: BatchExecutionState = BatchExecutionState.Idle,
    val bannerMessage: String? = null
) {
    val canRename: Boolean
        get() = selectedCount > 0 && changedCount > 0 && issueCount == 0 && !isLoadingFiles
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val safGateway = SafFileGateway(application)
    private val executor = BatchExecutor(safGateway)
    private val historyRepository = HistoryRepository(database.historyDao())
    private val presetRepository = PresetRepository(database.presetDao())
    private val themePreferences = ThemePreferences(application)

    private val _files = MutableStateFlow<List<FileItem>>(emptyList())
    private val _rules = MutableStateFlow<List<RenameRule>>(emptyList())
    private val _sourceLabel = MutableStateFlow("")
    private val _sourceTreeUri = MutableStateFlow<String?>(null)
    private val _isMultiPick = MutableStateFlow(false)
    private val _includeSubfolders = MutableStateFlow(false)
    private val _isLoadingFiles = MutableStateFlow(false)
    private val _loadingCount = MutableStateFlow(0)
    private val _searchQuery = MutableStateFlow("")
    private val _sortField = MutableStateFlow(SortField.NAME)
    private val _sortDirection = MutableStateFlow(SortDirection.ASC)
    private val _showOnlyIssues = MutableStateFlow(false)
    private val _rulesExpanded = MutableStateFlow(true)
    private val _executionState = MutableStateFlow<BatchExecutionState>(BatchExecutionState.Idle)
    private val _bannerMessage = MutableStateFlow<String?>(null)

    private var activeBatchJob: Job? = null
    private var latestPreviews: List<PreviewRow> = emptyList()

    // Light mode is default (false)
    val isDarkMode: StateFlow<Boolean> = themePreferences.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val historyBatches: StateFlow<List<BatchWithEntries>> = historyRepository.batches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val presets: StateFlow<List<RulePresetEntity>> = presetRepository.presets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _accessibleBatchIds = MutableStateFlow<Map<Long, Boolean>>(emptyMap())
    val accessibleBatchIds: StateFlow<Map<Long, Boolean>> = _accessibleBatchIds.asStateFlow()

    val renameState: StateFlow<RenameUiState> = combine(
        combine(_files, _rules, _sortField, _sortDirection) { files, rules, sortField, sortDir ->
            Triple(sortFiles(files, sortField, sortDir), rules, sortField to sortDir)
        },
        combine(_searchQuery, _showOnlyIssues, _includeSubfolders, _rulesExpanded) { search, onlyIssues, sub, exp ->
            listOf(search, onlyIssues, sub, exp)
        },
        combine(_sourceLabel, _sourceTreeUri, _isMultiPick, _isLoadingFiles, _loadingCount) { label, tree, multi, loading, loadCount ->
            listOf(label, tree, multi, loading, loadCount)
        },
        combine(_executionState, _bannerMessage) { exec, banner -> exec to banner }
    ) { (sortedFiles, rules, sortPair), flags, sourceMeta, (exec, banner) ->
        val previews = RenameEngine.computePreviews(sortedFiles, rules)
        latestPreviews = previews

        val search = (flags[0] as String).trim()
        val onlyIssues = flags[1] as Boolean
        val includeSub = flags[2] as Boolean
        val rulesExp = flags[3] as Boolean

        val filtered = previews.filter { row ->
            val matchesIssues = !onlyIssues || row.hasError
            val matchesSearch = search.isEmpty() ||
                row.file.originalName.contains(search, ignoreCase = true) ||
                row.proposedName.contains(search, ignoreCase = true) ||
                row.file.relativeFolder.contains(search, ignoreCase = true)
            matchesIssues && matchesSearch
        }

        RenameUiState(
            sourceLabel = sourceMeta[0] as String,
            sourceTreeUri = sourceMeta[1] as String?,
            isMultiPick = sourceMeta[2] as Boolean,
            includeSubfolders = includeSub,
            isLoadingFiles = sourceMeta[3] as Boolean,
            loadingCount = sourceMeta[4] as Int,
            searchQuery = flags[0] as String,
            sortField = sortPair.first,
            sortDirection = sortPair.second,
            showOnlyIssues = onlyIssues && previews.any { it.hasError },
            files = sortedFiles,
            rules = rules,
            filteredPreviews = filtered,
            totalFiles = previews.size,
            selectedCount = previews.count { it.file.isSelected },
            changedCount = previews.count { it.isChanged },
            issueCount = previews.count { it.hasError },
            swapCount = previews.count { it.requiresTempSwap },
            rulesExpanded = rulesExp,
            executionState = exec,
            bannerMessage = banner
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RenameUiState())

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setDarkMode(enabled)
        }
    }

    fun onFolderPicked(uri: Uri, persistFlags: Int) {
        safGateway.tryTakePersistablePermission(uri, persistFlags)
        _sourceTreeUri.value = uri.toString()
        _isMultiPick.value = false
        loadFolderTree(uri, _includeSubfolders.value)
    }

    fun onFilesPicked(uris: List<Uri>, persistFlags: Int) {
        if (uris.isEmpty()) return
        uris.forEach { safGateway.tryTakePersistablePermission(it, persistFlags) }
        viewModelScope.launch {
            _isLoadingFiles.value = true
            _loadingCount.value = 0
            val loaded = safGateway.loadMultipleFiles(uris)
            _sourceLabel.value = loaded.label
            _sourceTreeUri.value = null
            _isMultiPick.value = true
            _files.value = loaded.files
            _showOnlyIssues.value = false
            _isLoadingFiles.value = false
        }
    }

    fun setIncludeSubfolders(include: Boolean) {
        if (_includeSubfolders.value == include) return
        _includeSubfolders.value = include
        val treeStr = _sourceTreeUri.value
        if (treeStr != null && !_isMultiPick.value) {
            loadFolderTree(Uri.parse(treeStr), include)
        }
    }

    private fun loadFolderTree(treeUri: Uri, includeSubfolders: Boolean) {
        viewModelScope.launch {
            _isLoadingFiles.value = true
            _loadingCount.value = 0
            val loaded = safGateway.loadFolder(treeUri, includeSubfolders) { count ->
                _loadingCount.value = count
            }
            _sourceLabel.value = loaded.label
            _files.value = loaded.files
            _showOnlyIssues.value = false
            _isLoadingFiles.value = false
        }
    }

    fun refreshCurrentSource() {
        val treeStr = _sourceTreeUri.value
        if (treeStr != null && !_isMultiPick.value) {
            loadFolderTree(Uri.parse(treeStr), _includeSubfolders.value)
        } else if (_files.value.isNotEmpty()) {
            viewModelScope.launch {
                val refreshed = withContext(Dispatchers.IO) {
                    _files.value.mapNotNull { item ->
                        val name = safGateway.getDisplayName(item.documentUri) ?: return@mapNotNull null
                        item.copy(originalName = name)
                    }
                }
                _files.value = refreshed
            }
        }
    }

    fun toggleFileSelection(documentUri: String) {
        _files.update { list ->
            list.map { if (it.documentUri == documentUri) it.copy(isSelected = !it.isSelected) else it }
        }
    }

    fun selectAll() {
        _files.update { list -> list.map { it.copy(isSelected = true) } }
    }

    fun deselectAll() {
        _files.update { list -> list.map { it.copy(isSelected = false) } }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortField(field: SortField) {
        if (_sortField.value == field) {
            _sortDirection.update {
                if (it == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC
            }
        } else {
            _sortField.value = field
            _sortDirection.value = SortDirection.ASC
        }
    }

    fun toggleShowOnlyIssues() {
        _showOnlyIssues.update { !it }
    }

    fun toggleRulesExpanded() {
        _rulesExpanded.update { !it }
    }

    fun addRule(rule: RenameRule) {
        _rulesExpanded.value = true
        _rules.update { it + rule }
    }

    fun updateRule(updated: RenameRule) {
        _rules.update { list ->
            list.map { if (it.id == updated.id) updated else it }
        }
    }

    fun removeRule(ruleId: String) {
        _rules.update { list -> list.filterNot { it.id == ruleId } }
    }

    fun clearRules() {
        _rules.value = emptyList()
    }

    fun moveRuleUp(ruleId: String) {
        _rules.update { list ->
            val idx = list.indexOfFirst { it.id == ruleId }
            if (idx > 0) {
                list.toMutableList().apply {
                    val item = removeAt(idx)
                    add(idx - 1, item)
                }
            } else list
        }
    }

    fun moveRuleDown(ruleId: String) {
        _rules.update { list ->
            val idx = list.indexOfFirst { it.id == ruleId }
            if (idx in 0 until list.lastIndex) {
                list.toMutableList().apply {
                    val item = removeAt(idx)
                    add(idx + 1, item)
                }
            } else list
        }
    }

    fun savePreset(name: String) {
        val clean = name.trim()
        val currentRules = _rules.value
        if (clean.isEmpty() || currentRules.isEmpty()) return
        viewModelScope.launch {
            val json = RuleJsonCodec.encode(currentRules)
            presetRepository.savePreset(clean, json, currentRules.size)
            _bannerMessage.value = "Saved preset \"$clean\""
        }
    }

    fun applyPreset(preset: RulePresetEntity) {
        val decoded = RuleJsonCodec.decode(preset.rulesJson)
        _rules.value = decoded
        _rulesExpanded.value = true
        _bannerMessage.value = "Applied preset \"${preset.name}\""
    }

    fun renamePreset(preset: RulePresetEntity, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            presetRepository.renamePreset(preset, clean)
        }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch {
            presetRepository.deletePreset(id)
        }
    }

    fun requestRenameConfirmation() {
        val plan = RenameEngine.buildPlan(
            previews = latestPreviews,
            sourceLabel = _sourceLabel.value.ifBlank { "Selected Files" },
            sourceTreeUri = _sourceTreeUri.value,
            isMultiPick = _isMultiPick.value
        )
        if (plan != null) {
            _executionState.value = BatchExecutionState.Confirming(plan)
        } else {
            val hasIssues = latestPreviews.any { it.hasError }
            _bannerMessage.value = if (hasIssues) {
                "Fix the highlighted filename issues before renaming."
            } else {
                "No filenames would change with the current rules."
            }
        }
    }

    fun dismissExecutionDialog() {
        if (_executionState.value !is BatchExecutionState.Running) {
            _executionState.value = BatchExecutionState.Idle
        }
    }

    fun cancelRunningBatch() {
        activeBatchJob?.cancel()
    }

    fun confirmAndExecuteRename() {
        val plan = (_executionState.value as? BatchExecutionState.Confirming)?.plan ?: return
        activeBatchJob?.cancel()
        activeBatchJob = viewModelScope.launch {
            _executionState.value = BatchExecutionState.Running(
                completed = 0,
                total = plan.moves.size,
                currentFile = plan.moves.firstOrNull()?.oldName.orEmpty(),
                isUndo = false
            )
            try {
                val rawSummary = executor.execute(
                    planMoves = plan.moves,
                    isUndo = false,
                    onProgress = { completed, total, name ->
                        _executionState.value = BatchExecutionState.Running(
                            completed = completed,
                            total = total,
                            currentFile = name,
                            isUndo = false
                        )
                    }
                )
                val batchId = historyRepository.recordBatch(
                    sourceLabel = plan.sourceLabel,
                    sourceTreeUri = plan.sourceTreeUri,
                    isMultiPick = plan.isMultiPick,
                    summary = rawSummary
                )
                // Update in-memory list URIs/names to match actual storage outcome
                val resultMap = rawSummary.items.associateBy { it.originalUri }
                _files.update { current ->
                    current.map { file ->
                        val res = resultMap[file.documentUri]
                        if (res != null && res.outcome == EntryOutcome.RENAMED) {
                            file.copy(
                                documentUri = res.finalUri,
                                originalName = res.newName
                            )
                        } else {
                            file
                        }
                    }
                }
                _executionState.value = BatchExecutionState.Summary(
                    rawSummary.copy(batchId = batchId)
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                _executionState.value = BatchExecutionState.Idle
                _bannerMessage.value = "Batch cancelled. Already renamed files are safe."
                refreshCurrentSource()
            }
        }
    }

    fun checkBatchAccessibility(batches: List<BatchWithEntries>) {
        viewModelScope.launch(Dispatchers.IO) {
            val map = HashMap<Long, Boolean>(batches.size)
            for (item in batches) {
                if (item.batch.status == BatchStatus.UNDONE.name) {
                    map[item.batch.id] = false
                    continue
                }
                val undoableEntries = item.entries.filter { it.outcome == EntryOutcome.RENAMED.name }
                if (undoableEntries.isEmpty()) {
                    map[item.batch.id] = false
                    continue
                }
                // Check first reachable entry quickly, then verify remaining on actual undo
                val anyReachable = undoableEntries.take(5).any { entry ->
                    safGateway.canAccessUri(entry.currentUri)
                }
                map[item.batch.id] = anyReachable
            }
            _accessibleBatchIds.value = map
        }
    }

    fun undoBatch(batchId: Long) {
        viewModelScope.launch {
            val record = historyRepository.getBatch(batchId) ?: run {
                _bannerMessage.value = "History record not found."
                return@launch
            }
            val candidates = record.entries.filter { it.outcome == EntryOutcome.RENAMED.name }
            if (candidates.isEmpty()) {
                _bannerMessage.value = "Nothing left to undo in this batch."
                return@launch
            }
            val plannedMoves = candidates.map { entry ->
                PlannedMove(
                    documentUri = entry.currentUri,
                    parentKey = entry.parentKey,
                    oldName = entry.newName,
                    newName = entry.oldName,
                    tempName = null,
                    requiresTempSwap = false
                )
            }
            val reversePlan = RenameEngine.buildReversePlan(plannedMoves)
            _executionState.value = BatchExecutionState.Running(
                completed = 0,
                total = reversePlan.size,
                currentFile = reversePlan.firstOrNull()?.oldName.orEmpty(),
                isUndo = true
            )
            val undoSummary = executor.execute(
                planMoves = reversePlan,
                isUndo = true,
                onProgress = { completed, total, currentName ->
                    _executionState.value = BatchExecutionState.Running(
                        completed = completed,
                        total = total,
                        currentFile = currentName,
                        isUndo = true
                    )
                }
            )
            historyRepository.applyUndoSummary(batchId, undoSummary)

            // Sync in-memory file list if any restored files are currently open
            val restoredMap = undoSummary.items
                .filter { it.outcome == EntryOutcome.RESTORED }
                .associateBy { it.originalUri }
            if (restoredMap.isNotEmpty()) {
                _files.update { current ->
                    current.map { file ->
                        val res = restoredMap[file.documentUri]
                        if (res != null) {
                            file.copy(documentUri = res.finalUri, originalName = res.newName)
                        } else file
                    }
                }
            }
            _executionState.value = BatchExecutionState.Summary(
                undoSummary.copy(batchId = batchId, isUndo = true)
            )
        }
    }

    fun deleteHistoryBatch(batchId: Long) {
        viewModelScope.launch {
            historyRepository.deleteBatch(batchId)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearAll()
            _bannerMessage.value = "History cleared"
        }
    }

    fun consumeBannerMessage() {
        _bannerMessage.value = null
    }

    private fun sortFiles(
        files: List<FileItem>,
        field: SortField,
        direction: SortDirection
    ): List<FileItem> {
        val comparator = when (field) {
            SortField.NAME -> compareBy<FileItem> { it.originalName.lowercase(Locale.ROOT) }
            SortField.DATE -> compareBy<FileItem> { it.lastModifiedMs }
                .thenBy { it.originalName.lowercase(Locale.ROOT) }
            SortField.SIZE -> compareBy<FileItem> { it.sizeBytes }
                .thenBy { it.originalName.lowercase(Locale.ROOT) }
            SortField.TYPE -> compareBy<FileItem> { splitFileName(it.originalName).second.lowercase(Locale.ROOT) }
                .thenBy { it.originalName.lowercase(Locale.ROOT) }
        }
        return if (direction == SortDirection.ASC) files.sortedWith(comparator)
        else files.sortedWith(comparator.reversed())
    }
}
