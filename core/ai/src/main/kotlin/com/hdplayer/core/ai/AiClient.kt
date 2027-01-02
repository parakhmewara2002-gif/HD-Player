package com.hdplayer.core.ai

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

class HttpRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String>,
    val body: ByteArray? = null,
)

class HttpResponse(val code: Int, val body: String)

fun interface HttpTransport {
    fun execute(request: HttpRequest): HttpResponse
}

/** Plain HTTPS transport. Redirects are off so the API key is never forwarded to another host. */
object UrlConnectionTransport : HttpTransport {
    override fun execute(request: HttpRequest): HttpResponse {
        val conn = URL(request.url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = request.method
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 20_000
            conn.readTimeout = 180_000
            request.headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            request.body?.let { body ->
                conn.doOutput = true
                conn.setFixedLengthStreamingMode(body.size)
                conn.outputStream.use { it.write(body) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            return HttpResponse(code, stream?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty())
        } finally {
            conn.disconnect()
        }
    }
}

class AiClient(
    private val config: AiConfig,
    private val transport: HttpTransport = UrlConnectionTransport,
) {
    private val base = config.baseUrl.trim().trimEnd('/')

    /** Model ids this key can use. Doubles as the "Test key" check. */
    suspend fun listModels(): List<String> {
        val url = when (config.provider) {
            AiProvider.GEMINI -> "$base/models?pageSize=200"
            AiProvider.CLAUDE -> "$base/models?limit=200"
            else -> "$base/models"
        }
        val root = send(HttpRequest("GET", url, authHeaders()))
        return if (config.provider == AiProvider.GEMINI) {
            root.array("models")
                .filter { m -> m.array("supportedGenerationMethods").any { it.string() == "generateContent" } }
                .mapNotNull { it.field("name").string()?.removePrefix("models/") }
        } else {
            // Most servers wrap the list in "data"; Together returns a bare array.
            ((root as? JsonArray) ?: root.array("data")).mapNotNull { it.field("id").string() }
        }.sorted()
    }

    /** One system + user turn, returning the model's text. */
    suspend fun complete(system: String, user: String): String {
        requireModel()
        val text = when (config.provider) {
            AiProvider.GEMINI -> gemini(system) { add(buildJsonObject { put("text", user) }) }
            AiProvider.CLAUDE -> {
                val body = buildJsonObject {
                    put("model", config.model)
                    put("max_tokens", 8192)
                    put("system", system)
                    putJsonArray("messages") {
                        add(buildJsonObject { put("role", "user"); put("content", user) })
                    }
                }
                val root = postJson("$base/messages", body)
                if (root.field("stop_reason").string() == "max_tokens") throw AiException("The AI reply was cut off. Try a different model.")
                root.array("content").mapNotNull { it.field("text").string() }.joinToString("")
            }
            else -> {
                val body = buildJsonObject {
                    put("model", config.model)
                    putJsonArray("messages") {
                        add(buildJsonObject { put("role", "system"); put("content", system) })
                        add(buildJsonObject { put("role", "user"); put("content", user) })
                    }
                }
                val choice = postJson("$base/chat/completions", body).array("choices").firstOrNull()
                if (choice.field("finish_reason").string() == "length") throw AiException("The AI reply was cut off. Try a different model.")
                choice.field("message").field("content").string().orEmpty()
            }
        }
        if (text.isBlank()) throw AiException("The AI returned an empty reply.")
        return text
    }

    /**
     * True when the transcription model returns its own timestamps. Otherwise the caller has to
     * send short clips and time each one itself.
     */
    val transcriptHasTimestamps: Boolean
        get() = config.provider == AiProvider.GEMINI || config.transcribeModel.contains("whisper", ignoreCase = true)

    /** Transcribes one WAV clip. Times are relative to the start of the clip. */
    suspend fun transcribe(wav: ByteArray, clipMs: Long): List<TimedText> {
        if (!config.provider.canTranscribe) throw AiException("Auto subtitles are not supported with ${config.provider.label} here. Use Gemini, OpenAI or Groq.")
        if (config.provider == AiProvider.GEMINI) return geminiTranscribe(wav, clipMs)

        if (config.transcribeModel.isBlank()) throw AiException("Set a transcription model in Settings > AI Features.")
        val fields = buildMap {
            put("model", config.transcribeModel)
            put("response_format", if (transcriptHasTimestamps) "verbose_json" else "json")
        }
        val boundary = "hdp-" + UUID.randomUUID()
        val root = send(
            HttpRequest(
                "POST",
                "$base/audio/transcriptions",
                authHeaders() + ("Content-Type" to "multipart/form-data; boundary=$boundary"),
                multipart(boundary, fields, wav),
            )
        )
        if (transcriptHasTimestamps) {
            return root.array("segments").mapNotNull { s ->
                val start = s.field("start").number() ?: return@mapNotNull null
                val end = s.field("end").number() ?: return@mapNotNull null
                val text = s.field("text").string()?.trim().orEmpty()
                if (text.isEmpty()) null else TimedText((start * 1000).toLong(), (end * 1000).toLong(), text)
            }
        }
        val text = root.field("text").string()?.trim().orEmpty()
        return if (text.isEmpty()) emptyList() else listOf(TimedText(0, clipMs, text))
    }

    private suspend fun geminiTranscribe(wav: ByteArray, clipMs: Long): List<TimedText> {
        requireModel()
        val prompt = "Transcribe the speech in this audio in its original language. " +
            "Reply with only a JSON array of objects {\"start\": seconds, \"end\": seconds, \"text\": string}, " +
            "one per short subtitle line. Reply [] if there is no speech."
        val reply = gemini("You create accurate subtitles.") {
            add(buildJsonObject {
                putJsonObject("inline_data") {
                    put("mime_type", "audio/wav")
                    put("data", Base64.getEncoder().encodeToString(wav))
                }
            })
            add(buildJsonObject { put("text", prompt) })
        }
        val items = AiFeatures.parseArray(reply)
        val lines = items.mapNotNull { s ->
            val start = seconds(s.field("start").string()) ?: return@mapNotNull null
            val end = seconds(s.field("end").string()) ?: return@mapNotNull null
            val text = s.field("text").string()?.trim().orEmpty()
            val startMs = (start * 1000).toLong()
            if (text.isEmpty() || startMs < 0 || startMs >= clipMs) null
            else TimedText(startMs, (end * 1000).toLong().coerceIn(startMs + 1, clipMs), text)
        }
        if (items.isNotEmpty() && lines.isEmpty()) throw AiException("The AI sent subtitle times that could not be read. Try another model.")
        return lines
    }

    /** Models write times as 5.2, "5.2s", "00:05" or "00:00:05,200". */
    private fun seconds(value: String?): Double? {
        val parts = value?.trim()?.removeSuffix("s")?.replace(',', '.')?.split(':') ?: return null
        return parts.fold(0.0) { total, part -> total * 60 + (part.toDoubleOrNull() ?: return null) }
    }

    /** Sends one second of silence to prove that auto subtitles can work with these settings. */
    suspend fun checkTranscription() {
        transcribe(silentWav(), 1_000)
    }

    private suspend fun gemini(system: String, parts: kotlinx.serialization.json.JsonArrayBuilder.() -> Unit): String {
        val body = buildJsonObject {
            putJsonObject("system_instruction") { putJsonArray("parts") { add(buildJsonObject { put("text", system) }) } }
            putJsonArray("contents") {
                add(buildJsonObject { put("role", "user"); putJsonArray("parts", parts) })
            }
        }
        val candidate = postJson("$base/models/${config.model.removePrefix("models/")}:generateContent", body)
            .array("candidates").firstOrNull() ?: throw AiException("Gemini returned no answer (the content may have been blocked).")
        if (candidate.field("finishReason").string() == "MAX_TOKENS") throw AiException("The AI reply was cut off. Try a different model.")
        return candidate.field("content").array("parts").mapNotNull { it.field("text").string() }.joinToString("")
    }

    private fun requireModel() {
        if (config.model.isBlank()) throw AiException("Choose a model in Settings > AI Features.")
    }

    private fun authHeaders(): Map<String, String> = when (config.provider) {
        AiProvider.GEMINI -> mapOf("x-goog-api-key" to config.apiKey)
        AiProvider.CLAUDE -> mapOf("x-api-key" to config.apiKey, "anthropic-version" to "2023-06-01")
        else -> mapOf("Authorization" to "Bearer ${config.apiKey}")
    }

    private suspend fun postJson(url: String, body: JsonObject): JsonElement = send(
        HttpRequest("POST", url, authHeaders() + ("Content-Type" to "application/json"), body.toString().toByteArray())
    )

    private suspend fun send(request: HttpRequest): JsonElement {
        if (!request.url.startsWith("https://")) throw AiException("The server address must start with https://")
        val response = try {
            runInterruptible(Dispatchers.IO) { transport.execute(request) }
        } catch (e: IOException) {
            throw AiException("Network error. Check your internet connection.", AiException.NETWORK)
        }
        if (response.code !in 200..299) {
            val detail = runCatching { Json.parseToJsonElement(response.body).field("error").field("message").string() }.getOrNull()
            val reason = when (response.code) {
                401, 403 -> "The API key was rejected"
                404 -> "Model or address not found"
                429 -> "Rate limit or quota reached"
                else -> "Request failed (${response.code})"
            }
            // Never echo the key back, even if a server includes it in its error text.
            val safe = detail?.let { if (config.apiKey.isNotEmpty()) it.replace(config.apiKey, "***") else it }?.take(200)
            throw AiException(if (safe.isNullOrBlank()) "$reason." else "$reason: $safe", response.code)
        }
        return runCatching { Json.parseToJsonElement(response.body) }
            .getOrElse { throw AiException("The server sent an unreadable reply.") }
    }

    private fun multipart(boundary: String, fields: Map<String, String>, wav: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(wav.size + 1024)
        fun line(s: String) = out.write("$s\r\n".toByteArray())
        fields.forEach { (name, value) ->
            line("--$boundary")
            line("Content-Disposition: form-data; name=\"$name\"")
            line("")
            line(value)
        }
        line("--$boundary")
        line("Content-Disposition: form-data; name=\"file\"; filename=\"audio.wav\"")
        line("Content-Type: audio/wav")
        line("")
        out.write(wav)
        line("")
        line("--$boundary--")
        return out.toByteArray()
    }
}

internal fun JsonElement?.field(name: String): JsonElement? = (this as? JsonObject)?.get(name)
internal fun JsonElement?.array(name: String): List<JsonElement> = (field(name) as? JsonArray).orEmpty()
internal fun JsonElement?.string(): String? = (this as? JsonPrimitive)?.contentOrNull
internal fun JsonElement?.number(): Double? = (this as? JsonPrimitive)?.doubleOrNull
