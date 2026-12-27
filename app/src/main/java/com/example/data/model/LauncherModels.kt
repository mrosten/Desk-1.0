package com.example.data.model

import androidx.compose.ui.graphics.ImageBitmap

object DefaultGroupIds {
    const val UTILITIES = "group_utilities"
    const val PROGRAMS = "group_programs"
    const val GAMES = "group_games"
    const val PREFERENCES = "group_preferences"

    // Extra smart folders auto-created when matching apps are installed
    const val COMMS = "group_comms"
    const val MEDIA = "group_media"
    const val WEB = "group_web"
    const val WORK = "group_work"
    const val TRAVEL = "group_travel"
    const val RECENT = "group_recent"

    val defaultIds = listOf(UTILITIES, PROGRAMS, GAMES, PREFERENCES)
    val smartIds = listOf(COMMS, MEDIA, WEB, WORK, TRAVEL)
}

object DefaultWorkspaceIds {
    const val DESK = "ws_desk"
    const val FOCUS = "ws_focus"
    const val PLAY = "ws_play"
}

enum class DisplayMode(val key: String) {
    MONO_1985("mono_1985"),
    INVERTED_CRT("inverted_crt"),
    CLASSIC_31("classic_31");

    companion object {
        fun fromKey(key: String): DisplayMode =
            entries.firstOrNull { it.key == key } ?: MONO_1985
    }
}

enum class WorkspaceThemeOption(val key: String, val label: String) {
    INHERIT("inherit", "GLOBAL"),
    MONO_1985("mono_1985", "MONO"),
    INVERTED_CRT("inverted_crt", "CRT"),
    CLASSIC_31("classic_31", "WIN 3.1");

    fun resolve(globalMode: DisplayMode): DisplayMode = when (this) {
        INHERIT -> globalMode
        MONO_1985 -> DisplayMode.MONO_1985
        INVERTED_CRT -> DisplayMode.INVERTED_CRT
        CLASSIC_31 -> DisplayMode.CLASSIC_31
    }

    companion object {
        fun fromKey(key: String): WorkspaceThemeOption =
            entries.firstOrNull { it.key == key } ?: INHERIT
    }
}

enum class IconMode(val key: String) {
    MONO_DITHER("mono_dither"),
    FULL_COLOR("full_color");

    companion object {
        fun fromKey(key: String): IconMode =
            entries.firstOrNull { it.key == key } ?: MONO_DITHER
    }
}

enum class LabelMode(val key: String) {
    COMPACT("compact"),
    FULL("full");

    companion object {
        fun fromKey(key: String): LabelMode =
            entries.firstOrNull { it.key == key } ?: FULL
    }
}

enum class WindowSymbol(val key: String, val label: String) {
    MAIN("main", "DISK"),
    TOOLS("tools", "TOOL"),
    APPS("apps", "APPS"),
    GAMES("games", "GAME"),
    WEB("web", "NET"),
    MEDIA("media", "MED"),
    WORK("work", "DOC"),
    STAR("star", "STAR");

    companion object {
        fun fromKey(key: String): WindowSymbol =
            entries.firstOrNull { it.key == key } ?: APPS
    }
}

enum class WindowTitleStyle(val key: String, val label: String) {
    SOLID("solid", "SOLID"),
    STRIPED("striped", "LINE"),
    OUTLINED("outlined", "BOX");

    companion object {
        fun fromKey(key: String): WindowTitleStyle =
            entries.firstOrNull { it.key == key } ?: SOLID
    }
}

enum class WindowDensity(val key: String, val label: String) {
    AUTO("auto", "AUTO"),
    COMPACT("compact", "DENSE"),
    LARGE("large", "BIG");

