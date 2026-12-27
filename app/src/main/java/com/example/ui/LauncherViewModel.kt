package com.example.ui

import android.app.Application
import android.content.Intent
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LauncherRepository
import com.example.data.ai.AiSmartSortService
import com.example.data.ai.AiSortUiState
import com.example.data.ai.AiSuggestedWindow
import com.example.data.local.LauncherDatabase
import com.example.data.model.DefaultGroupIds
import com.example.data.model.DisplayMode
import com.example.data.model.IconMode
import com.example.data.model.InstalledApp
import com.example.data.model.LabelMode
import com.example.data.model.LauncherPreferences
import com.example.data.model.QuickSlot
import com.example.data.model.ScrollPosition
import com.example.data.model.WindowBorderStyle
import com.example.data.model.WindowChromeStyle
import com.example.data.model.WindowCustomization
import com.example.data.model.WindowDensity
import com.example.data.model.WindowGroupItem
import com.example.data.model.WindowPosition
import com.example.data.model.WindowSortMode
import com.example.data.model.WindowSymbol
import com.example.data.model.WindowTitleStyle
import com.example.data.model.WorkspaceItem
import com.example.data.model.WorkspaceLayoutMode
import com.example.data.model.WorkspaceSpec
import com.example.data.model.WorkspaceThemeOption
import com.example.data.system.AppScanner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LauncherUiState(
    val isLoading: Boolean = true,
    val allGroups: List<WindowGroupItem> = emptyList(),
    val workspaces: List<WorkspaceItem> = emptyList(),
    val activeWorkspace: WorkspaceItem? = null,
    val allApps: List<InstalledApp> = emptyList(),
    val appGroupLookup: Map<String, String> = emptyMap(),
    val prefs: LauncherPreferences = LauncherPreferences(),
    val scrollPositions: Map<String, ScrollPosition> = emptyMap(),
    val windowPositions: Map<String, WindowPosition> = emptyMap(),
    val appLaunches: Map<String, Long> = emptyMap(),
    val isDefaultHome: Boolean = false,
) {
    val mostRecentApp: InstalledApp?
        get() {
            val appsByKey = allApps.associateBy { it.componentKey }
            return appLaunches.entries
                .sortedByDescending { it.value }
                .firstNotNullOfOrNull { appsByKey[it.key] }
        }
    fun windowScrollKey(groupId: String): String =
        "ws:${activeWorkspace?.id ?: "default"}::win:$groupId"

    fun windowPositionKey(groupId: String): String =
        "ws:${activeWorkspace?.id ?: "default"}::win:$groupId"

    fun savedWindowPosition(groupId: String): WindowPosition? =
        windowPositions[windowPositionKey(groupId)]

    val workspaceScrollKey: String
        get() = "ws:${activeWorkspace?.id ?: "default"}::grid"

    fun windowScroll(groupId: String): ScrollPosition =
        scrollPositions[windowScrollKey(groupId)] ?: ScrollPosition()

    val workspaceScrollOffset: Int
        get() = scrollPositions[workspaceScrollKey]?.offset ?: 0

    val effectiveDisplayMode: DisplayMode
        get() = activeWorkspace?.themeOption?.resolve(prefs.displayMode) ?: prefs.displayMode

    val workspaceGroups: List<WindowGroupItem>
        get() {
            val ws = activeWorkspace ?: return allGroups
            val minSet = ws.minimizedWindowIds
            val byId = allGroups.associateBy { it.id }
            val resolved = ws.windowIds.mapNotNull { id ->
                byId[id]?.copy(isMinimized = id in minSet)
            }
            return resolved.ifEmpty { allGroups }
        }

    val openGroups: List<WindowGroupItem>
        get() = workspaceGroups.filter { !it.isMinimized }

    val minimizedGroups: List<WindowGroupItem>
        get() = workspaceGroups.filter { it.isMinimized }

    val activeGroup: WindowGroupItem?
        get() = workspaceGroups.firstOrNull { it.id == prefs.activeWindowId }
            ?: openGroups.firstOrNull()
            ?: workspaceGroups.firstOrNull()
            ?: allGroups.firstOrNull()

    val maximizedGroup: WindowGroupItem?
        get() {
            val maxId = if (activeWorkspace != null) {
                activeWorkspace.maximizedWindowId
            } else {
                prefs.maximizedWindowId
            }
            return maxId?.let { id ->
                workspaceGroups.firstOrNull { it.id == id && !it.isMinimized }
            }
        }
}

