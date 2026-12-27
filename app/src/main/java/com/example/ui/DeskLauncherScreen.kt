package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.AiSortUiState
import com.example.data.ai.AiSuggestedWindow
import com.example.data.model.DisplayMode
import com.example.data.model.IconMode
import com.example.data.model.InstalledApp
import com.example.data.model.LabelMode
import com.example.data.model.QuickSlot
import com.example.data.model.ScrollPosition
import com.example.data.model.WindowChromeStyle
import com.example.data.model.WindowCustomization
import com.example.data.model.WindowGroupItem
import com.example.data.model.WindowPosition
import com.example.data.model.WindowSortMode
import com.example.data.model.WindowSymbol
import com.example.data.model.WorkspaceItem
import com.example.data.model.WorkspaceLayoutMode
import com.example.data.model.WorkspaceSpec
import com.example.data.model.WorkspaceThemeOption
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import com.example.ui.components.AboutDeskDialog
import com.example.ui.components.AddAppsDialog
import com.example.ui.components.AiSmartSortDialog
import com.example.ui.components.AppContextDialog
import com.example.ui.components.BottomIconTray
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.CreateOrCustomizeWindowDialog
import com.example.ui.components.CreateOrEditWorkspaceDialog
import com.example.ui.components.GroupWindowPane
import com.example.ui.components.MoveAppDialog
import com.example.ui.components.PickQuickSlotAppDialog
import com.example.ui.components.QuickGuideDialog
import com.example.ui.components.QuickPhoneDock
import com.example.ui.components.RetroButton
import com.example.ui.components.RetroDesktopBackground
import com.example.ui.components.RetroDropShadowBox
import com.example.ui.components.RetroLogoEmblem
import com.example.ui.components.RetroMenuBar
import com.example.ui.components.RunSearchDialog
import com.example.ui.components.WindowManagerDialog
import com.example.ui.components.WorkspaceManagerDialog
import com.example.ui.theme.LocalDeskPalette

