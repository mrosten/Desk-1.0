package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.WindowSymbol
import com.example.ui.theme.LocalDeskPalette

/**
 * Draws the iconic 1985 stippled 1-bit desktop checkerboard pattern on Mono / CRT
 * modes, or solid Classic 3.1 teal wallpaper.
 */
@Composable
fun RetroDesktopBackground(
    transparent: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalDeskPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (transparent) {
                    Modifier.background(Color.Transparent)
                } else {
                    Modifier
                        .background(palette.desktopBg)
                        .drawBehind {
                            if (palette.desktopBg != palette.desktopPattern) {
                                val step = 4.dp.toPx().coerceAtLeast(3f)
                                val dotSize = (step / 2f).coerceAtLeast(1.5f)
                                val pattern = palette.desktopPattern.copy(alpha = if (palette.isDark) 0.24f else 0.14f)
                                var y = 0f
                                var row = 0
                                while (y < size.height) {
                                    var x = if (row % 2 == 0) 0f else step
                                    while (x < size.width) {
                                        drawRect(
                                            color = pattern,
                                            topLeft = Offset(x, y),
                                            size = Size(dotSize, dotSize),
                                        )
                                        x += step * 2f
                                    }
                                    y += step
                                    row++
                                }
                            }
                        }
                }
            ),
        content = content,
    )
}

/**
 * Draws crisp retro 1-bit frame or Windows 3.1 3D beveled border.
 */
fun Modifier.retroFrame(
    borderColor: Color,
    lightBevel: Color,
    darkBevel: Color,
    useBevel3D: Boolean,
    strokeWidth: Dp = 2.dp,
): Modifier = this
    .border(strokeWidth, borderColor)
    .drawBehind {
        if (useBevel3D) {
            val s = strokeWidth.toPx()
            val inset = 1.dp.toPx()
            val w = size.width
            val h = size.height
            // Outer top/left highlight
            drawLine(lightBevel, Offset(s, s), Offset(w - s, s), strokeWidth = inset * 1.5f)
            drawLine(lightBevel, Offset(s, s), Offset(s, h - s), strokeWidth = inset * 1.5f)
            // Outer bottom/right shadow
            drawLine(darkBevel, Offset(s, h - s), Offset(w - s, h - s), strokeWidth = inset * 1.5f)
            drawLine(darkBevel, Offset(w - s, s), Offset(w - s, h - s), strokeWidth = inset * 1.5f)
        }
    }

/**
 * Authentic Windows 3.1 Program Manager outer window frame:
 * 1dp black outer hairline + thick 4dp silver-gray sizing border + 1dp black inner hairline
 * (strictly sharp 90° corners).
 */
fun Modifier.win31WindowBorder(
    chromeBg: Color,
    borderColor: Color,
    lightBevel: Color,
    darkBevel: Color,
): Modifier = this
    .border(1.dp, borderColor)
    .padding(1.dp)
    .border(4.dp, chromeBg)
    .drawBehind {
        val w = size.width
        val h = size.height
        val px = 1.dp.toPx()
        // Subtle 3D highlight/shadow inside the silver sizing band
        drawLine(lightBevel, Offset(0f, 0f), Offset(w, 0f), strokeWidth = px)
        drawLine(lightBevel, Offset(0f, 0f), Offset(0f, h), strokeWidth = px)
        drawLine(darkBevel, Offset(0f, h), Offset(w, h), strokeWidth = px)
        drawLine(darkBevel, Offset(w, 0f), Offset(w, h), strokeWidth = px)
    }
    .padding(4.dp)
    .border(1.dp, borderColor)
    .padding(1.dp)

/**
 * Sharp hard-offset shadow container used for retro dialogs and dropdown menus.
 */