sealed interface LauncherEffect {
    data class ShowMessage(val text: String) : LauncherEffect
    data class OpenIntent(val intent: Intent) : LauncherEffect
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LauncherRepository(
        dao = LauncherDatabase.getInstance(application).launcherDao(),
        scanner = AppScanner(application),
    )

    private val aiSmartSortService = AiSmartSortService()
    private val _aiSortState = MutableStateFlow<AiSortUiState>(AiSortUiState.Idle)
    val aiSortState: StateFlow<AiSortUiState> = _aiSortState.asStateFlow()
    private var aiSortJob: Job? = null

    private val scannedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val isScanning = MutableStateFlow(true)
    private val isDefaultHomeState = MutableStateFlow(false)

    private val _effects = MutableSharedFlow<LauncherEffect>()
    val effects: SharedFlow<LauncherEffect> = _effects.asSharedFlow()

    private val scanMeta = combine(scannedApps, isScanning, isDefaultHomeState) { apps, scanning, isHome ->
        Triple(apps, scanning, isHome)
    }

    private val metaAndScroll = combine(
        scanMeta,
        repository.scrollStatesFlow,
        repository.windowPositionsFlow,
        repository.appLaunchesFlow,
    ) { scan, scrolls, positions, launches -> MetaBundle(scan, scrolls, positions, launches) }

    private data class MetaBundle(
        val scan: Triple<List<InstalledApp>, Boolean, Boolean>,
        val scrolls: Map<String, ScrollPosition>,
        val positions: Map<String, WindowPosition>,
        val launches: Map<String, Long>,
    )

