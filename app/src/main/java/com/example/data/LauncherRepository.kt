package com.example.data

import com.example.data.ai.AiSuggestedWindow
import com.example.data.local.AppAssignmentEntity
import com.example.data.local.AppLaunchEntity
import com.example.data.local.LauncherDao
import com.example.data.local.LauncherPrefsEntity
import com.example.data.local.ScrollStateEntity
import com.example.data.local.WindowGroupEntity
import com.example.data.local.WindowPositionEntity
import com.example.data.local.WorkspaceEntity
import com.example.data.model.DefaultGroupIds
import com.example.data.model.DefaultWorkspaceIds
import com.example.data.model.DisplayMode
import com.example.data.model.IconMode
import com.example.data.model.InstalledApp
import com.example.data.model.LabelMode
import com.example.data.model.LauncherPreferences
import com.example.data.model.ScrollPosition
import com.example.data.model.WindowChromeStyle
import com.example.data.model.WindowCustomization
import com.example.data.model.WindowPosition
import com.example.data.model.WindowSortMode
import com.example.data.model.WorkspaceLayoutMode
import com.example.data.model.WorkspaceSpec
import com.example.data.model.WorkspaceThemeOption
import com.example.data.system.AppScanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class LauncherRepository(
    private val dao: LauncherDao,
    private val scanner: AppScanner,
) {
    val groupsFlow: Flow<List<WindowGroupEntity>> = dao.observeGroups()
    val assignmentsFlow: Flow<List<AppAssignmentEntity>> = dao.observeAssignments()
    val workspacesFlow: Flow<List<WorkspaceEntity>> = dao.observeWorkspaces()
    val scrollStatesFlow: Flow<Map<String, ScrollPosition>> = dao.observeScrollStates().map { rows ->
        rows.associate { it.key to ScrollPosition(it.firstIndex, it.firstOffset) }
    }
    val windowPositionsFlow: Flow<Map<String, WindowPosition>> = dao.observeWindowPositions().map { rows ->
        rows.associate { it.key to WindowPosition(it.xDp, it.yDp, it.widthDp, it.heightDp) }
    }
    val appLaunchesFlow: Flow<Map<String, Long>> = dao.observeAppLaunches().map { rows ->
        rows.associate { it.componentKey to it.lastLaunchedAt }
    }
    val preferencesFlow: Flow<LauncherPreferences> = dao.observePrefs().map { entity ->
        if (entity == null) {
            LauncherPreferences()
        } else {
            LauncherPreferences(
                displayMode = DisplayMode.fromKey(entity.displayModeKey),
                chromeStyle = WindowChromeStyle.fromKey(entity.chromeStyleKey),
                iconMode = IconMode.fromKey(entity.iconModeKey),
                labelMode = LabelMode.fromKey(entity.labelModeKey),
                activeWindowId = entity.activeWindowId,
                maximizedWindowId = entity.maximizedWindowId,
                activeWorkspaceId = entity.activeWorkspaceId,
                isGrandMinimized = entity.isGrandMinimized,
                showWallpaperBehindDesk = entity.showWallpaperBehindDesk,
                quickPhoneKey = entity.quickPhoneKey,
                quickMessagesKey = entity.quickMessagesKey,
                quickCameraKey = entity.quickCameraKey,
            )
        }
    }

    private data class SmartFolderTemplate(
        val id: String,
        val title: String,
        val symbolKey: String,
    )

    private val smartTemplates = mapOf(
        DefaultGroupIds.COMMS to SmartFolderTemplate(DefaultGroupIds.COMMS, "Comms", "web"),
        DefaultGroupIds.MEDIA to SmartFolderTemplate(DefaultGroupIds.MEDIA, "Media", "media"),
        DefaultGroupIds.WEB to SmartFolderTemplate(DefaultGroupIds.WEB, "Web", "web"),
        DefaultGroupIds.WORK to SmartFolderTemplate(DefaultGroupIds.WORK, "Work", "work"),
        DefaultGroupIds.TRAVEL to SmartFolderTemplate(DefaultGroupIds.TRAVEL, "Travel", "star"),
    )

    suspend fun scanAndSyncApps(): List<InstalledApp> {
        val installed = scanner.scanLaunchableApps()
        val prefs = dao.getPrefsOnce()
        val existingGroups = dao.getGroupsOnce()
        val existingWorkspaces = dao.getWorkspacesOnce()

        if (prefs == null || !prefs.seeded || existingGroups.isEmpty()) {
            seedDefaultsAndSmartWorkspaces(installed, existingPrefs = prefs)
            return installed
        }

        // First launch after v2->v3 migration: ensure smart preset workspaces exist.
        if (existingWorkspaces.isEmpty()) {
            ensureSmartFoldersForUnassigned(installed, markNew = false)
            seedMissingPresetWorkspaces()
            val updated = dao.getPrefsOnce() ?: prefs
            dao.upsertPrefs(updated.copy(activeWorkspaceId = updated.activeWorkspaceId ?: DefaultWorkspaceIds.DESK))
            return installed
        }

        // Always ensure the optional auto-updating Recent smart window exists in the library.
        ensureRecentSmartWindow()

        // Normal subsequent scan: place newly installed apps in their smart folder with a `*` badge!
        ensureSmartFoldersForUnassigned(installed, markNew = true)
        return installed
    }

    private suspend fun ensureRecentSmartWindow() {
        val existing = dao.getGroupsOnce()
        if (existing.none { it.id == DefaultGroupIds.RECENT }) {
            val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
            dao.upsertGroup(
                WindowGroupEntity(
                    id = DefaultGroupIds.RECENT,
                    title = "Recent",
                    symbolKey = "star",
                    sortOrder = nextOrder,
                    isMinimized = false,
                    isDefault = true,
                    sortModeKey = WindowSortMode.RECENT.key,
                )
            )
        }
    }

    /**
     * Safe Auto-Sort: creates smart folders for unassigned apps and apps still sitting in the
     * generic Programs bucket, and restores missing preset workspaces without touching custom windows.
     */
    suspend fun safeAutoSort(): Pair<List<InstalledApp>, Int> {
        val installed = scanner.scanLaunchableApps()
        val movedCount = ensureSmartFoldersForUnassigned(
            installed = installed,
            markNew = false,
            rescanProgramsBucket = true,
        )
        seedMissingPresetWorkspaces()
        return installed to movedCount
    }

    private suspend fun ensureSmartFoldersForUnassigned(
        installed: List<InstalledApp>,
        markNew: Boolean,
        rescanProgramsBucket: Boolean = false,
    ): Int {
        val existingGroups = dao.getGroupsOnce().toMutableList()
        val groupIds = existingGroups.map { it.id }.toMutableSet()
        val existingAssignments = dao.getAssignmentsOnce().associateBy { it.componentKey }
        val fallbackGroupId = existingGroups.firstOrNull { it.id == DefaultGroupIds.PROGRAMS }?.id
            ?: existingGroups.first().id

        val newGroups = ArrayList<WindowGroupEntity>()
        val newAssignments = ArrayList<AppAssignmentEntity>()
        var nextOrder = (existingGroups.maxOfOrNull { it.sortOrder } ?: -1) + 1
        var movedCount = 0

        installed.forEachIndexed { index, app ->
            val current = existingAssignments[app.componentKey]
            val missingOrOrphan = current == null || current.groupId !in groupIds
            val reclassifiableFromPrograms = rescanProgramsBucket &&
                current != null &&
                !current.isHidden &&
                current.groupId == DefaultGroupIds.PROGRAMS &&
                app.defaultGroupId != DefaultGroupIds.PROGRAMS
            if (missingOrOrphan || reclassifiableFromPrograms) {
                var targetGroupId = app.defaultGroupId
                if (targetGroupId !in groupIds) {
                    val template = smartTemplates[targetGroupId]
                    if (template != null) {
                        val created = WindowGroupEntity(
                            id = template.id,
                            title = template.title,
                            symbolKey = template.symbolKey,
                            sortOrder = nextOrder++,
                            isMinimized = false,
                            isDefault = true,
                        )
                        newGroups.add(created)
                        groupIds.add(created.id)
                    } else {
                        targetGroupId = fallbackGroupId
                    }
                }
                if (reclassifiableFromPrograms && targetGroupId != current?.groupId) {
                    movedCount++
                }
                newAssignments.add(
                    AppAssignmentEntity(
                        componentKey = app.componentKey,
                        packageName = app.packageName,
                        groupId = targetGroupId,
                        sortOrder = index,
                        isHidden = current?.isHidden ?: false,
                        isNewBadge = if (current == null) markNew else current.isNewBadge,
                    )
                )
            }
        }

        if (newGroups.isNotEmpty()) dao.upsertGroups(newGroups)
        if (newAssignments.isNotEmpty()) dao.upsertAssignments(newAssignments)
        return movedCount
    }

    suspend fun applyAiSortPlan(
        selectedWindows: List<AiSuggestedWindow>,
        installedApps: List<InstalledApp>,
        attachNewToActiveWorkspace: Boolean,
    ): Pair<Int, Int> {
        val appsByKey = installedApps.associateBy { it.componentKey }
        val existingGroups = dao.getGroupsOnce().toMutableList()
        val groupsById = existingGroups.associateBy { it.id }.toMutableMap()
        val existingAssignments = dao.getAssignmentsOnce().associateBy { it.componentKey }

        var nextOrder = (existingGroups.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val createdIds = ArrayList<String>()
        val upsertedGroups = ArrayList<WindowGroupEntity>()
        val upsertedAssignments = ArrayList<AppAssignmentEntity>()
        var movedApps = 0

        selectedWindows.forEach { suggestion ->
            val targetId = if (!suggestion.isNewWindow &&
                suggestion.existingGroupId != null &&
                suggestion.existingGroupId in groupsById
            ) {
                suggestion.existingGroupId
            } else {
                val cleanTitle = suggestion.title.trim().ifEmpty { "Smart" }.take(24)
                val matchByTitle = groupsById.values.firstOrNull {
                    it.title.trim().equals(cleanTitle, ignoreCase = true)
                }
                if (matchByTitle != null) {
                    matchByTitle.id
                } else {
                    val newId = "group_${UUID.randomUUID().toString().take(8)}"
                    val entity = WindowGroupEntity(
                        id = newId,
                        title = cleanTitle,
                        symbolKey = suggestion.symbol.key,
                        sortOrder = nextOrder++,
                        isMinimized = false,
                        isDefault = false,
                    )
                    upsertedGroups.add(entity)
                    groupsById[newId] = entity
                    createdIds.add(newId)
                    newId
                }
            }

            suggestion.appKeys.forEachIndexed { idx, key ->
                val app = appsByKey[key] ?: return@forEachIndexed
                val prev = existingAssignments[key]
                upsertedAssignments.add(
                    AppAssignmentEntity(
                        componentKey = app.componentKey,
                        packageName = app.packageName,
                        groupId = targetId,
                        sortOrder = idx,
                        isHidden = false,
                        isNewBadge = prev?.isNewBadge ?: false,
                    )
                )
                movedApps++
            }
        }

        if (upsertedGroups.isNotEmpty()) dao.upsertGroups(upsertedGroups)
        if (upsertedAssignments.isNotEmpty()) dao.upsertAssignments(upsertedAssignments)

        if (attachNewToActiveWorkspace && createdIds.isNotEmpty()) {
            val prefs = dao.getPrefsOnce()
            val allWs = dao.getWorkspacesOnce()
            val ws = allWs.firstOrNull { it.id == prefs?.activeWorkspaceId } ?: allWs.firstOrNull()
            if (ws != null) {
                val ids = parseCsv(ws.windowIdsCsv).toMutableList()
                createdIds.forEach { newId ->
                    if (newId !in ids) ids.add(newId)
                }
                val minIds = parseCsv(ws.minimizedWindowIdsCsv).toMutableSet().apply {
                    removeAll(createdIds.toSet())
                }
                dao.updateWorkspace(
                    ws.copy(
                        windowIdsCsv = ids.joinToString(","),
                        minimizedWindowIdsCsv = minIds.joinToString(","),
                        maximizedWindowId = null,
                    )
                )
            }
        }

        return movedApps to createdIds.size
    }

    suspend fun resetToFourDefaults(installed: List<InstalledApp>) {
        val currentPrefs = dao.getPrefsOnce()
        dao.clearScrollStates()
        dao.clearWindowPositions()
        dao.clearAssignments()
        dao.clearWorkspaces()
        dao.clearGroups()
        seedDefaultsAndSmartWorkspaces(installed, existingPrefs = currentPrefs)
    }

    private suspend fun seedDefaultsAndSmartWorkspaces(
        installed: List<InstalledApp>,
        existingPrefs: LauncherPrefsEntity?,
    ) {
        val groups = mutableListOf(
            WindowGroupEntity(DefaultGroupIds.UTILITIES, "Utilities", "tools", 0, false, true),
            WindowGroupEntity(DefaultGroupIds.PROGRAMS, "Programs", "apps", 1, false, true),
            WindowGroupEntity(DefaultGroupIds.GAMES, "Games", "games", 2, false, true),
            WindowGroupEntity(DefaultGroupIds.PREFERENCES, "Preferences", "main", 3, false, true),
        )

        val usedSmartIds = installed.map { it.defaultGroupId }.filter { it in smartTemplates }.toSet()
        var order = 4
        smartTemplates.values.forEach { tpl ->
            if (tpl.id in usedSmartIds) {
                groups.add(
                    WindowGroupEntity(
                        id = tpl.id,
                        title = tpl.title,
                        symbolKey = tpl.symbolKey,
                        sortOrder = order++,
                        isMinimized = false,
                        isDefault = true,
                    )
                )
            }
        }
        groups.add(
            WindowGroupEntity(
                id = DefaultGroupIds.RECENT,
                title = "Recent",
                symbolKey = "star",
                sortOrder = order++,
                isMinimized = false,
                isDefault = true,
                sortModeKey = WindowSortMode.RECENT.key,
            )
        )
        dao.upsertGroups(groups)

        val availableIds = groups.filter { it.id != DefaultGroupIds.RECENT }.map { it.id }.toSet()
        val assignments = installed.mapIndexed { index, app ->
            val target = if (app.defaultGroupId in availableIds) app.defaultGroupId else DefaultGroupIds.PROGRAMS
            AppAssignmentEntity(
                componentKey = app.componentKey,
                packageName = app.packageName,
                groupId = target,
                sortOrder = index,
                isHidden = false,
                isNewBadge = false,
            )
        }
        dao.upsertAssignments(assignments)

        val presets = buildPresetWorkspaces(availableIds, startOrder = 0)
        dao.upsertWorkspaces(presets)

        dao.upsertPrefs(
            LauncherPrefsEntity(
                id = 1,
                displayModeKey = existingPrefs?.displayModeKey ?: DisplayMode.MONO_1985.key,
                chromeStyleKey = existingPrefs?.chromeStyleKey ?: WindowChromeStyle.WIN_10.key,
                iconModeKey = existingPrefs?.iconModeKey ?: IconMode.MONO_DITHER.key,
                labelModeKey = existingPrefs?.labelModeKey ?: LabelMode.FULL.key,
                activeWindowId = DefaultGroupIds.UTILITIES,
                maximizedWindowId = null,
                activeWorkspaceId = DefaultWorkspaceIds.DESK,
                isGrandMinimized = false,
                showWallpaperBehindDesk = existingPrefs?.showWallpaperBehindDesk ?: false,
                seeded = true,
            )
        )
    }

    private suspend fun seedMissingPresetWorkspaces() {
        val existingGroups = dao.getGroupsOnce()
        val existingWorkspaces = dao.getWorkspacesOnce()
        val existingWsIds = existingWorkspaces.map { it.id }.toSet()
        val availableIds = existingGroups.map { it.id }.toSet()
        val startOrder = (existingWorkspaces.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val missing = buildPresetWorkspaces(availableIds, startOrder).filter { it.id !in existingWsIds }
        if (missing.isNotEmpty()) dao.upsertWorkspaces(missing)
    }

    private fun buildPresetWorkspaces(availableIds: Set<String>, startOrder: Int): List<WorkspaceEntity> {
        fun pickUpTo4(candidates: List<String>, fallbacks: List<String>, target: Int = 4): List<String> {
            val out = LinkedHashSet<String>()
            candidates.forEach { if (it in availableIds && out.size < target) out.add(it) }
            fallbacks.forEach { if (it in availableIds && out.size < target) out.add(it) }
            if (out.isEmpty()) availableIds.take(target).forEach { out.add(it) }
            return out.toList()
        }

        val deskIds = pickUpTo4(
            candidates = listOf(
                DefaultGroupIds.UTILITIES,
                DefaultGroupIds.PROGRAMS,
                DefaultGroupIds.GAMES,
                DefaultGroupIds.PREFERENCES,
            ),
            fallbacks = availableIds.toList(),
            target = 4,
        )

        val focusIds = pickUpTo4(
            candidates = listOf(
                DefaultGroupIds.COMMS,
                DefaultGroupIds.WORK,
                DefaultGroupIds.UTILITIES,
            ),
            fallbacks = listOf(
                DefaultGroupIds.WEB,
                DefaultGroupIds.PREFERENCES,
                DefaultGroupIds.PROGRAMS,
            ),
            target = 3,
        )

        val playIds = pickUpTo4(
            candidates = listOf(
                DefaultGroupIds.GAMES,
                DefaultGroupIds.MEDIA,
                DefaultGroupIds.WEB,
                DefaultGroupIds.TRAVEL,
            ),
            fallbacks = listOf(
                DefaultGroupIds.PROGRAMS,
                DefaultGroupIds.UTILITIES,
            ),
            target = 4,
        )

        return listOf(
            WorkspaceEntity(
                id = DefaultWorkspaceIds.DESK,
                title = "Desk",
                displayModeKey = WorkspaceThemeOption.INHERIT.key,
                windowIdsCsv = deskIds.joinToString(","),
                sortOrder = startOrder,
                isPreset = true,
            ),
            WorkspaceEntity(
                id = DefaultWorkspaceIds.FOCUS,
                title = "Focus",
                displayModeKey = WorkspaceThemeOption.INVERTED_CRT.key,
                windowIdsCsv = focusIds.joinToString(","),
                sortOrder = startOrder + 1,
                isPreset = true,
            ),
            WorkspaceEntity(
                id = DefaultWorkspaceIds.PLAY,
                title = "Play",
                displayModeKey = WorkspaceThemeOption.CLASSIC_31.key,
                windowIdsCsv = playIds.joinToString(","),
                sortOrder = startOrder + 2,
                isPreset = true,
            ),
        )
    }

    // Window CRUD — always appends newly created window to active workspace (no cap!)
    suspend fun createWindow(spec: WindowCustomization, attachToActiveWorkspace: Boolean = true): String {
        val cleanTitle = spec.title.trim().ifEmpty { "Custom" }.take(24)
        val groups = dao.getGroupsOnce()
        val nextOrder = (groups.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val id = "group_${UUID.randomUUID().toString().take(8)}"
        dao.upsertGroup(
            WindowGroupEntity(
                id = id,
                title = cleanTitle,
                symbolKey = spec.symbol.key,
                sortOrder = nextOrder,
                isMinimized = false,
                isDefault = false,
                titleStyleKey = spec.titleStyle.key,
                densityKey = spec.density.key,
                borderStyleKey = spec.borderStyle.key,
            )
        )
        if (attachToActiveWorkspace) {
            val prefs = dao.getPrefsOnce()
            val allWs = dao.getWorkspacesOnce()
            val ws = allWs.firstOrNull { it.id == prefs?.activeWorkspaceId } ?: allWs.firstOrNull()
            if (ws != null) {
                val ids = parseCsv(ws.windowIdsCsv).toMutableList()
                if (id !in ids) {
                    ids.add(id)
                }
                val minIds = parseCsv(ws.minimizedWindowIdsCsv).toMutableSet().apply { remove(id) }
                dao.updateWorkspace(
                    ws.copy(
                        windowIdsCsv = ids.joinToString(","),
                        minimizedWindowIdsCsv = minIds.joinToString(","),
                        maximizedWindowId = if (ws.maximizedWindowId != null) null else ws.maximizedWindowId,
                    )
                )
            }
        }
        setActiveWindow(id)
        return id
    }

    suspend fun customizeWindow(groupId: String, spec: WindowCustomization) {
        val current = dao.getGroupsOnce().firstOrNull { it.id == groupId } ?: return
        val cleanTitle = spec.title.trim().ifEmpty { current.title }.take(24)
        dao.updateGroup(
            current.copy(
                title = cleanTitle,
                symbolKey = spec.symbol.key,
                titleStyleKey = spec.titleStyle.key,
                densityKey = spec.density.key,
                borderStyleKey = spec.borderStyle.key,
            )
        )
    }

    suspend fun setWindowSortMode(groupId: String, mode: WindowSortMode) {
        val current = dao.getGroupsOnce().firstOrNull { it.id == groupId } ?: return
        dao.updateGroup(current.copy(sortModeKey = mode.key))
    }

    suspend fun recordAppLaunch(componentKey: String) {
        dao.upsertAppLaunch(
            AppLaunchEntity(
                componentKey = componentKey,
                lastLaunchedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun setWindowMinimized(groupId: String, minimized: Boolean) {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        val allWs = dao.getWorkspacesOnce()
        val ws = allWs.firstOrNull { it.id == prefs.activeWorkspaceId } ?: allWs.firstOrNull() ?: return
        val minSet = parseCsv(ws.minimizedWindowIdsCsv).toMutableSet()
        if (minimized) {
            minSet.add(groupId)
        } else {
            minSet.remove(groupId)
        }
        val nextMax = if (minimized && ws.maximizedWindowId == groupId) null else ws.maximizedWindowId
        dao.updateWorkspace(
            ws.copy(
                minimizedWindowIdsCsv = minSet.joinToString(","),
                maximizedWindowId = nextMax,
            )
        )
        if (!minimized) {
            dao.upsertPrefs(prefs.copy(activeWindowId = groupId))
        }
    }

    suspend fun tileAllWindowsInWorkspace() {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        val allWs = dao.getWorkspacesOnce()
        val ws = allWs.firstOrNull { it.id == prefs.activeWorkspaceId } ?: allWs.firstOrNull() ?: return
        dao.updateWorkspace(
            ws.copy(
                minimizedWindowIdsCsv = "",
                maximizedWindowId = null,
                layoutModeKey = WorkspaceLayoutMode.TILED.key,
            )
        )
        dao.upsertPrefs(prefs.copy(maximizedWindowId = null, isGrandMinimized = false))
    }

    suspend fun cascadeAllWindowsInWorkspace() {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        val allWs = dao.getWorkspacesOnce()
        val ws = allWs.firstOrNull { it.id == prefs.activeWorkspaceId } ?: allWs.firstOrNull() ?: return
        val ids = parseCsv(ws.windowIdsCsv)
        val minSet = parseCsv(ws.minimizedWindowIdsCsv).toSet()
        // Keep individually minimized windows minimized unless ALL windows were minimized
        val nextMinCsv = if (ids.isNotEmpty() && ids.all { it in minSet }) "" else ws.minimizedWindowIdsCsv
        dao.updateWorkspace(
            ws.copy(
                minimizedWindowIdsCsv = nextMinCsv,
                maximizedWindowId = null,
                layoutModeKey = WorkspaceLayoutMode.CASCADE.key,
            )
        )
        dao.upsertPrefs(prefs.copy(maximizedWindowId = null, isGrandMinimized = false))
    }

    suspend fun freeformAllWindowsInWorkspace() {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        val allWs = dao.getWorkspacesOnce()
        val ws = allWs.firstOrNull { it.id == prefs.activeWorkspaceId } ?: allWs.firstOrNull() ?: return
        val ids = parseCsv(ws.windowIdsCsv)
        val minSet = parseCsv(ws.minimizedWindowIdsCsv).toSet()
        val nextMinCsv = if (ids.isNotEmpty() && ids.all { it in minSet }) "" else ws.minimizedWindowIdsCsv
        dao.updateWorkspace(
            ws.copy(
                minimizedWindowIdsCsv = nextMinCsv,
                maximizedWindowId = null,
                layoutModeKey = WorkspaceLayoutMode.FREEFORM.key,
            )
        )
        dao.upsertPrefs(prefs.copy(maximizedWindowId = null, isGrandMinimized = false))
    }

    suspend fun enterFreeformWithPositions(
        workspaceId: String,
        positions: Map<String, WindowPosition>,
        activeGroupId: String? = null,
    ) {
        if (positions.isNotEmpty()) {
            dao.upsertWindowPositions(
                positions.map { (key, pos) ->
                    WindowPositionEntity(
                        key = key,
                        xDp = pos.xDp,
                        yDp = pos.yDp,
                        widthDp = pos.widthDp,
                        heightDp = pos.heightDp,
                    )
                }
            )
        }
        val allWs = dao.getWorkspacesOnce()
        val ws = allWs.firstOrNull { it.id == workspaceId } ?: return
        if (ws.layoutModeKey != WorkspaceLayoutMode.FREEFORM.key || ws.maximizedWindowId != null) {
            dao.updateWorkspace(
                ws.copy(
                    layoutModeKey = WorkspaceLayoutMode.FREEFORM.key,
                    maximizedWindowId = null,
                )
            )
        }
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        dao.upsertPrefs(
            prefs.copy(
                activeWindowId = activeGroupId ?: prefs.activeWindowId,
                maximizedWindowId = null,
            )
        )
    }

    suspend fun saveWindowPosition(key: String, position: WindowPosition) {
        dao.upsertWindowPosition(
            WindowPositionEntity(
                key = key,
                xDp = position.xDp,
                yDp = position.yDp,
                widthDp = position.widthDp,
                heightDp = position.heightDp,
            )
        )
    }

    suspend fun minimizeAllWindowsInWorkspace() {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        val allWs = dao.getWorkspacesOnce()
        val ws = allWs.firstOrNull { it.id == prefs.activeWorkspaceId } ?: allWs.firstOrNull() ?: return
        val ids = parseCsv(ws.windowIdsCsv)
        dao.updateWorkspace(
            ws.copy(
                minimizedWindowIdsCsv = ids.joinToString(","),
                maximizedWindowId = null,
            )
        )
        dao.upsertPrefs(prefs.copy(maximizedWindowId = null))
    }

    suspend fun reorderWindow(groupId: String, delta: Int) {
        // Reorder inside active workspace to retain user's exact layout per workspace
        val prefs = dao.getPrefsOnce()
        val allWs = dao.getWorkspacesOnce()
        val ws = allWs.firstOrNull { it.id == prefs?.activeWorkspaceId } ?: allWs.firstOrNull()
        if (ws != null) {
            val ids = parseCsv(ws.windowIdsCsv).toMutableList()
            val minimized = parseCsv(ws.minimizedWindowIdsCsv).toSet()
            val wsIdx = ids.indexOf(groupId)
            if (wsIdx != -1) {
                val targetWsIdx = if (groupId !in minimized && delta != 0) {
                    val step = if (delta > 0) 1 else -1
                    var candidate = wsIdx + step
                    while (candidate in ids.indices && ids[candidate] in minimized) {
                        candidate += step
                    }
                    if (candidate in ids.indices) candidate else wsIdx
                } else {
                    (wsIdx + delta).coerceIn(0, ids.lastIndex)
                }
                if (targetWsIdx != wsIdx) {
                    val movedId = ids.removeAt(wsIdx)
                    ids.add(targetWsIdx, movedId)
                    dao.updateWorkspace(ws.copy(windowIdsCsv = ids.joinToString(",")))
                }
                return
            }
        }
        // Fallback: reorder in global window library (e.g. from Window Manager)
        val groups = dao.getGroupsOnce().toMutableList()
        val idx = groups.indexOfFirst { it.id == groupId }
        if (idx == -1) return
        val targetIdx = (idx + delta).coerceIn(0, groups.lastIndex)
        if (targetIdx == idx) return
        val moved = groups.removeAt(idx)
        groups.add(targetIdx, moved)
        dao.upsertGroups(groups.mapIndexed { order, entity -> entity.copy(sortOrder = order) })
    }

    suspend fun reorderWindowGlobal(groupId: String, delta: Int) {
        val groups = dao.getGroupsOnce().toMutableList()
        val idx = groups.indexOfFirst { it.id == groupId }
        if (idx == -1) return
        val targetIdx = (idx + delta).coerceIn(0, groups.lastIndex)
        if (targetIdx == idx) return
        val moved = groups.removeAt(idx)
        groups.add(targetIdx, moved)
        dao.upsertGroups(groups.mapIndexed { order, entity -> entity.copy(sortOrder = order) })
    }

    suspend fun deleteWindow(groupId: String) {
        val groups = dao.getGroupsOnce()
        if (groups.size <= 1) return
        val fallback = groups.firstOrNull { it.id == DefaultGroupIds.PROGRAMS && it.id != groupId }
            ?: groups.first { it.id != groupId }
        dao.reassignGroupApps(groupId, fallback.id)
        dao.deleteGroupById(groupId)

        val workspaces = dao.getWorkspacesOnce()
        val updatedWs = workspaces.map { ws ->
            val ids = parseCsv(ws.windowIdsCsv).filter { it != groupId }
            val minIds = parseCsv(ws.minimizedWindowIdsCsv).filter { it != groupId && it in ids }
            val nextMax = if (ws.maximizedWindowId == groupId) null else ws.maximizedWindowId
            ws.copy(
                windowIdsCsv = (if (ids.isEmpty()) listOf(fallback.id) else ids).joinToString(","),
                minimizedWindowIdsCsv = minIds.joinToString(","),
                maximizedWindowId = nextMax,
            )
        }
        dao.upsertWorkspaces(updatedWs)

        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        dao.upsertPrefs(
            prefs.copy(
                activeWindowId = if (prefs.activeWindowId == groupId) fallback.id else prefs.activeWindowId,
                maximizedWindowId = if (prefs.maximizedWindowId == groupId) null else prefs.maximizedWindowId,
            )
        )
    }

    // Workspace CRUD — no 4-window cap, preserves exact order & minimized/maximized state!
    suspend fun createWorkspace(spec: WorkspaceSpec): String {
        val cleanTitle = spec.title.trim().ifEmpty { "Desk" }.take(18)
        val existing = dao.getWorkspacesOnce()
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val id = "ws_${UUID.randomUUID().toString().take(8)}"
        val safeIds = spec.windowIds.distinct()
        dao.upsertWorkspace(
            WorkspaceEntity(
                id = id,
                title = cleanTitle,
                displayModeKey = spec.themeOption.key,
                windowIdsCsv = safeIds.joinToString(","),
                minimizedWindowIdsCsv = "",
                maximizedWindowId = null,
                sortOrder = nextOrder,
                isPreset = false,
            )
        )
        selectWorkspace(id)
        return id
    }

    suspend fun updateWorkspace(workspaceId: String, spec: WorkspaceSpec) {
        val current = dao.getWorkspacesOnce().firstOrNull { it.id == workspaceId } ?: return
        val cleanTitle = spec.title.trim().ifEmpty { current.title }.take(18)
        val safeIds = spec.windowIds.distinct()
        if (safeIds.isEmpty()) return
        val safeSet = safeIds.toSet()
        // Keep minimized/maximized state for windows that remain in this workspace
        val keptMin = parseCsv(current.minimizedWindowIdsCsv).filter { it in safeSet }
        val keptMax = current.maximizedWindowId?.takeIf { it in safeSet }
        dao.updateWorkspace(
            current.copy(
                title = cleanTitle,
                displayModeKey = spec.themeOption.key,
                windowIdsCsv = safeIds.joinToString(","),
                minimizedWindowIdsCsv = keptMin.joinToString(","),
                maximizedWindowId = keptMax,
            )
        )
    }

    suspend fun deleteWorkspace(workspaceId: String) {
        val all = dao.getWorkspacesOnce()
        if (all.size <= 1) return
        val fallback = all.first { it.id != workspaceId }
        dao.deleteWorkspaceById(workspaceId)
        dao.deleteScrollStatesByPrefix("ws:${workspaceId}::%")
        dao.deleteWindowPositionsByPrefix("ws:${workspaceId}::%")
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        if (prefs.activeWorkspaceId == workspaceId) {
            dao.upsertPrefs(
                prefs.copy(
                    activeWorkspaceId = fallback.id,
                    maximizedWindowId = null,
                    isGrandMinimized = false,
                )
            )
        }
    }

    suspend fun selectWorkspace(workspaceId: String) {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        val targetWs = dao.getWorkspacesOnce().firstOrNull { it.id == workspaceId } ?: return
        val ids = parseCsv(targetWs.windowIdsCsv)
        val minSet = parseCsv(targetWs.minimizedWindowIdsCsv).toSet()
        val firstVisible = ids.firstOrNull { it !in minSet } ?: ids.firstOrNull()
        // Retain exact last-positioned layout: DO NOT un-minimize or wipe maximized state!
        dao.upsertPrefs(
            prefs.copy(
                activeWorkspaceId = workspaceId,
                activeWindowId = firstVisible ?: prefs.activeWindowId,
                maximizedWindowId = targetWs.maximizedWindowId,
                isGrandMinimized = false,
            )
        )
    }

    private fun parseCsv(csv: String): List<String> =
        csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    // App assignment & badge clearing
    suspend fun moveAppToGroup(componentKey: String, packageName: String, targetGroupId: String) {
        val existing = dao.getAssignmentsOnce().firstOrNull { it.componentKey == componentKey }
        dao.upsertAssignment(
            AppAssignmentEntity(
                componentKey = componentKey,
                packageName = packageName,
                groupId = targetGroupId,
                sortOrder = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                isHidden = false,
                isNewBadge = existing?.isNewBadge ?: false,
            )
        )
    }

    suspend fun removeAppFromWindow(componentKey: String, packageName: String, fallbackGroupId: String) {
        dao.upsertAssignment(
            AppAssignmentEntity(
                componentKey = componentKey,
                packageName = packageName,
                groupId = fallbackGroupId,
                sortOrder = 9999,
                isHidden = true,
                isNewBadge = false,
            )
        )
    }

    suspend fun clearNewBadge(componentKey: String) {
        dao.clearNewBadge(componentKey)
    }

    // Preferences
    suspend fun setActiveWindow(groupId: String?) {
        if (dao.getPrefsOnce() == null) {
            dao.upsertPrefs(LauncherPrefsEntity(activeWindowId = groupId, seeded = true))
        } else {
            dao.updateActiveWindowId(groupId)
        }
    }

    suspend fun setMaximizedWindow(groupId: String?) {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        val allWs = dao.getWorkspacesOnce()
        val ws = allWs.firstOrNull { it.id == prefs.activeWorkspaceId } ?: allWs.firstOrNull()
        if (ws != null) {
            if (groupId != null) {
                val minSet = parseCsv(ws.minimizedWindowIdsCsv).toMutableSet()
                minSet.remove(groupId)
                dao.updateWorkspace(
                    ws.copy(
                        minimizedWindowIdsCsv = minSet.joinToString(","),
                        maximizedWindowId = groupId,
                    )
                )
            } else {
                dao.updateWorkspaceMaximizedWindowId(ws.id, null)
            }
        }
        dao.updatePrefsMaximizedWindowId(groupId)
        if (groupId != null) {
            dao.updateActiveWindowId(groupId)
        }
    }

    suspend fun setGrandMinimized(minimized: Boolean) {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        dao.upsertPrefs(prefs.copy(isGrandMinimized = minimized))
    }

    suspend fun setShowWallpaperBehindDesk(show: Boolean) {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        dao.upsertPrefs(prefs.copy(showWallpaperBehindDesk = show))
    }

    suspend fun setDisplayMode(mode: DisplayMode) {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        dao.upsertPrefs(prefs.copy(displayModeKey = mode.key))
    }

    suspend fun setChromeStyle(style: WindowChromeStyle) {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        dao.upsertPrefs(prefs.copy(chromeStyleKey = style.key))
    }

    suspend fun setIconMode(mode: IconMode) {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        dao.upsertPrefs(prefs.copy(iconModeKey = mode.key))
    }

    suspend fun setLabelMode(mode: LabelMode) {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        dao.upsertPrefs(prefs.copy(labelModeKey = mode.key))
    }

    suspend fun setQuickSlotApp(slot: com.example.data.model.QuickSlot, componentKey: String?) {
        val prefs = dao.getPrefsOnce() ?: LauncherPrefsEntity(seeded = true)
        val updated = when (slot) {
            com.example.data.model.QuickSlot.PHONE -> prefs.copy(quickPhoneKey = componentKey)
            com.example.data.model.QuickSlot.MESSAGES -> prefs.copy(quickMessagesKey = componentKey)
            com.example.data.model.QuickSlot.CAMERA -> prefs.copy(quickCameraKey = componentKey)
        }
        dao.upsertPrefs(updated)
    }

    suspend fun saveScrollPosition(key: String, position: ScrollPosition) {
        dao.upsertScrollState(
            ScrollStateEntity(
                key = key,
                firstIndex = position.index.coerceAtLeast(0),
                firstOffset = position.offset.coerceAtLeast(0),
            )
        )
    }

    fun launchQuickSlot(slot: com.example.data.model.QuickSlot): Boolean = scanner.launchQuickSlot(slot)
    fun launchApp(app: InstalledApp): Boolean = scanner.launchApp(app)
    fun openAppInfo(packageName: String): Boolean = scanner.openAppInfo(packageName)
    fun isDefaultHome(): Boolean = scanner.isDefaultHome()
    fun buildSetDefaultHomeIntent() = scanner.buildSetDefaultHomeIntent()
}
