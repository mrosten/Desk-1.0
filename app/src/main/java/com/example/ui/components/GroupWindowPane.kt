package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.IconMode
import com.example.data.model.InstalledApp
import com.example.data.model.LabelMode
import com.example.data.model.ScrollPosition
import com.example.data.model.WindowBorderStyle
import com.example.data.model.WindowDensity
import com.example.data.model.WindowGroupItem
import com.example.data.model.WindowSortMode
import com.example.data.model.WindowTitleStyle
import com.example.ui.theme.LocalDeskPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop

private val InvertColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
)

enum class WindowSizePreset(val label: String, val widthFraction: Float, val heightFraction: Float) {
    SMALL("Size: Small", 0.52f, 0.42f),
    TALL("Size: Tall", 0.50f, 0.86f),
    WIDE("Size: Wide", 0.96f, 0.44f),
    MEDIUM("Size: Medium", 0.80f, 0.64f),
}

@Composable
fun GroupWindowPane(
    group: WindowGroupItem,
    isActive: Boolean,
    isMaximized: Boolean,
    canDelete: Boolean,
    canMoveEarlier: Boolean,
    canMoveLater: Boolean,
    iconMode: IconMode,
    labelMode: LabelMode,
    onFocus: () -> Unit,
    onToggleMaximize: () -> Unit,
    onMinimize: () -> Unit,
    onAddApps: () -> Unit,
    onRename: () -> Unit,
    onMoveEarlier: () -> Unit,
    onMoveLater: () -> Unit,
    onDelete: () -> Unit,
    onAppClick: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
    scrollKey: String = group.id,
    initialScroll: ScrollPosition = ScrollPosition(),
    onScrollChanged: (ScrollPosition) -> Unit = {},
    enableTitleDrag: Boolean = false,
    onTitleDragStart: () -> Unit = {},
    onTitleDrag: (Offset) -> Unit = {},
    onTitleDragEnd: () -> Unit = {},
    enableResize: Boolean = false,
    onResizeStart: () -> Unit = {},
    onResize: (Offset) -> Unit = {},
    onResizeEnd: () -> Unit = {},
    onApplySizePreset: ((WindowSizePreset) -> Unit)? = null,
    onSetSortMode: (WindowSortMode) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalDeskPalette.current
    var showWindowMenu by remember { mutableStateOf(false) }

    val frameStroke = when (group.borderStyle) {
        WindowBorderStyle.THIN -> 1.dp
        WindowBorderStyle.CLASSIC -> if (isActive) 2.5.dp else 1.5.dp
        WindowBorderStyle.BOLD -> if (isActive) 3.5.dp else 2.5.dp
    }

    val frameModifier = if (palette.useBevel3D && !isMaximized) {
        Modifier.win31WindowBorder(
            chromeBg = palette.chromeBg,
            borderColor = palette.border,
            lightBevel = palette.bevelLight,
            darkBevel = palette.bevelDark,
        )
    } else {
        Modifier.retroFrame(
            borderColor = palette.border,
            lightBevel = palette.bevelLight,
            darkBevel = palette.bevelDark,
            useBevel3D = palette.useBevel3D,
            strokeWidth = frameStroke,
        )
    }

    val currentOnFocus by rememberUpdatedState(onFocus)
    BoxWithConstraints(
        modifier = modifier
            .background(palette.windowBg)
            .then(frameModifier)
            .pointerInput(group.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press) {
                            currentOnFocus()
                        }
                    }
                }
            }
            .testTag("window_pane_${group.id}"),
    ) {
        val paneWidth = maxWidth
        val showDualRightButtons = isMaximized || paneWidth >= 260.dp
        val baseColumns = when {
            paneWidth >= 520.dp -> 5
            paneWidth >= 380.dp -> 4
            paneWidth >= 260.dp -> 3
            else -> 2
        }
        val columns = when (group.density) {
            WindowDensity.AUTO -> baseColumns
            WindowDensity.COMPACT -> (baseColumns + 1).coerceAtMost(6)
            WindowDensity.LARGE -> (baseColumns - 1).coerceAtLeast(1)
        }
        val iconBoxSize = when (group.density) {
            WindowDensity.COMPACT -> 36.dp
            WindowDensity.AUTO -> 44.dp
            WindowDensity.LARGE -> 54.dp
        }
        val iconSize = when (group.density) {
            WindowDensity.COMPACT -> 32.dp
            WindowDensity.AUTO -> 40.dp
            WindowDensity.LARGE -> 48.dp
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Customizable Title Bar (SOLID, STRIPED, or OUTLINED)
            val useInvertedBar = isActive && group.titleStyle == WindowTitleStyle.SOLID
            val titleBg = if (useInvertedBar) palette.activeTitleBg else palette.inactiveTitleBg
            val titleFg = if (useInvertedBar) palette.activeTitleText else palette.inactiveTitleText
            val drawStripes = (!isActive && group.titleStyle != WindowTitleStyle.OUTLINED) ||
                group.titleStyle == WindowTitleStyle.STRIPED

            val currentOnToggleMaximize by rememberUpdatedState(onToggleMaximize)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(titleBg)
                    .pointerInput(group.id) {
                        detectTapGestures(
                            onTap = { currentOnFocus() },
                            onDoubleTap = {
                                currentOnFocus()
                                currentOnToggleMaximize()
                            },
                        )
                    }
                    .drawBehind {
                        if (drawStripes) {
                            val lineGap = 4.dp.toPx()
                            val stripe = if (useInvertedBar) {
                                palette.activeTitleText.copy(alpha = 0.25f)
                            } else {
                                palette.inactiveTitleStripe.copy(alpha = if (palette.isDark) 0.28f else 0.24f)
                            }
                            var y = 6.dp.toPx()
                            while (y < size.height - 6.dp.toPx()) {
                                drawLine(
                                    color = stripe,
                                    start = Offset(48.dp.toPx(), y),
                                    end = Offset(
                                        size.width - (if (showDualRightButtons) 96.dp else 48.dp).toPx(),
                                        y,
                                    ),
                                    strokeWidth = 1.dp.toPx(),
                                )
                                y += lineGap
                            }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    val menuCd = stringResource(R.string.cd_system_menu)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(role = Role.Button, onClick = {
                                onFocus()
                                showWindowMenu = true
                            })
                            .semantics { contentDescription = menuCd }
                            .testTag("window_menu_${group.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(palette.chromeBg)
                                .border(1.5.dp, palette.border),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(3.dp)
                                    .background(palette.chromeText),
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showWindowMenu,
                        onDismissRequest = { showWindowMenu = false },
                        modifier = Modifier
                            .background(palette.menuBg)
                            .border(2.dp, palette.border),
                        containerColor = palette.menuBg,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                    ) {
                        if (!group.isRecentSmartWindow) {
                            RetroMenuEntry(
                                text = stringResource(R.string.action_add_apps),
                                onClick = {
                                    showWindowMenu = false
                                    onAddApps()
                                },
                            )
                        }
                        RetroMenuEntry(
                            text = stringResource(R.string.action_rename_window),
                            onClick = {
                                showWindowMenu = false
                                onRename()
                            },
                        )
                        RetroMenuDivider()
                        RetroMenuEntry(
                            text = "Sort: A–Z",
                            checked = group.sortMode == WindowSortMode.ALPHA,
                            onClick = {
                                showWindowMenu = false
                                onSetSortMode(WindowSortMode.ALPHA)
                            },
                        )
                        RetroMenuEntry(
                            text = "Sort: Recent First",
                            checked = group.sortMode == WindowSortMode.RECENT,
                            onClick = {
                                showWindowMenu = false
                                onSetSortMode(WindowSortMode.RECENT)
                            },
                        )
                        RetroMenuDivider()
                        RetroMenuEntry(
                            text = if (isMaximized) stringResource(R.string.action_restore) else stringResource(R.string.action_maximize),
                            onClick = {
                                showWindowMenu = false
                                onToggleMaximize()
                            },
                        )
                        RetroMenuEntry(
                            text = stringResource(R.string.action_minimize),
                            onClick = {
                                showWindowMenu = false
                                onMinimize()
                            },
                        )
                        if (onApplySizePreset != null) {
                            RetroMenuDivider()
                            WindowSizePreset.entries.forEach { preset ->
                                RetroMenuEntry(
                                    text = preset.label,
                                    onClick = {
                                        showWindowMenu = false
                                        onApplySizePreset(preset)
                                    },
                                )
                            }
                        }
                        if (canMoveEarlier) {
                            RetroMenuEntry(
                                text = stringResource(R.string.action_move_earlier),
                                onClick = {
                                    showWindowMenu = false
                                    onMoveEarlier()
                                },
                            )
                        }
                        if (canMoveLater) {
                            RetroMenuEntry(
                                text = stringResource(R.string.action_move_later),
                                onClick = {
                                    showWindowMenu = false
                                    onMoveLater()
                                },
                            )
                        }
                        if (canDelete) {
                            RetroMenuDivider()
                            RetroMenuEntry(
                                text = stringResource(R.string.action_delete_window),
                                onClick = {
                                    showWindowMenu = false
                                    onDelete()
                                },
                            )
                        }
                    }
                }

                // Title pill (also serves as the Windows 3.1 drag handle when enabled)
                val currentOnDragStart by rememberUpdatedState(onTitleDragStart)
                val currentOnDrag by rememberUpdatedState(onTitleDrag)
                val currentOnDragEnd by rememberUpdatedState(onTitleDragEnd)
                val titleDragModifier = if (enableTitleDrag) {
                    Modifier.pointerInput(group.id) {
                        detectDragGestures(
                            onDragStart = {
                                onFocus()
                                currentOnDragStart()
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                currentOnDrag(dragAmount)
                            },
                            onDragEnd = { currentOnDragEnd() },
                            onDragCancel = { currentOnDragEnd() },
                        )
                    }
                } else {
                    Modifier
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(group.id) {
                            detectTapGestures(
                                onTap = { currentOnFocus() },
                                onDoubleTap = {
                                    currentOnFocus()
                                    currentOnToggleMaximize()
                                },
                            )
                        }
                        .then(titleDragModifier)
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val pillModifier = if (group.titleStyle == WindowTitleStyle.OUTLINED && isActive) {
                        Modifier
                            .background(palette.windowBg)
                            .border(1.5.dp, palette.border)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    } else {
                        Modifier
                            .background(titleBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    }
                    Row(
                        modifier = pillModifier,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (paneWidth >= 210.dp) {
                            RetroPixelSymbol(
                                symbol = group.symbol,
                                color = titleFg,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = group.title.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = titleFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (showDualRightButtons) {
                    TitleBarGlyphButton(
                        glyph = TitleGlyph.MINIMIZE,
                        contentDescription = stringResource(R.string.cd_minimize_window),
                        tag = "window_min_${group.id}",
                        onClick = onMinimize,
                    )
                }

                TitleBarGlyphButton(
                    glyph = if (isMaximized) TitleGlyph.RESTORE else TitleGlyph.MAXIMIZE,
                    contentDescription = if (isMaximized) {
                        stringResource(R.string.cd_restore_window)
                    } else {
                        stringResource(R.string.cd_maximize_window)
                    },
                    tag = "window_max_${group.id}",
                    onClick = onToggleMaximize,
                )
            }

            HorizontalDivider(thickness = 2.dp, color = palette.border)

            if (group.apps.isEmpty()) {
                EmptyWindowContent(
                    isRecentSmartWindow = group.isRecentSmartWindow,
                    onAddApps = {
                        onFocus()
                        onAddApps()
                    },
                    modifier = Modifier.weight(1f),
                )
            } else {
                val currentOnScrollChanged by rememberUpdatedState(onScrollChanged)
                key(scrollKey) {
                    val gridState = rememberLazyGridState(
                        initialFirstVisibleItemIndex = initialScroll.index,
                        initialFirstVisibleItemScrollOffset = initialScroll.offset,
                    )
                    LaunchedEffect(gridState) {
                        snapshotFlow {
                            ScrollPosition(
                                index = gridState.firstVisibleItemIndex,
                                offset = gridState.firstVisibleItemScrollOffset,
                            )
                        }
                            .distinctUntilChanged()
                            .drop(1)
                            .collectLatest { pos ->
                                delay(160L)
                                currentOnScrollChanged(pos)
                            }
                    }
                    DisposableEffect(gridState) {
                        onDispose {
                            currentOnScrollChanged(
                                ScrollPosition(
                                    index = gridState.firstVisibleItemIndex,
                                    offset = gridState.firstVisibleItemScrollOffset,
                                )
                            )
                        }
                    }
                    val showScrollbar by remember {
                        derivedStateOf {
                            gridState.canScrollForward || gridState.canScrollBackward
                        }
                    }

                    val sunkenModifier = if (palette.useBevel3D) {
                        Modifier.drawBehind {
                            val px = 1.dp.toPx()
                            // Sunken inner window interior border (classic Program Manager look)
                            drawLine(palette.bevelDark, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = px * 1.4f)
                            drawLine(palette.bevelDark, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = px * 1.4f)
                            drawLine(palette.bevelLight, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = px)
                        }
                    } else {
                        Modifier
                    }

                    Row(modifier = Modifier.weight(1f).then(sunkenModifier)) {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(
                                items = group.apps,
                                key = { it.componentKey },
                            ) { app ->
                                RetroAppTile(
                                    app = app,
                                    iconMode = iconMode,
                                    labelMode = labelMode,
                                    iconBoxSize = iconBoxSize,
                                    iconSize = iconSize,
                                    onClick = {
                                        onFocus()
                                        onAppClick(app)
                                    },
                                    onLongClick = {
                                        onFocus()
                                        onAppLongClick(app)
                                    },
                                )
                            }
                        }

                        if (showScrollbar) {
                            val scrollFraction by remember {
                                derivedStateOf {
                                    val layout = gridState.layoutInfo
                                    val total = layout.totalItemsCount.coerceAtLeast(1)
                                    val visible = layout.visibleItemsInfo.size.coerceAtLeast(1)
                                    val maxStart = (total - visible).coerceAtLeast(1)
                                    (gridState.firstVisibleItemIndex.toFloat() / maxStart.toFloat()).coerceIn(0f, 1f)
                                }
                            }
                            RetroScrollbarTrack(
                                fraction = scrollFraction,
                                modifier = Modifier
                                    .width(if (palette.useBevel3D) 14.dp else 10.dp)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }

        // Classic Windows 3.1 bottom-right resize corner grip for floating windows
        if (enableResize && !isMaximized) {
            val currentOnResizeStart by rememberUpdatedState(onResizeStart)
            val currentOnResize by rememberUpdatedState(onResize)
            val currentOnResizeEnd by rememberUpdatedState(onResizeEnd)
            val resizeCd = "Resize ${group.title} window"
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(48.dp)
                    .semantics { contentDescription = resizeCd }
                    .pointerInput(group.id) {
                        detectDragGestures(
                            onDragStart = {
                                currentOnFocus()
                                currentOnResizeStart()
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                currentOnResize(dragAmount)
                            },
                            onDragEnd = { currentOnResizeEnd() },
                            onDragCancel = { currentOnResizeEnd() },
                        )
                    }
                    .testTag("window_resize_${group.id}"),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Canvas(
                    modifier = Modifier
                        .size(20.dp)
                        .padding(2.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    val stroke = 1.6.dp.toPx()
                    val color = if (isActive) palette.activeTitleBg else palette.border
                    drawLine(color, Offset(w * 0.25f, h), Offset(w, h * 0.25f), strokeWidth = stroke)
                    drawLine(color, Offset(w * 0.55f, h), Offset(w, h * 0.55f), strokeWidth = stroke)
                    drawLine(color, Offset(w * 0.85f, h), Offset(w, h * 0.85f), strokeWidth = stroke)
                }
            }
        }
    }
}

private enum class TitleGlyph { MINIMIZE, MAXIMIZE, RESTORE }

@Composable
private fun TitleBarGlyphButton(
    glyph: TitleGlyph,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit,
) {
    val palette = LocalDeskPalette.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(palette.chromeBg)
                .border(1.5.dp, palette.border),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(12.dp)) {
                val w = size.width
                val h = size.height
                val color = palette.chromeText
                when (glyph) {
                    TitleGlyph.MINIMIZE -> {
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(0f, h * 0.25f)
                            lineTo(w, h * 0.25f)
                            lineTo(w / 2f, h * 0.85f)
                            close()
                        }
                        drawPath(path, color)
                    }
                    TitleGlyph.MAXIMIZE -> {
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(w / 2f, h * 0.15f)
                            lineTo(w, h * 0.78f)
                            lineTo(0f, h * 0.78f)
                            close()
                        }
                        drawPath(path, color)
                    }
                    TitleGlyph.RESTORE -> {
                        val stroke = 1.6.dp.toPx()
                        // Front window box
                        drawRect(
                            color = color,
                            topLeft = Offset(0.5f, h * 0.34f),
                            size = Size(w * 0.66f, h * 0.58f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
                        )
                        // Back window top/right corner lines
                        drawLine(color, Offset(w * 0.30f, h * 0.14f), Offset(w - 0.5f, h * 0.14f), strokeWidth = stroke)
                        drawLine(color, Offset(w - 0.5f, h * 0.14f), Offset(w - 0.5f, h * 0.66f), strokeWidth = stroke)
                        drawLine(color, Offset(w * 0.30f, h * 0.14f), Offset(w * 0.30f, h * 0.34f), strokeWidth = stroke)
                        drawLine(color, Offset(w * 0.66f, h * 0.66f), Offset(w - 0.5f, h * 0.66f), strokeWidth = stroke)
                    }
                }
            }
        }
    }
}

@Composable
private fun RetroScrollbarTrack(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDeskPalette.current
    Canvas(
        modifier = modifier
            .background(if (palette.useBevel3D) palette.chromeBg.copy(alpha = 0.72f) else palette.windowBg)
            .drawBehind {
                drawLine(
                    color = palette.border,
                    start = Offset(0f, 0f),
                    end = Offset(0f, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            },
    ) {
        val h = size.height
        val w = size.width
        val isWin31 = palette.useBevel3D
        val capH = if (isWin31) w.coerceAtMost(h * 0.2f) else 0f
        val trackTop = capH
        val trackBottom = h - capH
        val trackH = (trackBottom - trackTop).coerceAtLeast(1f)

        // Stippled track background
        val step = 4.dp.toPx()
        var y = trackTop
        var row = 0
        while (y < trackBottom) {
            val x = if (row % 2 == 0) 2.dp.toPx() else 2.dp.toPx() + step / 2f
            if (x < w - 1f) {
                drawRect(
                    color = palette.border.copy(alpha = if (isWin31) 0.30f else 0.25f),
                    topLeft = Offset(x, y),
                    size = Size(1.5.dp.toPx(), 1.5.dp.toPx()),
                )
            }
            y += step
            row++
        }

        // Raised beveled slider thumb
        val thumbH = (trackH * 0.22f).coerceIn(18.dp.toPx(), trackH * 0.6f)
        val top = trackTop + ((trackH - thumbH) * fraction).coerceIn(0f, (trackH - thumbH).coerceAtLeast(0f))
        val px = 1.dp.toPx()
        drawRect(
            color = palette.chromeBg,
            topLeft = Offset(px, top),
            size = Size(w - px * 1.5f, thumbH),
        )
        drawRect(
            color = palette.border,
            topLeft = Offset(px, top),
            size = Size(w - px * 1.5f, thumbH),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = px),
        )
        if (isWin31) {
            // Classic Win 3.1 3D highlight/shadow inside thumb
            drawLine(palette.bevelLight, Offset(px * 2, top + px), Offset(w - px * 2, top + px), strokeWidth = px)
            drawLine(palette.bevelLight, Offset(px * 2, top + px), Offset(px * 2, top + thumbH - px), strokeWidth = px)
            drawLine(palette.bevelDark, Offset(px * 2, top + thumbH - px), Offset(w - px * 1.5f, top + thumbH - px), strokeWidth = px)
            drawLine(palette.bevelDark, Offset(w - px * 1.5f, top + px), Offset(w - px * 1.5f, top + thumbH - px), strokeWidth = px)

            // Top & bottom square arrow cap buttons
            fun drawArrowCap(capY: Float, pointUp: Boolean) {
                drawRect(palette.chromeBg, Offset(px, capY), Size(w - px, capH))
                drawRect(palette.border, Offset(px, capY), Size(w - px, capH), style = androidx.compose.ui.graphics.drawscope.Stroke(width = px))
                drawLine(palette.bevelLight, Offset(px * 2, capY + px), Offset(w - px * 2, capY + px), strokeWidth = px)
                drawLine(palette.bevelLight, Offset(px * 2, capY + px), Offset(px * 2, capY + capH - px), strokeWidth = px)
                drawLine(palette.bevelDark, Offset(px * 2, capY + capH - px), Offset(w - px, capY + capH - px), strokeWidth = px)
                val cx = (px + w) / 2f
                val triW = w * 0.28f
                val triH = capH * 0.28f
                val cy = capY + capH / 2f
                val path = androidx.compose.ui.graphics.Path().apply {
                    if (pointUp) {
                        moveTo(cx, cy - triH)
                        lineTo(cx + triW, cy + triH * 0.7f)
                        lineTo(cx - triW, cy + triH * 0.7f)
                    } else {
                        moveTo(cx - triW, cy - triH * 0.7f)
                        lineTo(cx + triW, cy - triH * 0.7f)
                        lineTo(cx, cy + triH)
                    }
                    close()
                }
                drawPath(path, palette.chromeText)
            }
            if (capH >= 8.dp.toPx()) {
                drawArrowCap(0f, pointUp = true)
                drawArrowCap(h - capH, pointUp = false)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RetroAppTile(
    app: InstalledApp,
    iconMode: IconMode,
    labelMode: LabelMode,
    iconBoxSize: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val palette = LocalDeskPalette.current
    val bitmap = if (iconMode == IconMode.MONO_DITHER) app.monoIcon else app.colorIcon
    val filterQuality = if (iconMode == IconMode.MONO_DITHER) FilterQuality.None else FilterQuality.Medium
    val colorFilter = if (iconMode == IconMode.MONO_DITHER && palette.invertMonoIcons) {
        InvertColorFilter
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("app_tile_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(iconBoxSize)
                .background(if (iconMode == IconMode.MONO_DITHER) palette.windowBg else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.cd_app_icon, app.label),
                contentScale = ContentScale.Fit,
                filterQuality = filterQuality,
                colorFilter = colorFilter,
                modifier = Modifier.size(iconSize),
            )
            if (app.isNew) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .background(palette.activeTitleBg)
                        .border(1.dp, palette.border)
                        .padding(horizontal = 3.dp, vertical = 0.dp),
                ) {
                    Text(
                        text = "*",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.activeTitleText,
                    )
                }
            }
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.windowText,
            textAlign = TextAlign.Center,
            maxLines = if (labelMode == LabelMode.FULL) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EmptyWindowContent(
    isRecentSmartWindow: Boolean = false,
    onAddApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDeskPalette.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = if (isRecentSmartWindow) "NO RECENT APPS" else stringResource(R.string.empty_window_title),
            style = MaterialTheme.typography.titleMedium,
            color = palette.windowText,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (isRecentSmartWindow) {
                "Launch any app to see it appear here automatically."
            } else {
                stringResource(R.string.empty_window_hint)
            },
            style = MaterialTheme.typography.bodySmall,
            color = palette.windowText.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
        )
        if (!isRecentSmartWindow) {
            Spacer(modifier = Modifier.height(8.dp))
            RetroButton(
                text = stringResource(R.string.btn_add_apps),
                onClick = onAddApps,
                compactVisual = true,
            )
        }
    }
}
