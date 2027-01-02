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
import com.hdplayer.core.ai.AiException
import com.hdplayer.core.ai.AiProvider
import com.hdplayer.core.ui.components.HdDropdownMenu
import com.hdplayer.core.ui.components.HdNavBar
import com.hdplayer.core.ui.theme.HdSpacing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private suspend fun check(config: AiConfig): AiException? = try {
    AiClient(config).complete("Reply briefly.", "Say OK")
    null
} catch (e: AiException) {
    e
}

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
    // Model id to result: empty means it works.
    var checks by remember { mutableStateOf(emptyMap<String, AiException?>()) }
    var checking by remember { mutableStateOf<Job?>(null) }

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
                            if (p != provider) {
                                checking?.cancel()
                                provider = p; model = ""; models = emptyList(); checks = emptyMap(); keyDraft = ""; status = ""
                                transcribeModel = p.defaultTranscribeModel
                            }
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
            if (provider.canTranscribe && provider != AiProvider.GEMINI) {
                OutlinedTextField(
                    value = transcribeModel, onValueChange = { transcribeModel = it }, singleLine = true,
                    label = { Text("Transcription model (auto subtitles)") }, modifier = Modifier.fillMaxWidth(),
                )
            }
            if (!provider.canTranscribe) {
                Text("Auto subtitles need Gemini, OpenAI or Groq. Other AI features work with ${provider.label}.", style = MaterialTheme.typography.bodySmall)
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
            if (provider.canTranscribe) {
                OutlinedButton(
                    enabled = !busy && effectiveKey().isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        busy = true
                        status = "Testing auto subtitles…"
                        scope.launch {
                            try {
                                AiClient(draft()).checkTranscription()
                                status = "Auto subtitles work with these settings."
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                status = "Auto subtitles will not work: ${e.message}"
                            } finally {
                                busy = false
                            }
                        }
                    },
                ) { Text("Test auto subtitles") }
            }
            if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodyMedium)

            if (models.isNotEmpty()) {
                if (checking == null) {
                    OutlinedButton(
                        enabled = effectiveKey().isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val config = draft()
                            val all = models
                            checks = emptyMap()
                            checking = scope.launch {
                                try {
                                    for (id in all) {
                                        checks = checks + (id to check(config.copy(model = id)))
                                        // A rejected key fails every model the same way.
                                        if (checks[id]?.code == 401) break
                                    }
                                } finally {
                                    checking = null
                                }
                            }
                        },
                    ) { Text("Test all ${models.size} models") }
                    Text("Sends one tiny request per model, which uses your quota.", style = MaterialTheme.typography.bodySmall)
                } else {
                    OutlinedButton(onClick = { checking?.cancel() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Stop (${checks.size} / ${models.size})")
                    }
                }
                if (checks.isNotEmpty()) {
                    val working = checks.count { it.value == null }
                    Text("$working of ${checks.size} work for text. Tap one to select it, then Save.")
                    checks.entries.sortedBy { if (it.value == null) 0 else 1 }.forEach { (id, error) ->
                        TextButton(onClick = { model = id }, enabled = error == null, modifier = Modifier.fillMaxWidth()) {
                            val mark = when {
                                error == null -> "✅"
                                error.isTemporary -> "⏳"
                                else -> "❌"
                            }
                            Text(
                                "$mark $id" + if (error == null) "" else "\n${error.message}",
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
