package com.hdplayer.core.ai

/** Services a user can bring their own key for. CUSTOM is any OpenAI-compatible HTTPS endpoint. */
enum class AiProvider(val label: String, val baseUrl: String, val canTranscribe: Boolean) {
    GEMINI("Google Gemini", "https://generativelanguage.googleapis.com/v1beta", true),
    OPENAI("OpenAI", "https://api.openai.com/v1", true),
    CLAUDE("Anthropic Claude", "https://api.anthropic.com/v1", false),
    CUSTOM("Other (OpenAI-compatible)", "", true),
}

data class AiConfig(
    val provider: AiProvider,
    val apiKey: String,
    val model: String,
    val baseUrl: String = provider.baseUrl,
    /** Used for auto subtitles by OpenAI-style providers only. */
    val transcribeModel: String = "",
)

data class TimedText(val startMs: Long, val endMs: Long, val text: String)

class AiException(message: String) : Exception(message)
