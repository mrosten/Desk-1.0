package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "window_groups")
data class WindowGroupEntity(
    @PrimaryKey val id: String,
    val title: String,
    val symbolKey: String,
    val sortOrder: Int,
    val isMinimized: Boolean = false,
    val isDefault: Boolean = false,
    val titleStyleKey: String = "solid",
    val densityKey: String = "auto",
    val borderStyleKey: String = "classic",
    val sortModeKey: String = "alpha",
)

@Entity(tableName = "app_assignments")
data class AppAssignmentEntity(
    @PrimaryKey val componentKey: String,
    val packageName: String,
    val groupId: String,
    val sortOrder: Int = 0,
    val isHidden: Boolean = false,
    val isNewBadge: Boolean = false,
)

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val title: String,
    val displayModeKey: String = "inherit",
    val windowIdsCsv: String,
    val minimizedWindowIdsCsv: String = "",
    val maximizedWindowId: String? = null,
    val layoutModeKey: String = "tiled",
    val sortOrder: Int,
    val isPreset: Boolean = false,
)

@Entity(tableName = "scroll_states")
data class ScrollStateEntity(
    @PrimaryKey val key: String,
    val firstIndex: Int = 0,
    val firstOffset: Int = 0,
)

@Entity(tableName = "window_positions")
data class WindowPositionEntity(
    @PrimaryKey val key: String,
    val xDp: Float = 0f,
    val yDp: Float = 0f,
    val widthDp: Float = 0f,
    val heightDp: Float = 0f,
)

@Entity(tableName = "app_launches")
data class AppLaunchEntity(
    @PrimaryKey val componentKey: String,
    val lastLaunchedAt: Long = 0L,
)

@Entity(tableName = "launcher_prefs")
data class LauncherPrefsEntity(
    @PrimaryKey val id: Int = 1,
    val displayModeKey: String = "mono_1985",
    val chromeStyleKey: String = "win_10",
    val iconModeKey: String = "mono_dither",
    val labelModeKey: String = "full",
    val activeWindowId: String? = null,
    val maximizedWindowId: String? = null,
    val activeWorkspaceId: String? = null,
    val isGrandMinimized: Boolean = false,
    val showWallpaperBehindDesk: Boolean = false,
    val quickPhoneKey: String? = null,
    val quickMessagesKey: String? = null,
    val quickCameraKey: String? = null,
    val seeded: Boolean = false,
)