    val uiState: StateFlow<LauncherUiState> = combine(
        repository.groupsFlow,
        repository.assignmentsFlow,
        repository.workspacesFlow,
        repository.preferencesFlow,
        metaAndScroll,
    ) { groupEntities, assignmentEntities, wsEntities, prefs, meta ->
        val (installed, scanning, isHome) = meta.scan
        val scrolls = meta.scrolls
        val positions = meta.positions
        val launches = meta.launches
        val badgeMap = assignmentEntities.associate { it.componentKey to it.isNewBadge }
        val appsWithBadges = installed.map { app ->
            app.copy(isNew = badgeMap[app.componentKey] ?: false)
        }
        val appsByKey = appsWithBadges.associateBy { it.componentKey }
        val visibleAssignmentsByGroup = assignmentEntities
            .filter { !it.isHidden && it.componentKey in appsByKey }
            .groupBy { it.groupId }

        val groupLookup = assignmentEntities
            .filter { !it.isHidden }
            .associate { it.componentKey to it.groupId }

        val recentTopApps = launches.entries
            .sortedByDescending { it.value }
            .mapNotNull { appsByKey[it.key] }
            .take(12)

        val workspaceItems = wsEntities.map { ws ->
            WorkspaceItem(
                id = ws.id,
                title = ws.title,
                themeOption = WorkspaceThemeOption.fromKey(ws.displayModeKey),
                windowIds = ws.windowIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                minimizedWindowIds = ws.minimizedWindowIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                maximizedWindowId = ws.maximizedWindowId,
                layoutMode = WorkspaceLayoutMode.fromKey(ws.layoutModeKey),
                sortOrder = ws.sortOrder,
                isPreset = ws.isPreset,
            )
        }

        val activeWs = workspaceItems.firstOrNull { it.id == prefs.activeWorkspaceId }
            ?: workspaceItems.firstOrNull()

        val activeMinSet = activeWs?.minimizedWindowIds.orEmpty()

        val groupItems = groupEntities.map { entity ->
            val sortMode = WindowSortMode.fromKey(entity.sortModeKey)
            val rawGroupApps = if (entity.id == DefaultGroupIds.RECENT) {
                recentTopApps
            } else {
                visibleAssignmentsByGroup[entity.id]
                    .orEmpty()
                    .mapNotNull { appsByKey[it.componentKey] }
            }
            val sortedApps = when (sortMode) {
                WindowSortMode.RECENT -> rawGroupApps.sortedWith(
                    compareByDescending<InstalledApp> { launches[it.componentKey] ?: 0L }
                        .thenBy { it.label.lowercase() }
                )
                WindowSortMode.ALPHA -> rawGroupApps.sortedBy { it.label.lowercase() }
            }
            WindowGroupItem(
                id = entity.id,
                title = entity.title,
                symbol = WindowSymbol.fromKey(entity.symbolKey),
                titleStyle = WindowTitleStyle.fromKey(entity.titleStyleKey),
                density = WindowDensity.fromKey(entity.densityKey),
                borderStyle = WindowBorderStyle.fromKey(entity.borderStyleKey),
                sortMode = sortMode,
                sortOrder = entity.sortOrder,
                isMinimized = entity.id in activeMinSet,
                isDefault = entity.isDefault,
                apps = sortedApps,
            )
        }

        LauncherUiState(
            isLoading = scanning && groupItems.isEmpty(),
            allGroups = groupItems,
            workspaces = workspaceItems,
            activeWorkspace = activeWs,
            allApps = appsWithBadges,
            appGroupLookup = groupLookup,
            prefs = prefs,
            scrollPositions = scrolls,
            windowPositions = positions,
            appLaunches = launches,
            isDefaultHome = isHome,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LauncherUiState(),
    )

    init {
        refreshApps()
        refreshDefaultHomeStatus()
    }

    fun refreshApps() {
        viewModelScope.launch {
            isScanning.value = true
            val installed = repository.scanAndSyncApps()
            scannedApps.value = installed
            isScanning.value = false
        }
    }

    fun safeAutoSort() {
        viewModelScope.launch {
            isScanning.value = true
            val (installed, movedCount) = repository.safeAutoSort()
            scannedApps.value = installed
            isScanning.value = false
            val msg = if (movedCount > 0) {
                "Auto-sorted $movedCount app${if (movedCount == 1) "" else "s"} into smart folders."
            } else {
                "All apps already matched built-in categories."
            }
            _effects.emit(LauncherEffect.ShowMessage(msg))
        }
    }

    fun runAiSmartSort() {
        aiSortJob?.cancel()
        aiSortJob = viewModelScope.launch {
            _aiSortState.value = AiSortUiState.Loading
            try {
                val apps = uiState.value.allApps
                val groups = uiState.value.allGroups
                val plan = aiSmartSortService.suggestCategories(apps, groups)
                _aiSortState.value = AiSortUiState.Ready(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e("LauncherViewModel", "AI Smart Sort timed out", e)
                _aiSortState.value = AiSortUiState.Error(
                    "AI sorting timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("LauncherViewModel", "AI Smart Sort failed", e)
                _aiSortState.value = AiSortUiState.Error(
                    AiSmartSortService.formatError(e)
                )
            }
        }
    }

    fun applyAiSortPlan(
        selectedWindows: List<AiSuggestedWindow>,
        attachNewToActiveWorkspace: Boolean,
    ) {
        viewModelScope.launch {
            val (movedCount, createdCount) = repository.applyAiSortPlan(
                selectedWindows = selectedWindows,
                installedApps = uiState.value.allApps,
                attachNewToActiveWorkspace = attachNewToActiveWorkspace,
            )
            _aiSortState.value = AiSortUiState.Idle
            val msg = if (createdCount > 0) {
                "AI organized $movedCount apps (+$createdCount new window${if (createdCount == 1) "" else "s"})."
            } else {
                "AI organized $movedCount apps across existing windows."
            }
            _effects.emit(LauncherEffect.ShowMessage(msg))
        }
    }

    fun dismissAiSort() {
        aiSortJob?.cancel()
        aiSortJob = null
        _aiSortState.value = AiSortUiState.Idle
    }

    fun refreshDefaultHomeStatus() {
        isDefaultHomeState.value = repository.isDefaultHome()
    }

    fun selectWorkspace(workspaceId: String) {
        viewModelScope.launch { repository.selectWorkspace(workspaceId) }
    }

    fun createWorkspace(spec: WorkspaceSpec) {
        viewModelScope.launch {
            repository.createWorkspace(spec)
            _effects.emit(LauncherEffect.ShowMessage("Created workspace: ${spec.title.trim()}"))
        }
    }

    fun updateWorkspace(workspaceId: String, spec: WorkspaceSpec) {
        viewModelScope.launch {
            repository.updateWorkspace(workspaceId, spec)
            _effects.emit(LauncherEffect.ShowMessage("Updated workspace: ${spec.title.trim()}"))
        }
    }

    fun deleteWorkspace(workspaceId: String) {
        viewModelScope.launch {
            if (uiState.value.workspaces.size <= 1) {
                _effects.emit(LauncherEffect.ShowMessage("Keep at least one workspace."))
                return@launch
            }
            repository.deleteWorkspace(workspaceId)
        }
    }

    fun setGrandMinimized(minimized: Boolean) {
        viewModelScope.launch { repository.setGrandMinimized(minimized) }
    }

    fun setShowWallpaperBehindDesk(show: Boolean) {
        viewModelScope.launch { repository.setShowWallpaperBehindDesk(show) }
    }

    fun focusWindow(groupId: String) {
        viewModelScope.launch { repository.setActiveWindow(groupId) }
    }

    fun toggleMaximizeWindow(groupId: String) {
        viewModelScope.launch {
            val currentMax = uiState.value.maximizedGroup?.id
            if (currentMax == groupId) {
                repository.setMaximizedWindow(null)
            } else {
                repository.setMaximizedWindow(groupId)
            }
        }
    }

    fun restoreFromMaximize() {
        viewModelScope.launch { repository.setMaximizedWindow(null) }
    }

    fun minimizeWindow(groupId: String) {
        viewModelScope.launch { repository.setWindowMinimized(groupId, minimized = true) }
    }

    fun restoreWindow(groupId: String) {
        viewModelScope.launch { repository.setWindowMinimized(groupId, minimized = false) }
    }

    fun tileAllWindows() {
        viewModelScope.launch { repository.tileAllWindowsInWorkspace() }
    }

    fun cascadeAllWindows() {
        viewModelScope.launch { repository.cascadeAllWindowsInWorkspace() }
    }

    fun freeformAllWindows() {
        viewModelScope.launch { repository.freeformAllWindowsInWorkspace() }
    }

    fun saveWindowPosition(key: String, position: WindowPosition) {
        viewModelScope.launch { repository.saveWindowPosition(key, position) }
    }

    fun enterFreeformWithPositions(positions: Map<String, WindowPosition>, activeGroupId: String) {
        val wsId = uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            repository.enterFreeformWithPositions(wsId, positions, activeGroupId)
        }
    }

    fun saveScrollPosition(key: String, position: ScrollPosition) {
        viewModelScope.launch { repository.saveScrollPosition(key, position) }
    }

    fun minimizeAllWindows() {
        viewModelScope.launch { repository.minimizeAllWindowsInWorkspace() }
    }

    fun createWindow(spec: WindowCustomization) {
        viewModelScope.launch {
            repository.createWindow(spec, attachToActiveWorkspace = true)
            _effects.emit(LauncherEffect.ShowMessage("Added window to current workspace."))
        }
    }

    fun customizeWindow(groupId: String, spec: WindowCustomization) {
        viewModelScope.launch {
            repository.customizeWindow(groupId, spec)
            _effects.emit(LauncherEffect.ShowMessage("Updated window: ${spec.title.trim()}"))
        }
    }

    fun setWindowSortMode(groupId: String, mode: WindowSortMode) {
        viewModelScope.launch {
            repository.setWindowSortMode(groupId, mode)
        }
    }

    fun reorderWindow(groupId: String, delta: Int) {
        viewModelScope.launch { repository.reorderWindow(groupId, delta) }
    }

    fun deleteWindow(groupId: String) {
        viewModelScope.launch {
            if (uiState.value.allGroups.size <= 1) {
                _effects.emit(LauncherEffect.ShowMessage("Keep at least one window open."))
                return@launch
            }
            repository.deleteWindow(groupId)
        }
    }

    fun assignAppsToWindow(groupId: String, selectedKeys: Set<String>) {
        viewModelScope.launch {
            val installedMap = scannedApps.value.associateBy { it.componentKey }
            val currentGroupApps = uiState.value.allGroups
                .firstOrNull { it.id == groupId }
                ?.apps
                ?.map { it.componentKey }
                ?.toSet()
                .orEmpty()

            selectedKeys.forEach { key ->
                installedMap[key]?.let { app ->
                    if (key !in currentGroupApps) {
                        repository.moveAppToGroup(app.componentKey, app.packageName, groupId)
                    }
                }
            }
            val fallbackId = uiState.value.allGroups
                .firstOrNull { it.id == DefaultGroupIds.PROGRAMS && it.id != groupId }
                ?.id
                ?: uiState.value.allGroups.firstOrNull { it.id != groupId }?.id
                ?: groupId

            if (fallbackId != groupId) {
                (currentGroupApps - selectedKeys).forEach { key ->
                    installedMap[key]?.let { app ->
                        repository.moveAppToGroup(app.componentKey, app.packageName, fallbackId)
                    }
                }
            }
        }
    }

    fun moveAppToWindow(app: InstalledApp, targetGroupId: String) {
        viewModelScope.launch {
            repository.moveAppToGroup(app.componentKey, app.packageName, targetGroupId)
        }
    }

    fun removeAppFromWindow(app: InstalledApp) {
        viewModelScope.launch {
            val fallback = uiState.value.allGroups.firstOrNull()?.id ?: DefaultGroupIds.PROGRAMS
            repository.removeAppFromWindow(app.componentKey, app.packageName, fallback)
            _effects.emit(LauncherEffect.ShowMessage("${app.label} hidden. Restore via Add Apps."))
        }
    }

    fun launchApp(app: InstalledApp) {
        if (app.isNew) {
            viewModelScope.launch { repository.clearNewBadge(app.componentKey) }
        }
        viewModelScope.launch { repository.recordAppLaunch(app.componentKey) }
        if (!repository.launchApp(app)) {
            viewModelScope.launch {
                _effects.emit(LauncherEffect.ShowMessage("Unable to launch ${app.label}."))
            }
        }
    }

    fun launchMostRecentApp() {
        val last = uiState.value.mostRecentApp
        if (last != null) {
            launchApp(last)
        } else {
            viewModelScope.launch {
                _effects.emit(LauncherEffect.ShowMessage("No recently launched app yet."))
            }
        }
    }

    fun launchQuickSlot(slot: QuickSlot) {
        val prefs = uiState.value.prefs
        val overrideKey = when (slot) {
            QuickSlot.PHONE -> prefs.quickPhoneKey
            QuickSlot.MESSAGES -> prefs.quickMessagesKey
            QuickSlot.CAMERA -> prefs.quickCameraKey
        }
        if (overrideKey != null) {
            val target = uiState.value.allApps.firstOrNull { it.componentKey == overrideKey }
            if (target != null) {
                launchApp(target)
                return
            }
        }
        if (!repository.launchQuickSlot(slot)) {
            viewModelScope.launch {
                _effects.emit(LauncherEffect.ShowMessage("No default ${slot.label.lowercase()} app found."))
            }
        }
    }

    fun setQuickSlotApp(slot: QuickSlot, componentKey: String?) {
        viewModelScope.launch {
            repository.setQuickSlotApp(slot, componentKey)
            val label = if (componentKey == null) "System default" else {
                uiState.value.allApps.firstOrNull { it.componentKey == componentKey }?.label ?: "Updated"
            }
            _effects.emit(LauncherEffect.ShowMessage("${slot.label}: $label"))
        }
    }

    fun openAppInfo(app: InstalledApp) {
        if (!repository.openAppInfo(app.packageName)) {
            viewModelScope.launch {
                _effects.emit(LauncherEffect.ShowMessage("App info unavailable."))
            }
        }
    }

    fun setDisplayMode(mode: DisplayMode) {
        viewModelScope.launch { repository.setDisplayMode(mode) }
    }

    fun setChromeStyle(style: WindowChromeStyle) {
        viewModelScope.launch { repository.setChromeStyle(style) }
    }

    fun setIconMode(mode: IconMode) {
        viewModelScope.launch { repository.setIconMode(mode) }
    }

    fun setLabelMode(mode: LabelMode) {
        viewModelScope.launch { repository.setLabelMode(mode) }
    }

    fun resetToFourDefaults() {
        viewModelScope.launch {
            repository.resetToFourDefaults(scannedApps.value)
            _effects.emit(LauncherEffect.ShowMessage("Restored smart folders & preset workspaces."))
        }
    }

    fun requestSetDefaultHome() {
        refreshDefaultHomeStatus()
        if (isDefaultHomeState.value) {
            viewModelScope.launch {
                _effects.emit(LauncherEffect.ShowMessage("Desk 1.0 is already your default home screen."))
            }
            return
        }
        val intent = repository.buildSetDefaultHomeIntent()
        if (intent != null) {
            viewModelScope.launch {
                _effects.emit(LauncherEffect.OpenIntent(intent))
            }
        }
    }
}
