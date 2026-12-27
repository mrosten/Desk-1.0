package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.DisplayMode
import com.example.data.model.WindowChromeStyle

@Immutable
data class DeskPalette(
    val displayMode: DisplayMode,
    val isDark: Boolean,
    val useBevel3D: Boolean,
    val desktopBg: Color,
    val desktopPattern: Color,
    val chromeBg: Color,
    val chromeText: Color,
    val windowBg: Color,
    val windowText: Color,
    val border: Color,
    val bevelLight: Color,
    val bevelDark: Color,
    val activeTitleBg: Color,
    val activeTitleText: Color,
    val inactiveTitleBg: Color,
    val inactiveTitleText: Color,
    val inactiveTitleStripe: Color,
    val shadowColor: Color,
    val menuBg: Color,
    val menuText: Color,
    val selectionBg: Color,
    val selectionText: Color,
    val buttonBg: Color,
    val buttonText: Color,
    val invertMonoIcons: Boolean,
)

private val Mono1985Palette = DeskPalette(
    displayMode = DisplayMode.MONO_1985,
    isDark = false,
    useBevel3D = false,
    desktopBg = MonoPaper,
    desktopPattern = MonoStipple,
    chromeBg = MonoPaper,
    chromeText = MonoInk,
    windowBg = MonoPaper,
    windowText = MonoInk,
    border = MonoInk,
    bevelLight = Color(0xFFFFFFFF),
    bevelDark = Color(0xFF707070),
    activeTitleBg = MonoInk,
    activeTitleText = MonoPaper,
    inactiveTitleBg = MonoPaper,
    inactiveTitleText = MonoInk,
    inactiveTitleStripe = MonoInk,
    shadowColor = MonoInk,
    menuBg = MonoPaper,
    menuText = MonoInk,
    selectionBg = MonoInk,
    selectionText = MonoPaper,
    buttonBg = MonoPaper,
    buttonText = MonoInk,
    invertMonoIcons = false,
)

private val InvertedCrtPalette = DeskPalette(
    displayMode = DisplayMode.INVERTED_CRT,
    isDark = true,
    useBevel3D = false,
    desktopBg = CrtBackground,
    desktopPattern = CrtStipple,
    chromeBg = CrtBackground,
    chromeText = CrtInk,
    windowBg = CrtBackground,
    windowText = CrtInk,
    border = CrtInk,
    bevelLight = Color(0xFFFFFFFF),
    bevelDark = Color(0xFF5A5A5A),
    activeTitleBg = CrtInk,
    activeTitleText = CrtBackground,
    inactiveTitleBg = CrtBackground,
    inactiveTitleText = CrtInk,
    inactiveTitleStripe = CrtInk,
    shadowColor = CrtInk,
    menuBg = CrtBackground,
    menuText = CrtInk,
    selectionBg = CrtInk,
    selectionText = CrtBackground,
    buttonBg = CrtBackground,
    buttonText = CrtInk,
    invertMonoIcons = true,
)

private val Classic31Palette = DeskPalette(
    displayMode = DisplayMode.CLASSIC_31,
    isDark = false,
    useBevel3D = true,
    desktopBg = Win31Teal,
    desktopPattern = Win31Teal,
    chromeBg = Win31Silver,
    chromeText = Win31Text,
    windowBg = Win31WindowBg,
    windowText = Win31Text,
    border = Win31DarkShadow,
    bevelLight = Win31Highlight,
    bevelDark = Win31Shadow,
    activeTitleBg = Win31Navy,
    activeTitleText = Win31Highlight,
    inactiveTitleBg = Win31Silver,
    inactiveTitleText = Win31Text,
    inactiveTitleStripe = Win31Shadow,
    shadowColor = Win31DarkShadow,
    menuBg = Win31Silver,
    menuText = Win31Text,
    selectionBg = Win31Navy,
    selectionText = Win31Highlight,
    buttonBg = Win31Silver,
    buttonText = Win31Text,
    invertMonoIcons = false,
)

val LocalDeskPalette = staticCompositionLocalOf { Mono1985Palette }

private val SharpShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp),
)

@Composable
fun DeskLauncherTheme(
    displayMode: DisplayMode = DisplayMode.MONO_1985,
    chromeStyle: WindowChromeStyle = WindowChromeStyle.WIN_10,
    content: @Composable () -> Unit,
) {
    val basePalette = when (displayMode) {
        DisplayMode.MONO_1985 -> Mono1985Palette
        DisplayMode.INVERTED_CRT -> InvertedCrtPalette
        DisplayMode.CLASSIC_31 -> Classic31Palette
    }
    val useBevel = chromeStyle == WindowChromeStyle.WIN_31
    val palette = if (useBevel) {
        // Authentic Windows 3.1 Program Manager preset:
        // deep navy blue active title bar, white inactive title bar, thick silver-gray sizing border,
        // sunken white interior, crisp black hairlines, classic teal desktop (unless wallpaper mode is active).
        basePalette.copy(
            useBevel3D = true,
            isDark = if (displayMode == DisplayMode.INVERTED_CRT) true else false,
            desktopBg = if (displayMode == DisplayMode.INVERTED_CRT) CrtBackground else Win31Teal,
            desktopPattern = if (displayMode == DisplayMode.INVERTED_CRT) CrtStipple else Win31Teal,
            chromeBg = Win31Silver,
            chromeText = Win31Text,
            windowBg = if (displayMode == DisplayMode.INVERTED_CRT) CrtBackground else Win31WindowBg,
            windowText = if (displayMode == DisplayMode.INVERTED_CRT) CrtInk else Win31Text,
            border = Win31DarkShadow,
            bevelLight = Win31Highlight,
            bevelDark = Win31Shadow,
            activeTitleBg = Win31Navy,
            activeTitleText = Win31Highlight,
            inactiveTitleBg = Win31WindowBg,
            inactiveTitleText = Win31Text,
            inactiveTitleStripe = Win31Silver,
            shadowColor = Win31DarkShadow,
            menuBg = Win31WindowBg,
            menuText = Win31Text,
            selectionBg = Win31Navy,
            selectionText = Win31Highlight,
            buttonBg = Win31Silver,
            buttonText = Win31Text,
        )
    } else {
        basePalette.copy(useBevel3D = false)
    }

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.activeTitleBg,
            onPrimary = palette.activeTitleText,
            background = palette.desktopBg,
            onBackground = palette.windowText,
            surface = palette.windowBg,
            onSurface = palette.windowText,
            surfaceVariant = palette.chromeBg,
            onSurfaceVariant = palette.chromeText,
            outline = palette.border,
        )
    } else {
        lightColorScheme(
            primary = palette.activeTitleBg,
            onPrimary = palette.activeTitleText,
            background = palette.desktopBg,
            onBackground = palette.windowText,
            surface = palette.windowBg,
            onSurface = palette.windowText,
            surfaceVariant = palette.chromeBg,
            onSurfaceVariant = palette.chromeText,
            outline = palette.border,
        )
    }

    CompositionLocalProvider(LocalDeskPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = SharpShapes,
            content = content,
        )
    }
}
