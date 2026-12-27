package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.configureAppCheck
import com.example.data.model.DisplayMode
import com.example.ui.DeskLauncherScreen
import com.example.ui.LauncherEffect
import com.example.ui.LauncherViewModel
import com.example.ui.theme.DeskLauncherTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before setContent, ViewModels, or any Firebase call.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val aiSortState by viewModel.aiSortState.collectAsStateWithLifecycle()
            var statusMessage by remember { mutableStateOf<String?>(null) }

            val activeMode = state.effectiveDisplayMode
            val isWin31Chrome = state.prefs.chromeStyle == com.example.data.model.WindowChromeStyle.WIN_31
            val isTransparentBars = state.prefs.isGrandMinimized || state.prefs.showWallpaperBehindDesk
            LaunchedEffect(activeMode, isWin31Chrome, isTransparentBars) {
                when {
                    isTransparentBars -> {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        )
                    }
                    isWin31Chrome || activeMode == DisplayMode.CLASSIC_31 -> {
                        val barColor = android.graphics.Color.parseColor("#C0C0C0")
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.light(barColor, barColor),
                            navigationBarStyle = SystemBarStyle.light(barColor, barColor),
                        )
                    }
                    activeMode == DisplayMode.INVERTED_CRT -> {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
                            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
                        )
                    }
                    else -> {
                        val barColor = android.graphics.Color.WHITE
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.light(barColor, barColor),
                            navigationBarStyle = SystemBarStyle.light(barColor, barColor),
                        )
                    }
                }
            }

            LaunchedEffect(Unit) {
                viewModel.effects.collect { effect ->
                    when (effect) {
                        is LauncherEffect.ShowMessage -> statusMessage = effect.text
                        is LauncherEffect.OpenIntent -> {
                            runCatching { startActivity(effect.intent) }
                                .onFailure {
                                    statusMessage = getString(R.string.msg_home_settings_error)
                                }
                        }
                    }
                }
            }

            LaunchedEffect(statusMessage) {
                if (statusMessage != null) {
                    delay(2600L)
                    statusMessage = null
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshDefaultHomeStatus()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)

                val packageReceiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        viewModel.refreshApps()
                    }
                }
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_PACKAGE_ADDED)
                    addAction(Intent.ACTION_PACKAGE_REMOVED)
                    addAction(Intent.ACTION_PACKAGE_REPLACED)
                    addDataScheme("package")
                }
                ContextCompat.registerReceiver(
                    this@MainActivity,
                    packageReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED,
                )

                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    runCatching { unregisterReceiver(packageReceiver) }
                }
            }

            DeskLauncherTheme(
                displayMode = activeMode,
                chromeStyle = state.prefs.chromeStyle,
            ) {
                DeskLauncherScreen(
                    state = state,
                    statusMessage = statusMessage,
                    onSelectWorkspace = viewModel::selectWorkspace,
                    onCreateWorkspace = viewModel::createWorkspace,
                    onUpdateWorkspace = viewModel::updateWorkspace,
                    onDeleteWorkspace = viewModel::deleteWorkspace,
                    aiSortState = aiSortState,
                    onRunAiSmartSort = viewModel::runAiSmartSort,
                    onApplyAiSortPlan = viewModel::applyAiSortPlan,
                    onDismissAiSort = viewModel::dismissAiSort,
                    onAutoSort = viewModel::safeAutoSort,
                    onSetGrandMinimized = viewModel::setGrandMinimized,
                    onSetShowWallpaper = viewModel::setShowWallpaperBehindDesk,
                    onQuickSlotClick = viewModel::launchQuickSlot,
                    onSetQuickSlotApp = viewModel::setQuickSlotApp,
                    onFocusWindow = viewModel::focusWindow,
                    onToggleMaximizeWindow = viewModel::toggleMaximizeWindow,
                    onRestoreFromMaximize = viewModel::restoreFromMaximize,
                    onMinimizeWindow = viewModel::minimizeWindow,
                    onRestoreWindow = viewModel::restoreWindow,
                    onTileAll = viewModel::tileAllWindows,
                    onCascadeAll = viewModel::cascadeAllWindows,
                    onFreeformAll = viewModel::freeformAllWindows,
                    onSaveWindowPosition = viewModel::saveWindowPosition,
                    onEnterFreeformWithPositions = viewModel::enterFreeformWithPositions,
                    onSaveScrollPosition = viewModel::saveScrollPosition,
                    onMinimizeAll = viewModel::minimizeAllWindows,
                    onCreateWindow = viewModel::createWindow,
                    onCustomizeWindow = viewModel::customizeWindow,
                    onSetWindowSortMode = viewModel::setWindowSortMode,
                    onReorderWindow = viewModel::reorderWindow,
                    onDeleteWindow = viewModel::deleteWindow,
                    onAssignApps = viewModel::assignAppsToWindow,
                    onMoveApp = viewModel::moveAppToWindow,
                    onRemoveApp = viewModel::removeAppFromWindow,
                    onLaunchApp = viewModel::launchApp,
                    onLaunchMostRecentApp = viewModel::launchMostRecentApp,
                    onOpenAppInfo = viewModel::openAppInfo,
                    onRefreshApps = viewModel::refreshApps,
                    onSetDisplayMode = viewModel::setDisplayMode,
                    onSetChromeStyle = viewModel::setChromeStyle,
                    onSetIconMode = viewModel::setIconMode,
                    onSetLabelMode = viewModel::setLabelMode,
                    onSetDefaultHome = viewModel::requestSetDefaultHome,
                    onResetDefaults = viewModel::resetToFourDefaults,
                )
            }
        }
    }
}
