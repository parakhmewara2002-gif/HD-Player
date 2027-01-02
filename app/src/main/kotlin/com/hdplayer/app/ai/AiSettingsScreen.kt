package com.hdplayer.app.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.hdplayer.core.ai.AiClient
import com.hdplayer.core.ai.AiConfig
import com.hdplayer.core.ai.AiProvider
import com.hdplayer.core.ui.components.HdDropdownMenu
import com.hdplayer.core.ui.components.HdNavBar
import com.hdplayer.core.ui.theme.HdSpacing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { AiSettingsStore(context) }
    val scope = rememberCoroutineScope()

    var provider by remember { mutableStateOf(store.provider) }
    var savedKey by remember { mutableStateOf(store.apiKey()) }
    var keyDraft by remember { mutableStateOf("") }
    var model by remember { mutableStateOf(store.model) }
    var baseUrl by remember { mutableStateOf(store.baseUrl) }
    var transcribeModel by remember { mutableStateOf(store.transcribeModel) }
    var models by remember { mutableStateOf(emptyList<String>()) }
    var providerMenu by remember { mutableStateOf(false) }
    var modelMenu by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    // A saved key belongs to one provider and address; never send it anywhere else.
    fun effectiveKey(): String = keyDraft.trim().ifBlank {
        val sameTarget = provider == store.provider && (provider != AiProvider.CUSTOM || baseUrl.trim() == store.baseUrl)
        if (sameTarget) savedKey else ""
    }

    fun draft() = AiConfig(
        provider, effectiveKey(), model.trim(),
        if (provider == AiProvider.CUSTOM) baseUrl.trim() else provider.baseUrl,
        transcribeModel.trim(),
    )

    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("AI Features") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(HdSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HdSpacing.sm),
        ) {
            Text(
                "Use your own API key. Nothing is sent until you start an AI action. Then subtitle text, " +
                    "audio (auto subtitles) or a file name goes to the provider you choose, and any cost is " +
                    "billed to your key. Private Vault files are never sent.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column {
                OutlinedButton(onClick = { providerMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("Provider: ${provider.label}") }
                HdDropdownMenu(expanded = providerMenu, onDismissRequest = { providerMenu = false }) {
                    AiProvider.entries.forEach { p ->
                        DropdownMenuItem(text = { Text(p.label) }, onClick = {
                            providerMenu = false
                            if (p != provider) { provider = p; model = ""; models = emptyList(); keyDraft = ""; status = "" }
                        })
                    }
                }
            }
            if (provider == AiProvider.CUSTOM) {
                OutlinedTextField(
                    value = baseUrl, onValueChange = { baseUrl = it }, singleLine = true,
                    label = { Text("Server address (https://…/v1)") }, modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = keyDraft, onValueChange = { keyDraft = it }, singleLine = true,
                label = { Text(if (savedKey.isNotBlank() && provider == store.provider) "API key saved (type to replace)" else "API key") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                enabled = !busy && effectiveKey().isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    busy = true
                    status = "Testing…"
                    scope.launch {
                        try {
                            models = AiClient(draft()).listModels()
                            status = "Key works. Choose a model, then Save."
                            modelMenu = models.isNotEmpty()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            status = e.message ?: "Test failed."
                        } finally {
                            busy = false
                        }
                    }
                },
            ) { Text("Test key and load models") }
            Column {
                OutlinedTextField(
                    value = model, onValueChange = { model = it }, singleLine = true,
                    label = { Text("Model") }, modifier = Modifier.fillMaxWidth(),
                )
                if (models.isNotEmpty()) TextButton(onClick = { modelMenu = true }) { Text("Choose from list (${models.size})") }
                HdDropdownMenu(expanded = modelMenu, onDismissRequest = { modelMenu = false }) {
                    models.forEach { m -> DropdownMenuItem(text = { Text(m) }, onClick = { model = m; modelMenu = false }) }
                }
            }
            if (provider == AiProvider.OPENAI || provider == AiProvider.CUSTOM) {
                OutlinedTextField(
                    value = transcribeModel, onValueChange = { transcribeModel = it }, singleLine = true,
                    label = { Text("Transcription model (auto subtitles)") }, modifier = Modifier.fillMaxWidth(),
                )
            }
            if (!provider.canTranscribe) {
                Text("${provider.label} cannot do auto subtitles. All other AI features work.", style = MaterialTheme.typography.bodySmall)
            }
            Button(
                enabled = effectiveKey().isNotBlank() && model.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val config = draft()
                    status = runCatching { store.save(config) }.fold(
                        onSuccess = { savedKey = config.apiKey; keyDraft = ""; "Saved." },
                        onFailure = { "Could not save the key on this phone." },
                    )
                },
            ) { Text("Save") }
            if (savedKey.isNotBlank()) {
                TextButton(onClick = { store.clear(); savedKey = ""; keyDraft = ""; status = "Key removed." }) { Text("Remove key") }
            }
            if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