@Composable
fun DeskLauncherScreen(
    state: LauncherUiState,
    statusMessage: String?,
    onSelectWorkspace: (String) -> Unit,
    onCreateWorkspace: (WorkspaceSpec) -> Unit,
    onUpdateWorkspace: (String, WorkspaceSpec) -> Unit,
    onDeleteWorkspace: (String) -> Unit,
    aiSortState: AiSortUiState,
    onRunAiSmartSort: () -> Unit,
    onApplyAiSortPlan: (List<AiSuggestedWindow>, Boolean) -> Unit,
    onDismissAiSort: () -> Unit,
    onAutoSort: () -> Unit,
    onSetGrandMinimized: (Boolean) -> Unit,
    onSetShowWallpaper: (Boolean) -> Unit,
    onQuickSlotClick: (QuickSlot) -> Unit,
    onSetQuickSlotApp: (QuickSlot, String?) -> Unit,
    onFocusWindow: (String) -> Unit,
    onToggleMaximizeWindow: (String) -> Unit,
    onRestoreFromMaximize: () -> Unit,
    onMinimizeWindow: (String) -> Unit,
    onRestoreWindow: (String) -> Unit,
    onTileAll: () -> Unit,
    onCascadeAll: () -> Unit,
    onFreeformAll: () -> Unit,
    onSaveWindowPosition: (String, WindowPosition) -> Unit,
    onEnterFreeformWithPositions: (Map<String, WindowPosition>, String) -> Unit,
    onSaveScrollPosition: (String, ScrollPosition) -> Unit,
    onMinimizeAll: () -> Unit,
    onCreateWindow: (WindowCustomization) -> Unit,
    onCustomizeWindow: (String, WindowCustomization) -> Unit,
    onSetWindowSortMode: (String, WindowSortMode) -> Unit,
    onReorderWindow: (String, Int) -> Unit,
    onDeleteWindow: (String) -> Unit,
    onAssignApps: (String, Set<String>) -> Unit,
    onMoveApp: (InstalledApp, String) -> Unit,
    onRemoveApp: (InstalledApp) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchMostRecentApp: () -> Unit,
    onOpenAppInfo: (InstalledApp) -> Unit,
    onRefreshApps: () -> Unit,
    onSetDisplayMode: (DisplayMode) -> Unit,
    onSetChromeStyle: (WindowChromeStyle) -> Unit,
    onSetIconMode: (IconMode) -> Unit,
    onSetLabelMode: (LabelMode) -> Unit,
    onSetDefaultHome: () -> Unit,
    onResetDefaults: () -> Unit,
) {
    val palette = LocalDeskPalette.current

    var showNewWindowDialog by remember { mutableStateOf(false) }
    var showWindowManager by remember { mutableStateOf(false) }
    var showWorkspaceManager by remember { mutableStateOf(false) }
    var showNewWorkspaceDialog by remember { mutableStateOf(false) }
    var editWorkspaceTarget by remember { mutableStateOf<WorkspaceItem?>(null) }
    var deleteWorkspaceTarget by remember { mutableStateOf<WorkspaceItem?>(null) }
    var customizeTarget by remember { mutableStateOf<WindowGroupItem?>(null) }
    var addAppsTarget by remember { mutableStateOf<WindowGroupItem?>(null) }
    var deleteTarget by remember { mutableStateOf<WindowGroupItem?>(null) }
    var contextApp by remember { mutableStateOf<InstalledApp?>(null) }
    var moveAppTarget by remember { mutableStateOf<InstalledApp?>(null) }
    var pickQuickSlotTarget by remember { mutableStateOf<QuickSlot?>(null) }
    var showRunDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = state.prefs.isGrandMinimized) {
        onSetGrandMinimized(false)
    }
    BackHandler(enabled = !state.prefs.isGrandMinimized && state.maximizedGroup != null) {
        onRestoreFromMaximize()
    }

    if (state.prefs.isGrandMinimized) {
        // Grand Minimize exposes 100% of Android's wallpaper with only the Desk 1.0 restore chip
        val restoreCd = stringResource(R.string.cd_restore_shell)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .clickable(onClick = { onSetGrandMinimized(false) })
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            RetroDropShadowBox(shadowOffset = 4.dp) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 140.dp, minHeight = 52.dp)
                        .background(palette.chromeBg)
                        .clickable(role = Role.Button, onClick = { onSetGrandMinimized(false) })
                        .semantics { contentDescription = restoreCd }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("grand_restore_chip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RetroLogoEmblem(color = palette.chromeText, sizeDp = 24.dp)
                    Column {
                        Text(
                            text = "DESK 1.0",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.chromeText,
                            maxLines = 1,
                        )
                        Text(
                            text = (state.activeWorkspace?.title ?: "DESK").uppercase() + " · TAP TO RESTORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.chromeText.copy(alpha = 0.78f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        return
    }

    RetroDesktopBackground(transparent = state.prefs.showWallpaperBehindDesk) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.chromeBg)
                    .windowInsetsPadding(WindowInsets.statusBars),
            )

            RetroMenuBar(
                groups = state.workspaceGroups,
                activeGroup = state.activeGroup,
                maximizedGroupId = state.maximizedGroup?.id,
                prefs = state.prefs,
                isDefaultHome = state.isDefaultHome,
                onNewWindow = { showNewWindowDialog = true },
                onAddAppsToActive = { addAppsTarget = state.activeGroup },
                onOpenRunSearch = { showRunDialog = true },
                onRefreshApps = onRefreshApps,
                onSetDisplayMode = onSetDisplayMode,
                onSetChromeStyle = onSetChromeStyle,
                onSetShowWallpaper = onSetShowWallpaper,
                onSetIconMode = onSetIconMode,
                onSetLabelMode = onSetLabelMode,
                onSetDefaultHome = onSetDefaultHome,
                onResetDefaults = { showResetDialog = true },
                layoutMode = state.activeWorkspace?.layoutMode ?: WorkspaceLayoutMode.TILED,
                onTileAll = onTileAll,
                onCascadeAll = onCascadeAll,
                onFreeformAll = onFreeformAll,
                onToggleMaximizeActive = {
                    state.activeGroup?.let { onToggleMaximizeWindow(it.id) }
                },
                onMinimizeAll = onMinimizeAll,
                onGrandMinimize = { onSetGrandMinimized(true) },
                onManageWindows = { showWindowManager = true },
                onManageWorkspaces = { showWorkspaceManager = true },
                onAiSmartSort = onRunAiSmartSort,
                onAutoSort = onAutoSort,
                onRenameActive = { customizeTarget = state.activeGroup },
                onDeleteActive = { deleteTarget = state.activeGroup },
                onFocusOrRestoreGroup = { groupId ->
                    val grp = state.workspaceGroups.firstOrNull { it.id == groupId }
                    if (grp?.isMinimized == true) {
                        onRestoreWindow(groupId)
                    } else {
                        onFocusWindow(groupId)
                    }
                },
                onShowQuickGuide = { showGuideDialog = true },
                onShowAbout = { showAboutDialog = true },
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(6.dp),
            ) {
                when {
                    state.isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                modifier = Modifier
                                    .background(palette.windowBg)
                                    .border(2.dp, palette.border)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                RetroLogoEmblem(color = palette.windowText, sizeDp = 36.dp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "LOADING DESK 1.0...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.windowText,
                                )
                            }
                        }
                    }

                    state.maximizedGroup != null -> {
                        val maxGroup = state.maximizedGroup!!
                        val idx = state.allGroups.indexOfFirst { it.id == maxGroup.id }
                        GroupWindowPane(
                            group = maxGroup,
                            isActive = true,
                            isMaximized = true,
                            canDelete = state.allGroups.size > 1,
                            canMoveEarlier = idx > 0,
                            canMoveLater = idx in 0 until state.allGroups.lastIndex,
                            iconMode = state.prefs.iconMode,
                            labelMode = state.prefs.labelMode,
                            onFocus = { onFocusWindow(maxGroup.id) },
                            onToggleMaximize = { onToggleMaximizeWindow(maxGroup.id) },
                            onMinimize = { onMinimizeWindow(maxGroup.id) },
                            onAddApps = { addAppsTarget = maxGroup },
                            onRename = { customizeTarget = maxGroup },
                            onSetSortMode = { mode -> onSetWindowSortMode(maxGroup.id, mode) },
                            onMoveEarlier = { onReorderWindow(maxGroup.id, -1) },
                            onMoveLater = { onReorderWindow(maxGroup.id, 1) },
                            onDelete = { deleteTarget = maxGroup },
                            onAppClick = onLaunchApp,
                            onAppLongClick = { contextApp = it },
                            scrollKey = state.windowScrollKey(maxGroup.id),
                            initialScroll = state.windowScroll(maxGroup.id),
                            onScrollChanged = { pos ->
                                onSaveScrollPosition(state.windowScrollKey(maxGroup.id), pos)
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    state.openGroups.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                modifier = Modifier
                                    .background(palette.windowBg)
                                    .border(2.dp, palette.border)
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                RetroLogoEmblem(color = palette.windowText, sizeDp = 32.dp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.label_all_minimized),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.windowText,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                RetroButton(
                                    text = "TILE ALL",
                                    primary = true,
                                    onClick = onTileAll,
                                )
                            }
                        }
                    }

                    state.activeWorkspace?.layoutMode == WorkspaceLayoutMode.CASCADE ||
                        state.activeWorkspace?.layoutMode == WorkspaceLayoutMode.FREEFORM -> {
                        val isFreeform = state.activeWorkspace?.layoutMode == WorkspaceLayoutMode.FREEFORM
                        FloatingWindowsWorkspace(
                            workspaceId = state.activeWorkspace?.id ?: "default",
                            isFreeform = isFreeform,
                            openGroups = state.openGroups,
                            allGroups = state.allGroups,
                            activeGroupId = state.activeGroup?.id,
                            iconMode = state.prefs.iconMode,
                            labelMode = state.prefs.labelMode,
                            scrollKeyFor = { state.windowScrollKey(it) },
                            initialScrollFor = { state.windowScroll(it) },
                            positionKeyFor = { state.windowPositionKey(it) },
                            savedPositionFor = { state.savedWindowPosition(it) },
                            onSavePosition = onSaveWindowPosition,
                            onPromoteToFreeform = onEnterFreeformWithPositions,
                            onSaveScroll = onSaveScrollPosition,
                            onFocus = onFocusWindow,
                            onToggleMaximize = onToggleMaximizeWindow,
                            onMinimize = onMinimizeWindow,
                            onAddApps = { addAppsTarget = it },
                            onRename = { customizeTarget = it },
                            onSetSortMode = onSetWindowSortMode,
                            onMoveEarlier = { onReorderWindow(it, -1) },
                            onMoveLater = { onReorderWindow(it, 1) },
                            onDelete = { deleteTarget = it },
                            onAppClick = onLaunchApp,
                            onAppLongClick = { contextApp = it },
                        )
                    }

                    else -> {
                        TiledWindowsWorkspace(
                            openGroups = state.openGroups,
                            allGroups = state.allGroups,
                            activeGroupId = state.activeGroup?.id,
                            workspaceScrollKey = state.workspaceScrollKey,
                            initialWorkspaceScroll = state.workspaceScrollOffset,
                            iconMode = state.prefs.iconMode,
                            labelMode = state.prefs.labelMode,
                            scrollKeyFor = { state.windowScrollKey(it) },
                            initialScrollFor = { state.windowScroll(it) },
                            positionKeyFor = { state.windowPositionKey(it) },
                            onPromoteToFreeform = onEnterFreeformWithPositions,
                            onSaveScroll = onSaveScrollPosition,
                            onFocus = onFocusWindow,
                            onToggleMaximize = onToggleMaximizeWindow,
                            onMinimize = onMinimizeWindow,
                            onAddApps = { addAppsTarget = it },
                            onRename = { customizeTarget = it },
                            onSetSortMode = onSetWindowSortMode,
                            onMoveEarlier = { onReorderWindow(it, -1) },
                            onMoveLater = { onReorderWindow(it, 1) },
                            onDelete = { deleteTarget = it },
                            onAppClick = onLaunchApp,
                            onAppLongClick = { contextApp = it },
                        )
                    }
                }

                if (statusMessage != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp, start = 12.dp, end = 12.dp)
                            .background(palette.activeTitleBg)
                            .border(2.dp, palette.border)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.activeTitleText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            BottomIconTray(
                workspaces = state.workspaces,
                activeWorkspaceId = state.activeWorkspace?.id,
                minimizedGroups = state.minimizedGroups,
                onSelectWorkspace = onSelectWorkspace,
                onNewWorkspace = { showNewWorkspaceDialog = true },
                onManageWorkspaces = { showWorkspaceManager = true },
                onGrandMinimize = { onSetGrandMinimized(true) },
                onRestoreWindow = onRestoreWindow,
                onRunClick = { showRunDialog = true },
                onRunLongClick = onLaunchMostRecentApp,
                onQuickSlotClick = onQuickSlotClick,
                onQuickSlotLongClick = { pickQuickSlotTarget = it },
            )
        }
    }

    pickQuickSlotTarget?.let { slot ->
        val currentKey = when (slot) {
            QuickSlot.PHONE -> state.prefs.quickPhoneKey
            QuickSlot.MESSAGES -> state.prefs.quickMessagesKey
            QuickSlot.CAMERA -> state.prefs.quickCameraKey
        }
        PickQuickSlotAppDialog(
            slot = slot,
            currentKey = currentKey,
            allApps = state.allApps,
            onDismiss = { pickQuickSlotTarget = null },
            onSelect = { key -> onSetQuickSlotApp(slot, key) },
        )
    }

    if (showNewWindowDialog) {
        CreateOrCustomizeWindowDialog(
            isEdit = false,
            initialSpec = WindowCustomization(title = "", symbol = WindowSymbol.APPS),
            onDismiss = { showNewWindowDialog = false },
            onConfirm = { spec ->
                showNewWindowDialog = false
                onCreateWindow(spec)
            },
        )
    }

    if (showWindowManager) {
        WindowManagerDialog(
            groups = state.allGroups,
            onDismiss = { showWindowManager = false },
            onNewWindow = { showNewWindowDialog = true },
            onCustomizeWindow = { customizeTarget = it },
            onAddApps = { addAppsTarget = it },
            onToggleMinimize = { grp ->
                if (grp.isMinimized) onRestoreWindow(grp.id) else onMinimizeWindow(grp.id)
            },
            onMoveEarlier = { onReorderWindow(it, -1) },
            onMoveLater = { onReorderWindow(it, 1) },
            onDelete = { deleteTarget = it },
        )
    }

    if (showWorkspaceManager) {
        WorkspaceManagerDialog(
            workspaces = state.workspaces,
            activeWorkspaceId = state.activeWorkspace?.id,
            allGroups = state.allGroups,
            onDismiss = { showWorkspaceManager = false },
            onSelectWorkspace = onSelectWorkspace,
            onNewWorkspace = { showNewWorkspaceDialog = true },
            onEditWorkspace = { editWorkspaceTarget = it },
            onDeleteWorkspace = { deleteWorkspaceTarget = it },
            onAiSmartSort = onRunAiSmartSort,
            onAutoSort = onAutoSort,
        )
    }

    if (aiSortState !is AiSortUiState.Idle) {
        AiSmartSortDialog(
            state = aiSortState,
            allApps = state.allApps,
            onRetry = onRunAiSmartSort,
            onApply = onApplyAiSortPlan,
            onDismiss = onDismissAiSort,
        )
    }

    if (showNewWorkspaceDialog) {
        CreateOrEditWorkspaceDialog(
            isEdit = false,
            initialSpec = WorkspaceSpec(
                title = "",
                themeOption = WorkspaceThemeOption.INHERIT,
                windowIds = emptyList(),
            ),
            allGroups = state.allGroups,
            onDismiss = { showNewWorkspaceDialog = false },
            onConfirm = { spec ->
                showNewWorkspaceDialog = false
                onCreateWorkspace(spec)
            },
        )
    }

    editWorkspaceTarget?.let { target ->
        CreateOrEditWorkspaceDialog(
            isEdit = true,
            initialSpec = WorkspaceSpec(
                title = target.title,
                themeOption = target.themeOption,
                windowIds = target.windowIds,
            ),
            allGroups = state.allGroups,
            onDismiss = { editWorkspaceTarget = null },
            onConfirm = { spec ->
                editWorkspaceTarget = null
                onUpdateWorkspace(target.id, spec)
            },
        )
    }

    deleteWorkspaceTarget?.let { target ->
        ConfirmActionDialog(
            title = "DELETE WORKSPACE",
            message = "Remove workspace \"${target.title}\"? Your folders and apps stay untouched.",
            confirmLabel = stringResource(R.string.btn_delete),
            onDismiss = { deleteWorkspaceTarget = null },
            onConfirm = { onDeleteWorkspace(target.id) },
        )
    }

    customizeTarget?.let { target ->
        CreateOrCustomizeWindowDialog(
            isEdit = true,
            initialSpec = WindowCustomization(
                title = target.title,
                symbol = target.symbol,
                titleStyle = target.titleStyle,
                density = target.density,
                borderStyle = target.borderStyle,
            ),
            onDismiss = { customizeTarget = null },
            onConfirm = { spec ->
                customizeTarget = null
                onCustomizeWindow(target.id, spec)
            },
        )
    }

    addAppsTarget?.let { target ->
        AddAppsDialog(
            targetGroup = target,
            allApps = state.allApps,
            appGroupLookup = state.appGroupLookup,
            groups = state.allGroups,
            onDismiss = { addAppsTarget = null },
            onSave = { selectedKeys ->
                addAppsTarget = null
                onAssignApps(target.id, selectedKeys)
            },
        )
    }

    deleteTarget?.let { target ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_delete_window_title),
            message = stringResource(R.string.msg_delete_window, target.title),
            confirmLabel = stringResource(R.string.btn_delete),
            onDismiss = { deleteTarget = null },
            onConfirm = { onDeleteWindow(target.id) },
        )
    }

    if (showResetDialog) {
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_reset_title),
            message = stringResource(R.string.msg_reset_defaults),
            confirmLabel = stringResource(R.string.btn_reset),
            onDismiss = { showResetDialog = false },
            onConfirm = onResetDefaults,
        )
    }

    contextApp?.let { app ->
        val groupTitle = state.appGroupLookup[app.componentKey]?.let { gid ->
            state.allGroups.firstOrNull { it.id == gid }?.title
        }
        AppContextDialog(
            app = app,
            currentGroupTitle = groupTitle,
            onDismiss = { contextApp = null },
            onOpen = { onLaunchApp(app) },
            onMove = { moveAppTarget = app },
            onAppInfo = { onOpenAppInfo(app) },
            onRemove = { onRemoveApp(app) },
        )
    }

    moveAppTarget?.let { app ->
        MoveAppDialog(
            app = app,
            groups = state.allGroups,
            currentGroupId = state.appGroupLookup[app.componentKey],
            onDismiss = { moveAppTarget = null },
            onSelectGroup = { targetGroupId -> onMoveApp(app, targetGroupId) },
        )
    }

    if (showRunDialog) {
        RunSearchDialog(
            allApps = state.allApps,
            appGroupLookup = state.appGroupLookup,
            groups = state.allGroups,
            iconMode = state.prefs.iconMode,
            onDismiss = { showRunDialog = false },
            onLaunchApp = onLaunchApp,
            onMoveApp = { app ->
                showRunDialog = false
                moveAppTarget = app
            },
        )
    }

    if (showGuideDialog) {
        QuickGuideDialog(onDismiss = { showGuideDialog = false })
    }

    if (showAboutDialog) {
        AboutDeskDialog(
            windowCount = state.allGroups.size,
            appCount = state.allApps.size,
            isDefaultHome = state.isDefaultHome,
            onDismiss = { showAboutDialog = false },
            onSetDefaultHome = onSetDefaultHome,
        )
    }
}