    companion object {
        fun fromKey(key: String): WindowDensity =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class WindowBorderStyle(val key: String, val label: String) {
    THIN("thin", "1PX"),
    CLASSIC("classic", "2PX"),
    BOLD("bold", "3PX");

    companion object {
        fun fromKey(key: String): WindowBorderStyle =
            entries.firstOrNull { it.key == key } ?: CLASSIC
    }
}

data class WindowCustomization(
    val title: String,
    val symbol: WindowSymbol,
    val titleStyle: WindowTitleStyle = WindowTitleStyle.SOLID,
    val density: WindowDensity = WindowDensity.AUTO,
    val borderStyle: WindowBorderStyle = WindowBorderStyle.CLASSIC,
)

data class WorkspaceSpec(
    val title: String,
    val themeOption: WorkspaceThemeOption,
    val windowIds: List<String>,
)

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val componentKey: String,
    val label: String,
    val defaultGroupId: String,
    val colorIcon: ImageBitmap,
    val monoIcon: ImageBitmap,
    val isNew: Boolean = false,
)

enum class WindowSortMode(val key: String, val label: String) {
    ALPHA("alpha", "A–Z"),
    RECENT("recent", "Recent First");

    companion object {
        fun fromKey(key: String): WindowSortMode =
            entries.firstOrNull { it.key == key } ?: ALPHA
    }
}

data class WindowGroupItem(
    val id: String,
    val title: String,
    val symbol: WindowSymbol,
    val titleStyle: WindowTitleStyle,
    val density: WindowDensity,
    val borderStyle: WindowBorderStyle,
    val sortMode: WindowSortMode = WindowSortMode.ALPHA,
    val sortOrder: Int,
    val isMinimized: Boolean,
    val isDefault: Boolean,
    val apps: List<InstalledApp>,
) {
    val isRecentSmartWindow: Boolean get() = id == DefaultGroupIds.RECENT
}

data class ScrollPosition(
    val index: Int = 0,
    val offset: Int = 0,
)

data class WindowPosition(
    val xDp: Float = 0f,
    val yDp: Float = 0f,
    val widthDp: Float = 0f,
    val heightDp: Float = 0f,
)

enum class WindowChromeStyle(val key: String) {
    WIN_10("win_10"),
    WIN_31("win_31");

    companion object {
        fun fromKey(key: String): WindowChromeStyle =
            entries.firstOrNull { it.key == key } ?: WIN_10
    }
}

enum class WorkspaceLayoutMode(val key: String) {
    TILED("tiled"),
    CASCADE("cascade"),
    FREEFORM("freeform");

    companion object {
        fun fromKey(key: String): WorkspaceLayoutMode =
            entries.firstOrNull { it.key == key } ?: TILED
    }
}

data class WorkspaceItem(
    val id: String,
    val title: String,
    val themeOption: WorkspaceThemeOption,
    val windowIds: List<String>,
    val minimizedWindowIds: Set<String> = emptySet(),
    val maximizedWindowId: String? = null,
    val layoutMode: WorkspaceLayoutMode = WorkspaceLayoutMode.TILED,
    val sortOrder: Int,
    val isPreset: Boolean,
)

enum class QuickSlot(val label: String) {
    PHONE("PHONE"),
    MESSAGES("MESSAGES"),
    CAMERA("CAMERA"),
}

data class LauncherPreferences(
    val displayMode: DisplayMode = DisplayMode.MONO_1985,
    val chromeStyle: WindowChromeStyle = WindowChromeStyle.WIN_10,
    val iconMode: IconMode = IconMode.MONO_DITHER,
    val labelMode: LabelMode = LabelMode.FULL,
    val activeWindowId: String? = DefaultGroupIds.UTILITIES,
    val maximizedWindowId: String? = null,
    val activeWorkspaceId: String? = DefaultWorkspaceIds.DESK,
    val isGrandMinimized: Boolean = false,
    val showWallpaperBehindDesk: Boolean = false,
    val quickPhoneKey: String? = null,
    val quickMessagesKey: String? = null,
    val quickCameraKey: String? = null,
)
