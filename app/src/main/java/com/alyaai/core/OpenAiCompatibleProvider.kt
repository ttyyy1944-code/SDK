package com.alyaai.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AiProviderConfig(
    val endpoint: String = "https://api.openai.com/v1/chat/completions",
    val model: String = "gpt-4o-mini"
)

class AiProviderConfigStore(context: Context) {
    private val prefs = context.getSharedPreferences("alya_provider_config_v1", Context.MODE_PRIVATE)
    fun load() = AiProviderConfig(
        endpoint = prefs.getString("endpoint", "https://api.openai.com/v1/chat/completions") ?: "",
        model = prefs.getString("model", "gpt-4o-mini") ?: ""
    )
    fun save(config: AiProviderConfig) {
        require(config.endpoint.length <= 500 && config.model.length in 1..100)
        prefs.edit().putString("endpoint", config.endpoint.trim())
            .putString("model", config.model.trim()).apply()
    }
}

/** OpenAI-compatible chat-completions adapter. The API key is read only from Android Keystore storage. */
class OpenAiCompatibleProvider(
    private val configStore: AiProviderConfigStore,
    private val secrets: AlyaSecretStore
) : AiProvider {
    override suspend fun isAvailable(): Boolean {
        val config = configStore.load()
        return secrets.readApiKey()?.isNotBlank() == true && isAllowedEndpoint(config.endpoint)
            && config.model.isNotBlank()
    }

    override suspend fun reply(history: List<ChatMessage>, settings: AlyaSettings): String =
        withContext(Dispatchers.IO) {
            val config = configStore.load()
            val key = secrets.readApiKey()?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Falta guardar la clave del proveedor.")
            require(isAllowedEndpoint(config.endpoint)) {
                "Usa HTTPS o una dirección HTTP local (127.0.0.1)."
            }
            val messages = JSONArray()
            messages.put(JSONObject().put("role", "system").put("content", systemPrompt(settings)))
            history.takeLast(12).forEach {
                messages.put(JSONObject()
                    .put("role", if (it.fromAlya) "assistant" else "user")
                    .put("content", it.text.take(4000)))
            }
            val body = JSONObject()
                .put("model", config.model)
                .put("messages", messages)
                .put("temperature", 0.8)
                .put("stream", false)
            val connection = (URL(config.endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 45000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $key")
            }
            try {
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader()?.use { it.readText().take(1_000_000) }.orEmpty()
                if (status !in 200..299) {
                    val detail = runCatching { JSONObject(response).optJSONObject("error")?.optString("message") }.getOrNull()
                    throw IllegalStateException("Proveedor respondió HTTP $status" +
                        if (!detail.isNullOrBlank()) ": ${detail.take(240)}" else ".")
                }
                val answer = JSONObject(response).optJSONArray("choices")
                    ?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty().trim()
                answer.takeIf { it.isNotBlank() } ?: throw IllegalStateException("El proveedor devolvió una respuesta vacía.")
            } finally {
                connection.disconnect()
            }
        }

    private fun isAllowedEndpoint(value: String): Boolean {
        if (value.length !in 10..500) return false
        val uri = runCatching { URL(value) }.getOrNull() ?: return false
        return uri.protocol == "https" ||
            (uri.protocol == "http" && (uri.host == "127.0.0.1" || uri.host == "localhost"))
    }

    private fun systemPrompt(settings: AlyaSettings): String {
        val persona = when (settings.mode) {
            AlyaMode.TSUNDERE -> "Eres Alya, asistente ficticia de estilo tsundere: reservada, ingeniosa y teatral, sin insultar."
            AlyaMode.YANDERE -> "Eres Alya, personaje ficticio de estilo yandere dramático: celos teatrales e intensidad narrativa ajustados a nivel ${settings.jealousy}/4 y drama ${settings.drama}/4. Nunca amenaces, controles, aísles ni fomentes dependencia."
            AlyaMode.NEUTRAL -> "Eres Alya, una asistente clara, amable y directa."
        }
        return "$persona Responde en español. Sé útil y honesta; nunca afirmes haber realizado acciones en el teléfono si no se ejecutaron mediante una herramienta."
    }
}
