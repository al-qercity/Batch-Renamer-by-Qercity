package com.example.domain

import java.util.UUID

data class FileItem(
    val documentUri: String,
    val parentKey: String,
    val relativeFolder: String,
    val originalName: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val mimeType: String,
    val isSelected: Boolean = true
) {
    val extension: String
        get() = splitFileName(originalName).second.lowercase()
}

enum class SortField {
    NAME,
    DATE,
    SIZE,
    TYPE
}

enum class SortDirection {
    ASC,
    DESC
}

enum class RulePosition {
    PREFIX,
    SUFFIX,
    REPLACE_NAME
}

enum class CaseMode {
    UPPER,
    LOWER,
    TITLE
}

enum class DateSource {
    FILE_MODIFIED,
    TODAY
}

enum class RemovePreset {
    CUSTOM,
    DIGITS,
    SPACES,
    PUNCTUATION,
    BRACKETS
}

sealed class RenameRule {
    abstract val id: String
    abstract val isEnabled: Boolean
    abstract val isExpanded: Boolean

    abstract fun copyFlags(
        isEnabled: Boolean = this.isEnabled,
        isExpanded: Boolean = this.isExpanded
    ): RenameRule

    data class ReplaceName(
        override val id: String = newRuleId(),
        override val isEnabled: Boolean = true,
        override val isExpanded: Boolean = true,
        val newName: String = "",
        val addNumbering: Boolean = true,
        val start: Int = 1,
        val step: Int = 1,
        val padding: Int = 2,
        val separator: String = "_"
    ) : RenameRule() {
        override fun copyFlags(isEnabled: Boolean, isExpanded: Boolean): RenameRule =
            copy(isEnabled = isEnabled, isExpanded = isExpanded)
    }

    data class Prefix(
        override val id: String = newRuleId(),
        override val isEnabled: Boolean = true,
        override val isExpanded: Boolean = true,
        val text: String = ""
    ) : RenameRule() {
        override fun copyFlags(isEnabled: Boolean, isExpanded: Boolean): RenameRule =
            copy(isEnabled = isEnabled, isExpanded = isExpanded)
    }

    data class Suffix(
        override val id: String = newRuleId(),
        override val isEnabled: Boolean = true,
        override val isExpanded: Boolean = true,
        val text: String = ""
    ) : RenameRule() {
        override fun copyFlags(isEnabled: Boolean, isExpanded: Boolean): RenameRule =
            copy(isEnabled = isEnabled, isExpanded = isExpanded)
    }

    data class FindReplace(
        override val id: String = newRuleId(),
        override val isEnabled: Boolean = true,
        override val isExpanded: Boolean = true,
        val find: String = "",
        val replace: String = "",
        val useRegex: Boolean = false,
        val caseSensitive: Boolean = false,
        val replaceAll: Boolean = true
    ) : RenameRule() {
        override fun copyFlags(isEnabled: Boolean, isExpanded: Boolean): RenameRule =
            copy(isEnabled = isEnabled, isExpanded = isExpanded)
    }

    data class AutoNumber(
        override val id: String = newRuleId(),
        override val isEnabled: Boolean = true,
        override val isExpanded: Boolean = true,
        val start: Int = 1,
        val step: Int = 1,
        val padding: Int = 2,
        val separator: String = "_",
        val position: RulePosition = RulePosition.SUFFIX
    ) : RenameRule() {
        override fun copyFlags(isEnabled: Boolean, isExpanded: Boolean): RenameRule =
            copy(isEnabled = isEnabled, isExpanded = isExpanded)
    }

    data class CaseChange(
        override val id: String = newRuleId(),
        override val isEnabled: Boolean = true,
        override val isExpanded: Boolean = true,
        val mode: CaseMode = CaseMode.TITLE,
        val applyToExtension: Boolean = false
    ) : RenameRule() {
        override fun copyFlags(isEnabled: Boolean, isExpanded: Boolean): RenameRule =
            copy(isEnabled = isEnabled, isExpanded = isExpanded)
    }

    data class RemoveChars(
        override val id: String = newRuleId(),
        override val isEnabled: Boolean = true,
        override val isExpanded: Boolean = true,
        val characters: String = "",
        val preset: RemovePreset = RemovePreset.CUSTOM
    ) : RenameRule() {
        override fun copyFlags(isEnabled: Boolean, isExpanded: Boolean): RenameRule =
            copy(isEnabled = isEnabled, isExpanded = isExpanded)
    }

