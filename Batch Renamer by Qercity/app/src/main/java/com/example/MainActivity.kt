package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.BatchExecutionState
import com.example.ui.MainViewModel
import com.example.ui.components.AppTab
import com.example.ui.components.ConfirmRenameDialog
import com.example.ui.components.FloatingBottomBar
import com.example.ui.components.PresetsDialog
import com.example.ui.components.ProgressDialog
import com.example.ui.components.SummaryDialog
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.RenameScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AppTheme
import com.example.ui.theme.BatchRenamerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()

            // Keep status bar and navigation bar icons readable in both themes
            SideEffect {
                val barStyle = if (isDarkMode) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            BatchRenamerTheme(darkTheme = isDarkMode) {
                BatchRenamerApp(
                    viewModel = viewModel,
                    isDarkMode = isDarkMode
                )
            }
        }
    }
}

@Composable
fun BatchRenamerApp(
    viewModel: MainViewModel,
    isDarkMode: Boolean
) {
    val palette = AppTheme.palette
    val renameState by viewModel.renameState.collectAsStateWithLifecycle()
    val historyBatches by viewModel.historyBatches.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val accessibleBatchIds by viewModel.accessibleBatchIds.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(AppTab.RENAME) }
    var showPresetsDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val showToast: (String) -> Unit = { message ->
        coroutineScope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(renameState.bannerMessage) {
        val msg = renameState.bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeBannerMessage()
        }
    }

    // Back press on secondary tabs returns smoothly to the Rename tab
    BackHandler(enabled = selectedTab != AppTab.RENAME) {
        selectedTab = AppTab.RENAME
    }

    // Storage Access Framework launchers (no all-files access required)
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            viewModel.onFolderPicked(uri, flags)
        }
    }

    val filesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            viewModel.onFilesPicked(uris, flags)
        }
    }

    val bottomBarHeight = 88.dp

    // Non-immersive safe root: guarantees no content goes under status bar, cutout, or navigation bar
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .testTag("app_safe_root")
    ) {
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                val forward = targetState.index > initialState.index
                val slideIn = slideInHorizontally(tween(240)) { width ->
                    if (forward) width else -width
                } + fadeIn(tween(220))
                val slideOut = slideOutHorizontally(tween(240)) { width ->
                    if (forward) -width else width
                } + fadeOut(tween(180))
                slideIn togetherWith slideOut
            },
            modifier = Modifier.fillMaxSize(),
            label = "tab_horizontal_slide"
        ) { tab ->
            when (tab) {
                AppTab.RENAME -> RenameScreen(
                    state = renameState,
                    presetCount = presets.size,
                    onPickFolder = { folderPicker.launch(null) },
                    onPickFiles = { filesPicker.launch(arrayOf("*/*")) },
                    onRefresh = viewModel::refreshCurrentSource,
                    onToggleSubfolders = viewModel::setIncludeSubfolders,
                    onSelectAll = viewModel::selectAll,
                    onDeselectAll = viewModel::deselectAll,
                    onToggleFile = viewModel::toggleFileSelection,
                    onSearchChange = viewModel::updateSearchQuery,
                    onSortField = viewModel::setSortField,
                    onToggleOnlyIssues = viewModel::toggleShowOnlyIssues,
                    onToggleRulesExpanded = viewModel::toggleRulesExpanded,
                    onAddRule = viewModel::addRule,
                    onUpdateRule = viewModel::updateRule,
                    onMoveRuleUp = viewModel::moveRuleUp,
                    onMoveRuleDown = viewModel::moveRuleDown,
                    onRemoveRule = viewModel::removeRule,
                    onClearRules = viewModel::clearRules,
                    onOpenPresets = { showPresetsDialog = true },
                    onRequestRename = viewModel::requestRenameConfirmation,
                    bottomBarSpacer = bottomBarHeight
                )

                AppTab.HISTORY -> HistoryScreen(
                    batches = historyBatches,
                    accessibleBatchIds = accessibleBatchIds,
                    onRefreshAccessibility = { viewModel.checkBatchAccessibility(historyBatches) },
                    onUndoBatch = viewModel::undoBatch,
                    onDeleteBatch = viewModel::deleteHistoryBatch,
                    onClearAll = viewModel::clearAllHistory,
                    bottomBarSpacer = bottomBarHeight
                )

                AppTab.SETTINGS -> SettingsScreen(
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = viewModel::setDarkMode,
                    onShowMessage = showToast,
                    bottomBarSpacer = bottomBarHeight
                )
            }
        }

        // Floating Snackbar above the bottom bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomBarHeight + 8.dp)
        ) { data ->
            Snackbar(
                shape = RoundedCornerShape(18.dp),
                containerColor = palette.ink,
                contentColor = palette.canvas
            ) {
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // Floating translucent bottom navigation bar with sliding yellow pill
        FloatingBottomBar(
            selectedTab = selectedTab,
            onSelectTab = { selectedTab = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    // Dialog overlays (all apply safe drawing + IME padding inside SafeTranslucentDialog)
    if (showPresetsDialog) {
        PresetsDialog(
            presets = presets,
            canSaveCurrent = renameState.rules.isNotEmpty(),
            onSaveCurrent = viewModel::savePreset,
            onApplyPreset = viewModel::applyPreset,
            onDeletePreset = viewModel::deletePreset,
            onDismiss = { showPresetsDialog = false }
        )
    }

    when (val exec = renameState.executionState) {
        is BatchExecutionState.Confirming -> {
            ConfirmRenameDialog(
                plan = exec.plan,
                onConfirm = viewModel::confirmAndExecuteRename,
                onCancel = viewModel::dismissExecutionDialog
            )
        }
        is BatchExecutionState.Running -> {
            ProgressDialog(
                completed = exec.completed,
                total = exec.total,
                currentFile = exec.currentFile,
                isUndo = exec.isUndo,
                onCancel = viewModel::cancelRunningBatch
            )
        }
        is BatchExecutionState.Summary -> {
            SummaryDialog(
                summary = exec.summary,
                onUndo = { batchId -> viewModel.undoBatch(batchId) },
                onDismiss = viewModel::dismissExecutionDialog
            )
        }
        BatchExecutionState.Idle -> Unit
    }
}
