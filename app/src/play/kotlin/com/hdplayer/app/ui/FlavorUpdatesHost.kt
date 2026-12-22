package com.hdplayer.app.ui

import androidx.compose.runtime.Composable
import com.hdplayer.core.common.update.UpdateChecker

@Composable
fun FlavorUpdatesHost(
    updateChecker: UpdateChecker,
    onBack: () -> Unit,
) {
    // Hidden in play/offline flavor.
    onBack()
}
