package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.InstalledApp
import com.example.data.model.QuickSlot
import com.example.ui.theme.LocalDeskPalette

/**
 * Compact 1-bit pixel Phone, Messages, and Camera shortcut icons pinned
 * inline on the right side of the slim bottom bar. Long-press any icon
 * to rebind to any installed app.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickPhoneDock(
    onSlotClick: (QuickSlot) -> Unit,
    onSlotLongClick: (QuickSlot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalDeskPalette.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        QuickSlot.entries.forEach { slot ->
            val cd = when (slot) {
                QuickSlot.PHONE -> "Open Phone"
                QuickSlot.MESSAGES -> "Open Messages"
                QuickSlot.CAMERA -> "Open Camera"
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .combinedClickable(
                        role = Role.Button,
                        onClick = { onSlotClick(slot) },
                        onLongClick = { onSlotLongClick(slot) },
                    )
                    .semantics { contentDescription = cd }
                    .testTag("quick_slot_${slot.label.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(palette.windowBg)
                        .retroFrame(
                            borderColor = palette.border,
                            lightBevel = palette.bevelLight,
                            darkBevel = palette.bevelDark,
                            useBevel3D = palette.useBevel3D,
                            strokeWidth = 1.5.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val u = size.width / 12f
                        val v = size.height / 12f
                        when (slot) {
                            QuickSlot.PHONE -> drawPixelPhone(u, v, palette.windowText)
                            QuickSlot.MESSAGES -> drawPixelEnvelope(u, v, palette.windowText)
                            QuickSlot.CAMERA -> drawPixelCamera(u, v, palette.windowText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RetroMagnifierGlyph(
    color: Color,
    sizeDp: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val u = size.width / 12f
        val v = size.height / 12f
        drawCircle(color, radius = 3.2f * u, center = Offset(5.0f * u, 5.0f * v), style = Stroke(width = 1.5f * u))
        drawLine(color, Offset(7.4f * u, 7.4f * v), Offset(10.6f * u, 10.6f * v), strokeWidth = 1.9f * u)
    }
}

private fun DrawScope.drawPixelPhone(u: Float, v: Float, color: Color) {
    drawRect(color, Offset(1.5f * u, 2f * v), Size(9f * u, 2.2f * v))
    drawRect(color, Offset(1.5f * u, 2f * v), Size(2.8f * u, 3.6f * v))
    drawRect(color, Offset(7.7f * u, 2f * v), Size(2.8f * u, 3.6f * v))
    drawRect(color, Offset(2.8f * u, 6.2f * v), Size(6.4f * u, 4.4f * v), style = Stroke(width = 1.1f * u))
    drawRect(color, Offset(4.2f * u, 7.4f * v), Size(1.1f * u, 1.0f * v))
    drawRect(color, Offset(6.7f * u, 7.4f * v), Size(1.1f * u, 1.0f * v))
    drawRect(color, Offset(5.45f * u, 8.8f * v), Size(1.1f * u, 1.0f * v))
}

private fun DrawScope.drawPixelEnvelope(u: Float, v: Float, color: Color) {
    drawRect(color, Offset(1.0f * u, 2.5f * v), Size(10f * u, 7f * v), style = Stroke(width = 1.1f * u))
    drawLine(color, Offset(1.2f * u, 2.8f * v), Offset(6f * u, 6.6f * v), strokeWidth = 1.1f * u)
    drawLine(color, Offset(10.8f * u, 2.8f * v), Offset(6f * u, 6.6f * v), strokeWidth = 1.1f * u)
}

private fun DrawScope.drawPixelCamera(u: Float, v: Float, color: Color) {
    drawRect(color, Offset(1.0f * u, 3.5f * v), Size(10f * u, 6.8f * v), style = Stroke(width = 1.1f * u))
    drawRect(color, Offset(4.0f * u, 2.0f * v), Size(4.0f * u, 1.6f * v))
    drawCircle(color, radius = 2.0f * u, center = Offset(6f * u, 6.9f * v), style = Stroke(width = 1.1f * u))
    drawRect(color, Offset(8.4f * u, 4.7f * v), Size(1.3f * u, 1.1f * v))
}

@Composable
fun PickQuickSlotAppDialog(
    slot: QuickSlot,
    currentKey: String?,
    allApps: List<InstalledApp>,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit,
) {
    val palette = LocalDeskPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        RetroDropShadowBox(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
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
                        text = "SET ${slot.label} SHORTCUT",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.activeTitleText,
                        maxLines = 1,
                    )
                }
                HorizontalDivider(thickness = 2.dp, color = palette.border)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.menuBg)
                        .padding(14.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 320.dp)
                            .background(palette.windowBg)
                            .border(1.5.dp, palette.border),
                    ) {
                        item {
                            val isDefault = currentKey == null
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .background(if (isDefault) palette.selectionBg else palette.windowBg)
                                    .clickable(role = Role.Button) {
                                        onDismiss()
                                        onSelect(null)
                                    }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "SYSTEM DEFAULT ${slot.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isDefault) palette.selectionText else palette.windowText,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = palette.border.copy(alpha = 0.4f))
                        }
                        items(allApps, key = { it.componentKey }) { app ->
                            val isSelected = app.componentKey == currentKey
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .background(if (isSelected) palette.selectionBg else palette.windowBg)
                                    .clickable(role = Role.Button) {
                                        onDismiss()
                                        onSelect(app.componentKey)
                                    }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) palette.selectionText else palette.windowText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = palette.border.copy(alpha = 0.2f))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        RetroButton(text = "CANCEL", onClick = onDismiss)
                    }
                }
            }
        }
    }
}