@Composable
fun RetroDropShadowBox(
    modifier: Modifier = Modifier,
    shadowOffset: Dp = 4.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalDeskPalette.current
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(palette.shadowColor.copy(alpha = if (palette.isDark) 0.55f else 1f)),
        )
        Box(
            modifier = Modifier
                .background(palette.menuBg)
                .retroFrame(
                    borderColor = palette.border,
                    lightBevel = palette.bevelLight,
                    darkBevel = palette.bevelDark,
                    useBevel3D = palette.useBevel3D,
                    strokeWidth = 2.dp,
                ),
            content = content,
        )
    }
}

/**
 * Tactile retro bordered button maintaining at least a 48.dp touch target height.
 */
@Composable
fun RetroButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    compactVisual: Boolean = false,
) {
    val palette = LocalDeskPalette.current
    val bg = when {
        !enabled -> palette.chromeBg.copy(alpha = 0.6f)
        primary -> palette.activeTitleBg
        else -> palette.buttonBg
    }
    val fg = when {
        !enabled -> palette.chromeText.copy(alpha = 0.45f)
        primary -> palette.activeTitleText
        else -> palette.buttonText
    }
    val outerHeight = if (compactVisual) 48.dp else 48.dp
    val innerVerticalPad = if (compactVisual) 6.dp else 10.dp

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = outerHeight)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .background(bg)
                .retroFrame(
                    borderColor = if (enabled) palette.border else palette.border.copy(alpha = 0.4f),
                    lightBevel = palette.bevelLight,
                    darkBevel = palette.bevelDark,
                    useBevel3D = palette.useBevel3D && !primary,
                    strokeWidth = if (primary) 2.dp else 1.5.dp,
                )
                .padding(horizontal = 12.dp, vertical = innerVerticalPad),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Crisp custom Canvas pixel emblems representing the Desk 1.0 system logo and
 * group window types (disk, tools, apps, games, web, media, docs, star).
 */
@Composable
fun RetroPixelSymbol(
    symbol: WindowSymbol,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val u = size.width / 12f
        val v = size.height / 12f
        when (symbol) {
            WindowSymbol.MAIN -> drawFloppyDisk(u, v, color)
            WindowSymbol.TOOLS -> drawWrenchBox(u, v, color)
            WindowSymbol.APPS -> drawMiniGrid(u, v, color)
            WindowSymbol.GAMES -> drawGamepad(u, v, color)
            WindowSymbol.WEB -> drawGlobe(u, v, color)
            WindowSymbol.MEDIA -> drawTapeDeck(u, v, color)
            WindowSymbol.WORK -> drawDocument(u, v, color)
            WindowSymbol.STAR -> drawPixelStar(u, v, color)
        }
    }
}

@Composable
fun RetroLogoEmblem(
    color: Color,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val gap = w * 0.1f
        val paneW = (w - gap) / 2f
        val paneH = (h - gap) / 2f
        val barH = paneH * 0.34f
        val stroke = (w * 0.08f).coerceAtLeast(1.2f)
        for (r in 0..1) {
            for (c in 0..1) {
                val left = c * (paneW + gap)
                val top = r * (paneH + gap)
                drawRect(color, Offset(left, top), Size(paneW, barH))
                drawRect(
                    color,
                    Offset(left, top),
                    Size(paneW, paneH),
                    style = Stroke(width = stroke),
                )
            }
        }
    }
}

private fun DrawScope.drawFloppyDisk(u: Float, v: Float, color: Color) {
    drawRect(color, Offset(u, v), Size(10 * u, 10 * v), style = Stroke(width = u * 1.1f))
    drawRect(color, Offset(3 * u, v), Size(6 * u, 3.5f * v))
    drawRect(color, Offset(3 * u, 6.5f * v), Size(6 * u, 4 * v), style = Stroke(width = u * 0.9f))
    drawRect(color, Offset(7 * u, 2 * v), Size(1 * u, 1.5f * v), colorFilter = null)
}

