package com.hdplayer.core.ai

/** Services a user can bring their own key for. CUSTOM is any OpenAI-compatible HTTPS endpoint. */
enum class AiProvider(
    val label: String,
    val baseUrl: String,
    val canTranscribe: Boolean,
    val defaultTranscribeModel: String = "",
) {
    GEMINI("Google Gemini", "https://generativelanguage.googleapis.com/v1beta", true),
    OPENAI("OpenAI", "https://api.openai.com/v1", true, "gpt-transcribe"),
    CLAUDE("Anthropic Claude", "https://api.anthropic.com/v1", false),
    GROQ("Groq", "https://api.groq.com/openai/v1", true, "whisper-large-v3-turbo"),
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1", false),
    MISTRAL("Mistral", "https://api.mistral.ai/v1", false),
    DEEPSEEK("DeepSeek", "https://api.deepseek.com/v1", false),
    XAI("xAI Grok", "https://api.x.ai/v1", false),
    TOGETHER("Together AI", "https://api.together.xyz/v1", false),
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

class AiException(message: String, val code: Int? = null) : Exception(message) {
    /** Worth trying again shortly: rate limit, server trouble or a dropped connection. */
    val isTemporary: Boolean get() = code == 429 || code == NETWORK || (code != null && code in 500..599)

    companion object {
        const val NETWORK = 0
    }
}
