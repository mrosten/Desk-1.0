package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DisplayMode
import com.example.data.model.IconMode
import com.example.data.model.LabelMode
import com.example.data.model.LauncherPreferences
import com.example.data.model.WindowChromeStyle
import com.example.data.model.WindowGroupItem
import com.example.data.model.WorkspaceLayoutMode
import com.example.ui.theme.LocalDeskPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TopMenu { FILE, OPTIONS, WINDOW, HELP }

@Composable
fun RetroMenuBar(
    groups: List<WindowGroupItem>,
    activeGroup: WindowGroupItem?,
    maximizedGroupId: String?,
    prefs: LauncherPreferences,
    isDefaultHome: Boolean,
    onNewWindow: () -> Unit,
    onAddAppsToActive: () -> Unit,
    onOpenRunSearch: () -> Unit,
    onRefreshApps: () -> Unit,
    onSetDisplayMode: (DisplayMode) -> Unit,
    onSetChromeStyle: (WindowChromeStyle) -> Unit,
    onSetShowWallpaper: (Boolean) -> Unit,
    onSetIconMode: (IconMode) -> Unit,
    onSetLabelMode: (LabelMode) -> Unit,
    onSetDefaultHome: () -> Unit,
    onResetDefaults: () -> Unit,
    layoutMode: WorkspaceLayoutMode = WorkspaceLayoutMode.TILED,
    onTileAll: () -> Unit,
    onCascadeAll: () -> Unit,
    onFreeformAll: () -> Unit,
    onToggleMaximizeActive: () -> Unit,
    onMinimizeAll: () -> Unit,
    onGrandMinimize: () -> Unit,
    onManageWindows: () -> Unit,
    onManageWorkspaces: () -> Unit,
    onAiSmartSort: () -> Unit,
    onAutoSort: () -> Unit,
    onRenameActive: () -> Unit,
    onDeleteActive: () -> Unit,
    onFocusOrRestoreGroup: (String) -> Unit,
    onShowQuickGuide: () -> Unit,
    onShowAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDeskPalette.current
    var expandedMenu by remember { mutableStateOf<TopMenu?>(null) }
    var currentTime by remember { mutableStateOf(formatClock()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = formatClock()
            val millisUntilNextMinute = 60_000L - (System.currentTimeMillis() % 60_000L)
            delay(millisUntilNextMinute.coerceIn(1_000L, 60_000L))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.chromeBg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .padding(start = 4.dp, end = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                RetroLogoEmblem(color = palette.chromeText, sizeDp = 16.dp)
            }

            // File
            Box {
                MenuBarItem(
                    label = stringResource(R.string.menu_file),
                    selected = expandedMenu == TopMenu.FILE,
                    tag = "menu_file_button",
                    onClick = { expandedMenu = if (expandedMenu == TopMenu.FILE) null else TopMenu.FILE },
                )
                RetroDropdown(
                    expanded = expandedMenu == TopMenu.FILE,
                    onDismiss = { expandedMenu = null },
                ) {
                    RetroMenuEntry(stringResource(R.string.action_new_window)) {
                        expandedMenu = null
                        onNewWindow()
                    }
                    RetroMenuEntry(stringResource(R.string.action_manage_workspaces)) {
                        expandedMenu = null
                        onManageWorkspaces()
                    }
                    RetroMenuEntry(
                        text = stringResource(R.string.action_add_apps),
                        enabled = activeGroup != null && !activeGroup.isRecentSmartWindow,
                    ) {
                        expandedMenu = null
                        onAddAppsToActive()
                    }
                    RetroMenuEntry(stringResource(R.string.action_run_search)) {
                        expandedMenu = null
                        onOpenRunSearch()
                    }
                    RetroMenuDivider()
                    RetroMenuEntry(stringResource(R.string.action_ai_smart_sort)) {
                        expandedMenu = null
                        onAiSmartSort()
                    }
                    RetroMenuEntry(stringResource(R.string.action_auto_sort)) {
                        expandedMenu = null
                        onAutoSort()
                    }
                    RetroMenuEntry(stringResource(R.string.action_refresh)) {
                        expandedMenu = null
                        onRefreshApps()
                    }
                }
            }

            // Direct Windows 3.1-style Run command button right next to File
            MenuBarItem(
                label = stringResource(R.string.menu_run),
                selected = false,
                tag = "menu_run_button",
                onClick = {
                    expandedMenu = null
                    onOpenRunSearch()
                },
            )

            // Options
            Box {
                MenuBarItem(
                    label = stringResource(R.string.menu_options),
                    selected = expandedMenu == TopMenu.OPTIONS,
                    tag = "menu_options_button",
                    onClick = {
                        expandedMenu = if (expandedMenu == TopMenu.OPTIONS) null else TopMenu.OPTIONS
                    },
                )
                RetroDropdown(
                    expanded = expandedMenu == TopMenu.OPTIONS,
                    onDismiss = { expandedMenu = null },
                ) {
                    RetroMenuEntry(
                        text = stringResource(R.string.display_mono_1985),
                        checked = prefs.displayMode == DisplayMode.MONO_1985,
                    ) {
                        expandedMenu = null
                        onSetDisplayMode(DisplayMode.MONO_1985)
                    }
                    RetroMenuEntry(
                        text = stringResource(R.string.display_inverted_crt),
                        checked = prefs.displayMode == DisplayMode.INVERTED_CRT,
                    ) {
                        expandedMenu = null
                        onSetDisplayMode(DisplayMode.INVERTED_CRT)
                    }
                    RetroMenuEntry(
                        text = stringResource(R.string.display_classic_31),
                        checked = prefs.displayMode == DisplayMode.CLASSIC_31,
                    ) {
                        expandedMenu = null
                        onSetDisplayMode(DisplayMode.CLASSIC_31)
                    }
                    RetroMenuDivider()
                    RetroMenuEntry(
                        text = stringResource(R.string.style_win_10),
                        checked = prefs.chromeStyle == WindowChromeStyle.WIN_10,
                    ) {
                        expandedMenu = null
                        onSetChromeStyle(WindowChromeStyle.WIN_10)
                    }
                    RetroMenuEntry(
                        text = stringResource(R.string.style_win_31),
                        checked = prefs.chromeStyle == WindowChromeStyle.WIN_31,
                    ) {
                        expandedMenu = null
                        onSetChromeStyle(WindowChromeStyle.WIN_31)
                    }
                    RetroMenuDivider()
                    RetroMenuEntry(
                        text = stringResource(R.string.bg_retro_stipple),
                        checked = !prefs.showWallpaperBehindDesk,
                    ) {
                        expandedMenu = null
                        onSetShowWallpaper(false)
                    }
                    RetroMenuEntry(
                        text = stringResource(R.string.bg_system_wallpaper),
                        checked = prefs.showWallpaperBehindDesk,
                    ) {
                        expandedMenu = null
                        onSetShowWallpaper(true)
                    }
                    RetroMenuDivider()
                    RetroMenuEntry(
                        text = stringResource(R.string.icons_mono_dither),
                        checked = prefs.iconMode == IconMode.MONO_DITHER,
                    ) {
                        expandedMenu = null
                        onSetIconMode(IconMode.MONO_DITHER)
                    }
                    RetroMenuEntry(
                        text = stringResource(R.string.icons_full_color),
                        checked = prefs.iconMode == IconMode.FULL_COLOR,
                    ) {
                        expandedMenu = null
                        onSetIconMode(IconMode.FULL_COLOR)
                    }
                    RetroMenuDivider()
                    RetroMenuEntry(
                        text = stringResource(R.string.labels_full),
                        checked = prefs.labelMode == LabelMode.FULL,
                    ) {
                        expandedMenu = null
                        onSetLabelMode(LabelMode.FULL)
                    }
                    RetroMenuEntry(
                        text = stringResource(R.string.labels_compact),
                        checked = prefs.labelMode == LabelMode.COMPACT,
                    ) {
                        expandedMenu = null
                        onSetLabelMode(LabelMode.COMPACT)
                    }
                    RetroMenuDivider()
                    RetroMenuEntry(
                        text = if (isDefaultHome) "Default Home (Active)" else stringResource(R.string.action_set_home),
                        checked = isDefaultHome,
                    ) {
                        expandedMenu = null
                        onSetDefaultHome()
                    }
                    RetroMenuEntry(stringResource(R.string.action_reset_defaults)) {
                        expandedMenu = null
                        onResetDefaults()
                    }
                }
            }

            // Window
            Box {
                MenuBarItem(
                    label = stringResource(R.string.menu_window),
                    selected = expandedMenu == TopMenu.WINDOW,
                    tag = "menu_window_button",
                    onClick = {
                        expandedMenu = if (expandedMenu == TopMenu.WINDOW) null else TopMenu.WINDOW
                    },
                )
                RetroDropdown(
                    expanded = expandedMenu == TopMenu.WINDOW,
                    onDismiss = { expandedMenu = null },
                ) {
                    RetroMenuEntry(stringResource(R.string.action_grand_minimize)) {
                        expandedMenu = null
                        onGrandMinimize()
                    }
                    RetroMenuDivider()
                    RetroMenuEntry(stringResource(R.string.action_manage_workspaces)) {
                        expandedMenu = null
                        onManageWorkspaces()
                    }
                    RetroMenuEntry(stringResource(R.string.action_manage_windows)) {
                        expandedMenu = null
                        onManageWindows()
                    }
                    RetroMenuEntry(
                        text = stringResource(R.string.action_tile_all),
                        checked = layoutMode == WorkspaceLayoutMode.TILED,
                    ) {
                        expandedMenu = null
                        onTileAll()
                    }
                    RetroMenuEntry(
                        text = stringResource(R.string.action_cascade_all),
                        checked = layoutMode == WorkspaceLayoutMode.CASCADE,
                    ) {
                        expandedMenu = null
                        onCascadeAll()
                    }
                    RetroMenuEntry(
                        text = stringResource(R.string.action_freeform_layout),
                        checked = layoutMode == WorkspaceLayoutMode.FREEFORM,
                    ) {
                        expandedMenu = null
                        onFreeformAll()
                    }
                    RetroMenuEntry(
                        text = if (maximizedGroupId != null && maximizedGroupId == activeGroup?.id) {
                            stringResource(R.string.action_restore)
                        } else {
                            stringResource(R.string.action_maximize)
                        },
                        enabled = activeGroup != null,
                    ) {
                        expandedMenu = null
                        onToggleMaximizeActive()
                    }
                    RetroMenuEntry(stringResource(R.string.action_minimize_all)) {
                        expandedMenu = null
                        onMinimizeAll()
                    }
                    RetroMenuEntry(
                        text = stringResource(R.string.action_rename_window),
                        enabled = activeGroup != null,
                    ) {
                        expandedMenu = null
                        onRenameActive()
                    }
                    RetroMenuEntry(
                        text = stringResource(R.string.action_delete_window),
                        enabled = activeGroup != null && groups.size > 1,
                    ) {
                        expandedMenu = null
                        onDeleteActive()
                    }
                    if (groups.isNotEmpty()) {
                        RetroMenuDivider()
                        groups.forEachIndexed { idx, group ->
                            val stateMark = if (group.isMinimized) " (min)" else ""
                            RetroMenuEntry(
                                text = "${idx + 1}. ${group.title}$stateMark",
                                checked = activeGroup?.id == group.id && !group.isMinimized,
                            ) {
                                expandedMenu = null
                                onFocusOrRestoreGroup(group.id)
                            }
                        }
                    }
                }
            }

            // Help
            Box {
                MenuBarItem(
                    label = stringResource(R.string.menu_help),
                    selected = expandedMenu == TopMenu.HELP,
                    tag = "menu_help_button",
                    onClick = { expandedMenu = if (expandedMenu == TopMenu.HELP) null else TopMenu.HELP },
                )
                RetroDropdown(
                    expanded = expandedMenu == TopMenu.HELP,
                    onDismiss = { expandedMenu = null },
                ) {
                    RetroMenuEntry(stringResource(R.string.action_quick_guide)) {
                        expandedMenu = null
                        onShowQuickGuide()
                    }
                    RetroMenuEntry(stringResource(R.string.action_about)) {
                        expandedMenu = null
                        onShowAbout()
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = currentTime,
                style = MaterialTheme.typography.titleSmall,
                color = palette.chromeText,
                maxLines = 1,
            )

            // Grand Minimize button: collapses entire shell to reveal Android's wallpaper!
            val gmCd = stringResource(R.string.cd_grand_minimize)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(role = Role.Button, onClick = onGrandMinimize)
                    .semantics { contentDescription = gmCd }
                    .testTag("grand_minimize_button"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(palette.buttonBg)
                        .border(1.5.dp, palette.border),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(12.dp)) {
                        val w = size.width
                        val h = size.height
                        val tri = Path().apply {
                            moveTo(0f, h * 0.15f)
                            lineTo(w, h * 0.15f)
                            lineTo(w / 2f, h * 0.65f)
                            close()
                        }
                        drawPath(tri, palette.buttonText)
                        drawLine(
                            color = palette.buttonText,
                            start = androidx.compose.ui.geometry.Offset(0f, h * 0.88f),
                            end = androidx.compose.ui.geometry.Offset(w, h * 0.88f),
                            strokeWidth = 2.dp.toPx(),
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 2.dp, color = palette.border)
    }
}

@Composable
private fun MenuBarItem(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val palette = LocalDeskPalette.current
    val bg = if (selected) palette.selectionBg else palette.chromeBg
    val fg = if (selected) palette.selectionText else palette.chromeText

    Box(
        modifier = Modifier
            .height(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .background(bg)
            .padding(horizontal = 4.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun RetroDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalDeskPalette.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(min = 215.dp, max = 285.dp)
            .background(palette.menuBg)
            .border(2.dp, palette.border),
        containerColor = palette.menuBg,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.background(palette.menuBg)) {
            content()
        }
    }
}

@Composable
fun RetroMenuEntry(
    text: String,
    enabled: Boolean = true,
    checked: Boolean? = null,
    onClick: () -> Unit,
) {
    val palette = LocalDeskPalette.current
    val fg = if (enabled) palette.menuText else palette.menuText.copy(alpha = 0.4f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (checked != null) {
            Text(
                text = if (checked) "■" else "□",
                style = MaterialTheme.typography.labelLarge,
                color = fg,
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RetroMenuDivider() {
    val palette = LocalDeskPalette.current
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 8.dp),
        thickness = 1.dp,
        color = palette.border,
    )
}

private fun formatClock(): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}
