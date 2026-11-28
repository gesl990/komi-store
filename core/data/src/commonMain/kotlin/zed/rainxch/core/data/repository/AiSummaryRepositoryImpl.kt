package zed.rainxch.core.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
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
import zed.rainxch.core.domain.model.ai.AiSummaryException
import zed.rainxch.core.domain.model.ai.AiSummaryProvider
import zed.rainxch.core.domain.model.ai.AiSummarySettings
import zed.rainxch.core.domain.repository.AiSummaryRepository

private const val ERROR_DETAIL_LIMIT = 300

private data class Endpoint(
    val url: String,
    val model: String,
    val apiKey: String = "",
)

class AiSummaryRepositoryImpl(
    private val cacheManager: CacheManager,
    private val httpClient: HttpClient,
) : AiSummaryRepository {
    override suspend fun getCachedSummary(
        repoId: Long,
        provider: AiSummaryProvider,
        language: String,
    ): String? = cacheManager.get(cacheKey(repoId, provider, language))

    @Suppress("TooGenericExceptionCaught")
    override suspend fun generateSummary(
        repoId: Long,
        repoName: String,
        repoDescription: String?,
        settings: AiSummarySettings,
    ): Result<String> {
        val endpoint =
            resolveEndpoint(settings)
                ?: return Result.failure(AiSummaryException.NotConfigured)
        val prompt = buildPrompt(repoName, repoDescription, settings.language)

        return try {
            postAndReadCompletion(httpClient, endpoint, prompt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: AiSummaryException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(AiSummaryException.Transport(reason = e::class.simpleName ?: "Exception"))
        }
    }

    override suspend fun saveSummary(
        repoId: Long,
        provider: AiSummaryProvider,
        language: String,
        summary: String,
    ) {
        cacheManager.put(cacheKey(repoId, provider, language), summary, SUMMARY_TTL_MS)
    }

    private fun resolveEndpoint(settings: AiSummarySettings): Endpoint? =
        when (settings.provider) {
            AiSummaryProvider.GOOGLE_TRANSLATE -> {
                null
            }

            AiSummaryProvider.POLLINATIONS -> {
                Endpoint(
                    url = POLLINATIONS_CHAT_URL,
                    model = POLLINATIONS_MODEL,
                )
            }

            AiSummaryProvider.FREE_AI -> {
                Endpoint(
                    url = POLLINATIONS_CHAT_URL,
                    model = POLLINATIONS_BACKUP_MODEL,
                )
            }

            AiSummaryProvider.OLLAMA -> {
                Endpoint(
                    url = OLLAMA_CHAT_URL,
                    model = settings.model.trim().ifBlank { OLLAMA_MODEL },
                )
            }

            AiSummaryProvider.CUSTOM -> {
                val baseUrl = settings.baseUrl.trim().trimEnd('/')
                val apiKey = settings.apiKey.trim()
                val model = settings.model.trim()
                if (baseUrl.isEmpty() || apiKey.isEmpty() || model.isEmpty()) {
                    null
                } else {
                    Endpoint(url = chatCompletionsUrl(baseUrl), model = model, apiKey = apiKey)
                }
            }
        }

    private fun chatCompletionsUrl(baseUrl: String): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        val hasApiPath =
            trimmed
                .substringAfter("://", "")
                .substringAfter('/', "")
                .split('/')
                .any { segment ->
                    segment.equals("openai", ignoreCase = true) ||
                        segment.equals("v1beta", ignoreCase = true) ||
                        segment.equals("v1", ignoreCase = true)
                }
        return when {
            trimmed.isEmpty() -> trimmed
            trimmed.endsWith("/chat/completions", ignoreCase = true) -> trimmed
            hasApiPath -> "$trimmed/chat/completions"
            else -> "$trimmed/v1/chat/completions"
        }
    }

    private fun cacheKey(
        repoId: Long,
        provider: AiSummaryProvider,
        language: String,
    ): String = "ai-summary:$repoId:${provider.name}:$language"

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

    private companion object {
        const val SUMMARY_TTL_MS = 30L * 24 * 60 * 60 * 1000
        const val POLLINATIONS_CHAT_URL = "https://text.pollinations.ai/openai/chat/completions"
        const val POLLINATIONS_MODEL = "openai"
        const val POLLINATIONS_BACKUP_MODEL = "openai-fast"
        const val OLLAMA_CHAT_URL = "http://127.0.0.1:11434/v1/chat/completions"
        const val OLLAMA_MODEL = "llama3.2"
    }
}

private suspend fun postAndReadCompletion(
    client: HttpClient,
    endpoint: Endpoint,
    prompt: String,
): Result<String> {
    val request =
        ChatCompletionRequest(
            model = endpoint.model,
            messages =
                listOf(
                    ChatMessageDto(
                        role = "system",
                        content =
                            "You introduce open source repositories. " +
                                "Reply with a short plain-text introduction in the requested language. " +
                                "Use 3 to 5 short sentences. Do not use markdown, bullets, or titles.",
                    ),
                    ChatMessageDto(role = "user", content = prompt),
                ),
            temperature = 0.3,
        )
    val response =
        client.post(endpoint.url) {
            contentType(ContentType.Application.Json)
            if (endpoint.apiKey.isNotBlank()) {
                header(HttpHeaders.Authorization, "Bearer ${endpoint.apiKey}")
            }
            setBody(request)
        }
    return if (!response.status.isSuccess()) {
        val detail =
            try {
                errorMessageOf(response.bodyAsText())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        Result.failure(
            AiSummaryException.Http(
                statusCode = response.status.value,
                detail = detail,
            ),
        )
    } else {
        val body = response.body<ChatCompletionResponse>()
        val content =
            body.choices
                .firstOrNull()
                ?.message
                ?.content
                ?.asPlainText()
                ?.trim()
                .orEmpty()
        if (content.isEmpty()) {
            Result.failure(AiSummaryException.EmptyResponse)
        } else {
            Result.success(content)
        }
    }
}

private fun errorMessageOf(body: String): String? {
    if (body.isBlank()) return null
    val detail =
        try {
            val root = Json.parseToJsonElement(body)
            if (root is JsonObject) {
                val error = root["error"] as? JsonObject
                error?.getString("message") ?: root.getString("message")
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    return detail?.takeIf { it.isNotBlank() } ?: body.take(ERROR_DETAIL_LIMIT)
}

private fun JsonObject.getString(name: String): String? = this[name]?.jsonPrimitive?.contentOrNull

private fun JsonElement.asPlainText(): String =
    when (this) {
        is JsonPrimitive -> {
            contentOrNull ?: toString().trim('"')
        }

        is JsonArray -> {
            joinToString("") { element ->
                when (element) {
                    is JsonObject -> element["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    is JsonPrimitive -> element.contentOrNull.orEmpty()
                    is JsonArray -> ""
                }
            }
        }

        is JsonObject -> {
            this["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
        }
    }
