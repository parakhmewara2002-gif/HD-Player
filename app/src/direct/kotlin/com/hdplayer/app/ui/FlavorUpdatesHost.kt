package com.hdplayer.app.ui

import androidx.compose.runtime.Composable
import com.hdplayer.core.common.update.UpdateChecker
import com.hdplayer.feature.updater.AppUpdatesScreen

@Composable
fun FlavorUpdatesHost(
    updateChecker: UpdateChecker,
    onBack: () -> Unit,
) {
    AppUpdatesScreen(updateChecker = updateChecker, onBack = onBack)
}