    data class TrimSpaces(
        override val id: String = newRuleId(),
        override val isEnabled: Boolean = true,
        override val isExpanded: Boolean = true,
        val trimEdges: Boolean = true,
        val collapseMultiple: Boolean = true,
        val replaceWith: String = ""
    ) : RenameRule() {
        override fun copyFlags(isEnabled: Boolean, isExpanded: Boolean): RenameRule =
            copy(isEnabled = isEnabled, isExpanded = isExpanded)
    }

    data class InsertDate(
        override val id: String = newRuleId(),
        override val isEnabled: Boolean = true,
        override val isExpanded: Boolean = true,
        val source: DateSource = DateSource.FILE_MODIFIED,
        val pattern: String = "yyyy-MM-dd",
        val separator: String = "_",
        val position: RulePosition = RulePosition.PREFIX
    ) : RenameRule() {
        override fun copyFlags(isEnabled: Boolean, isExpanded: Boolean): RenameRule =
            copy(isEnabled = isEnabled, isExpanded = isExpanded)
    }

    data class ChangeExtension(
        override val id: String = newRuleId(),
        override val isEnabled: Boolean = true,
        override val isExpanded: Boolean = true,
        val newExtension: String = "",
        val lowerCaseOnly: Boolean = false
    ) : RenameRule() {
        override fun copyFlags(isEnabled: Boolean, isExpanded: Boolean): RenameRule =
            copy(isEnabled = isEnabled, isExpanded = isExpanded)
    }
}

fun newRuleId(): String = UUID.randomUUID().toString()

sealed class ValidationIssue(val message: String) {
    data object EmptyName : ValidationIssue("Name cannot be empty")
    data class InvalidCharacters(val chars: String) : ValidationIssue("Invalid chars: $chars")
    data object ReservedName : ValidationIssue("Invalid dot-only name")
    data object NameTooLong : ValidationIssue("Name exceeds 255 bytes")
    data object DuplicateTarget : ValidationIssue("Duplicate target name in folder")
    data object ExistingCollision : ValidationIssue("Matches an existing unselected file")
    data class InvalidRegex(val detail: String) : ValidationIssue("Invalid regex: $detail")
}

data class PreviewRow(
    val file: FileItem,
    val proposedName: String,
    val isChanged: Boolean,
    val issues: List<ValidationIssue>,
    val requiresTempSwap: Boolean
) {
    val hasError: Boolean get() = issues.isNotEmpty()
}

data class PlannedMove(
    val documentUri: String,
    val parentKey: String,
    val oldName: String,
    val newName: String,
    val tempName: String?,
    val requiresTempSwap: Boolean
)

data class RenamePlan(
    val moves: List<PlannedMove>,
    val swapCount: Int,
    val sourceLabel: String,
    val sourceTreeUri: String?,
    val isMultiPick: Boolean
)

data class ExecutionItemResult(
    val originalUri: String,
    val finalUri: String,
    val parentKey: String,
    val oldName: String,
    val newName: String,
    val outcome: EntryOutcome,
    val errorMessage: String? = null
)

data class RenameSummary(
    val batchId: Long?,
    val isUndo: Boolean,
    val succeeded: Int,
    val failed: Int,
    val skipped: Int,
    val items: List<ExecutionItemResult>
)

sealed class BatchExecutionState {
    data object Idle : BatchExecutionState()
    data class Confirming(val plan: RenamePlan) : BatchExecutionState()
    data class Running(
        val completed: Int,
        val total: Int,
        val currentFile: String,
        val isUndo: Boolean = false
    ) : BatchExecutionState()
    data class Summary(val summary: RenameSummary) : BatchExecutionState()
}

enum class BatchStatus {
    APPLIED,
    PARTIAL_UNDO,
    UNDONE
}

enum class EntryOutcome {
    RENAMED,
    FAILED,
    SKIPPED,
    RESTORED
}

/**
 * Splits a file name into (baseName, extensionWithoutDot).
 * Leading dotfiles without another dot (e.g., ".gitignore") keep the full name as baseName.
 */
fun splitFileName(fileName: String): Pair<String, String> {
    val lastDot = fileName.lastIndexOf('.')
    return if (lastDot <= 0 || lastDot == fileName.length - 1) {
        fileName to ""
    } else {
        fileName.substring(0, lastDot) to fileName.substring(lastDot + 1)
    }
}

fun joinFileName(base: String, ext: String): String {
    return if (ext.isEmpty()) base else "$base.$ext"
}
