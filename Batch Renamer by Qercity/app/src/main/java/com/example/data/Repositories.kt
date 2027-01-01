package com.example.data

import com.example.domain.BatchStatus
import com.example.domain.EntryOutcome
import com.example.domain.RenameSummary
import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val dao: HistoryDao) {

    val batches: Flow<List<BatchWithEntries>> = dao.observeBatchesWithEntries()

    suspend fun recordBatch(
        sourceLabel: String,
        sourceTreeUri: String?,
        isMultiPick: Boolean,
        summary: RenameSummary,
        createdAt: Long = System.currentTimeMillis()
    ): Long {
        val batchId = dao.insertBatch(
            RenameBatchEntity(
                createdAt = createdAt,
                sourceLabel = sourceLabel,
                sourceTreeUri = sourceTreeUri,
                isMultiPick = isMultiPick,
                totalCount = summary.items.size,
                successCount = summary.succeeded,
                failedCount = summary.failed,
                skippedCount = summary.skipped,
                status = BatchStatus.APPLIED.name
            )
        )
        val entities = summary.items.map { item ->
            RenameEntryEntity(
                batchId = batchId,
                parentKey = item.parentKey,
                originalUri = item.originalUri,
                currentUri = item.finalUri,
                oldName = item.oldName,
                newName = item.newName,
                outcome = item.outcome.name,
                errorMessage = item.errorMessage
            )
        }
        dao.insertEntries(entities)
        return batchId
    }

    suspend fun getBatch(batchId: Long): BatchWithEntries? = dao.getBatchWithEntries(batchId)

    suspend fun applyUndoSummary(batchId: Long, undoSummary: RenameSummary) {
        val existing = dao.getBatchWithEntries(batchId) ?: return
        val resultByOriginalUri = undoSummary.items.associateBy { it.originalUri }
        val updatedEntries = existing.entries.map { entry ->
            val res = resultByOriginalUri[entry.currentUri]
            if (res != null && res.outcome == EntryOutcome.RESTORED) {
                entry.copy(
                    currentUri = res.finalUri,
                    outcome = EntryOutcome.RESTORED.name,
                    errorMessage = null
                )
            } else if (res != null) {
                entry.copy(errorMessage = res.errorMessage)
            } else {
                entry
            }
        }
        dao.updateEntries(updatedEntries)

        val anyStillRenamed = updatedEntries.any { it.outcome == EntryOutcome.RENAMED.name }
        val newStatus = if (anyStillRenamed) BatchStatus.PARTIAL_UNDO else BatchStatus.UNDONE
        dao.updateBatch(existing.batch.copy(status = newStatus.name))
    }

    suspend fun deleteBatch(batchId: Long) = dao.deleteBatchById(batchId)

    suspend fun clearAll() = dao.clearAllBatches()
}

class PresetRepository(private val dao: PresetDao) {
    val presets: Flow<List<RulePresetEntity>> = dao.observePresets()

    suspend fun savePreset(name: String, rulesJson: String, ruleCount: Int): Long {
        return dao.insertPreset(
            RulePresetEntity(
                name = name.trim(),
                rulesJson = rulesJson,
                ruleCount = ruleCount,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun renamePreset(preset: RulePresetEntity, newName: String) {
        dao.updatePreset(
            preset.copy(
                name = newName.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePreset(id: Long) = dao.deletePresetById(id)
}
