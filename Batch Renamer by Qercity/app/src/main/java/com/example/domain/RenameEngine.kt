package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

/**
 * Pure rename pipeline, validator, and cycle-aware swap planner.
 * Thread-safe and free of Android framework dependencies for fast unit testing.
 */
object RenameEngine {

    private val invalidCharsSet = setOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')

    fun computePreviews(
        orderedFiles: List<FileItem>,
        rules: List<RenameRule>,
        nowMs: Long = System.currentTimeMillis()
    ): List<PreviewRow> {
        val activeRules = rules.filter { it.isEnabled }
        // Pre-compile regex rules once per batch so thousands of files compute quickly
        val regexCache = HashMap<String, Result<Pattern>>()
        for (rule in activeRules) {
            if (rule is RenameRule.FindReplace && rule.useRegex && rule.find.isNotEmpty()) {
                val flags = if (rule.caseSensitive) 0 else Pattern.CASE_INSENSITIVE
                regexCache[rule.id] = runCatching { Pattern.compile(rule.find, flags) }
            }
        }

        // Pre-build date formatters
        val dateFormatCache = HashMap<String, SimpleDateFormat>()
        for (rule in activeRules) {
            if (rule is RenameRule.InsertDate) {
                val safePattern = rule.pattern.ifBlank { "yyyy-MM-dd" }
                dateFormatCache[rule.id] = runCatching {
                    SimpleDateFormat(safePattern, Locale.US)
                }.getOrElse {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US)
                }
            }
        }

        // Assign sequential index per selected file in the user's current sort order
        var selectedIndex = 0
        val proposedNames = HashMap<String, String>(orderedFiles.size)
        val ruleErrorsByUri = HashMap<String, MutableList<ValidationIssue>>()
        val emptyBaseUris = HashSet<String>()

