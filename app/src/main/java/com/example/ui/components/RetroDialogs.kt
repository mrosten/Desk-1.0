package com.example.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.DefaultGroupIds
import com.example.data.model.IconMode
import com.example.data.model.InstalledApp
import com.example.data.model.WindowBorderStyle
import com.example.data.model.WindowCustomization
import com.example.data.model.WindowDensity
import com.example.data.model.WindowGroupItem
import com.example.data.model.WindowSymbol
import com.example.data.model.WindowTitleStyle
import com.example.ui.theme.LocalDeskPalette

private val DialogInvertFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
)

@Composable
private fun RetroModalShell(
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
                .padding(horizontal = 16.dp)
                .widthIn(max = 480.dp),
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
private fun RetroTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    focusRequester: FocusRequester? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val palette = LocalDeskPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.windowBg)
            .border(2.dp, palette.border)
            .padding(horizontal = 10.dp, vertical = 12.dp),
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.windowText.copy(alpha = 0.45f),
            )
        }
        val fieldModifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .testTag(testTag)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.windowText),
            cursorBrush = SolidColor(palette.windowText),
            modifier = fieldModifier,
        )
    }
}

@Composable
private fun <T> RetroOptionRow(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    val palette = LocalDeskPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { opt ->
            val isSelected = opt == selected
            val bg = if (isSelected) palette.selectionBg else palette.windowBg
            val fg = if (isSelected) palette.selectionText else palette.windowText
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(bg)
                    .border(if (isSelected) 2.dp else 1.5.dp, palette.border)
                    .clickable(role = Role.Button) { onSelect(opt) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = labelOf(opt),
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun CreateOrCustomizeWindowDialog(
    isEdit: Boolean,
    initialSpec: WindowCustomization,
    onDismiss: () -> Unit,
    onConfirm: (WindowCustomization) -> Unit,
) {
    val palette = LocalDeskPalette.current
    var title by remember { mutableStateOf(initialSpec.title) }
    var symbol by remember { mutableStateOf(initialSpec.symbol) }
    var titleStyle by remember { mutableStateOf(initialSpec.titleStyle) }
    var density by remember { mutableStateOf(initialSpec.density) }
    var borderStyle by remember { mutableStateOf(initialSpec.borderStyle) }

    RetroModalShell(
        title = if (isEdit) {
            stringResource(R.string.dialog_rename_window_title)
        } else {
            stringResource(R.string.dialog_new_window_title)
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
                text = stringResource(R.string.field_window_title),
                style = MaterialTheme.typography.labelMedium,
                color = palette.menuText,
            )
            Spacer(modifier = Modifier.height(6.dp))
            RetroTextInput(
                value = title,
                onValueChange = { if (it.length <= 24) title = it },
                placeholder = "e.g. Media, Social, Work",
                testTag = "window_title_input",
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.field_pick_symbol),
                style = MaterialTheme.typography.labelMedium,
                color = palette.menuText,
            )
            Spacer(modifier = Modifier.height(6.dp))
            val rows = WindowSymbol.entries.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowItems.forEach { item ->
                            val selected = item == symbol
                            val bg = if (selected) palette.selectionBg else palette.windowBg
                            val fg = if (selected) palette.selectionText else palette.windowText
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .background(bg)
                                    .border(if (selected) 2.dp else 1.5.dp, palette.border)
                                    .clickable(role = Role.Button) { symbol = item },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                RetroPixelSymbol(symbol = item, color = fg, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.field_title_style),
                style = MaterialTheme.typography.labelMedium,
                color = palette.menuText,
            )
            Spacer(modifier = Modifier.height(6.dp))
            RetroOptionRow(
                options = WindowTitleStyle.entries,
                selected = titleStyle,
                labelOf = { it.label },
                onSelect = { titleStyle = it },
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.field_icon_density),
                style = MaterialTheme.typography.labelMedium,
                color = palette.menuText,
            )
            Spacer(modifier = Modifier.height(6.dp))
            RetroOptionRow(
                options = WindowDensity.entries,
                selected = density,
                labelOf = { it.label },
                onSelect = { density = it },
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.field_border_style),
                style = MaterialTheme.typography.labelMedium,
                color = palette.menuText,
            )
            Spacer(modifier = Modifier.height(6.dp))
            RetroOptionRow(
                options = WindowBorderStyle.entries,
                selected = borderStyle,
                labelOf = { it.label },
                onSelect = { borderStyle = it },
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            RetroButton(
                text = stringResource(R.string.btn_cancel),
                onClick = onDismiss,
            )
            Spacer(modifier = Modifier.width(8.dp))
            RetroButton(
                text = stringResource(R.string.btn_ok),
                primary = true,
                enabled = title.trim().isNotEmpty(),
                onClick = {
                    onConfirm(
                        WindowCustomization(
                            title = title.trim(),
                            symbol = symbol,
                            titleStyle = titleStyle,
                            density = density,
                            borderStyle = borderStyle,
                        )
                    )
                },
                modifier = Modifier.testTag("confirm_window_button"),
            )
        }
    }
}

