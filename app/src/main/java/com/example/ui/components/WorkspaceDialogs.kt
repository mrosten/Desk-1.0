package com.example.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.WindowGroupItem
import com.example.data.model.WorkspaceItem
import com.example.data.model.WorkspaceSpec
import com.example.data.model.WorkspaceThemeOption
import com.example.ui.theme.LocalDeskPalette

@Composable
private fun WorkspaceDialogShell(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalDeskPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        RetroDropShadowBox(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shadowOffset = 5.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(palette.activeTitleBg)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.activeTitleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                HorizontalDivider(thickness = 2.dp, color = palette.border)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.menuBg)
                        .padding(14.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun WorkspaceManagerDialog(
    workspaces: List<WorkspaceItem>,
    activeWorkspaceId: String?,
    allGroups: List<WindowGroupItem>,
    onDismiss: () -> Unit,
    onSelectWorkspace: (String) -> Unit,
    onNewWorkspace: () -> Unit,
    onEditWorkspace: (WorkspaceItem) -> Unit,
    onDeleteWorkspace: (WorkspaceItem) -> Unit,
    onAiSmartSort: () -> Unit,
    onAutoSort: () -> Unit,
) {
    val palette = LocalDeskPalette.current
    val groupTitles = remember(allGroups) { allGroups.associate { it.id to it.title } }

    WorkspaceDialogShell(
        title = stringResource(R.string.dialog_workspace_manager_title),
        onDismiss = onDismiss,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 330.dp)
                .background(palette.windowBg)
                .border(1.5.dp, palette.border),
        ) {
            items(workspaces, key = { it.id }) { ws ->
                val isActive = ws.id == activeWorkspaceId
                val names = ws.windowIds.mapNotNull { groupTitles[it] }.joinToString(" · ")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isActive) palette.selectionBg.copy(alpha = 0.12f) else palette.windowBg)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = (if (isActive) "▶ " else "") + ws.title.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.windowText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${ws.windowIds.size} WIN · ${ws.themeOption.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.windowText.copy(alpha = 0.7f),
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = names.ifEmpty { "No windows" },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.windowText.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WsMiniBtn(label = if (isActive) "ACTIVE" else "OPEN", enabled = !isActive) {
                            onDismiss()
                            onSelectWorkspace(ws.id)
                        }
                        WsMiniBtn(label = "EDIT", enabled = true) {
                            onEditWorkspace(ws)
                        }
                        if (workspaces.size > 1) {
                            WsMiniBtn(label = "DEL", enabled = true) {
                                onDeleteWorkspace(ws)
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = palette.border.copy(alpha = 0.35f))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RetroButton(
                    text = "AI SORT",
                    compactVisual = true,
                    onClick = {
                        onDismiss()
                        onAiSmartSort()
                    },
                    modifier = Modifier.testTag("ws_ai_sort_button"),
                )
                RetroButton(
                    text = "AUTO",
                    compactVisual = true,
                    onClick = {
                        onDismiss()
                        onAutoSort()
                    },
                    modifier = Modifier.testTag("ws_auto_sort_button"),
                )
            }
            Row {
                RetroButton(
                    text = "+ NEW",
                    primary = true,
                    compactVisual = true,
                    onClick = {
                        onDismiss()
                        onNewWorkspace()
                    },
                    modifier = Modifier.testTag("ws_new_button"),
                )
                Spacer(modifier = Modifier.width(6.dp))
                RetroButton(
                    text = stringResource(R.string.btn_ok),
                    compactVisual = true,
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
fun CreateOrEditWorkspaceDialog(
    isEdit: Boolean,
    initialSpec: WorkspaceSpec,
    allGroups: List<WindowGroupItem>,
    onDismiss: () -> Unit,
    onConfirm: (WorkspaceSpec) -> Unit,
) {
    val palette = LocalDeskPalette.current
    var title by remember { mutableStateOf(initialSpec.title) }
    var themeOption by remember { mutableStateOf(initialSpec.themeOption) }
    var selectedIds by remember { mutableStateOf(initialSpec.windowIds.distinct()) }

    WorkspaceDialogShell(
        title = if (isEdit) {
            stringResource(R.string.dialog_edit_workspace_title)
        } else {
            stringResource(R.string.dialog_new_workspace_title)
        },
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.field_workspace_title),
                style = MaterialTheme.typography.labelMedium,
                color = palette.menuText,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.windowBg)
                    .border(2.dp, palette.border)
                    .padding(horizontal = 10.dp, vertical = 12.dp),
            ) {
                if (title.isEmpty()) {
                    Text(
                        text = "e.g. Weekend, Study, Travel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.windowText.copy(alpha = 0.45f),
                    )
                }
                BasicTextField(
                    value = title,
                    onValueChange = { if (it.length <= 18) title = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.windowText),
                    cursorBrush = SolidColor(palette.windowText),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workspace_title_input"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.field_workspace_mood),
                style = MaterialTheme.typography.labelMedium,
                color = palette.menuText,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WorkspaceThemeOption.entries.forEach { opt ->
                    val isSelected = opt == themeOption
                    val bg = if (isSelected) palette.selectionBg else palette.windowBg
                    val fg = if (isSelected) palette.selectionText else palette.windowText
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .background(bg)
                            .border(if (isSelected) 2.dp else 1.5.dp, palette.border)
                            .clickable(role = Role.Button) { themeOption = opt },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = opt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = fg,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.field_pick_windows),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.menuText,
                )
                Text(
                    text = "${selectedIds.size} SELECTED",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.menuText,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))

            // Quick Select All / Clear helpers
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WsMiniBtn(label = "ALL", enabled = selectedIds.size < allGroups.size) {
                    selectedIds = allGroups.map { it.id }
                }
                WsMiniBtn(label = "NONE", enabled = selectedIds.isNotEmpty()) {
                    selectedIds = emptyList()
                }
            }
            Spacer(modifier = Modifier.height(4.dp))

            // Selected windows first (in exact order) with ↑ ↓ reorder buttons, then unselected windows
            val byId = remember(allGroups) { allGroups.associateBy { it.id } }
            val orderedSelected = selectedIds.mapNotNull { byId[it] }
            val unselected = allGroups.filter { it.id !in selectedIds }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.windowBg)
                    .border(1.5.dp, palette.border),
            ) {
                orderedSelected.forEachIndexed { slotIdx, group ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(palette.selectionBg.copy(alpha = 0.14f))
                            .clickable(role = Role.Checkbox) {
                                selectedIds = selectedIds - group.id
                            }
                            .padding(start = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "[${slotIdx + 1}]",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.windowText,
                        )
                        RetroPixelSymbol(symbol = group.symbol, color = palette.windowText)
                        Text(
                            text = group.title.uppercase(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.windowText,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        WsMiniBtn(label = "↑", enabled = slotIdx > 0) {
                            val list = selectedIds.toMutableList()
                            val item = list.removeAt(slotIdx)
                            list.add(slotIdx - 1, item)
                            selectedIds = list
                        }
                        WsMiniBtn(label = "↓", enabled = slotIdx < orderedSelected.lastIndex) {
                            val list = selectedIds.toMutableList()
                            val item = list.removeAt(slotIdx)
                            list.add(slotIdx + 1, item)
                            selectedIds = list
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = palette.border.copy(alpha = 0.25f))
                }

                unselected.forEach { group ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(palette.windowBg)
                            .clickable(role = Role.Checkbox) {
                                selectedIds = selectedIds + group.id
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "[ ]",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.windowText,
                        )
                        RetroPixelSymbol(symbol = group.symbol, color = palette.windowText)
                        Text(
                            text = group.title.uppercase(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.windowText,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${group.apps.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.windowText.copy(alpha = 0.65f),
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = palette.border.copy(alpha = 0.2f))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            RetroButton(text = stringResource(R.string.btn_cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            RetroButton(
                text = stringResource(R.string.btn_ok),
                primary = true,
                enabled = title.trim().isNotEmpty() && selectedIds.isNotEmpty(),
                onClick = {
                    onConfirm(
                        WorkspaceSpec(
                            title = title.trim(),
                            themeOption = themeOption,
                            windowIds = selectedIds,
                        )
                    )
                },
                modifier = Modifier.testTag("confirm_workspace_button"),
            )
        }
    }
}

@Composable
private fun WsMiniBtn(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalDeskPalette.current
    Box(
        modifier = Modifier
            .height(48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .background(palette.chromeBg)
                .border(
                    1.5.dp,
                    if (enabled) palette.border else palette.border.copy(alpha = 0.3f),
                )
                .padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) palette.chromeText else palette.chromeText.copy(alpha = 0.4f),
            )
        }
    }
}
