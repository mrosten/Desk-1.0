package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.QuickSlot
import com.example.data.model.WindowGroupItem
import com.example.data.model.WorkspaceItem
import com.example.ui.theme.LocalDeskPalette

/**
 * Slim single-row 48dp bottom dock:
 *   [DESK ▾]  |  [Q  SEARCH]  |  [☎] [✉] [◉]
 * Swiping UP on the dock opens Run / Search for all apps.
 * Minimized window chips appear in a slim strip above only when a window is minimized.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BottomIconTray(
    workspaces: List<WorkspaceItem>,
    activeWorkspaceId: String?,
    minimizedGroups: List<WindowGroupItem>,
    onSelectWorkspace: (String) -> Unit,
    onNewWorkspace: () -> Unit,
    onManageWorkspaces: () -> Unit,
    onGrandMinimize: () -> Unit,
    onRestoreWindow: (String) -> Unit,
    onRunClick: () -> Unit,
    onRunLongClick: () -> Unit = {},
    onQuickSlotClick: (QuickSlot) -> Unit,
    onQuickSlotLongClick: (QuickSlot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDeskPalette.current
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 28.dp.toPx() }
    val currentOnRunClick by rememberUpdatedState(onRunClick)
    var showWorkspaceMenu by remember { mutableStateOf(false) }

    val activeWorkspace = workspaces.firstOrNull { it.id == activeWorkspaceId } ?: workspaces.firstOrNull()
    val activeLabel = (activeWorkspace?.title ?: "DESK").uppercase()

    var accumulatedUpPx by remember { mutableFloatStateOf(0f) }
    var triggeredSwipe by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.chromeBg)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = {
                        accumulatedUpPx = 0f
                        triggeredSwipe = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (!triggeredSwipe) {
                            accumulatedUpPx -= dragAmount
                            if (accumulatedUpPx >= swipeThresholdPx) {
                                triggeredSwipe = true
                                currentOnRunClick()
                            }
                        }
                    },
                    onDragEnd = {
                        accumulatedUpPx = 0f
                        triggeredSwipe = false
                    },
                    onDragCancel = {
                        accumulatedUpPx = 0f
                        triggeredSwipe = false
                    },
                )
            },
    ) {
        HorizontalDivider(thickness = 2.dp, color = palette.border)

        if (minimizedGroups.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.label_minimized_tray),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.chromeText,
                    modifier = Modifier.padding(end = 2.dp),
                )
                minimizedGroups.forEach { group ->
                    val cd = stringResource(R.string.cd_restore_minimized, group.title)
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                            .background(palette.windowBg)
                            .retroFrame(
                                borderColor = palette.border,
                                lightBevel = palette.bevelLight,
                                darkBevel = palette.bevelDark,
                                useBevel3D = palette.useBevel3D,
                                strokeWidth = 1.5.dp,
                            )
                            .clickable(role = Role.Button, onClick = { onRestoreWindow(group.id) })
                            .semantics { contentDescription = cd }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("minimized_chip_${group.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        RetroPixelSymbol(
                            symbol = group.symbol,
                            color = palette.windowText,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = group.title.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.windowText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.border)
        }

        // Single slim bottom row: [DESK ▾] | [Q SEARCH] | [☎][✉][◉]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(start = 6.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Compact workspace dropdown selector (long-press opens Wallpaper view)
            Box {
                val wsCd = "Switch workspace, current is $activeLabel"
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .combinedClickable(
                            role = Role.DropdownList,
                            onClick = { showWorkspaceMenu = true },
                            onLongClick = onGrandMinimize,
                        )
                        .semantics { contentDescription = wsCd }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .testTag("workspace_dropdown_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(min = 72.dp, max = 106.dp)
                            .background(palette.windowBg)
                            .retroFrame(
                                borderColor = palette.border,
                                lightBevel = palette.bevelLight,
                                darkBevel = palette.bevelDark,
                                useBevel3D = palette.useBevel3D,
                                strokeWidth = 1.5.dp,
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = activeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.windowText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            text = "▴",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.windowText,
                            maxLines = 1,
                        )
                    }
                }

                DropdownMenu(
                    expanded = showWorkspaceMenu,
                    onDismissRequest = { showWorkspaceMenu = false },
                    modifier = Modifier
                        .widthIn(min = 210.dp, max = 270.dp)
                        .background(palette.menuBg)
                        .border(2.dp, palette.border),
                    containerColor = palette.menuBg,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                ) {
                    Column(modifier = Modifier.background(palette.menuBg)) {
                        workspaces.forEachIndexed { idx, ws ->
                            val isActive = ws.id == activeWorkspaceId
                            RetroMenuEntry(
                                text = "${idx + 1}. ${ws.title}",
                                checked = isActive,
                                onClick = {
                                    showWorkspaceMenu = false
                                    onSelectWorkspace(ws.id)
                                },
                            )
                        }
                        RetroMenuDivider()
                        RetroMenuEntry(
                            text = "+ New Workspace...",
                            onClick = {
                                showWorkspaceMenu = false
                                onNewWorkspace()
                            },
                        )
                        RetroMenuEntry(
                            text = stringResource(R.string.action_manage_workspaces),
                            onClick = {
                                showWorkspaceMenu = false
                                onManageWorkspaces()
                            },
                        )
                        RetroMenuEntry(
                            text = stringResource(R.string.action_grand_minimize),
                            onClick = {
                                showWorkspaceMenu = false
                                onGrandMinimize()
                            },
                        )
                    }
                }
            }

            // Larger, prominent centered Search / Run button (tap = search, swipe up = search, long-press = last run app)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .combinedClickable(
                        role = Role.Button,
                        onClick = onRunClick,
                        onLongClick = onRunLongClick,
                    )
                    .semantics { contentDescription = "Search and run apps. Swipe up to search, or long-press to reopen last app." }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("quick_run_search"),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .background(palette.activeTitleBg)
                        .retroFrame(
                            borderColor = palette.border,
                            lightBevel = palette.bevelLight,
                            darkBevel = palette.bevelDark,
                            useBevel3D = false,
                            strokeWidth = 2.dp,
                        )
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RetroMagnifierGlyph(
                        color = palette.activeTitleText,
                        sizeDp = 16.dp,
                    )
                    Text(
                        text = " SEARCH",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.activeTitleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Crisp vertical divider separating Search from pinned Phone dock
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(30.dp)
                    .background(palette.border),
            )

            QuickPhoneDock(
                onSlotClick = onQuickSlotClick,
                onSlotLongClick = onQuickSlotLongClick,
            )
        }
    }
}
