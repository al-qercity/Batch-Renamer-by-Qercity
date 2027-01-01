package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BatchWithEntries
import com.example.domain.BatchStatus
import com.example.domain.EntryOutcome
import com.example.ui.components.IllustrationVariant
import com.example.ui.components.RaisedCard
import com.example.ui.components.SafeTranslucentDialog
import com.example.ui.components.SectionDivider
import com.example.ui.components.StackedFilesIllustration
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileButtonStyle
import com.example.ui.components.TranslucentPanel
import com.example.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    batches: List<BatchWithEntries>,
    accessibleBatchIds: Map<Long, Boolean>,
    onRefreshAccessibility: () -> Unit,
    onUndoBatch: (Long) -> Unit,
    onDeleteBatch: (Long) -> Unit,
    onClearAll: () -> Unit,
    bottomBarSpacer: Dp,
    modifier: Modifier = Modifier
) {
    val palette = AppTheme.palette
    val expandedState = remember { mutableStateMapOf<Long, Boolean>() }
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(batches.size) {
        onRefreshAccessibility()
    }

    val latestUndoable = batches.firstOrNull {
        it.batch.status != BatchStatus.UNDONE.name &&
            it.entries.any { e -> e.outcome == EntryOutcome.RENAMED.name } &&
            (accessibleBatchIds[it.batch.id] ?: false)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))

            // Top translucent header card
            TranslucentPanel(
                cornerRadius = 26.dp,
                elevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(palette.yellow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = palette.onYellow,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.tab_history),
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.ink
                            )
                            Text(
                                text = if (batches.isEmpty()) "No saved batches" else "${batches.size} local batch record(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted
                            )
                        }
                    }

                    if (batches.isNotEmpty()) {
                        TactileButton(
                            onClick = { showClearConfirm = true },
                            style = TactileButtonStyle.SecondaryRaised,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("clear_history_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Clear", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (batches.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = bottomBarSpacer),
                    contentAlignment = Alignment.Center
                ) {
                    RaisedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StackedFilesIllustration(size = 110.dp, variant = IllustrationVariant.History)
                            Text(
                                text = stringResource(R.string.empty_history_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.ink
                            )
                            Text(
                                text = stringResource(R.string.empty_history_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = bottomBarSpacer + 20.dp)
                ) {
                    if (latestUndoable != null) {
                        item(key = "quick_undo") {
                            TactileButton(
                                onClick = { onUndoBatch(latestUndoable.batch.id) },
                                style = TactileButtonStyle.PrimaryYellow,
                                cornerRadius = 20.dp,
                                modifier = Modifier.fillMaxWidth().testTag("undo_last_batch_button")
                            ) {
                                Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "${stringResource(R.string.action_undo_last)} (${latestUndoable.batch.sourceLabel})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    items(batches, key = { it.batch.id }) { item ->
                        val isExpanded = expandedState[item.batch.id] ?: false
                        val isAccessible = accessibleBatchIds[item.batch.id] ?: false
                        HistoryBatchCard(
                            item = item,
                            isExpanded = isExpanded,
                            isUndoAccessible = isAccessible,
                            onToggleExpand = { expandedState[item.batch.id] = !isExpanded },
                            onUndo = { onUndoBatch(item.batch.id) },
                            onDelete = { onDeleteBatch(item.batch.id) }
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        SafeTranslucentDialog(onDismissRequest = { showClearConfirm = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Clear rename history?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink
                )
                Text(
                    text = "Your renamed files will not be changed, but undo records for past batches will be removed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactileButton(
                        onClick = { showClearConfirm = false },
                        style = TactileButtonStyle.SecondaryRaised,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    TactileButton(
                        onClick = {
                            showClearConfirm = false
                            onClearAll()
                        },
                        style = TactileButtonStyle.DangerSoft,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_clear_history))
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryBatchCard(
    item: BatchWithEntries,
    isExpanded: Boolean,
    isUndoAccessible: Boolean,
    onToggleExpand: () -> Unit,
    onUndo: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = AppTheme.palette
    val batch = item.batch
    val dateLabel = remember(batch.createdAt) {
        SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.US).format(Date(batch.createdAt))
    }
    val status = runCatching { BatchStatus.valueOf(batch.status) }.getOrDefault(BatchStatus.APPLIED)
    val canStillUndo = status != BatchStatus.UNDONE &&
        item.entries.any { it.outcome == EntryOutcome.RENAMED.name }

    RaisedCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        elevation = 5.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = batch.sourceLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StatusPill(status)
                    }
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted
                    )
                    Text(
                        text = buildString {
                            append("${batch.successCount} renamed")
                            if (batch.failedCount > 0) append(" • ${batch.failedCount} failed")
                            if (batch.skippedCount > 0) append(" • ${batch.skippedCount} skipped")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.ink
                    )
                }

                IconButton(onClick = onToggleExpand) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse batch" else "Expand batch",
                        tint = palette.inkMuted
                    )
                }
            }

            if (canStillUndo || isExpanded) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canStillUndo) {
                        TactileButton(
                            onClick = onUndo,
                            enabled = isUndoAccessible,
                            style = if (isUndoAccessible) TactileButtonStyle.PrimaryYellow else TactileButtonStyle.SecondaryRaised,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("undo_batch_${batch.id}")
                        ) {
                            Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isUndoAccessible) stringResource(R.string.action_undo) else "Files unavailable",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete history entry",
                            tint = palette.inkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(220)),
                exit = shrinkVertically(tween(180))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SectionDivider()
                    Spacer(Modifier.height(2.dp))
                    item.entries.take(100).forEach { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceInset.copy(alpha = 0.55f))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = entry.oldName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = palette.ink,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = entry.newName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            if (entry.errorMessage != null) {
                                Text(
                                    text = entry.errorMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.errorInk
                                )
                            } else if (entry.outcome == EntryOutcome.RESTORED.name) {
                                Text(
                                    text = "Restored to original name",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.successInk
                                )
                            }
                        }
                    }
                    if (item.entries.size > 100) {
                        Text(
                            text = "Showing first 100 of ${item.entries.size} files",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: BatchStatus) {
    val palette = AppTheme.palette
    val (label, bg, fg) = when (status) {
        BatchStatus.APPLIED -> Triple("Applied", palette.yellow, palette.onYellow)
        BatchStatus.PARTIAL_UNDO -> Triple("Partial", palette.surfaceInset, palette.ink)
        BatchStatus.UNDONE -> Triple("Undone", palette.successBg, palette.successInk)
    }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.14f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg
        )
    }
}
