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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.ai.AiSortUiState
import com.example.data.ai.AiSuggestedWindow
import com.example.data.ai.readDebugAppCheckToken
import com.example.data.model.InstalledApp
import com.example.ui.theme.LocalDeskPalette
import kotlinx.coroutines.delay

@Composable
fun AiSmartSortDialog(
    state: AiSortUiState,
    allApps: List<InstalledApp>,
    onRetry: () -> Unit,
    onApply: (List<AiSuggestedWindow>, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalDeskPalette.current
    val appsByKey = remember(allApps) { allApps.associateBy { it.componentKey } }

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
                        text = "AI SMART SORT",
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
                    when (state) {
                        AiSortUiState.Idle,
                        AiSortUiState.Loading,
                        -> {
                            var dots by remember { mutableStateOf(0) }
                            LaunchedEffect(Unit) {
                                while (true) {
                                    delay(350L)
                                    dots = (dots + 1) % 4
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.windowBg)
                                    .border(1.5.dp, palette.border)
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                RetroLogoEmblem(color = palette.windowText, sizeDp = 28.dp)
                                Text(
                                    text = "SORTING ${allApps.size} APPS" + ".".repeat(dots),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.windowText,
                                )
                                Text(
                                    text = "Gemini is suggesting category windows and titles. Nothing changes until you apply.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.windowText.copy(alpha = 0.78f),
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
                                    modifier = Modifier.testTag("ai_sort_cancel_button"),
                                )
                            }
                        }

                        is AiSortUiState.Error -> {
                            val context = LocalContext.current
                            var copiedToken by remember { mutableStateOf(false) }
                            val showCopyDebugToken = BuildConfig.DEBUG && state.message.contains("403")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.windowBg)
                                    .border(1.5.dp, palette.border)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "AI SORT FAILED",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.windowText,
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.windowText,
                                )
                                if (showCopyDebugToken) {
                                    Text(
                                        text = "Add this device token in Firebase Console -> App Check -> Apps -> com.aistudio.retrodesk.qvnkbm -> Manage debug tokens.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.windowText.copy(alpha = 0.78f),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                if (showCopyDebugToken) {
                                    RetroButton(
                                        text = if (copiedToken) "COPIED!" else "COPY TOKEN",
                                        compactVisual = true,
                                        onClick = {
                                            val token = readDebugAppCheckToken(context)
                                            if (!token.isNullOrBlank()) {
                                                val cm = context.getSystemService(ClipboardManager::class.java)
                                                cm?.setPrimaryClip(ClipData.newPlainText("App Check Debug Token", token))
                                                copiedToken = true
                                            }
                                        },
                                        modifier = Modifier.testTag("ai_sort_copy_token_button"),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                RetroButton(
                                    text = "CLOSE",
                                    compactVisual = showCopyDebugToken,
                                    onClick = onDismiss,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                RetroButton(
                                    text = "RETRY",
                                    primary = true,
                                    compactVisual = showCopyDebugToken,
                                    onClick = onRetry,
                                    modifier = Modifier.testTag("ai_sort_retry_button"),
                                )
                            }
                        }

                        is AiSortUiState.Ready -> {
                            var editableWindows by remember(state.plan) {
                                mutableStateOf(state.plan.windows)
                            }
                            var attachNewToWorkspace by remember { mutableStateOf(true) }
                            val selectedCount = editableWindows.count { it.selected }
                            val totalAppsSelected = editableWindows.filter { it.selected }.sumOf { it.appKeys.size }

                            Text(
                                text = state.plan.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.menuText,
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            if (editableWindows.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(palette.windowBg)
                                        .border(1.5.dp, palette.border)
                                        .padding(16.dp),
                                ) {
                                    Text(
                                        text = "No new window suggestions returned.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.windowText,
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 120.dp, max = 330.dp)
                                        .background(palette.windowBg)
                                        .border(1.5.dp, palette.border),
                                ) {
                                    itemsIndexed(
                                        items = editableWindows,
                                        key = { _, item -> item.id },
                                    ) { idx, win ->
                                        val previewLabels = win.appKeys
                                            .mapNotNull { appsByKey[it]?.label }
                                            .joinToString(", ")

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (win.selected) {
                                                        palette.selectionBg.copy(alpha = 0.1f)
                                                    } else {
                                                        palette.windowBg
                                                    }
                                                )
                                                .padding(horizontal = 8.dp, vertical = 8.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .clickable(role = Role.Checkbox) {
                                                            editableWindows = editableWindows.toMutableList().apply {
                                                                this[idx] = win.copy(selected = !win.selected)
                                                            }
                                                        }
                                                        .padding(end = 4.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = if (win.selected) "[■]" else "[ ]",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = palette.windowText,
                                                    )
                                                }
                                                RetroPixelSymbol(
                                                    symbol = win.symbol,
                                                    color = palette.windowText,
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .background(palette.windowBg)
                                                        .border(1.dp, palette.border)
                                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                                ) {
                                                    BasicTextField(
                                                        value = win.title,
                                                        onValueChange = { next ->
                                                            if (next.length <= 24) {
                                                                editableWindows = editableWindows.toMutableList().apply {
                                                                    this[idx] = win.copy(title = next)
                                                                }
                                                            }
                                                        },
                                                        enabled = win.isNewWindow,
                                                        singleLine = true,
                                                        textStyle = MaterialTheme.typography.titleMedium.copy(
                                                            color = palette.windowText,
                                                        ),
                                                        cursorBrush = SolidColor(palette.windowText),
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .background(
                                                            if (win.isNewWindow) palette.activeTitleBg else palette.chromeBg
                                                        )
                                                        .border(1.dp, palette.border)
                                                        .padding(horizontal = 5.dp, vertical = 2.dp),
                                                ) {
                                                    Text(
                                                        text = if (win.isNewWindow) "NEW" else "USE",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (win.isNewWindow) palette.activeTitleText else palette.chromeText,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${win.appKeys.size}: $previewLabels",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.windowText.copy(alpha = 0.78f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(start = 34.dp),
                                            )
                                        }
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = palette.border.copy(alpha = 0.3f),
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clickable(role = Role.Checkbox) {
                                        attachNewToWorkspace = !attachNewToWorkspace
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (attachNewToWorkspace) "[■]" else "[ ]",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.menuText,
                                )
                                Text(
                                    text = "Add new windows to current workspace",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.menuText,
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "$selectedCount win · $totalAppsSelected apps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.menuText.copy(alpha = 0.8f),
                                )
                                Row {
                                    RetroButton(
                                        text = stringResource(R.string.btn_cancel),
                                        compactVisual = true,
                                        onClick = onDismiss,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    RetroButton(
                                        text = "APPLY PLAN",
                                        primary = true,
                                        compactVisual = true,
                                        enabled = selectedCount > 0,
                                        onClick = {
                                            onApply(
                                                editableWindows.filter { it.selected },
                                                attachNewToWorkspace,
                                            )
                                        },
                                        modifier = Modifier.testTag("ai_sort_apply_button"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
