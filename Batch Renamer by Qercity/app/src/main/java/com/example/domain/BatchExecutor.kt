package com.example.domain

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Abstraction over document storage operations so safe batch renaming and undo
 * can be thoroughly unit-tested without an Android emulator.
 */
interface FileRenameGateway {
    suspend fun getDisplayName(documentUri: String): String?
    suspend fun listSiblingNames(parentKey: String): Set<String>
    suspend fun renameDocument(documentUri: String, newDisplayName: String): RenameOpResult
}

sealed class RenameOpResult {
    data class Success(val newDocumentUri: String) : RenameOpResult()
    data class Failure(val reason: String) : RenameOpResult()
}

/**
 * Executes two-phase temporary-name batch renames and reverse undo operations safely.
 * Never overwrites or deletes any file. If one file fails, records the error and continues.
 */
class BatchExecutor(private val gateway: FileRenameGateway) {

    private data class StagedItem(
        val move: PlannedMove,
        var activeUri: String,
        var activeName: String,
        val wasStagedToTemp: Boolean
    )

    suspend fun execute(
        planMoves: List<PlannedMove>,
        isUndo: Boolean,
        onProgress: (completed: Int, total: Int, currentName: String) -> Unit
    ): RenameSummary = withContext(Dispatchers.IO) {
        val total = planMoves.size
        val results = ArrayList<ExecutionItemResult>(total)
        val stagedList = ArrayList<StagedItem>()
        val directList = ArrayList<PlannedMove>()

        val swapMoves = planMoves.filter { it.requiresTempSwap && it.tempName != null }
        val nonSwapMoves = planMoves.filterNot { it.requiresTempSwap && it.tempName != null }

        // Phase 1: move conflicting/swapping files to temporary collision-free names
        val phase1Count = swapMoves.size
        var completedCounter = 0

        for (move in swapMoves) {
            currentCoroutineContext().ensureActive()
            val tempName = move.tempName ?: continue
            val currentName = gateway.getDisplayName(move.documentUri)
            if (currentName == null) {
                results.add(
                    ExecutionItemResult(
                        originalUri = move.documentUri,
                        finalUri = move.documentUri,
                        parentKey = move.parentKey,
                        oldName = move.oldName,
                        newName = move.newName,
                        outcome = EntryOutcome.SKIPPED,
                        errorMessage = "File no longer accessible"
                    )
                )
                completedCounter++
                onProgress(completedCounter.coerceAtMost(total), total, move.oldName)
                continue
            }
            if (isUndo && currentName != move.oldName) {
                results.add(
                    ExecutionItemResult(
                        originalUri = move.documentUri,
                        finalUri = move.documentUri,
                        parentKey = move.parentKey,
                        oldName = move.oldName,
                        newName = move.newName,
                        outcome = EntryOutcome.SKIPPED,
                        errorMessage = "File was renamed externally ($currentName)"
                    )
                )
                completedCounter++
                onProgress(completedCounter.coerceAtMost(total), total, move.oldName)
                continue
            }
            when (val res = gateway.renameDocument(move.documentUri, tempName)) {
                is RenameOpResult.Success -> {
                    stagedList.add(
                        StagedItem(
                            move = move,
                            activeUri = res.newDocumentUri,
                            activeName = tempName,
                            wasStagedToTemp = true
                        )
                    )
                }
                is RenameOpResult.Failure -> {
                    results.add(
                        ExecutionItemResult(
                            originalUri = move.documentUri,
                            finalUri = move.documentUri,
                            parentKey = move.parentKey,
                            oldName = move.oldName,
                            newName = move.newName,
                            outcome = EntryOutcome.FAILED,
                            errorMessage = res.reason
                        )
                    )
                    completedCounter++
                    onProgress(completedCounter.coerceAtMost(total), total, move.oldName)
                }
            }
        }

        directList.addAll(nonSwapMoves)

        // Track sibling names per folder so we never overwrite an existing file at rename time
        val siblingCache = HashMap<String, MutableSet<String>>()
        suspend fun siblingsFor(parentKey: String): MutableSet<String> {
            return siblingCache.getOrPut(parentKey) {
                gateway.listSiblingNames(parentKey).map { it.lowercase() }.toMutableSet()
            }
        }

        // Phase 2a: move staged temp items to final names
        for (staged in stagedList) {
            try {
                currentCoroutineContext().ensureActive()
            } catch (cancel: CancellationException) {
                // Attempt rollback of remaining temp files before propagating cancellation
                rollbackRemainingTemp(stagedList, results)
                throw cancel
            }
            val move = staged.move
            val targetLower = move.newName.lowercase()
            val siblings = siblingsFor(move.parentKey)
            val isSelfCaseOnly = targetLower == move.oldName.lowercase()
            if (!isSelfCaseOnly && targetLower in siblings) {
                // Attempt rollback to original name so file stays usable
                val rb = gateway.renameDocument(staged.activeUri, move.oldName)
                val restoredUri = (rb as? RenameOpResult.Success)?.newDocumentUri ?: staged.activeUri
                results.add(
                    ExecutionItemResult(
                        originalUri = move.documentUri,
                        finalUri = restoredUri,
                        parentKey = move.parentKey,
                        oldName = move.oldName,
                        newName = move.newName,
                        outcome = EntryOutcome.FAILED,
                        errorMessage = "Target name already exists"
                    )
                )
            } else {
                when (val res = gateway.renameDocument(staged.activeUri, move.newName)) {
                    is RenameOpResult.Success -> {
                        siblings.remove(staged.activeName.lowercase())
                        siblings.add(targetLower)
                        staged.activeName = move.newName
                        staged.activeUri = res.newDocumentUri
                        results.add(
                            ExecutionItemResult(
                                originalUri = move.documentUri,
                                finalUri = res.newDocumentUri,
                                parentKey = move.parentKey,
                                oldName = move.oldName,
                                newName = move.newName,
                                outcome = if (isUndo) EntryOutcome.RESTORED else EntryOutcome.RENAMED
                            )
                        )
                    }
                    is RenameOpResult.Failure -> {
                        val rb = gateway.renameDocument(staged.activeUri, move.oldName)
                        val restoredUri = (rb as? RenameOpResult.Success)?.newDocumentUri ?: staged.activeUri
                        val suffix = if (rb is RenameOpResult.Success) "" else " (temporary name: ${staged.activeName})"
                        results.add(
                            ExecutionItemResult(
                                originalUri = move.documentUri,
                                finalUri = restoredUri,
                                parentKey = move.parentKey,
                                oldName = move.oldName,
                                newName = move.newName,
                                outcome = EntryOutcome.FAILED,
                                errorMessage = res.reason + suffix
                            )
                        )
                    }
                }
            }
            completedCounter++
            onProgress(completedCounter.coerceAtMost(total), total, move.newName)
        }

        // Phase 2b: execute non-conflicting direct renames
        for (move in directList) {
            currentCoroutineContext().ensureActive()
            val currentName = gateway.getDisplayName(move.documentUri)
            if (currentName == null) {
                results.add(
                    ExecutionItemResult(
                        originalUri = move.documentUri,
                        finalUri = move.documentUri,
                        parentKey = move.parentKey,
                        oldName = move.oldName,
                        newName = move.newName,
                        outcome = EntryOutcome.SKIPPED,
                        errorMessage = "File no longer accessible"
                    )
                )
                completedCounter++
                onProgress(completedCounter.coerceAtMost(total), total, move.oldName)
                continue
            }
            if (isUndo && currentName != move.oldName) {
                results.add(
                    ExecutionItemResult(
                        originalUri = move.documentUri,
                        finalUri = move.documentUri,
                        parentKey = move.parentKey,
                        oldName = move.oldName,
                        newName = move.newName,
                        outcome = EntryOutcome.SKIPPED,
                        errorMessage = "File was renamed externally ($currentName)"
                    )
                )
                completedCounter++
                onProgress(completedCounter.coerceAtMost(total), total, move.oldName)
                continue
            }

            val siblings = siblingsFor(move.parentKey)
            val targetLower = move.newName.lowercase()
            val isSelfCaseOnly = targetLower == currentName.lowercase()
            if (!isSelfCaseOnly && targetLower in siblings) {
                results.add(
                    ExecutionItemResult(
                        originalUri = move.documentUri,
                        finalUri = move.documentUri,
                        parentKey = move.parentKey,
                        oldName = move.oldName,
                        newName = move.newName,
                        outcome = EntryOutcome.FAILED,
                        errorMessage = "Target name already exists (skipped to prevent overwrite)"
                    )
                )
            } else {
                when (val res = gateway.renameDocument(move.documentUri, move.newName)) {
                    is RenameOpResult.Success -> {
                        siblings.remove(currentName.lowercase())
                        siblings.add(targetLower)
                        results.add(
                            ExecutionItemResult(
                                originalUri = move.documentUri,
                                finalUri = res.newDocumentUri,
                                parentKey = move.parentKey,
                                oldName = move.oldName,
                                newName = move.newName,
                                outcome = if (isUndo) EntryOutcome.RESTORED else EntryOutcome.RENAMED
                            )
                        )
                    }
                    is RenameOpResult.Failure -> {
                        results.add(
                            ExecutionItemResult(
                                originalUri = move.documentUri,
                                finalUri = move.documentUri,
                                parentKey = move.parentKey,
                                oldName = move.oldName,
                                newName = move.newName,
                                outcome = EntryOutcome.FAILED,
                                errorMessage = res.reason
                            )
                        )
                    }
                }
            }
            completedCounter++
            onProgress(completedCounter.coerceAtMost(total), total, move.newName)
        }

        // Guard against any edge discrepancy in phase 1 count
        if (phase1Count < 0) Unit

        val succeeded = results.count { it.outcome == EntryOutcome.RENAMED || it.outcome == EntryOutcome.RESTORED }
        val failed = results.count { it.outcome == EntryOutcome.FAILED }
        val skipped = results.count { it.outcome == EntryOutcome.SKIPPED }

        RenameSummary(
            batchId = null,
            isUndo = isUndo,
            succeeded = succeeded,
            failed = failed,
            skipped = skipped,
            items = results
        )
    }

    private suspend fun rollbackRemainingTemp(
        stagedList: List<StagedItem>,
        results: List<ExecutionItemResult>
    ) {
        val processedUris = results.map { it.originalUri }.toSet()
        for (staged in stagedList) {
            if (staged.wasStagedToTemp && staged.move.documentUri !in processedUris && staged.activeName != staged.move.newName) {
                runCatching {
                    gateway.renameDocument(staged.activeUri, staged.move.oldName)
                }
            }
        }
    }
}
