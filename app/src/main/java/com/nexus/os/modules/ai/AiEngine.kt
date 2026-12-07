package com.nexus.os.modules.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

interface AiProviderAdapter {
    suspend fun complete(baseUrl: String, apiKey: String, modelId: String, messages: List<AiMessage>): String
}

data class AiMessage(val role: String, val content: String)

class AiHttpException(val statusCode: Int, message: String) : IOException("HTTP $statusCode: $message")

class OpenAiCompatibleAdapter(
    private val connectTimeoutMillis: Int = 15_000,
    private val readTimeoutMillis: Int = 60_000
) : AiProviderAdapter {
    override suspend fun complete(baseUrl: String, apiKey: String, modelId: String, messages: List<AiMessage>): String = withContext(Dispatchers.IO) {
        val normalizedBase = baseUrl.trim().trimEnd('/')
        require(normalizedBase.startsWith("https://") || normalizedBase.startsWith("http://")) { "Base URL должен начинаться с http:// или https://" }
        require(modelId.isNotBlank()) { "Укажите model ID" }
        require(messages.isNotEmpty()) { "История сообщений пуста" }

        val endpoint = if (normalizedBase.endsWith("/chat/completions")) normalizedBase else "$normalizedBase/chat/completions"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = connectTimeoutMillis
            readTimeout = readTimeoutMillis
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        try {
            val payload = JSONObject().apply {
                put("model", modelId)
                put("messages", JSONArray().apply {
                    messages.forEach { message -> put(JSONObject().put("role", message.role).put("content", message.content)) }
                })
            }.toString()
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val body = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val error = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
                throw AiHttpException(status, error?.takeIf { it.isNotBlank() } ?: body.take(500).ifBlank { connection.responseMessage })
            }
            val response = JSONObject(body)
            response.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        } finally {
            connection.disconnect()
        }
    }
}
