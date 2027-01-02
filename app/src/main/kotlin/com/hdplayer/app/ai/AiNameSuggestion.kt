package com.hdplayer.app.ai

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.hdplayer.core.ai.AiClient
import com.hdplayer.core.ai.AiException
import com.hdplayer.core.ai.AiFeatures
import kotlinx.coroutines.launch

/** Only fills the rename box; the user still has to press Rename. */
@Composable
fun AiNameSuggestion(fileName: String, onSuggestion: (String) -> Unit) {
    val context = LocalContext.current
    val config = remember { AiSettingsStore(context).config() } ?: return
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    TextButton(enabled = !busy, onClick = {
        busy = true
        error = ""
        scope.launch {
            try {
                onSuggestion(AiFeatures.cleanFileName(AiClient(config), fileName))
            } catch (e: AiException) {
                error = e.message.orEmpty()
            } finally {
                busy = false
            }
        }
    }) { Text(if (busy) "Asking ${config.provider.label}…" else "Suggest a clean name with AI") }
    if (error.isNotBlank()) Text(error, style = MaterialTheme.typography.bodySmall)
}
