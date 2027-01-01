package com.example.ui.screens

import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.PreviewRow
import com.example.domain.RenameRule
import com.example.domain.SortDirection
import com.example.domain.SortField
import com.example.ui.RenameUiState
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.IllustrationVariant
import com.example.ui.components.RaisedCard
import com.example.ui.components.ReorderableRuleCard
import com.example.ui.components.RuleQuickAddBar
import com.example.ui.components.StackedFilesIllustration
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileButtonStyle
import com.example.ui.components.TactileCheckbox
import com.example.ui.components.TactileToggle
import com.example.ui.components.TranslucentPanel
import com.example.ui.components.YellowPillBadge
import com.example.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RenameScreen(
    state: RenameUiState,
    presetCount: Int,
    onPickFolder: () -> Unit,
    onPickFiles: () -> Unit,
    onRefresh: () -> Unit,
    onToggleSubfolders: (Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    onToggleFile: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onSortField: (SortField) -> Unit,
    onToggleOnlyIssues: () -> Unit,
    onToggleRulesExpanded: () -> Unit,
    onAddRule: (RenameRule) -> Unit,
    onUpdateRule: (RenameRule) -> Unit,
    onMoveRuleUp: (String) -> Unit,
    onMoveRuleDown: (String) -> Unit,
    onRemoveRule: (String) -> Unit,
    onClearRules: () -> Unit,
    onOpenPresets: () -> Unit,
    onRequestRename: () -> Unit,
    bottomBarSpacer: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val palette = AppTheme.palette

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))

            // Top translucent header card with vector logo and Presets shortcut
            TranslucentPanel(
                cornerRadius = 26.dp,
                elevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        BrandLogoMark(
                            size = 40.dp,
                            contentDescription = stringResource(R.string.logo_content_desc)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.brand_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.brand_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted,
                                maxLines = 1
                            )
                        }
                    }

                    TactileButton(
                        onClick = onOpenPresets,
                        style = TactileButtonStyle.SecondaryRaised,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("open_presets_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (presetCount > 0) "Presets ($presetCount)" else "Presets",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (state.totalFiles == 0 && !state.isLoadingFiles && state.sourceTreeUri == null && !state.isMultiPick) {
                // Handcrafted empty state
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = bottomBarSpacer + 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        RaisedCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 28.dp,
                            elevation = 8.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StackedFilesIllustration(size = 116.dp, variant = IllustrationVariant.Files)
                                Text(
                                    text = stringResource(R.string.empty_files_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.ink,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.empty_files_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.inkMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TactileButton(
                                        onClick = onPickFolder,
                                        style = TactileButtonStyle.PrimaryYellow,
                                        modifier = Modifier.weight(1f).testTag("pick_folder_button")
                                    ) {
                                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text(stringResource(R.string.action_pick_folder))
                                    }
                                    TactileButton(
                                        onClick = onPickFiles,
                                        style = TactileButtonStyle.SecondaryRaised,
                                        modifier = Modifier.weight(1f).testTag("pick_files_button")
                                    ) {
                                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text(stringResource(R.string.action_pick_files))
                                    }
                                }
                            }
                        }
                    }

                    // Let users prepare rules or explore options even before picking files
                    item {
                        RuleSectionHeader(
                            ruleCount = state.rules.size,
                            expanded = state.rulesExpanded,
                            onToggleExpanded = onToggleRulesExpanded,
                            onClearRules = onClearRules
                        )
                    }
                    item {
                        RuleQuickAddBar(onAddRule = onAddRule)
                    }
                    if (state.rulesExpanded) {
                        itemsIndexed(state.rules, key = { _, rule -> "rule_${rule.id}" }) { idx, rule ->
                            ReorderableRuleCard(
                                rule = rule,
                                index = idx,
                                totalCount = state.rules.size,
                                onUpdate = onUpdateRule,
                                onMoveUp = { onMoveRuleUp(rule.id) },
                                onMoveDown = { onMoveRuleDown(rule.id) },
                                onDelete = { onRemoveRule(rule.id) }
                            )
                        }
                    }
                }
            } else {
                // Active workspace with lazy list for smooth scrolling across thousands of files
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = bottomBarSpacer + 92.dp)
                ) {
                    // Source bar card
                    item(key = "source_card") {
                        RaisedCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 22.dp,
                            elevation = 5.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.yellow),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (state.isMultiPick) Icons.Rounded.Description else Icons.Rounded.FolderOpen,
                                                contentDescription = null,
                                                tint = palette.onYellow,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = state.sourceLabel.ifBlank { "Selected Files" },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${state.selectedCount} of ${state.totalFiles} selected • ${state.changedCount} will change",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.inkMuted
                                            )
                                        }
                                    }

                                    IconButton(onClick = onRefresh) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Refresh files",
                                            tint = palette.ink,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TactileButton(
                                        onClick = onPickFolder,
                                        style = TactileButtonStyle.SecondaryRaised,
                                        cornerRadius = 14.dp,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).testTag("pick_folder_button")
                                    ) {
                                        Text("Folder", style = MaterialTheme.typography.labelLarge)
                                    }
                                    TactileButton(
                                        onClick = onPickFiles,
                                        style = TactileButtonStyle.SecondaryRaised,
                                        cornerRadius = 14.dp,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).testTag("pick_files_button")
                                    ) {
                                        Text("Files", style = MaterialTheme.typography.labelLarge)
                                    }
                                }

                                if (!state.isMultiPick && state.sourceTreeUri != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_include_subfolders),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.ink
                                        )
                                        TactileToggle(
                                            checked = state.includeSubfolders,
                                            onCheckedChange = onToggleSubfolders,
                                            modifier = Modifier.testTag("include_subfolders_toggle")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Reorderable Rules Section
                    item(key = "rules_header") {
                        RuleSectionHeader(
                            ruleCount = state.rules.size,
                            expanded = state.rulesExpanded,
                            onToggleExpanded = onToggleRulesExpanded,
                            onClearRules = onClearRules
                        )
                    }
                    item(key = "rules_quick_add") {
                        RuleQuickAddBar(onAddRule = onAddRule)
                    }
                    if (state.rulesExpanded) {
                        itemsIndexed(state.rules, key = { _, rule -> "rule_${rule.id}" }) { idx, rule ->
                            ReorderableRuleCard(
                                rule = rule,
                                index = idx,
                                totalCount = state.rules.size,
                                onUpdate = onUpdateRule,
                                onMoveUp = { onMoveRuleUp(rule.id) },
                                onMoveDown = { onMoveRuleDown(rule.id) },
                                onDelete = { onRemoveRule(rule.id) }
                            )
                        }
                    }

                    // Search, Sort, Select All / Deselect Controls
                    item(key = "file_controls") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            var searchFieldValue by remember {
                                mutableStateOf(
                                    TextFieldValue(
                                        text = state.searchQuery,
                                        selection = TextRange(state.searchQuery.length)
                                    )
                                )
                            }
                            val searchInFlight = remember { ArrayDeque<String>() }
                            LaunchedEffect(state.searchQuery) {
                                val matchIndex = searchInFlight.indexOf(state.searchQuery)
                                if (matchIndex >= 0) {
                                    repeat(matchIndex + 1) { searchInFlight.removeFirst() }
                                } else if (state.searchQuery != searchFieldValue.text) {
                                    searchInFlight.clear()
                                    searchFieldValue = TextFieldValue(
                                        text = state.searchQuery,
                                        selection = TextRange(state.searchQuery.length)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = searchFieldValue,
                                onValueChange = { updated ->
                                    val textChanged = updated.text != searchFieldValue.text
                                    searchFieldValue = updated
                                    if (textChanged) {
                                        searchInFlight.addLast(updated.text)
                                        if (searchInFlight.size > 32) searchInFlight.removeFirst()
                                        onSearchChange(updated.text)
                                    }
                                },
                                placeholder = {
                                    Text(
                                        stringResource(R.string.search_files_hint),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.inkMuted
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = palette.inkMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                trailingIcon = if (searchFieldValue.text.isNotEmpty()) {
                                    {
                                        IconButton(onClick = {
                                            searchInFlight.clear()
                                            searchFieldValue = TextFieldValue("")
                                            onSearchChange("")
                                        }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear search",
                                                tint = palette.inkMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.ink,
                                    unfocusedBorderColor = palette.borderSubtle,
                                    focusedContainerColor = palette.surface,
                                    unfocusedContainerColor = palette.surface,
                                    cursorColor = palette.ink
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("search_files_input")
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TactileButton(
                                    onClick = onSelectAll,
                                    style = TactileButtonStyle.SecondaryRaised,
                                    cornerRadius = 14.dp,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("select_all_button")
                                ) {
                                    Text(stringResource(R.string.action_select_all), style = MaterialTheme.typography.labelMedium)
                                }
                                TactileButton(
                                    onClick = onDeselectAll,
                                    style = TactileButtonStyle.SecondaryRaised,
                                    cornerRadius = 14.dp,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("deselect_all_button")
                                ) {
                                    Text(stringResource(R.string.action_deselect_all), style = MaterialTheme.typography.labelMedium)
                                }

                                Spacer(Modifier.width(4.dp))

                                listOf(
                                    SortField.NAME to R.string.sort_name,
                                    SortField.DATE to R.string.sort_date,
                                    SortField.SIZE to R.string.sort_size,
                                    SortField.TYPE to R.string.sort_type
                                ).forEach { (field, resId) ->
                                    SortChip(
                                        label = stringResource(resId),
                                        selected = state.sortField == field,
                                        direction = state.sortDirection,
                                        onClick = { onSortField(field) }
                                    )
                                }
                            }
                        }
                    }

                    // Validation Error Banner (blocks renaming until fixed)
                    if (state.issueCount > 0) {
                        item(key = "issue_banner") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(palette.errorBg)
                                    .border(1.dp, palette.errorInk.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                    .clickable { onToggleOnlyIssues() }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("validation_issue_banner"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = palette.errorInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "${state.issueCount} issue(s) must be fixed before renaming",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.errorInk
                                    )
                                }
                                Text(
                                    text = if (state.showOnlyIssues) stringResource(R.string.action_show_all) else stringResource(R.string.action_show_issues),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.errorInk
                                )
                            }
                        }
                    } else if (state.swapCount > 0) {
                        item(key = "swap_banner") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.yellowSoft)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = null,
                                    tint = if (palette.isDark) palette.ink else palette.onYellow,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${state.swapCount} swap(s) will use temporary names safely",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (palette.isDark) palette.ink else palette.onYellow
                                )
                            }
                        }
                    }

                    // Loading indicator
                    if (state.isLoadingFiles) {
                        item(key = "loading_files") {
                            RaisedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = palette.ink,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = if (state.loadingCount > 0) "Scanning files… (${state.loadingCount} found)" else "Reading folder…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.ink
                                    )
                                }
                            }
                        }
                    } else if (state.filteredPreviews.isEmpty()) {
                        item(key = "empty_filtered") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StackedFilesIllustration(
                                    size = 90.dp,
                                    variant = if (state.searchQuery.isNotBlank()) IllustrationVariant.Search else IllustrationVariant.Files
                                )
                                Text(
                                    text = stringResource(
                                        if (state.searchQuery.isNotBlank()) R.string.empty_search_title else R.string.empty_folder_title
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.ink
                                )
                                Text(
                                    text = stringResource(
                                        if (state.searchQuery.isNotBlank()) R.string.empty_search_body else R.string.empty_folder_body
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        // Live Preview file list with stable document URI keys
                        items(
                            items = state.filteredPreviews,
                            key = { it.file.documentUri }
                        ) { row ->
                            PreviewFileRow(
                                row = row,
                                onToggle = { onToggleFile(row.file.documentUri) }
                            )
                        }
                    }
                }
            }
        }

        // Bottom Primary Rename Action Bar floating smoothly above BottomNavBar
        AnimatedVisibility(
            visible = state.totalFiles > 0,
            enter = expandVertically(tween(220)),
            exit = shrinkVertically(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomBarSpacer + 8.dp)
        ) {
            TactileButton(
                onClick = onRequestRename,
                enabled = state.canRename,
                style = TactileButtonStyle.PrimaryYellow,
                cornerRadius = 22.dp,
                hapticOnPress = true,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth().testTag("execute_rename_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DriveFileRenameOutline,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = when {
                        state.issueCount > 0 -> "Fix ${state.issueCount} issue(s) to rename"
                        state.changedCount == 1 -> stringResource(R.string.action_rename_one)
                        state.changedCount > 1 -> stringResource(R.string.action_rename_count, state.changedCount)
                        else -> "Add a rule to preview changes"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun RuleSectionHeader(
    ruleCount: Int,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onClearRules: () -> Unit
) {
    val palette = AppTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clickable { onToggleExpanded() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Rules",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.ink
            )
            if (ruleCount > 0) {
                YellowPillBadge(content = { Text("$ruleCount") })
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse rules" else "Expand rules",
                tint = palette.inkMuted,
                modifier = Modifier.size(20.dp)
            )
        }
        if (ruleCount > 0) {
            TactileButton(
                onClick = onClearRules,
                style = TactileButtonStyle.SubtleFlat,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_clear_rules),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkMuted
                )
            }
        }
    }
}

