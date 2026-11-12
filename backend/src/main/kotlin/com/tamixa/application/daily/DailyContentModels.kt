package com.tamixa.application.daily

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration

/** A text model used only for Daily Discovery (independent of the story LLM settings). */
interface DailyContentModel {
    /** e.g. "openai:gpt-4o" — stored on every generated item. */
    val name: String

    /** [json] asks the provider for a JSON object response. */
    fun complete(system: String, user: String, maxTokens: Int, json: Boolean): String
}

class DailyModelException(message: String) : RuntimeException(message)

/** Where the generator gets its model (an interface so tests can script one). */
interface DailyModelProvider {
    fun active(): DailyContentModel
    fun byName(name: String): DailyContentModel
}

/**
 * Daily Discovery models. app.daily-content.provider (openai | gemini) and app.daily-content.model pick the active one;
 * [byName] gives any configured model, for side-by-side comparisons by admins. Keys are the existing OpenAI / Gemini
 * keys; they are never logged.
 */
@Component
class DailyContentModels(
    private val objectMapper: ObjectMapper,
    @Value("\${app.daily-content.provider:openai}") private val provider: String = "openai",
    @Value("\${app.daily-content.model:}") private val model: String = "",
    @Value("\${app.openai.api-key:}") private val openAiKey: String = "",
    @Value("\${app.openai.base-url:https://api.openai.com}") private val openAiBaseUrl: String = "https://api.openai.com",
    @Value("\${app.llm.gemini.api-key:}") private val geminiKey: String = "",
    @Value("\${app.llm.gemini.base-url:https://generativelanguage.googleapis.com}") private val geminiBaseUrl: String = "https://generativelanguage.googleapis.com",
) : DailyModelProvider {
    private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build()

    override fun active(): DailyContentModel = byName("$provider:${model.ifBlank { defaultModel(provider) }}")

    /** "openai:gpt-4o", "gemini:gemini-2.5-flash", … */
    override fun byName(name: String): DailyContentModel {
        val p = name.substringBefore(':').trim().lowercase()
        val m = name.substringAfter(':', "").trim().ifBlank { defaultModel(p) }
        require(m.matches(Regex("[A-Za-z0-9._-]{2,60}"))) { "Invalid model name" }
        return when (p) {
            "openai" -> OpenAiModel(m)
            "gemini" -> GeminiModel(m)
            else -> throw IllegalArgumentException("Unknown provider $p (use openai or gemini)")
        }
    }

    // Used only when app.daily-content.model is blank (application.yml sets gpt-4o).
    private fun defaultModel(provider: String) = if (provider == "gemini") "gemini-2.5-flash" else "gpt-4o-mini"

    private fun post(url: String, body: Any, headers: Map<String, String>): String {
        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(120))
            .header("Content-Type", "application/json")
            .apply { headers.forEach { (k, v) -> header(k, v) } }
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) {
            val msg = runCatching { objectMapper.readTree(response.body()).path("error").path("message").asText() }.getOrNull()
            throw DailyModelException("HTTP ${response.statusCode()}${msg?.takeIf { it.isNotBlank() }?.let { ": ${it.take(200)}" } ?: ""}")
        }
        return response.body()
    }

    private inner class OpenAiModel(private val model: String) : DailyContentModel {
        override val name = "openai:$model"

        override fun complete(system: String, user: String, maxTokens: Int, json: Boolean): String {
            if (openAiKey.isBlank()) throw DailyModelException("OPENAI_API_KEY is not set")
            val body = buildMap<String, Any> {
                put("model", model)
                put("messages", listOf(mapOf("role" to "system", "content" to system), mapOf("role" to "user", "content" to user)))
                put("max_tokens", maxTokens.coerceIn(16, 8000))
                put("temperature", if (json) 0.8 else 0.0)
                if (json) put("response_format", mapOf("type" to "json_object"))
            }
            val raw = post("${openAiBaseUrl.trimEnd('/')}/v1/chat/completions", body, mapOf("Authorization" to "Bearer $openAiKey"))
            val choice = objectMapper.readTree(raw).path("choices").path(0)
            if (choice.path("finish_reason").asText() == "length") throw DailyModelException("response was cut off (token limit)")
            return choice.path("message").path("content").asText().trim()
        }
    }

    private inner class GeminiModel(private val model: String) : DailyContentModel {
        override val name = "gemini:$model"

        override fun complete(system: String, user: String, maxTokens: Int, json: Boolean): String {
            if (geminiKey.isBlank()) throw DailyModelException("GEMINI_API_KEY is not set")
            val config = buildMap<String, Any> {
                // Gemini 2.5 spends part of the budget on thinking; give it room so answers are not cut off.
                put("maxOutputTokens", (maxTokens * 3).coerceIn(256, 16000))
                put("temperature", if (json) 0.8 else 0.0)
                if (json) put("responseMimeType", "application/json")
            }
            val body = mapOf(
                "systemInstruction" to mapOf("parts" to listOf(mapOf("text" to system))),
                "contents" to listOf(mapOf("role" to "user", "parts" to listOf(mapOf("text" to user)))),
                "generationConfig" to config,
            )
            val key = URLEncoder.encode(geminiKey, StandardCharsets.UTF_8)
            val raw = post("${geminiBaseUrl.trimEnd('/')}/v1beta/models/$model:generateContent?key=$key", body, emptyMap())
            val candidate = objectMapper.readTree(raw).path("candidates").path(0)
            if (candidate.path("finishReason").asText() == "MAX_TOKENS") throw DailyModelException("response was cut off (token limit)")
            return candidate.path("content").path("parts").joinToString("") { it.path("text").asText() }.trim()
                .ifEmpty { throw DailyModelException("empty response") }
        }
    }
}