@Composable
private fun FloatingWindowsWorkspace(
    workspaceId: String,
    isFreeform: Boolean,
    openGroups: List<WindowGroupItem>,
    allGroups: List<WindowGroupItem>,
    activeGroupId: String?,
    iconMode: IconMode,
    labelMode: LabelMode,
    scrollKeyFor: (String) -> String,
    initialScrollFor: (String) -> ScrollPosition,
    positionKeyFor: (String) -> String,
    savedPositionFor: (String) -> WindowPosition?,
    onSavePosition: (String, WindowPosition) -> Unit,
    onPromoteToFreeform: (Map<String, WindowPosition>, String) -> Unit,
    onSaveScroll: (String, ScrollPosition) -> Unit,
    onFocus: (String) -> Unit,
    onToggleMaximize: (String) -> Unit,
    onMinimize: (String) -> Unit,
    onAddApps: (WindowGroupItem) -> Unit,
    onRename: (WindowGroupItem) -> Unit,
    onSetSortMode: (String, WindowSortMode) -> Unit,
    onMoveEarlier: (String) -> Unit,
    onMoveLater: (String) -> Unit,
    onDelete: (WindowGroupItem) -> Unit,
    onAppClick: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
) {
    val density = LocalDensity.current
    // Active drag offsets kept in local state for smooth 60fps window movement
    val liveOffsets = remember(workspaceId) {
        androidx.compose.runtime.mutableStateMapOf<String, WindowPosition>()
    }
    LaunchedEffect(isFreeform) {
        if (!isFreeform) {
            liveOffsets.clear()
        }
    }

    // True Windows-style MRU stacking order updated instantaneously on tap (no Room round-trip lag)
    var zOrder by remember(workspaceId) {
        mutableStateOf(openGroups.map { it.id })
    }
    var pendingFocusId by remember(workspaceId) {
        mutableStateOf<String?>(null)
    }
    LaunchedEffect(openGroups, activeGroupId) {
        val currentIds = openGroups.map { it.id }
        val kept = zOrder.filter { it in currentIds }
        val added = currentIds.filter { it !in kept }
        val merged = (kept + added).toMutableList()

        val pending = pendingFocusId
        if (pending != null && activeGroupId == pending) {
            pendingFocusId = null
        }
        val effectiveTop = pendingFocusId ?: activeGroupId
        if (effectiveTop != null && effectiveTop in merged) {
            merged.remove(effectiveTop)
            merged.add(effectiveTop)
        }
        zOrder = merged
    }

    fun bringToFront(groupId: String) {
        pendingFocusId = groupId
        val next = zOrder.filter { it != groupId } + groupId
        if (next != zOrder) {
            zOrder = next
        }
        if (groupId != activeGroupId) {
            onFocus(groupId)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val stepX = if (maxWidth >= 600.dp) 24.dp else 14.dp
        val stepY = 48.dp
        val shadowGap = 4.dp
        val minWindowW = (maxWidth * 0.72f).coerceAtLeast(220.dp)
        val minWindowH = (maxHeight * 0.56f).coerceAtLeast(210.dp)
        val maxStepsX = ((maxWidth - shadowGap - minWindowW) / stepX).toInt().coerceAtLeast(0)
        val maxStepsY = ((maxHeight - shadowGap - minWindowH) / stepY).toInt().coerceAtLeast(0)
        val usableSteps = if (openGroups.size <= 1) {
            0
        } else {
            minOf(openGroups.size - 1, minOf(maxStepsX, maxStepsY).coerceAtLeast(1), 5)
        }
        val defaultWindowWidth = (maxWidth - shadowGap - stepX * usableSteps).coerceAtLeast(210.dp)
        val defaultWindowHeight = (maxHeight - shadowGap - stepY * usableSteps).coerceAtLeast(200.dp)
        val minResizableW = 140.dp.value
        val minResizableH = 130.dp.value
        val containerMaxW = (maxWidth - shadowGap).value.coerceAtLeast(minResizableW)
        val containerMaxH = (maxHeight - shadowGap).value.coerceAtLeast(minResizableH)

        fun clampPosition(raw: WindowPosition): WindowPosition {
            val w = (if (raw.widthDp > 0f) raw.widthDp else defaultWindowWidth.value)
                .coerceIn(minResizableW.coerceAtMost(containerMaxW), containerMaxW)
            val h = (if (raw.heightDp > 0f) raw.heightDp else defaultWindowHeight.value)
                .coerceIn(minResizableH.coerceAtMost(containerMaxH), containerMaxH)
            val maxX = (containerMaxW - w).coerceAtLeast(0f)
            val maxY = (containerMaxH - h).coerceAtLeast(0f)
            return WindowPosition(
                xDp = raw.xDp.coerceIn(0f, maxX),
                yDp = raw.yDp.coerceIn(0f, maxY),
                widthDp = w,
                heightDp = h,
            )
        }

        fun cascadePositionFor(index: Int): WindowPosition {
            val slot = if (usableSteps > 0) index % (usableSteps + 1) else 0
            return clampPosition(
                WindowPosition(
                    xDp = (stepX * slot).value,
                    yDp = (stepY * slot).value,
                    widthDp = defaultWindowWidth.value,
                    heightDp = defaultWindowHeight.value,
                )
            )
        }

        fun resolvedPositionFor(groupId: String, orderIndex: Int): WindowPosition {
            val live = liveOffsets[groupId]
            if (live != null) {
                return clampPosition(live)
            }
            if (isFreeform) {
                val saved = savedPositionFor(groupId)
                if (saved != null) {
                    return clampPosition(saved)
                }
            }
            return cascadePositionFor(orderIndex)
        }

        fun snapshotAllToFreeform(activeId: String) {
            if (!isFreeform) {
                val snapshot = LinkedHashMap<String, WindowPosition>()
                openGroups.forEachIndexed { idx, item ->
                    val cPos = cascadePositionFor(idx)
                    liveOffsets[item.id] = cPos
                    snapshot[positionKeyFor(item.id)] = cPos
                }
                onPromoteToFreeform(snapshot, activeId)
            }
        }

        val topGroupId = zOrder.lastOrNull() ?: activeGroupId

        openGroups.forEachIndexed { orderIndex, group ->
            key(group.id) {
                val pos = resolvedPositionFor(group.id, orderIndex)
                val winWidth = pos.widthDp.dp
                val winHeight = pos.heightDp.dp
                val sKey = scrollKeyFor(group.id)
                val pKey = positionKeyFor(group.id)
                val zIdx = zOrder.indexOf(group.id).let { if (it >= 0) it else orderIndex }.toFloat()

                Box(
                    modifier = Modifier
                        .zIndex(zIdx)
                        .offset(x = pos.xDp.dp, y = pos.yDp.dp)
                        .width(winWidth + shadowGap)
                        .height(winHeight + shadowGap),
                ) {
                    RetroDropShadowBox(shadowOffset = shadowGap) {
                        GroupWindowPane(
                            group = group,
                            isActive = group.id == topGroupId,
                            isMaximized = false,
                            canDelete = allGroups.size > 1,
                            canMoveEarlier = orderIndex > 0,
                            canMoveLater = orderIndex in 0 until openGroups.lastIndex,
                            iconMode = iconMode,
                            labelMode = labelMode,
                            onFocus = { bringToFront(group.id) },
                            onToggleMaximize = { onToggleMaximize(group.id) },
                            onMinimize = { onMinimize(group.id) },
                            onAddApps = { onAddApps(group) },
                            onRename = { onRename(group) },
                            onSetSortMode = { mode -> onSetSortMode(group.id, mode) },
                            onMoveEarlier = { onMoveEarlier(group.id) },
                            onMoveLater = { onMoveLater(group.id) },
                            onDelete = { onDelete(group) },
                            onAppClick = onAppClick,
                            onAppLongClick = onAppLongClick,
                            scrollKey = sKey,
                            initialScroll = initialScrollFor(group.id),
                            onScrollChanged = { sp -> onSaveScroll(sKey, sp) },
                            enableTitleDrag = true,
                            onTitleDragStart = {
                                bringToFront(group.id)
                                if (!isFreeform) {
                                    snapshotAllToFreeform(group.id)
                                } else {
                                    liveOffsets[group.id] = pos
                                }
                            },
                            onTitleDrag = { dragPx ->
                                val dxDp = with(density) { dragPx.x.toDp().value }
                                val dyDp = with(density) { dragPx.y.toDp().value }
                                val cur = liveOffsets[group.id] ?: pos
                                liveOffsets[group.id] = clampPosition(
                                    cur.copy(
                                        xDp = cur.xDp + dxDp,
                                        yDp = cur.yDp + dyDp,
                                    )
                                )
                            },
                            onTitleDragEnd = {
                                val finalPos = liveOffsets[group.id]
                                if (finalPos != null) {
                                    onSavePosition(pKey, finalPos)
                                }
                            },
                            enableResize = true,
                            onResizeStart = {
                                bringToFront(group.id)
                                if (!isFreeform) {
                                    snapshotAllToFreeform(group.id)
                                } else {
                                    liveOffsets[group.id] = pos
                                }
                            },
                            onResize = { dragPx ->
                                val dwDp = with(density) { dragPx.x.toDp().value }
                                val dhDp = with(density) { dragPx.y.toDp().value }
                                val cur = liveOffsets[group.id] ?: pos
                                liveOffsets[group.id] = clampPosition(
                                    cur.copy(
                                        widthDp = cur.widthDp + dwDp,
                                        heightDp = cur.heightDp + dhDp,
                                    )
                                )
                            },
                            onResizeEnd = {
                                val finalPos = liveOffsets[group.id]
                                if (finalPos != null) {
                                    onSavePosition(pKey, finalPos)
                                }
                            },
                            onApplySizePreset = { preset ->
                                bringToFront(group.id)
                                if (!isFreeform) {
                                    snapshotAllToFreeform(group.id)
                                }
                                val next = clampPosition(
                                    pos.copy(
                                        widthDp = containerMaxW * preset.widthFraction,
                                        heightDp = containerMaxH * preset.heightFraction,
                                    )
                                )
                                liveOffsets[group.id] = next
                                onSavePosition(pKey, next)
                            },
                            modifier = Modifier
                                .width(winWidth)
                                .height(winHeight),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TiledWindowsWorkspace(
    openGroups: List<WindowGroupItem>,
    allGroups: List<WindowGroupItem>,
    activeGroupId: String?,
    workspaceScrollKey: String,
    initialWorkspaceScroll: Int,
    iconMode: IconMode,
    labelMode: LabelMode,
    scrollKeyFor: (String) -> String,
    initialScrollFor: (String) -> ScrollPosition,
    positionKeyFor: (String) -> String,
    onPromoteToFreeform: (Map<String, WindowPosition>, String) -> Unit,
    onSaveScroll: (String, ScrollPosition) -> Unit,
    onFocus: (String) -> Unit,
    onToggleMaximize: (String) -> Unit,
    onMinimize: (String) -> Unit,
    onAddApps: (WindowGroupItem) -> Unit,
    onRename: (WindowGroupItem) -> Unit,
    onSetSortMode: (String, WindowSortMode) -> Unit,
    onMoveEarlier: (String) -> Unit,
    onMoveLater: (String) -> Unit,
    onDelete: (WindowGroupItem) -> Unit,
    onAppClick: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
) {
    val gap = 6.dp
    val density = LocalDensity.current
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    val measuredTilePositions = remember { mutableMapOf<String, WindowPosition>() }

    @Composable
    fun RenderPane(group: WindowGroupItem, modifier: Modifier) {
        val idx = openGroups.indexOfFirst { it.id == group.id }
        val sKey = scrollKeyFor(group.id)
        GroupWindowPane(
            group = group,
            isActive = group.id == activeGroupId,
            isMaximized = false,
            canDelete = allGroups.size > 1,
            canMoveEarlier = idx > 0,
            canMoveLater = idx in 0 until openGroups.lastIndex,
            iconMode = iconMode,
            labelMode = labelMode,
            onFocus = { onFocus(group.id) },
            onToggleMaximize = { onToggleMaximize(group.id) },
            onMinimize = { onMinimize(group.id) },
            onAddApps = { onAddApps(group) },
            onRename = { onRename(group) },
            onSetSortMode = { mode -> onSetSortMode(group.id, mode) },
            onMoveEarlier = { onMoveEarlier(group.id) },
            onMoveLater = { onMoveLater(group.id) },
            onDelete = { onDelete(group) },
            onAppClick = onAppClick,
            onAppLongClick = onAppLongClick,
            scrollKey = sKey,
            initialScroll = initialScrollFor(group.id),
            onScrollChanged = { pos -> onSaveScroll(sKey, pos) },
            enableTitleDrag = openGroups.size > 1,
            onTitleDragStart = {
                val snapshot = LinkedHashMap<String, WindowPosition>()
                openGroups.forEachIndexed { i, item ->
                    val fallback = WindowPosition(xDp = i * 14f, yDp = i * 48f)
                    snapshot[positionKeyFor(item.id)] = measuredTilePositions[item.id] ?: fallback
                }
                onPromoteToFreeform(snapshot, group.id)
            },
            onApplySizePreset = { preset ->
                val snapshot = LinkedHashMap<String, WindowPosition>()
                val totalW = measuredTilePositions.values.maxOfOrNull { it.xDp + it.widthDp } ?: 340f
                val totalH = measuredTilePositions.values.maxOfOrNull { it.yDp + it.heightDp } ?: 560f
                openGroups.forEachIndexed { i, item ->
                    val base = measuredTilePositions[item.id] ?: WindowPosition(xDp = i * 14f, yDp = i * 48f)
                    snapshot[positionKeyFor(item.id)] = if (item.id == group.id) {
                        val nextW = (totalW * preset.widthFraction).coerceAtLeast(140f)
                        val nextH = (totalH * preset.heightFraction).coerceAtLeast(130f)
                        base.copy(
                            xDp = base.xDp.coerceIn(0f, (totalW - nextW).coerceAtLeast(0f)),
                            yDp = base.yDp.coerceIn(0f, (totalH - nextH).coerceAtLeast(0f)),
                            widthDp = nextW,
                            heightDp = nextH,
                        )
                    } else {
                        base
                    }
                }
                onPromoteToFreeform(snapshot, group.id)
            },
            modifier = modifier.onGloballyPositioned { coords ->
                val p = coords.positionInRoot() - rootOrigin
                measuredTilePositions[group.id] = WindowPosition(
                    xDp = with(density) { p.x.toDp().value }.coerceAtLeast(0f),
                    yDp = with(density) { p.y.toDp().value }.coerceAtLeast(0f),
                    widthDp = with(density) { coords.size.width.toDp().value }.coerceAtLeast(0f),
                    heightDp = with(density) { coords.size.height.toDp().value }.coerceAtLeast(0f),
                )
            },
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords -> rootOrigin = coords.positionInRoot() },
    ) {
        val isWide = maxWidth >= 600.dp

        when (openGroups.size) {
            1 -> RenderPane(openGroups[0], Modifier.fillMaxSize())

            2 -> {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        RenderPane(openGroups[0], Modifier.weight(1f).fillMaxHeight())
                        RenderPane(openGroups[1], Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        RenderPane(openGroups[0], Modifier.weight(1f).fillMaxWidth())
                        RenderPane(openGroups[1], Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }

            3 -> {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        RenderPane(openGroups[0], Modifier.weight(1f).fillMaxHeight())
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            RenderPane(openGroups[1], Modifier.weight(1f).fillMaxWidth())
                            RenderPane(openGroups[2], Modifier.weight(1f).fillMaxWidth())
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        RenderPane(openGroups[0], Modifier.weight(1f).fillMaxWidth())
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            RenderPane(openGroups[1], Modifier.weight(1f).fillMaxHeight())
                            RenderPane(openGroups[2], Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }

            4 -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        RenderPane(openGroups[0], Modifier.weight(1f).fillMaxHeight())
                        RenderPane(openGroups[1], Modifier.weight(1f).fillMaxHeight())
                    }
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        RenderPane(openGroups[2], Modifier.weight(1f).fillMaxHeight())
                        RenderPane(openGroups[3], Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }

            else -> {
                val cols = if (maxWidth >= 840.dp) 3 else 2
                val rowHeight = (maxHeight / 2f).coerceAtLeast(220.dp)
                val rows = openGroups.chunked(cols)
                val currentOnSaveScroll by rememberUpdatedState(onSaveScroll)
                key(workspaceScrollKey) {
                    val wsScroll = rememberScrollState(initial = initialWorkspaceScroll)
                    LaunchedEffect(wsScroll) {
                        snapshotFlow { wsScroll.value }
                            .distinctUntilChanged()
                            .drop(1)
                            .collectLatest { value ->
                                delay(160L)
                                currentOnSaveScroll(workspaceScrollKey, ScrollPosition(index = 0, offset = value))
                            }
                    }
                    DisposableEffect(wsScroll) {
                        onDispose {
                            currentOnSaveScroll(workspaceScrollKey, ScrollPosition(index = 0, offset = wsScroll.value))
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(wsScroll),
                        verticalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        rows.forEach { rowGroups ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rowHeight),
                                horizontalArrangement = Arrangement.spacedBy(gap),
                            ) {
                                rowGroups.forEach { group ->
                                    RenderPane(group, Modifier.weight(1f).fillMaxHeight())
                                }
                                if (rowGroups.size < cols) {
                                    repeat(cols - rowGroups.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
