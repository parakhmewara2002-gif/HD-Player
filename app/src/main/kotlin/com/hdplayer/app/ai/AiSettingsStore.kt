package com.hdplayer.app.ai

import android.content.Context
import android.util.Base64
import com.hdplayer.core.ai.AiConfig
import com.hdplayer.core.ai.AiProvider
import com.hdplayer.core.security.AndroidKeystoreMasterKeyProvider

/** The user's own AI settings. The API key is stored only encrypted with an Android Keystore key. */
class AiSettingsStore(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("ai_settings", Context.MODE_PRIVATE)
    private val crypto = AndroidKeystoreMasterKeyProvider(app)

    val provider: AiProvider
        get() = runCatching { AiProvider.valueOf(prefs.getString("provider", "").orEmpty()) }.getOrDefault(AiProvider.GEMINI)

    fun apiKey(): String = runCatching {
        val iv = Base64.decode(prefs.getString("key_iv", null), Base64.NO_WRAP)
        val data = Base64.decode(prefs.getString("key_data", null), Base64.NO_WRAP)
        String(crypto.unwrapKey(iv, data))
    }.getOrDefault("")

    val model: String get() = prefs.getString("model", "").orEmpty()
    val baseUrl: String get() = prefs.getString("base_url", "").orEmpty()
    val transcribeModel: String get() = prefs.getString("transcribe_model", DEFAULT_TRANSCRIBE_MODEL).orEmpty()

    /** Null until a key has been saved. */
    fun config(): AiConfig? {
        val key = apiKey()
        if (key.isBlank()) return null
        val p = provider
        return AiConfig(p, key, model, if (p == AiProvider.CUSTOM) baseUrl else p.baseUrl, transcribeModel)
    }

    fun save(config: AiConfig) {
        val (iv, data) = crypto.wrapKey(config.apiKey.toByteArray())
        prefs.edit()
            .putString("provider", config.provider.name)
            .putString("key_iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            .putString("key_data", Base64.encodeToString(data, Base64.NO_WRAP))
            .putString("model", config.model)
            .putString("base_url", config.baseUrl)
            .putString("transcribe_model", config.transcribeModel)
            .apply()
    }

    fun clear() = prefs.edit().clear().apply()

    companion object {
        const val DEFAULT_TRANSCRIBE_MODEL = "gpt-transcribe"
    }
}