private fun DrawScope.drawWrenchBox(u: Float, v: Float, color: Color) {
    drawRect(color, Offset(1.5f * u, 3.5f * v), Size(9 * u, 7 * v), style = Stroke(width = u * 1.1f))
    drawRect(color, Offset(4 * u, 1.5f * v), Size(4 * u, 2 * v), style = Stroke(width = u * 1.0f))
    drawLine(color, Offset(1.5f * u, 6.5f * v), Offset(10.5f * u, 6.5f * v), strokeWidth = u * 1.0f)
    drawRect(color, Offset(5 * u, 5.5f * v), Size(2 * u, 2.2f * v))
}

private fun DrawScope.drawMiniGrid(u: Float, v: Float, color: Color) {
    val cells = listOf(1.5f to 1.5f, 6.5f to 1.5f, 1.5f to 6.5f, 6.5f to 6.5f)
    cells.forEach { (x, y) ->
        drawRect(color, Offset(x * u, y * v), Size(4 * u, 4 * v), style = Stroke(width = u * 1.0f))
        drawRect(color, Offset(x * u, y * v), Size(4 * u, 1.6f * v))
    }
}

private fun DrawScope.drawGamepad(u: Float, v: Float, color: Color) {
    drawRect(color, Offset(1 * u, 3 * v), Size(10 * u, 6.5f * v), style = Stroke(width = u * 1.1f))
    drawLine(color, Offset(4 * u, 4.6f * v), Offset(4 * u, 8 * v), strokeWidth = u * 1.1f)
    drawLine(color, Offset(2.3f * u, 6.3f * v), Offset(5.7f * u, 6.3f * v), strokeWidth = u * 1.1f)
    drawRect(color, Offset(7.2f * u, 6.4f * v), Size(1.3f * u, 1.3f * v))
    drawRect(color, Offset(8.6f * u, 4.8f * v), Size(1.3f * u, 1.3f * v))
}

private fun DrawScope.drawGlobe(u: Float, v: Float, color: Color) {
    drawOval(color, Offset(1.2f * u, 1.2f * v), Size(9.6f * u, 9.6f * v), style = Stroke(width = u * 1.1f))
    drawOval(color, Offset(3.8f * u, 1.4f * v), Size(4.4f * u, 9.2f * v), style = Stroke(width = u * 0.9f))
    drawLine(color, Offset(1.4f * u, 6 * v), Offset(10.6f * u, 6 * v), strokeWidth = u * 0.9f)
}

private fun DrawScope.drawTapeDeck(u: Float, v: Float, color: Color) {
    drawRect(color, Offset(1 * u, 2.5f * v), Size(10 * u, 7 * v), style = Stroke(width = u * 1.1f))
    drawCircle(color, radius = 1.6f * u, center = Offset(4 * u, 6 * v), style = Stroke(width = u * 0.9f))
    drawCircle(color, radius = 1.6f * u, center = Offset(8 * u, 6 * v), style = Stroke(width = u * 0.9f))
    drawLine(color, Offset(3 * u, 9.5f * v), Offset(9 * u, 9.5f * v), strokeWidth = u * 1.2f)
}

private fun DrawScope.drawDocument(u: Float, v: Float, color: Color) {
    drawRect(color, Offset(2 * u, 1 * v), Size(8 * u, 10 * v), style = Stroke(width = u * 1.1f))
    drawLine(color, Offset(3.6f * u, 4 * v), Offset(8.4f * u, 4 * v), strokeWidth = u * 0.9f)
    drawLine(color, Offset(3.6f * u, 6.2f * v), Offset(8.4f * u, 6.2f * v), strokeWidth = u * 0.9f)
    drawLine(color, Offset(3.6f * u, 8.4f * v), Offset(6.8f * u, 8.4f * v), strokeWidth = u * 0.9f)
}

private fun DrawScope.drawPixelStar(u: Float, v: Float, color: Color) {
    drawRect(color, Offset(5 * u, 1 * v), Size(2 * u, 10 * v))
    drawRect(color, Offset(1 * u, 5 * v), Size(10 * u, 2 * v))
    drawRect(color, Offset(3 * u, 3 * v), Size(6 * u, 6 * v), style = Stroke(width = u * 1.1f))
}