@Composable
private fun SortChip(
    label: String,
    selected: Boolean,
    direction: SortDirection,
    onClick: () -> Unit
) {
    val palette = AppTheme.palette
    val bg = if (selected) palette.yellow else palette.surface
    val fg = if (selected) palette.onYellow else palette.ink

    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
                .border(1.dp, if (selected) palette.onYellow.copy(0.2f) else palette.borderSubtle, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = fg
            )
            if (selected) {
                Icon(
                    imageVector = if (direction == SortDirection.ASC) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                    contentDescription = stringResource(
                        if (direction == SortDirection.ASC) R.string.sort_ascending else R.string.sort_descending
                    ),
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun PreviewFileRow(
    row: PreviewRow,
    onToggle: () -> Unit
) {
    val palette = AppTheme.palette
    val context = LocalContext.current
    val border = when {
        row.hasError -> palette.errorInk.copy(alpha = 0.65f)
        row.isChanged -> palette.yellow.copy(alpha = 0.8f)
        else -> palette.borderSubtle
    }
    val dateText = if (row.file.lastModifiedMs > 0L) {
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(row.file.lastModifiedMs))
    } else ""

    RaisedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() },
        cornerRadius = 18.dp,
        elevation = 4.dp,
        borderColor = border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TactileCheckbox(
                checked = row.file.isSelected,
                onCheckedChange = { onToggle() }
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (row.file.relativeFolder.isNotEmpty()) {
                    Text(
                        text = row.file.relativeFolder,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Original file name
                Text(
                    text = row.file.originalName,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (row.isChanged) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (row.isChanged) palette.inkMuted else palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Proposed new name when changed or invalid
                if (row.isChanged || row.hasError) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = if (row.hasError) palette.errorInk else palette.ink,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = row.proposedName.ifEmpty { "(empty)" },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (row.hasError) palette.errorInk else palette.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Meta line + swap/issue pills
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = buildString {
                            append(Formatter.formatShortFileSize(context, row.file.sizeBytes))
                            if (dateText.isNotEmpty()) append(" • $dateText")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted
                    )
                    if (row.requiresTempSwap && !row.hasError) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.yellow)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Swap",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.onYellow
                            )
                        }
                    }
                }

                if (row.hasError) {
                    row.issues.forEach { issue ->
                        Text(
                            text = issue.message,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.errorInk
                        )
                    }
                }
            }
        }
    }
}
