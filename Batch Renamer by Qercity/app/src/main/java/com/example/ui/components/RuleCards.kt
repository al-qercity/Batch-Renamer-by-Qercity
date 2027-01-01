package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TextRotationNone
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CaseMode
import com.example.domain.DateSource
import com.example.domain.RemovePreset
import com.example.domain.RenameRule
import com.example.domain.RulePosition
import com.example.ui.theme.AppTheme

private data class RulePickerItem(
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String,
    val factory: () -> RenameRule
)

@Composable
fun RuleQuickAddBar(
    onAddRule: (RenameRule) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AppTheme.palette
    val items = listOf(
        RulePickerItem(R.string.rule_new_name, Icons.Rounded.Edit, "add_rule_new_name") { RenameRule.ReplaceName() },
        RulePickerItem(R.string.rule_prefix, Icons.Rounded.TextFields, "add_rule_prefix") { RenameRule.Prefix() },
        RulePickerItem(R.string.rule_suffix, Icons.Rounded.TextFields, "add_rule_suffix") { RenameRule.Suffix() },
        RulePickerItem(R.string.rule_find_replace, Icons.Rounded.FindReplace, "add_rule_replace") { RenameRule.FindReplace() },
        RulePickerItem(R.string.rule_auto_number, Icons.Rounded.FormatListNumbered, "add_rule_number") { RenameRule.AutoNumber() },
        RulePickerItem(R.string.rule_case, Icons.Rounded.TextRotationNone, "add_rule_case") { RenameRule.CaseChange() },
        RulePickerItem(R.string.rule_remove_chars, Icons.Rounded.RemoveCircleOutline, "add_rule_remove") { RenameRule.RemoveChars() },
        RulePickerItem(R.string.rule_trim_spaces, Icons.Rounded.SpaceBar, "add_rule_trim") { RenameRule.TrimSpaces() },
        RulePickerItem(R.string.rule_insert_date, Icons.Rounded.CalendarMonth, "add_rule_date") { RenameRule.InsertDate() },
        RulePickerItem(R.string.rule_extension, Icons.Rounded.Transform, "add_rule_ext") { RenameRule.ChangeExtension() }
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            TactileButton(
                onClick = { onAddRule(item.factory()) },
                style = TactileButtonStyle.SecondaryRaised,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.testTag(item.testTag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = palette.ink,
                    modifier = Modifier.size(16.dp)
                )
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = palette.ink,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(item.labelRes),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun ReorderableRuleCard(
    rule: RenameRule,
    index: Int,
    totalCount: Int,
    onUpdate: (RenameRule) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AppTheme.palette
    val borderColor = if (rule.isEnabled) palette.yellow.copy(alpha = 0.72f) else palette.borderSubtle

    RaisedCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        elevation = 5.dp,
        borderColor = borderColor
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Step index badge (yellow with black text)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (rule.isEnabled) palette.yellow else palette.surfaceInset),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (rule.isEnabled) palette.onYellow else palette.inkMuted
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onUpdate(rule.copyFlags(isExpanded = !rule.isExpanded)) },
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = ruleTitle(rule),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (rule.isEnabled) palette.ink else palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ruleSummary(rule),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TactileToggle(
                    checked = rule.isEnabled,
                    onCheckedChange = { onUpdate(rule.copyFlags(isEnabled = it)) },
                    modifier = Modifier.testTag("rule_toggle_$index")
                )

                IconButton(
                    onClick = { onUpdate(rule.copyFlags(isExpanded = !rule.isExpanded)) }
                ) {
                    Icon(
                        imageVector = if (rule.isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (rule.isExpanded) "Collapse rule" else "Expand rule",
                        tint = palette.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = rule.isExpanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionDivider()
                    RuleEditorBody(rule = rule, onUpdate = onUpdate)

                    // Move up, Move down, and Delete controls (all 48.dp min touch target)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = onMoveUp,
                                enabled = index > 0,
                                modifier = Modifier.testTag("rule_move_up_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = stringResource(R.string.action_move_up),
                                    tint = if (index > 0) palette.ink else palette.inkMuted.copy(alpha = 0.35f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onMoveDown,
                                enabled = index < totalCount - 1,
                                modifier = Modifier.testTag("rule_move_down_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = stringResource(R.string.action_move_down),
                                    tint = if (index < totalCount - 1) palette.ink else palette.inkMuted.copy(alpha = 0.35f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("rule_delete_$index")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = palette.errorInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleEditorBody(
    rule: RenameRule,
    onUpdate: (RenameRule) -> Unit
) {
    when (rule) {
        is RenameRule.ReplaceName -> {
            StyledRuleInput(
                value = rule.newName,
                onValueChange = { onUpdate(rule.copy(newName = it)) },
                label = "New file name (keeps extension)",
                placeholder = "e.g. Vacation",
                testTag = "input_new_name"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Add numbers (recommended for multiple files)",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                TactileToggle(
                    checked = rule.addNumbering,
                    onCheckedChange = { onUpdate(rule.copy(addNumbering = it)) },
                    modifier = Modifier.testTag("toggle_new_name_numbers")
                )
            }
            if (rule.addNumbering) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StyledRuleInput(
                        value = rule.start.toString(),
                        onValueChange = { txt ->
                            val parsed = txt.toIntOrNull() ?: if (txt.isEmpty()) 0 else rule.start
                            onUpdate(rule.copy(start = parsed))
                        },
                        label = "Start",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                    StyledRuleInput(
                        value = rule.step.toString(),
                        onValueChange = { txt ->
                            val parsed = txt.toIntOrNull()?.coerceAtLeast(1) ?: rule.step
                            onUpdate(rule.copy(step = parsed))
                        },
                        label = "Step",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                    StyledRuleInput(
                        value = rule.padding.toString(),
                        onValueChange = { txt ->
                            val parsed = txt.toIntOrNull()?.coerceIn(1, 8) ?: rule.padding
                            onUpdate(rule.copy(padding = parsed))
                        },
                        label = "Digits",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                }
                StyledRuleInput(
                    value = rule.separator,
                    onValueChange = { onUpdate(rule.copy(separator = it)) },
                    label = "Separator (optional)",
                    placeholder = "e.g. _ or -"
                )
            }
        }

        is RenameRule.Prefix -> {
            StyledRuleInput(
                value = rule.text,
                onValueChange = { onUpdate(rule.copy(text = it)) },
                label = "Text to add at the start",
                placeholder = "e.g. Trip_",
                testTag = "input_prefix"
            )
        }

        is RenameRule.Suffix -> {
            StyledRuleInput(
                value = rule.text,
                onValueChange = { onUpdate(rule.copy(text = it)) },
                label = "Text before file extension",
                placeholder = "e.g. _edited",
                testTag = "input_suffix"
            )
        }

        is RenameRule.FindReplace -> {
            StyledRuleInput(
                value = rule.find,
                onValueChange = { onUpdate(rule.copy(find = it)) },
                label = if (rule.useRegex) "Regex pattern" else "Find text",
                placeholder = if (rule.useRegex) "e.g. \\d+" else "e.g. IMG_",
                testTag = "input_find"
            )
            StyledRuleInput(
                value = rule.replace,
                onValueChange = { onUpdate(rule.copy(replace = it)) },
                label = "Replace with",
                placeholder = "Leave blank to remove",
                testTag = "input_replace"
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePill("Regex", rule.useRegex) { onUpdate(rule.copy(useRegex = !rule.useRegex)) }
                SelectablePill("Match case", rule.caseSensitive) { onUpdate(rule.copy(caseSensitive = !rule.caseSensitive)) }
                SelectablePill("Replace all", rule.replaceAll) { onUpdate(rule.copy(replaceAll = !rule.replaceAll)) }
            }
        }

        is RenameRule.AutoNumber -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StyledRuleInput(
                    value = rule.start.toString(),
                    onValueChange = { txt ->
                        val parsed = txt.toIntOrNull() ?: if (txt.isEmpty()) 0 else rule.start
                        onUpdate(rule.copy(start = parsed))
                    },
                    label = "Start",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
                StyledRuleInput(
                    value = rule.step.toString(),
                    onValueChange = { txt ->
                        val parsed = txt.toIntOrNull()?.coerceAtLeast(1) ?: rule.step
                        onUpdate(rule.copy(step = parsed))
                    },
                    label = "Step",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
                StyledRuleInput(
                    value = rule.padding.toString(),
                    onValueChange = { txt ->
                        val parsed = txt.toIntOrNull()?.coerceIn(1, 8) ?: rule.padding
                        onUpdate(rule.copy(padding = parsed))
                    },
                    label = "Digits",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
            }
            StyledRuleInput(
                value = rule.separator,
                onValueChange = { onUpdate(rule.copy(separator = it)) },
                label = "Separator (optional)",
                placeholder = "e.g. _ or -"
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePill("Before", rule.position == RulePosition.PREFIX) {
                    onUpdate(rule.copy(position = RulePosition.PREFIX))
                }
                SelectablePill("After", rule.position == RulePosition.SUFFIX) {
                    onUpdate(rule.copy(position = RulePosition.SUFFIX))
                }
                SelectablePill("Replace name", rule.position == RulePosition.REPLACE_NAME) {
                    onUpdate(rule.copy(position = RulePosition.REPLACE_NAME))
                }
            }
        }

        is RenameRule.CaseChange -> {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePill("UPPER", rule.mode == CaseMode.UPPER) { onUpdate(rule.copy(mode = CaseMode.UPPER)) }
                SelectablePill("lower", rule.mode == CaseMode.LOWER) { onUpdate(rule.copy(mode = CaseMode.LOWER)) }
                SelectablePill("Title Case", rule.mode == CaseMode.TITLE) { onUpdate(rule.copy(mode = CaseMode.TITLE)) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Also change extension", style = MaterialTheme.typography.bodyMedium)
                TactileToggle(
                    checked = rule.applyToExtension,
                    onCheckedChange = { onUpdate(rule.copy(applyToExtension = it)) }
                )
            }
        }

        is RenameRule.RemoveChars -> {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePill("Custom", rule.preset == RemovePreset.CUSTOM) { onUpdate(rule.copy(preset = RemovePreset.CUSTOM)) }
                SelectablePill("Digits", rule.preset == RemovePreset.DIGITS) { onUpdate(rule.copy(preset = RemovePreset.DIGITS)) }
                SelectablePill("Spaces", rule.preset == RemovePreset.SPACES) { onUpdate(rule.copy(preset = RemovePreset.SPACES)) }
                SelectablePill("Symbols", rule.preset == RemovePreset.PUNCTUATION) { onUpdate(rule.copy(preset = RemovePreset.PUNCTUATION)) }
                SelectablePill("( ) [ ]", rule.preset == RemovePreset.BRACKETS) { onUpdate(rule.copy(preset = RemovePreset.BRACKETS)) }
            }
            if (rule.preset == RemovePreset.CUSTOM) {
                StyledRuleInput(
                    value = rule.characters,
                    onValueChange = { onUpdate(rule.copy(characters = it)) },
                    label = "Characters to remove",
                    placeholder = "e.g. _-()"
                )
            }
        }

        is RenameRule.TrimSpaces -> {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePill("Trim edges", rule.trimEdges) { onUpdate(rule.copy(trimEdges = !rule.trimEdges)) }
                SelectablePill("Collapse doubles", rule.collapseMultiple) { onUpdate(rule.copy(collapseMultiple = !rule.collapseMultiple)) }
            }
            StyledRuleInput(
                value = rule.replaceWith,
                onValueChange = { onUpdate(rule.copy(replaceWith = it)) },
                label = "Replace remaining spaces with (optional)",
                placeholder = "e.g. _ or -"
            )
        }

        is RenameRule.InsertDate -> {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePill("File date", rule.source == DateSource.FILE_MODIFIED) {
                    onUpdate(rule.copy(source = DateSource.FILE_MODIFIED))
                }
                SelectablePill("Today", rule.source == DateSource.TODAY) {
                    onUpdate(rule.copy(source = DateSource.TODAY))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("yyyy-MM-dd", "yyyyMMdd", "dd-MM-yyyy", "yyyy-MM-dd_HHmm").forEach { pat ->
                    SelectablePill(pat, rule.pattern == pat) { onUpdate(rule.copy(pattern = pat)) }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePill("Before", rule.position == RulePosition.PREFIX) { onUpdate(rule.copy(position = RulePosition.PREFIX)) }
                SelectablePill("After", rule.position == RulePosition.SUFFIX) { onUpdate(rule.copy(position = RulePosition.SUFFIX)) }
                SelectablePill("Replace", rule.position == RulePosition.REPLACE_NAME) { onUpdate(rule.copy(position = RulePosition.REPLACE_NAME)) }
            }
            StyledRuleInput(
                value = rule.separator,
                onValueChange = { onUpdate(rule.copy(separator = it)) },
                label = "Separator",
                placeholder = "e.g. _"
            )
        }

        is RenameRule.ChangeExtension -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Lowercase current extension only", style = MaterialTheme.typography.bodyMedium)
                TactileToggle(
                    checked = rule.lowerCaseOnly,
                    onCheckedChange = { onUpdate(rule.copy(lowerCaseOnly = it)) }
                )
            }
            if (!rule.lowerCaseOnly) {
                StyledRuleInput(
                    value = rule.newExtension,
                    onValueChange = { onUpdate(rule.copy(newExtension = it)) },
                    label = "New extension (no dot needed)",
                    placeholder = "e.g. jpg, pdf, png"
                )
            }
        }
    }
}

@Composable
fun StyledRuleInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String? = null
) {
    val palette = AppTheme.palette
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
    }
    val inFlight = remember { ArrayDeque<String>() }

    // Sync only genuine external updates (presets, clear, etc.).
    // Ignore stale echoes of our own recent edits so the cursor never jumps back.
    LaunchedEffect(value) {
        val matchIndex = inFlight.indexOf(value)
        if (matchIndex >= 0) {
            repeat(matchIndex + 1) { inFlight.removeFirst() }
        } else if (value != fieldValue.text) {
            inFlight.clear()
            fieldValue = TextFieldValue(text = value, selection = TextRange(value.length))
        }
    }

    OutlinedTextField(
        value = fieldValue,
        onValueChange = { updated ->
            val textChanged = updated.text != fieldValue.text
            fieldValue = updated
            if (textChanged) {
                inFlight.addLast(updated.text)
                if (inFlight.size > 32) inFlight.removeFirst()
                onValueChange(updated.text)
            }
        },
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        placeholder = if (placeholder.isNotEmpty()) {
            { Text(placeholder, color = palette.inkMuted.copy(alpha = 0.7f)) }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.ink),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.ink,
            unfocusedBorderColor = palette.borderSubtle,
            focusedContainerColor = palette.surfaceInset.copy(alpha = 0.45f),
            unfocusedContainerColor = palette.surfaceInset.copy(alpha = 0.35f),
            focusedLabelColor = palette.ink,
            unfocusedLabelColor = palette.inkMuted,
            cursorColor = palette.ink
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    )
}

@Composable
fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = AppTheme.palette
    val bg = if (selected) palette.yellow else palette.surfaceInset
    val fg = if (selected) palette.onYellow else palette.ink
    val border = if (selected) palette.onYellow.copy(alpha = 0.25f) else palette.borderSubtle

    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
                .border(1.dp, border, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = fg,
                maxLines = 1
            )
        }
    }
}

private fun ruleTitle(rule: RenameRule): String = when (rule) {
    is RenameRule.ReplaceName -> "New Name (Full)"
    is RenameRule.Prefix -> "Prefix"
    is RenameRule.Suffix -> "Suffix"
    is RenameRule.FindReplace -> if (rule.useRegex) "Find & Replace (Regex)" else "Find & Replace"
    is RenameRule.AutoNumber -> "Auto Numbering"
    is RenameRule.CaseChange -> "Case Change"
    is RenameRule.RemoveChars -> "Remove Characters"
    is RenameRule.TrimSpaces -> "Trim Spaces"
    is RenameRule.InsertDate -> "Insert Date"
    is RenameRule.ChangeExtension -> "Change Extension"
}

private fun ruleSummary(rule: RenameRule): String = when (rule) {
    is RenameRule.ReplaceName -> when {
        rule.newName.isEmpty() -> "Tap to enter a brand-new filename"
        rule.addNumbering -> "\"${rule.newName}${rule.separator}${rule.start.toString().padStart(rule.padding.coerceIn(1, 8), '0')}\" …"
        else -> "Rename to \"${rule.newName}\""
    }
    is RenameRule.Prefix -> if (rule.text.isEmpty()) "Tap to enter prefix" else "Add \"${rule.text}\" at start"
    is RenameRule.Suffix -> if (rule.text.isEmpty()) "Tap to enter suffix" else "Add \"${rule.text}\" before ext"
    is RenameRule.FindReplace -> if (rule.find.isEmpty()) "Tap to configure" else "\"${rule.find}\" → \"${rule.replace}\""
    is RenameRule.AutoNumber -> "Start ${rule.start}, step ${rule.step}, ${rule.padding} digits (${rule.position.name.lowercase()})"
    is RenameRule.CaseChange -> when (rule.mode) {
        CaseMode.UPPER -> "Convert to UPPERCASE"
        CaseMode.LOWER -> "Convert to lowercase"
        CaseMode.TITLE -> "Convert to Title Case"
    }
    is RenameRule.RemoveChars -> when (rule.preset) {
        RemovePreset.CUSTOM -> if (rule.characters.isEmpty()) "Tap to specify characters" else "Drop: \"${rule.characters}\""
        RemovePreset.DIGITS -> "Remove all numbers"
        RemovePreset.SPACES -> "Remove all spaces"
        RemovePreset.PUNCTUATION -> "Remove symbols & punctuation"
        RemovePreset.BRACKETS -> "Remove bracketed text"
    }
    is RenameRule.TrimSpaces -> if (rule.replaceWith.isNotEmpty()) "Trim & replace spaces with \"${rule.replaceWith}\"" else "Clean extra spaces"
    is RenameRule.InsertDate -> "${if (rule.source == DateSource.TODAY) "Today" else "Modified"} (${rule.pattern})"
    is RenameRule.ChangeExtension -> if (rule.lowerCaseOnly) "Lowercase extension" else if (rule.newExtension.isBlank()) "Tap to set extension" else "Set .${rule.newExtension.trim().trimStart('.')}"
}