        for (file in orderedFiles) {
            if (!file.isSelected) {
                proposedNames[file.documentUri] = file.originalName
                continue
            }
            val currentIdx = selectedIndex++
            var (base, ext) = splitFileName(file.originalName)
            val rowIssues = mutableListOf<ValidationIssue>()

            for (rule in activeRules) {
                when (rule) {
                    is RenameRule.ReplaceName -> {
                        if (rule.newName.isNotEmpty()) {
                            base = if (rule.addNumbering) {
                                val numberValue = rule.start + (currentIdx * rule.step)
                                val padWidth = rule.padding.coerceIn(1, 10)
                                val formatted = if (numberValue < 0) {
                                    "-" + (-numberValue).toString().padStart(padWidth, '0')
                                } else {
                                    numberValue.toString().padStart(padWidth, '0')
                                }
                                rule.newName + rule.separator + formatted
                            } else {
                                rule.newName
                            }
                        }
                    }

                    is RenameRule.Prefix -> {
                        if (rule.text.isNotEmpty()) {
                            base = rule.text + base
                        }
                    }

                    is RenameRule.Suffix -> {
                        if (rule.text.isNotEmpty()) {
                            base += rule.text
                        }
                    }

                    is RenameRule.FindReplace -> {
                        if (rule.find.isNotEmpty()) {
                            if (rule.useRegex) {
                                val compiled = regexCache[rule.id]
                                if (compiled != null && compiled.isFailure) {
                                    val msg = (compiled.exceptionOrNull() as? PatternSyntaxException)
                                        ?.description ?: "bad pattern"
                                    if (rowIssues.none { it is ValidationIssue.InvalidRegex }) {
                                        rowIssues.add(ValidationIssue.InvalidRegex(msg))
                                    }
                                } else if (compiled != null) {
                                    val matcher = compiled.getOrThrow().matcher(base)
                                    base = runCatching {
                                        if (rule.replaceAll) {
                                            matcher.replaceAll(rule.replace)
                                        } else {
                                            matcher.replaceFirst(rule.replace)
                                        }
                                    }.getOrElse { ex ->
                                        if (rowIssues.none { it is ValidationIssue.InvalidRegex }) {
                                            rowIssues.add(ValidationIssue.InvalidRegex(ex.message ?: "replacement error"))
                                        }
                                        base
                                    }
                                }
                            } else {
                                val ignoreCase = !rule.caseSensitive
                                base = if (rule.replaceAll) {
                                    base.replace(rule.find, rule.replace, ignoreCase = ignoreCase)
                                } else {
                                    replaceFirstLiteral(base, rule.find, rule.replace, ignoreCase)
                                }
                            }
                        }
                    }

                    is RenameRule.AutoNumber -> {
                        val numberValue = rule.start + (currentIdx * rule.step)
                        val padWidth = rule.padding.coerceIn(1, 10)
                        val formatted = if (numberValue < 0) {
                            "-" + (-numberValue).toString().padStart(padWidth, '0')
                        } else {
                            numberValue.toString().padStart(padWidth, '0')
                        }
                        base = when (rule.position) {
                            RulePosition.PREFIX -> formatted + rule.separator + base
                            RulePosition.SUFFIX -> base + rule.separator + formatted
                            RulePosition.REPLACE_NAME -> formatted
                        }
                    }

                    is RenameRule.CaseChange -> {
                        base = applyCase(base, rule.mode)
                        if (rule.applyToExtension && ext.isNotEmpty()) {
                            ext = applyCase(ext, rule.mode)
                        }
                    }

                    is RenameRule.RemoveChars -> {
                        base = when (rule.preset) {
                            RemovePreset.DIGITS -> base.filterNot { it.isDigit() }
                            RemovePreset.SPACES -> base.filterNot { it.isWhitespace() }
                            RemovePreset.PUNCTUATION -> base.filterNot { !it.isLetterOrDigit() && !it.isWhitespace() }
                            RemovePreset.BRACKETS -> base.replace(Regex("""\[[^]]*]|\([^)]*\)|\{[^}]*}"""), "")
                            RemovePreset.CUSTOM -> {
                                if (rule.characters.isEmpty()) base
                                else {
                                    val dropSet = rule.characters.toSet()
                                    base.filterNot { it in dropSet }
                                }
                            }
                        }
                    }

                    is RenameRule.TrimSpaces -> {
                        if (rule.trimEdges) base = base.trim()
                        if (rule.collapseMultiple) {
                            base = base.replace(Regex("\\s{2,}"), " ")
                        }
                        if (rule.replaceWith.isNotEmpty()) {
                            base = base.replace(Regex("\\s+"), rule.replaceWith)
                        }
                    }

                    is RenameRule.InsertDate -> {
                        val dateMs = when (rule.source) {
                            DateSource.FILE_MODIFIED -> if (file.lastModifiedMs > 0L) file.lastModifiedMs else nowMs
                            DateSource.TODAY -> nowMs
                        }
                        val formatted = dateFormatCache[rule.id]?.format(Date(dateMs)) ?: ""
                        if (formatted.isNotEmpty()) {
                            base = when (rule.position) {
                                RulePosition.PREFIX -> formatted + rule.separator + base
                                RulePosition.SUFFIX -> base + rule.separator + formatted
                                RulePosition.REPLACE_NAME -> formatted
                            }
                        }
                    }

                    is RenameRule.ChangeExtension -> {
                        if (rule.lowerCaseOnly) {
                            ext = ext.lowercase(Locale.ROOT)
                        } else {
                            val cleanExt = rule.newExtension.trim().trimStart('.')
                            if (cleanExt.isNotEmpty()) {
                                ext = cleanExt
                            }
                        }
                    }
                }
            }

            if (base.isBlank()) {
                emptyBaseUris.add(file.documentUri)
            }
            val finalName = joinFileName(base, ext)
            proposedNames[file.documentUri] = finalName
            if (rowIssues.isNotEmpty()) {
                ruleErrorsByUri[file.documentUri] = rowIssues
            }
        }

        // Validation per parent folder (case-insensitive to match Android/FAT storage rules)
        val byParent = orderedFiles.groupBy { it.parentKey }
        val duplicateTargets = HashSet<String>()
        val existingCollisions = HashSet<String>()
        val swapRequired = HashSet<String>()

