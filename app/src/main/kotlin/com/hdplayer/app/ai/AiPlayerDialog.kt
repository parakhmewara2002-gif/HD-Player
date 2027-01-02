package com.hdplayer.app.ai

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hdplayer.core.ai.AiClient
import com.hdplayer.core.ai.AiException
import com.hdplayer.core.ai.AiFeatures
import com.hdplayer.core.ai.Chapter
import com.hdplayer.core.ai.SrtWriter
import com.hdplayer.core.ai.TimedText
import com.hdplayer.core.common.Formatters
import com.hdplayer.core.database.SubtitleAssociationDao
import com.hdplayer.core.database.SubtitleAssociationEntity
import com.hdplayer.core.subtitles.SubtitleCue
import com.hdplayer.core.subtitles.SubtitleFormat
import com.hdplayer.core.subtitles.SubtitleParser
import com.hdplayer.core.ui.components.HdAlertDialog
import com.hdplayer.core.ui.components.HdDropdownMenu
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val LANGUAGES = listOf(
    "Hindi", "English", "Bengali", "Marathi", "Tamil", "Telugu", "Gujarati", "Punjabi", "Urdu",
    "Spanish", "French", "Arabic", "Portuguese", "Russian", "Indonesian", "Japanese", "Korean",
)

/** Closing the dialog cancels whatever is running. */
@Composable
fun AiPlayerDialog(
    uriString: String,
    cues: List<SubtitleCue>,
    subtitleAssocDao: SubtitleAssociationDao,
    onSubtitle: (uri: String, cues: List<SubtitleCue>) -> Unit,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val config = remember { AiSettingsStore(context).config() }
    val scope = rememberCoroutineScope()
    val currentUri by rememberUpdatedState(uriString)
    var job by remember { mutableStateOf<Job?>(null) }
    var status by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("Hindi") }
    var languageMenu by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<Chapter>()) }
    val busy = job != null
    val timed = cues.map { TimedText(it.startMs, it.endMs, it.text) }

    fun run(label: String, block: suspend (AiClient) -> Unit) {
        val ready = config ?: return
        status = label
        summary = ""
        results = emptyList()
        job = scope.launch {
            try {
                block(AiClient(ready))
            } catch (e: CancellationException) {
                throw e
            } catch (e: AiException) {
                status = e.message.orEmpty()
            } catch (e: Exception) {
                status = "Something went wrong (${e.javaClass.simpleName})."
            } finally {
                job = null
            }
        }
    }

    /** Saves beside the app's data and links it to the video it was made for, even if the queue moved on. */
    suspend fun use(target: String, name: String, result: List<TimedText>) {
        val file = withContext(Dispatchers.IO) {
            File(context.filesDir, "ai_subs").apply { mkdirs() }.resolve(name).apply { writeText(SrtWriter.write(result)) }
        }
        link(subtitleAssocDao, target, file)
        if (target == currentUri) {
            onSubtitle(Uri.fromFile(file).toString(), result.map { SubtitleCue(it.startMs, it.endMs, it.text) })
        }
    }

    HdAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("AI features") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (config == null) {
                    Text("Add your API key first: Settings → AI Features.")
                    return@Column
                }
                Text(
                    "Subtitle text or audio is sent to ${config.provider.label} and billed to your key.",
                    style = MaterialTheme.typography.bodySmall,
                )
                // Kept at the top so progress and errors are never hidden below the buttons.
                if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                if (status.isNotBlank()) Text(status)
                if (!config.provider.canTranscribe) {
                    Text("Auto subtitles need a Gemini, OpenAI or Groq key.", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = { languageMenu = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Language: $language") }
                HdDropdownMenu(expanded = languageMenu, onDismissRequest = { languageMenu = false }) {
                    LANGUAGES.forEach { l -> DropdownMenuItem(text = { Text(l) }, onClick = { language = l; languageMenu = false }) }
                }
                Button(enabled = !busy && cues.isNotEmpty(), modifier = Modifier.fillMaxWidth(), onClick = {
                    val target = uriString
                    val source = timed
                    run("Translating…") { client ->
                        val name = fileName(target, language + source.joinToString { it.text })
                        val cached = File(context.filesDir, "ai_subs").resolve(name)
                        if (cached.exists()) {
                            link(subtitleAssocDao, target, cached)
                            val text = withContext(Dispatchers.IO) { cached.readText() }
                            if (target == currentUri) {
                                onSubtitle(Uri.fromFile(cached).toString(), SubtitleParser.parse(text, SubtitleFormat.SRT))
                            }
                        } else {
                            val translated = AiFeatures.translate(client, source.map { it.text }, language) { done, total ->
                                status = "Translating… $done / $total lines"
                            }
                            use(target, name, source.mapIndexed { i, c -> c.copy(text = translated[i]) })
                        }
                        status = "Translated subtitles are on."
                    }
                }) { Text("Translate subtitles") }
                Button(enabled = !busy && config.provider.canTranscribe, modifier = Modifier.fillMaxWidth(), onClick = {
                    val target = uriString
                    run("Reading audio…") { client ->
                        val made = mutableListOf<TimedText>()
                        val clipMs = if (client.transcriptHasTimestamps) 60_000L else 8_000L
                        val name = fileName(target, "auto")
                        try {
                            AudioClips.forEach(context, Uri.parse(target), clipMs) { start, wav, length, total ->
                                status = "Listening… ${Formatters.formatDuration(start)}" +
                                    if (total > 0) " / ${Formatters.formatDuration(total)}" else ""
                                val part = retryOnce { client.transcribe(wav, length) }
                                made += part.map { TimedText(start + it.startMs, start + it.endMs, it.text) }
                            }
                        } catch (e: AiException) {
                            // Keep what was already paid for.
                            if (made.isEmpty()) throw e
                            use(target, name, made)
                            throw AiException("Stopped early, partial subtitles are on. ${e.message}")
                        }
                        if (made.isEmpty()) throw AiException("No speech found.")
                        use(target, name, made)
                        status = "Auto subtitles are on."
                    }
                }) { Text("Create subtitles from audio") }
                Button(enabled = !busy && cues.isNotEmpty(), modifier = Modifier.fillMaxWidth(), onClick = {
                    run("Summarizing…") { client ->
                        val made = AiFeatures.summarize(client, timed, language)
                        summary = made.text
                        results = made.chapters
                        status = ""
                    }
                }) { Text("Summary and chapters") }
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true, enabled = !busy,
                    label = { Text("Find a scene or dialogue") }, modifier = Modifier.fillMaxWidth(),
                )
                Button(enabled = !busy && cues.isNotEmpty() && query.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
                    run("Searching…") { client ->
                        results = AiFeatures.search(client, timed, query.trim())
                        status = if (results.isEmpty()) "Nothing matched." else ""
                    }
                }) { Text("Search") }
                if (cues.isEmpty()) {
                    Text("Translate, summary and search need a subtitle file. Open one, or create subtitles from audio.", style = MaterialTheme.typography.bodySmall)
                }
                if (summary.isNotBlank()) Text(summary)
                results.forEach { r ->
                    TextButton(onClick = { onSeek(r.startMs); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                        Text("${Formatters.formatDuration(r.startMs)}  ${r.title}", modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(if (busy) "Cancel" else "Close") } },
    )
}

private suspend fun <T> retryOnce(block: suspend () -> T): T = try {
    block()
} catch (e: AiException) {
    if (!e.isTemporary) throw e
    delay(20_000)
    block()
}

private fun fileName(uri: String, variant: String): String =
    MessageDigest.getInstance("SHA-256").digest("$uri\n$variant".toByteArray())
        .take(16).joinToString("") { "%02x".format(it) } + ".srt"

private suspend fun link(dao: SubtitleAssociationDao, videoUri: String, file: File) {
    dao.upsert(
        SubtitleAssociationEntity(
            contentUri = videoUri,
            subtitleUri = Uri.fromFile(file).toString(),
            enabled = true,
            delayMs = dao.getForVideo(videoUri)?.delayMs ?: 0L,
            encoding = "UTF-8",
        )
    )
}
