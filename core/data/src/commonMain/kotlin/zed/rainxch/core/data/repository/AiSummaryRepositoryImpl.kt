package zed.rainxch.core.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import zed.rainxch.core.data.cache.CacheManager
import zed.rainxch.core.data.dto.ai.ChatCompletionRequest
import zed.rainxch.core.data.dto.ai.ChatCompletionResponse
import zed.rainxch.core.data.dto.ai.ChatMessageDto
import zed.rainxch.core.data.network.createPlatformHttpClient
import zed.rainxch.core.domain.model.ai.AiSummarySettings
import zed.rainxch.core.domain.model.settings.ProxyConfig
import zed.rainxch.core.domain.repository.AiSummaryRepository

class AiSummaryRepositoryImpl(
    private val cacheManager: CacheManager,
) : AiSummaryRepository {
    override suspend fun getCachedSummary(repoId: Long, language: String): String? =
        cacheManager.get(cacheKey(repoId, language))

    override suspend fun generateSummary(
        repoId: Long,
        repoName: String,
        repoDescription: String?,
        settings: AiSummarySettings,
    ): Result<String> {
        val baseUrl = normalizeBaseUrl(settings.baseUrl)
            ?: return Result.failure(IllegalArgumentException("AI summary base URL is missing"))
        val apiKey = settings.apiKey.trim()
        if (apiKey.isEmpty()) {
            return Result.failure(IllegalArgumentException("AI summary API key is missing"))
        }
        val model = settings.model.trim()
        if (model.isEmpty()) {
            return Result.failure(IllegalArgumentException("AI summary model is missing"))
        }

        val prompt = buildPrompt(repoName, repoDescription, settings.language)
        val request =
            ChatCompletionRequest(
                model = model,
                messages =
                    listOf(
                        ChatMessageDto(
                            role = "system",
                            content =
                                "You summarize open source repositories. Reply with a short plain-text summary in the requested language. Use 2 to 3 sentences. Do not use markdown, bullets, or titles.",
                        ),
                        ChatMessageDto(role = "user", content = prompt),
                    ),
                temperature = 0.3,
            )

        val client = createPlatformHttpClient(ProxyConfig.System)
        return try {
            val response =
                client.post("$baseUrl/chat/completions") {
                    contentType(ContentType.Application.Json)
                    header(HttpHeaders.Authorization, "Bearer $apiKey")
                    setBody(request)
                }
            if (!response.status.isSuccess()) {
                Result.failure(IllegalStateException("HTTP ${response.status.value}"))
            } else {
                val body = response.body<ChatCompletionResponse>()
                val content = body.choices.firstOrNull()?.message?.content?.asPlainText()?.trim().orEmpty()
                if (content.isEmpty()) {
                    Result.failure(IllegalStateException("AI summary response was empty"))
                } else {
                    Result.success(content)
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            client.close()
        }
    }

    override suspend fun saveSummary(repoId: Long, language: String, summary: String) {
        cacheManager.put(cacheKey(repoId, language), summary, SUMMARY_TTL_MS)
    }

    private fun cacheKey(repoId: Long, language: String): String = "ai-summary:$repoId:$language"

    private fun normalizeBaseUrl(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        return if (trimmed.endsWith("/v1")) trimmed else "$trimmed/v1"
    }

    private fun buildPrompt(
        repoName: String,
        repoDescription: String?,
        language: String,
    ): String =
        buildString {
            appendLine("Target language: $language")
            appendLine("Repository name: $repoName")
            append("Repository description: ")
            append(repoDescription?.takeIf { it.isNotBlank() } ?: "No description provided.")
        }

    private fun JsonElement.asPlainText(): String =
        when (this) {
            is JsonPrimitive -> contentOrNull ?: toString().trim('"')
            is JsonArray ->
                joinToString("") { element ->
                    when (element) {
                        is JsonObject -> element["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        is JsonPrimitive -> element.contentOrNull.orEmpty()
                        is JsonArray -> ""
                    }
                }
            is JsonObject -> this["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
        }

    private companion object {
        const val SUMMARY_TTL_MS = 30L * 24 * 60 * 60 * 1000
    }
}