        for ((_, folderFiles) in byParent) {
            val unselectedNamesLower = folderFiles
                .filter { !it.isSelected }
                .map { it.originalName.lowercase(Locale.ROOT) }
                .toSet()

            val selectedFiles = folderFiles.filter { it.isSelected }
            val targetBuckets = HashMap<String, MutableList<FileItem>>()
            val selectedOriginalLower = HashSet<String>()

            for (file in selectedFiles) {
                selectedOriginalLower.add(file.originalName.lowercase(Locale.ROOT))
                val target = (proposedNames[file.documentUri] ?: file.originalName).lowercase(Locale.ROOT)
                targetBuckets.getOrPut(target) { mutableListOf() }.add(file)
            }

            for ((targetLower, items) in targetBuckets) {
                if (items.size > 1) {
                    items.forEach { duplicateTargets.add(it.documentUri) }
                }
                if (targetLower in unselectedNamesLower) {
                    items.forEach { existingCollisions.add(it.documentUri) }
                }
            }

            // Detect files whose target name currently belongs to another selected file being renamed
            val changing = selectedFiles.filter {
                val proposed = proposedNames[it.documentUri] ?: it.originalName
                proposed != it.originalName
            }
            val changingOriginals = changing.map { it.originalName.lowercase(Locale.ROOT) }.toSet()

            for (file in changing) {
                val proposedLower = (proposedNames[file.documentUri] ?: file.originalName).lowercase(Locale.ROOT)
                val isCaseOnlySelfRename = proposedLower == file.originalName.lowercase(Locale.ROOT) &&
                    (proposedNames[file.documentUri] ?: file.originalName) != file.originalName
                if (isCaseOnlySelfRename || proposedLower in changingOriginals) {
                    swapRequired.add(file.documentUri)
                }
            }
        }

