package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.RulePresetEntity
import com.example.domain.EntryOutcome
import com.example.domain.RenamePlan
import com.example.domain.RenameSummary
import com.example.ui.theme.AppTheme

@Composable
fun SafeTranslucentDialog(
    onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            TranslucentPanel(
                cornerRadius = 28.dp,
                elevation = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
fun ConfirmRenameDialog(
    plan: RenamePlan,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val palette = AppTheme.palette
    SafeTranslucentDialog(onDismissRequest = onCancel) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Confirm rename",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.ink
            )
            Text(
                text = if (plan.moves.size == 1) {
                    "1 file in ${plan.sourceLabel} will be renamed. No files will be overwritten or deleted."
                } else {
                    "${plan.moves.size} files in ${plan.sourceLabel} will be renamed. No files will be overwritten or deleted."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted
            )

            if (plan.swapCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.yellowSoft)
                        .border(1.dp, palette.onYellow.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = if (palette.isDark) palette.ink else palette.onYellow,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${plan.swapCount} name swaps detected. Temporary names will be used safely.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (palette.isDark) palette.ink else palette.onYellow
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(plan.moves.take(40), key = { it.documentUri }) { move ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surfaceInset.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = move.oldName,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = move.newName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (plan.moves.size > 40) {
                    item {
                        Text(
                            text = "+ ${plan.moves.size - 40} more files",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileButton(
                    onClick = onCancel,
                    style = TactileButtonStyle.SecondaryRaised,
                    modifier = Modifier.weight(1f).testTag("confirm_cancel_button")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                TactileButton(
                    onClick = onConfirm,
                    style = TactileButtonStyle.PrimaryYellow,
                    hapticOnPress = true,
                    modifier = Modifier.weight(1.3f).testTag("confirm_start_button")
                ) {
                    Text(stringResource(R.string.action_confirm_rename))
                }
            }
        }
    }
}

@Composable
fun ProgressDialog(
    completed: Int,
    total: Int,
    currentFile: String,
    isUndo: Boolean,
    onCancel: () -> Unit
) {
    val palette = AppTheme.palette
    val progress = if (total > 0) (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f

    SafeTranslucentDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = if (isUndo) "Restoring file names…" else "Renaming files…",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.ink
            )
            Text(
                text = "$completed of $total complete",
                style = MaterialTheme.typography.labelLarge,
                color = palette.inkMuted
            )
            LinearProgressIndicator(
                progress = { progress },
                color = palette.yellow,
                trackColor = palette.surfaceInset,
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp))
            )
            Text(
                text = currentFile,
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!isUndo) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TactileButton(
                        onClick = onCancel,
                        style = TactileButtonStyle.SecondaryRaised
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryDialog(
    summary: RenameSummary,
    onUndo: ((Long) -> Unit)?,
    onDismiss: () -> Unit
) {
    val palette = AppTheme.palette
    val issues = summary.items.filter { it.outcome != EntryOutcome.RENAMED && it.outcome != EntryOutcome.RESTORED }

    SafeTranslucentDialog(onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (summary.failed == 0 && summary.skipped == 0) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = if (summary.failed == 0 && summary.skipped == 0) palette.successInk else palette.errorInk,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = if (summary.isUndo) "Undo summary" else "Batch complete",
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(
                    label = if (summary.isUndo) "Restored" else "Renamed",
                    count = summary.succeeded,
                    container = palette.successBg,
                    content = palette.successInk,
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = "Failed",
                    count = summary.failed,
                    container = palette.errorBg,
                    content = palette.errorInk,
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = "Skipped",
                    count = summary.skipped,
                    container = palette.surfaceInset,
                    content = palette.inkMuted,
                    modifier = Modifier.weight(1f)
                )
            }

            if (issues.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(issues, key = { "${it.originalUri}_${it.oldName}" }) { item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.errorBg.copy(alpha = 0.7f))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = item.oldName,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.errorInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.errorMessage ?: "Skipped",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.ink
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!summary.isUndo && summary.succeeded > 0 && summary.batchId != null && onUndo != null) {
                    TactileButton(
                        onClick = { onUndo(summary.batchId) },
                        style = TactileButtonStyle.SecondaryRaised,
                        modifier = Modifier.weight(1f).testTag("summary_undo_button")
                    ) {
                        Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Undo")
                    }
                }
                TactileButton(
                    onClick = onDismiss,
                    style = TactileButtonStyle.PrimaryYellow,
                    modifier = Modifier.weight(1f).testTag("summary_done_button")
                ) {
                    Text(stringResource(R.string.action_done))
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    count: Int,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineSmall,
            color = content
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = content
        )
    }
}

@Composable
fun PresetsDialog(
    presets: List<RulePresetEntity>,
    canSaveCurrent: Boolean,
    onSaveCurrent: (String) -> Unit,
    onApplyPreset: (RulePresetEntity) -> Unit,
    onDeletePreset: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = AppTheme.palette
    var newName by remember { mutableStateOf("") }

    SafeTranslucentDialog(onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.action_presets),
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = palette.ink
                    )
                }
            }

            if (canSaveCurrent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StyledRuleInput(
                        value = newName,
                        onValueChange = { newName = it },
                        label = "Save current rules as…",
                        placeholder = "e.g. Photos by Date",
                        modifier = Modifier.weight(1f),
                        testTag = "preset_name_input"
                    )
                    TactileButton(
                        onClick = {
                            if (newName.isNotBlank()) {
                                onSaveCurrent(newName)
                                newName = ""
                            }
                        },
                        enabled = newName.isNotBlank(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("preset_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = stringResource(R.string.action_save_preset),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = "Add at least one rule to save a new preset.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted
                )
            }

            SectionDivider()

            if (presets.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.empty_presets_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink
                    )
                    Text(
                        text = stringResource(R.string.empty_presets_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(presets, key = { it.id }) { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surfaceInset.copy(alpha = 0.55f))
                                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (preset.ruleCount == 1) "1 rule" else "${preset.ruleCount} rules",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                            }
                            TactileButton(
                                onClick = {
                                    onApplyPreset(preset)
                                    onDismiss()
                                },
                                style = TactileButtonStyle.PrimaryYellow,
                                cornerRadius = 14.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(stringResource(R.string.action_apply))
                            }
                            Spacer(Modifier.width(2.dp))
                            IconButton(onClick = { onDeletePreset(preset.id) }) {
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
}