@Composable
fun WindowManagerDialog(
    groups: List<WindowGroupItem>,
    onDismiss: () -> Unit,
    onNewWindow: () -> Unit,
    onCustomizeWindow: (WindowGroupItem) -> Unit,
    onAddApps: (WindowGroupItem) -> Unit,
    onToggleMinimize: (WindowGroupItem) -> Unit,
    onMoveEarlier: (String) -> Unit,
    onMoveLater: (String) -> Unit,
    onDelete: (WindowGroupItem) -> Unit,
) {
    val palette = LocalDeskPalette.current
    RetroModalShell(
        title = stringResource(R.string.dialog_window_manager_title),
        onDismiss = onDismiss,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 360.dp)
                .background(palette.windowBg)
                .border(1.5.dp, palette.border),
        ) {
            itemsIndexed(groups, key = { _, g -> g.id }) { idx, group ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RetroPixelSymbol(
                            symbol = group.symbol,
                            color = palette.windowText,
                            modifier = Modifier.size(16.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = group.title.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.windowText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${group.apps.size} APPS · ${group.titleStyle.label} · ${group.density.label} · ${group.borderStyle.label}" +
                                    if (group.isMinimized) " · MIN" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.windowText.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ManagerMiniButton(
                            label = "EDIT",
                            enabled = true,
                            onClick = { onCustomizeWindow(group) },
                        )
                        ManagerMiniButton(
                            label = "APPS",
                            enabled = true,
                            onClick = { onAddApps(group) },
                        )
                        ManagerMiniButton(
                            label = if (group.isMinimized) "SHOW" else "MIN",
                            enabled = true,
                            onClick = { onToggleMinimize(group) },
                        )
                        ManagerMiniButton(
                            label = "↑",
                            enabled = idx > 0,
                            onClick = { onMoveEarlier(group.id) },
                        )
                        ManagerMiniButton(
                            label = "↓",
                            enabled = idx < groups.lastIndex,
                            onClick = { onMoveLater(group.id) },
                        )
                        if (groups.size > 1) {
                            ManagerMiniButton(
                                label = "DEL",
                                enabled = true,
                                onClick = { onDelete(group) },
                            )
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
        ) {
            RetroButton(
                text = "+ NEW WINDOW",
                primary = true,
                onClick = {
                    onDismiss()
                    onNewWindow()
                },
            )
            RetroButton(
                text = stringResource(R.string.btn_ok),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun ManagerMiniButton(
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
                .padding(horizontal = 7.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) palette.chromeText else palette.chromeText.copy(alpha = 0.35f),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun RunSearchDialog(
    allApps: List<InstalledApp>,
    appGroupLookup: Map<String, String>,
    groups: List<WindowGroupItem>,
    iconMode: IconMode,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onMoveApp: (InstalledApp) -> Unit,
) {
    val palette = LocalDeskPalette.current
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val groupNames = remember(groups) { groups.associate { it.id to it.title } }
    val filtered = remember(query, allApps) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allApps
        else allApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    LaunchedEffect(Unit) {
        delay(120L)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    RetroModalShell(
        title = stringResource(R.string.dialog_run_title),
        onDismiss = onDismiss,
    ) {
        RetroTextInput(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.field_search_command),
            testTag = "run_search_input",
            focusRequester = focusRequester,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    val topMatch = filtered.firstOrNull()
                    if (topMatch != null) {
                        keyboardController?.hide()
                        onDismiss()
                        onLaunchApp(topMatch)
                    }
                }
            ),
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 320.dp)
                .background(palette.windowBg)
                .border(1.5.dp, palette.border),
        ) {
            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No matching programs found.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.windowText.copy(alpha = 0.7f),
                        )
                    }
                }
            } else {
                items(filtered, key = { it.componentKey }) { app ->
                    val currentGroupTitle = appGroupLookup[app.componentKey]?.let { groupNames[it] } ?: "Hidden"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable(role = Role.Button) {
                                onDismiss()
                                onLaunchApp(app)
                            }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            bitmap = if (iconMode == IconMode.MONO_DITHER) app.monoIcon else app.colorIcon,
                            contentDescription = app.label,
                            filterQuality = if (iconMode == IconMode.MONO_DITHER) FilterQuality.None else FilterQuality.Medium,
                            colorFilter = if (iconMode == IconMode.MONO_DITHER && palette.invertMonoIcons) {
                                DialogInvertFilter
                            } else {
                                null
                            },
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.windowText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentGroupTitle.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.windowText.copy(alpha = 0.65f),
                                maxLines = 1,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clickable(role = Role.Button) { onMoveApp(app) }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "[MOVE]",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.windowText,
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = palette.border.copy(alpha = 0.2f))
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            RetroButton(
                text = stringResource(R.string.btn_cancel),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
fun AddAppsDialog(
    targetGroup: WindowGroupItem,
    allApps: List<InstalledApp>,
    appGroupLookup: Map<String, String>,
    groups: List<WindowGroupItem>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit,
) {
    val palette = LocalDeskPalette.current
    val initialSelected = remember(targetGroup.id, targetGroup.apps) {
        targetGroup.apps.map { it.componentKey }.toSet()
    }
    var selected by remember(targetGroup.id) { mutableStateOf(initialSelected) }
    var filter by remember { mutableStateOf("") }
    var showUnsortedOnly by remember { mutableStateOf(false) }
    val groupNames = remember(groups) { groups.associate { it.id to it.title } }
    val unsortedCount = remember(allApps, appGroupLookup, selected) {
        allApps.count { app ->
            val gid = appGroupLookup[app.componentKey]
            app.componentKey in selected || gid == null || gid == DefaultGroupIds.PROGRAMS
        }
    }
    val visibleApps = remember(allApps, filter, showUnsortedOnly, appGroupLookup, selected) {
        val q = filter.trim().lowercase()
        allApps.filter { app ->
            val matchesQuery = q.isEmpty() || app.label.lowercase().contains(q)
            val matchesScope = if (showUnsortedOnly) {
                val gid = appGroupLookup[app.componentKey]
                app.componentKey in selected || gid == null || gid == DefaultGroupIds.PROGRAMS
            } else {
                true
            }
            matchesQuery && matchesScope
        }
    }

    RetroModalShell(
        title = stringResource(R.string.dialog_add_apps_title, targetGroup.title),
        onDismiss = onDismiss,
    ) {
        RetroTextInput(
            value = filter,
            onValueChange = { filter = it },
            placeholder = "Filter apps...",
            testTag = "add_apps_filter_input",
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                false to "ALL (${allApps.size})",
                true to "UNSORTED ($unsortedCount)",
            ).forEach { (isUnsorted, label) ->
                val active = showUnsortedOnly == isUnsorted
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .background(if (active) palette.selectionBg else palette.windowBg)
                        .border(if (active) 2.dp else 1.5.dp, palette.border)
                        .clickable(role = Role.Tab) { showUnsortedOnly = isUnsorted }
                        .testTag(if (isUnsorted) "filter_unsorted_apps" else "filter_all_apps"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) palette.selectionText else palette.windowText,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 140.dp, max = 320.dp)
                .background(palette.windowBg)
                .border(1.5.dp, palette.border),
        ) {
            items(visibleApps, key = { it.componentKey }) { app ->
                val isChecked = app.componentKey in selected
                val existingGroup = appGroupLookup[app.componentKey]?.let { groupNames[it] } ?: "Hidden"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(if (isChecked) palette.selectionBg.copy(alpha = 0.12f) else palette.windowBg)
                        .clickable(role = Role.Checkbox) {
                            selected = if (isChecked) {
                                selected - app.componentKey
                            } else {
                                selected + app.componentKey
                            }
                        }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (isChecked) "[X]" else "[ ]",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.windowText,
                    )
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.windowText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = existingGroup.take(8).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.windowText.copy(alpha = 0.6f),
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = palette.border.copy(alpha = 0.2f))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${selected.size} SELECTED",
                style = MaterialTheme.typography.labelSmall,
                color = palette.menuText,
            )
            Row {
                RetroButton(
                    text = stringResource(R.string.btn_cancel),
                    onClick = onDismiss,
                )
                Spacer(modifier = Modifier.width(8.dp))
                RetroButton(
                    text = stringResource(R.string.btn_ok),
                    primary = true,
                    onClick = { onSave(selected) },
                    modifier = Modifier.testTag("save_add_apps_button"),
                )
            }
        }
    }
}

@Composable
fun AppContextDialog(
    app: InstalledApp,
    currentGroupTitle: String?,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onMove: () -> Unit,
    onAppInfo: () -> Unit,
    onRemove: () -> Unit,
) {
    val palette = LocalDeskPalette.current
    RetroModalShell(
        title = app.label,
        onDismiss = onDismiss,
    ) {
        if (currentGroupTitle != null) {
            Text(
                text = "GROUP: ${currentGroupTitle.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.menuText.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            RetroButton(
                text = stringResource(R.string.btn_open),
                primary = true,
                onClick = {
                    onDismiss()
                    onOpen()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            RetroButton(
                text = stringResource(R.string.btn_move) + " TO WINDOW...",
                onClick = {
                    onDismiss()
                    onMove()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            RetroButton(
                text = stringResource(R.string.btn_info),
                onClick = {
                    onDismiss()
                    onAppInfo()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            RetroButton(
                text = "HIDE FROM DESKTOP",
                onClick = {
                    onDismiss()
                    onRemove()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun MoveAppDialog(
    app: InstalledApp,
    groups: List<WindowGroupItem>,
    currentGroupId: String?,
    onDismiss: () -> Unit,
    onSelectGroup: (String) -> Unit,
) {
    val palette = LocalDeskPalette.current
    RetroModalShell(
        title = stringResource(R.string.dialog_move_app_title, app.label),
        onDismiss = onDismiss,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp)
                .background(palette.windowBg)
                .border(1.5.dp, palette.border),
        ) {
            items(groups, key = { it.id }) { group ->
                val isCurrent = group.id == currentGroupId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .background(if (isCurrent) palette.selectionBg else palette.windowBg)
                        .clickable(role = Role.Button) {
                            onDismiss()
                            onSelectGroup(group.id)
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val fg = if (isCurrent) palette.selectionText else palette.windowText
                    RetroPixelSymbol(symbol = group.symbol, color = fg, modifier = Modifier.size(16.dp))
                    Text(
                        text = group.title.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = fg,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (isCurrent) "HERE" else "${group.apps.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = fg,
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = palette.border.copy(alpha = 0.25f))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            RetroButton(text = stringResource(R.string.btn_cancel), onClick = onDismiss)
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val palette = LocalDeskPalette.current
    RetroModalShell(title = title, onDismiss = onDismiss) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.menuText,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            RetroButton(text = stringResource(R.string.btn_cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            RetroButton(
                text = confirmLabel,
                primary = true,
                onClick = {
                    onDismiss()
                    onConfirm()
                },
            )
        }
    }
}

@Composable
fun QuickGuideDialog(onDismiss: () -> Unit) {
    val palette = LocalDeskPalette.current
    RetroModalShell(
        title = stringResource(R.string.dialog_guide_title),
        onDismiss = onDismiss,
    ) {
        val tips = listOf(
            "• Tap any app icon to launch it. Newly installed apps show a tiny * badge until opened once.",
            "• Bottom bar: switch workspaces from the dropdown on the left, tap or swipe up on SEARCH in the center, and use Phone / Messages / Camera on the right (long-press any shortcut to swap).",
            "• Drag any window title bar to reposition without resizing other windows. In floating mode, drag the bottom-right corner grip or use the [—] menu for Size presets.",
            "• Double-tap any window title bar to Maximize or Restore. Tap an underlying window to bring it to the front.",
            "• Use Options → Style to toggle Windows 1.0 (Flat) vs. Windows 3.1 (3D) bevels with any color theme.",
            "• Tap [▼] in the top-right corner to reveal just your Android wallpaper.",
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tips.forEach { tip ->
                Text(
                    text = tip,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.menuText,
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            RetroButton(text = stringResource(R.string.btn_ok), primary = true, onClick = onDismiss)
        }
    }
}

@Composable
fun AboutDeskDialog(
    windowCount: Int,
    appCount: Int,
    isDefaultHome: Boolean,
    onDismiss: () -> Unit,
    onSetDefaultHome: () -> Unit,
) {
    val palette = LocalDeskPalette.current
    RetroModalShell(
        title = stringResource(R.string.dialog_about_title),
        onDismiss = onDismiss,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(palette.windowBg)
                    .border(2.dp, palette.border),
                contentAlignment = Alignment.Center,
            ) {
                RetroLogoEmblem(color = palette.windowText, sizeDp = 36.dp)
            }
            Column {
                Text(
                    text = "DESK 1.0",
                    style = MaterialTheme.typography.displaySmall,
                    color = palette.menuText,
                )
                Text(
                    text = "Tiled Shell & Window Manager",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.menuText.copy(alpha = 0.78f),
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(thickness = 1.dp, color = palette.border)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "WINDOWS: $windowCount   PROGRAMS: $appCount\nHOME STATUS: ${if (isDefaultHome) "ACTIVE DEFAULT" else "APP MODE"}",
            style = MaterialTheme.typography.bodySmall,
            color = palette.menuText,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            if (!isDefaultHome) {
                RetroButton(
                    text = "SET HOME",
                    onClick = {
                        onDismiss()
                        onSetDefaultHome()
                    },
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            RetroButton(text = stringResource(R.string.btn_ok), primary = true, onClick = onDismiss)
        }
    }
}