        return orderedFiles.map { file ->
            val proposed = proposedNames[file.documentUri] ?: file.originalName
            val issues = mutableListOf<ValidationIssue>()
            if (file.isSelected) {
                ruleErrorsByUri[file.documentUri]?.let { issues.addAll(it) }
                val (base, _) = splitFileName(proposed)
                if (file.documentUri in emptyBaseUris || proposed.isBlank() || base.isBlank()) {
                    issues.add(ValidationIssue.EmptyName)
                } else if (proposed == "." || proposed == "..") {
                    issues.add(ValidationIssue.ReservedName)
                }
                val badChars = proposed
                    .filter { it in invalidCharsSet || it.code < 0x20 }
                    .toSet()
                    .joinToString("")
                if (badChars.isNotEmpty()) {
                    issues.add(ValidationIssue.InvalidCharacters(badChars))
                }
                if (proposed.toByteArray(Charsets.UTF_8).size > 255) {
                    issues.add(ValidationIssue.NameTooLong)
                }
                if (file.documentUri in duplicateTargets) {
                    issues.add(ValidationIssue.DuplicateTarget)
                }
                if (file.documentUri in existingCollisions) {
                    issues.add(ValidationIssue.ExistingCollision)
                }
            }
            PreviewRow(
                file = file,
                proposedName = proposed,
                isChanged = file.isSelected && proposed != file.originalName,
                issues = issues,
                requiresTempSwap = file.isSelected && proposed != file.originalName && file.documentUri in swapRequired
            )
        }
    }

    fun buildPlan(
        previews: List<PreviewRow>,
        sourceLabel: String,
        sourceTreeUri: String?,
        isMultiPick: Boolean
    ): RenamePlan? {
        if (previews.any { it.hasError }) return null
        val changed = previews.filter { it.isChanged }
        if (changed.isEmpty()) return null

        val allExistingByParent = previews.groupBy { it.file.parentKey }
            .mapValues { (_, rows) -> rows.map { it.file.originalName.lowercase(Locale.ROOT) }.toMutableSet() }
            .toMutableMap()

        val token = UUID.randomUUID().toString().take(8)
        var swapIndex = 0
        val moves = changed.map { row ->
            val reserved = allExistingByParent.getOrPut(row.file.parentKey) { mutableSetOf() }
            val tempName = if (row.requiresTempSwap) {
                val (_, ext) = splitFileName(row.file.originalName)
                var candidate: String
                do {
                    candidate = joinFileName(".__qbr_tmp_${token}_${swapIndex++}", ext)
                } while (candidate.lowercase(Locale.ROOT) in reserved)
                reserved.add(candidate.lowercase(Locale.ROOT))
                candidate
            } else {
                null
            }
            PlannedMove(
                documentUri = row.file.documentUri,
                parentKey = row.file.parentKey,
                oldName = row.file.originalName,
                newName = row.proposedName,
                tempName = tempName,
                requiresTempSwap = row.requiresTempSwap
            )
        }

        return RenamePlan(
            moves = moves,
            swapCount = moves.count { it.requiresTempSwap },
            sourceLabel = sourceLabel,
            sourceTreeUri = sourceTreeUri,
            isMultiPick = isMultiPick
        )
    }

    /**
     * Builds a safe reverse swap plan for undoing any previous batch of renamed entries.
     */
    fun buildReversePlan(entries: List<PlannedMove>): List<PlannedMove> {
        val token = UUID.randomUUID().toString().take(8)
        var idx = 0
        val byParent = entries.groupBy { it.parentKey }
        val result = ArrayList<PlannedMove>(entries.size)

        for ((parentKey, folderEntries) in byParent) {
            val activeOriginals = folderEntries.map { it.oldName.lowercase(Locale.ROOT) }.toSet()
            val reserved = activeOriginals.toMutableSet().apply {
                folderEntries.forEach { add(it.newName.lowercase(Locale.ROOT)) }
            }
            for (entry in folderEntries) {
                val targetLower = entry.newName.lowercase(Locale.ROOT)
                val needsSwap = targetLower in activeOriginals ||
                    (entry.oldName.equals(entry.newName, ignoreCase = true) && entry.oldName != entry.newName)
                val tempName = if (needsSwap) {
                    val (_, ext) = splitFileName(entry.oldName)
                    var candidate: String
                    do {
                        candidate = joinFileName(".__qbr_undo_${token}_${idx++}", ext)
                    } while (candidate.lowercase(Locale.ROOT) in reserved)
                    reserved.add(candidate.lowercase(Locale.ROOT))
                    candidate
                } else {
                    null
                }
                result.add(
                    PlannedMove(
                        documentUri = entry.documentUri,
                        parentKey = parentKey,
                        oldName = entry.oldName,
                        newName = entry.newName,
                        tempName = tempName,
                        requiresTempSwap = needsSwap
                    )
                )
            }
        }
        return result
    }

    private fun replaceFirstLiteral(input: String, find: String, replace: String, ignoreCase: Boolean): String {
        val idx = input.indexOf(find, ignoreCase = ignoreCase)
        return if (idx < 0) input
        else input.substring(0, idx) + replace + input.substring(idx + find.length)
    }

    private fun applyCase(input: String, mode: CaseMode): String {
        return when (mode) {
            CaseMode.UPPER -> input.uppercase(Locale.ROOT)
            CaseMode.LOWER -> input.lowercase(Locale.ROOT)
            CaseMode.TITLE -> toTitleCase(input)
        }
    }

    private fun toTitleCase(input: String): String {
        val sb = StringBuilder(input.length)
        var capitalizeNext = true
        for (ch in input) {
            when {
                ch.isLetter() -> {
                    sb.append(if (capitalizeNext) ch.titlecaseChar() else ch.lowercaseChar())
                    capitalizeNext = false
                }
                ch.isDigit() -> {
                    sb.append(ch)
                    capitalizeNext = false
                }
                else -> {
                    sb.append(ch)
                    capitalizeNext = true
                }
            }
        }
        return sb.toString()
    }
}
