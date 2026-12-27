package com.example.data.system

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.model.DefaultGroupIds
import com.example.data.model.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppScanner(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    suspend fun scanLaunchableApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }

        val selfPackage = context.packageName
        val seen = HashSet<String>()
        val results = ArrayList<InstalledApp>(resolveInfos.size)

        for (ri in resolveInfos) {
            val activityInfo = ri.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == selfPackage) continue
            val act = activityInfo.name ?: continue
            val componentKey = "$pkg/$act"
            if (!seen.add(componentKey)) continue

            val label = runCatching { ri.loadLabel(packageManager)?.toString()?.trim() }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?: pkg.substringAfterLast('.')

            val drawable = runCatching { ri.loadIcon(packageManager) }
                .getOrNull()
                ?: packageManager.defaultActivityIcon

            val colorRaw = AppIconDitherer.renderColorBitmap(drawable, sizePx = 96)
            val monoImg = AppIconDitherer.toMonoDitherImageBitmap(colorRaw, targetSizePx = 44)
            val colorImg = colorRaw.asImageBitmap()

            val defaultGroup = classifySmartGroup(activityInfo.applicationInfo, label, pkg)

            results.add(
                InstalledApp(
                    packageName = pkg,
                    activityName = act,
                    componentKey = componentKey,
                    label = label,
                    defaultGroupId = defaultGroup,
                    colorIcon = colorImg,
                    monoIcon = monoImg,
                )
            )
        }

        results.sortedBy { it.label.lowercase() }
    }

    private fun classifySmartGroup(
        appInfo: ApplicationInfo?,
        label: String,
        pkg: String,
    ): String {
        val lowerLabel = label.lowercase()
        val lowerPkg = pkg.lowercase()

        // Games
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            if (appInfo.category == ApplicationInfo.CATEGORY_GAME) return DefaultGroupIds.GAMES
        }
        if (matchesAny(lowerLabel, lowerPkg, listOf(
                "game", "chess", "solitaire", "tetris", "sudoku", "minecraft", "roblox",
                "puzzle", "arcade", "play games", "candy", "clash",
            ))
        ) return DefaultGroupIds.GAMES

        // Preferences / System config
        if (matchesAny(lowerLabel, lowerPkg, listOf(
                "setting", "preference", "config", "security", "privacy", "device care",
                "digital wellbeing", "play store", "vending", "sim toolkit", "updater",
                "system", "account", "accessibility", "wifi", "bluetooth", "theme", "wallpaper",
                "control", "admin",
            ))
        ) return DefaultGroupIds.PREFERENCES

        // Comms
        if (matchesAny(lowerLabel, lowerPkg, listOf(
                "phone", "dialer", "contact", "message", "sms", "mms", "mail", "gmail", "email",
                "whatsapp", "telegram", "signal", "slack", "discord", "chat", "messenger", "meet",
                "zoom", "teams", "telecom", "voice",
            ))
        ) return DefaultGroupIds.COMMS

        // Web
        if (matchesAny(lowerLabel, lowerPkg, listOf(
                "chrome", "browser", "firefox", "edge", "brave", "opera", "safari", "duckduckgo",
                "search", "reddit", "twitter", "threads", "bluesky", "news", "rss",
            ))
        ) return DefaultGroupIds.WEB

        // Media
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            if (appInfo.category == ApplicationInfo.CATEGORY_AUDIO ||
                appInfo.category == ApplicationInfo.CATEGORY_VIDEO ||
                appInfo.category == ApplicationInfo.CATEGORY_IMAGE
            ) return DefaultGroupIds.MEDIA
        }
        if (matchesAny(lowerLabel, lowerPkg, listOf(
                "camera", "photo", "gallery", "video", "youtube", "music", "spotify", "podcast",
                "vlc", "netflix", "twitch", "tiktok", "instagram", "audio", "recorder", "radio",
                "player", "movies", "tv",
            ))
        ) return DefaultGroupIds.MEDIA

        // Work / Productivity
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            if (appInfo.category == ApplicationInfo.CATEGORY_PRODUCTIVITY) return DefaultGroupIds.WORK
        }
        if (matchesAny(lowerLabel, lowerPkg, listOf(
                "docs", "sheets", "slides", "drive", "word", "excel", "powerpoint", "notion",
                "obsidian", "keep", "note", "task", "todo", "calendar", "trello", "jira",
                "pdf", "office", "workspace", "dropbox", "onedrive", "slack", "bank", "wallet",
            ))
        ) return DefaultGroupIds.WORK

        // Travel & Maps
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            if (appInfo.category == ApplicationInfo.CATEGORY_MAPS) return DefaultGroupIds.TRAVEL
        }
        if (matchesAny(lowerLabel, lowerPkg, listOf(
                "map", "uber", "lyft", "transit", "waze", "flight", "airbnb", "booking", "hotel",
                "travel", "gps", "navigation", "trip", "rail", "airline",
            ))
        ) return DefaultGroupIds.TRAVEL

        // Utilities
        if (matchesAny(lowerLabel, lowerPkg, listOf(
                "clock", "alarm", "calculator", "calc", "file", "weather", "compass",
                "flashlight", "torch", "timer", "stopwatch", "deskclock", "documents",
                "downloads", "sound", "scanner", "backup", "zip", "translate", "terminal",
            ))
        ) return DefaultGroupIds.UTILITIES

        return DefaultGroupIds.PROGRAMS
    }

    private fun matchesAny(label: String, pkg: String, keywords: List<String>): Boolean {
        return keywords.any { label.contains(it) || pkg.contains(it) }
    }

    fun launchApp(app: InstalledApp): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            val fallback = packageManager.getLaunchIntentForPackage(app.packageName)
            if (fallback != null) {
                runCatching {
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                    true
                }.getOrDefault(false)
            } else {
                false
            }
        }
    }

    fun launchQuickSlot(slot: com.example.data.model.QuickSlot): Boolean {
        val candidates: List<Intent> = when (slot) {
            com.example.data.model.QuickSlot.PHONE -> listOf(
                Intent(Intent.ACTION_DIAL),
            )
            com.example.data.model.QuickSlot.MESSAGES -> listOf(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            )
            com.example.data.model.QuickSlot.CAMERA -> listOf(
                Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE),
            )
        }
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val ok = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    fun openAppInfo(packageName: String): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun isDefaultHome(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    fun buildSetDefaultHomeIntent(): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }
}
