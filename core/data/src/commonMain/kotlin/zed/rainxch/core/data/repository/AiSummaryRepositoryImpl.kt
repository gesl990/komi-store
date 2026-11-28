package zed.rainxch.core.data.repository

import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.TextContent
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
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
import zed.rainxch.core.data.network.createPlatformHttpClient
import zed.rainxch.core.domain.model.ai.AiSummaryException
import zed.rainxch.core.domain.model.ai.AiSummaryProvider
import zed.rainxch.core.domain.model.ai.AiSummarySettings
import zed.rainxch.core.domain.model.ai.isRateOrCrowded
import zed.rainxch.core.domain.model.settings.AppLanguages
import zed.rainxch.core.domain.model.settings.ProxyConfig
import zed.rainxch.core.domain.repository.AiSummaryRepository

private const val ERROR_DETAIL_LIMIT = 300

private data class Endpoint(
    val url: String,
    val model: String,
    val apiKey: String = "",
)

class AiSummaryRepositoryImpl(
    private val cacheManager: CacheManager,
) : AiSummaryRepository {
    private val cacheCleanupMutex = Mutex()
    private var cacheCleanupDone = false
    private val executionMutex = Mutex()
    private val priorityMutex = Mutex()
    private var pendingPriorityRequests = 0
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val httpClient by lazy {
        createPlatformHttpClient(ProxyConfig.System).config {
            install(ContentNegotiation) {
                json(json)
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 10_000
                socketTimeoutMillis = 30_000
            }
            expectSuccess = false
        }
    }

    override suspend fun getCachedSummary(
        repoId: Long,
        language: String,
    ): String? {
        clearLegacySummariesOnce()
        val key = cacheKey(repoId, language)
        cacheManager.get<String>(key)?.let { return it }
        return migrateLegacySummary(repoId, language, key)
    }

    private suspend fun migrateLegacySummary(
        repoId: Long,
        language: String,
        key: String,
    ): String? {
        AiSummaryProvider.entries.forEach { provider ->
            val legacyKey = legacyCacheKey(repoId, provider, language)
            val summary = cacheManager.get<String>(legacyKey) ?: return@forEach
            cacheManager.put(key, summary, SUMMARY_TTL_MS)
            cacheManager.invalidate(legacyKey)
            return summary
        }
        return null
    }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun generateSummary(
        repoId: Long,
        repoName: String,
        repoTopics: List<String>,
        repoDescription: String?,
        settings: AiSummarySettings,
        priority: Boolean,
    ): Result<String> {
        if (settings.provider == AiSummaryProvider.GOOGLE_TRANSLATE) {
            return Result.failure(AiSummaryException.NotConfigured)
        }
        val prompt = buildPrompt(repoName, repoTopics, repoDescription, settings.language)
        val systemPrompt = summarySystemPrompt(settings.language)

        return withAiExecutionSlot(priority) {
            try {
                executeSummaryRequest(settings, systemPrompt, prompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AiSummaryException) {
                Result.failure(e)
            } catch (e: Exception) {
                Result.failure(aiSummaryTransportException(e))
            }
        }
    }

    private suspend fun <T> withAiExecutionSlot(
        priority: Boolean,
        block: suspend () -> T,
    ): T {
        if (priority) {
            priorityMutex.withLock { pendingPriorityRequests++ }
        } else {
            while (true) {
                val hasPriority = priorityMutex.withLock { pendingPriorityRequests > 0 }
                if (!hasPriority) break
                delay(PRIORITY_POLL_DELAY_MS)
            }
        }

        return try {
            executionMutex.withLock {
                try {
                    block()
                } finally {
                    withContext(NonCancellable) {
                        delay(REQUEST_INTERVAL_MS)
                    }
                }
            }
        } finally {
            if (priority) {
                priorityMutex.withLock { pendingPriorityRequests-- }
            }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun executeSummaryRequest(
        settings: AiSummarySettings,
        systemPrompt: String,
        prompt: String,
    ): Result<String> {
        val endpoint =
            resolveEndpoint(settings)
                ?: return Result.failure(AiSummaryException.NotConfigured)

        var result = postAndReadCompletion(httpClient, json, endpoint, systemPrompt, prompt)
        repeat(RATE_LIMIT_RETRY_COUNT) {
            val error = result.exceptionOrNull()
            if (!result.isSuccess && error is AiSummaryException.Http && error.isRateOrCrowded) {
                delay(RETRY_DELAY_MS)
                result = postAndReadCompletion(httpClient, json, endpoint, systemPrompt, prompt)
            }
        }

        val error = result.exceptionOrNull()
        if (error is AiSummaryException.Http && error.isRateOrCrowded) {
            resolveFallbackEndpoint(settings)?.let { fallback ->
                result = postAndReadCompletion(httpClient, json, fallback, systemPrompt, prompt)
            }
        }
        return result
    }

    private fun resolveFallbackEndpoint(settings: AiSummarySettings): Endpoint? =
        when (settings.provider) {
            AiSummaryProvider.POLLINATIONS -> {
                Endpoint(
                    url = POLLINATIONS_CHAT_URL,
                    model = POLLINATIONS_BACKUP_MODEL,
                )
            }

            AiSummaryProvider.FREE_AI,
            AiSummaryProvider.CUSTOM,
            AiSummaryProvider.OLLAMA,
            AiSummaryProvider.GOOGLE_TRANSLATE,
            -> {
                null
            }
        }

    override suspend fun saveSummary(
        repoId: Long,
        language: String,
        summary: String,
    ) {
        clearLegacySummariesOnce()
        AiSummaryProvider.entries.forEach { provider ->
            cacheManager.invalidate(legacyCacheKey(repoId, provider, language))
        }
        cacheManager.put(cacheKey(repoId, language), summary, SUMMARY_TTL_MS)
    }

    private suspend fun clearLegacySummariesOnce() {
        if (cacheCleanupDone) return
        cacheCleanupMutex.withLock {
            if (cacheCleanupDone) return
            if (cacheManager.get<String>(SUMMARY_SCHEMA_KEY) != SUMMARY_SCHEMA_VERSION) {
                cacheManager.invalidateByPrefix(SUMMARY_CACHE_PREFIX)
                cacheManager.put(SUMMARY_SCHEMA_KEY, SUMMARY_SCHEMA_VERSION, SUMMARY_SCHEMA_TTL_MS)
            }
            cacheCleanupDone = true
        }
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
        language: String,
    ): String = "ai-summary:$repoId:${language.trim().ifBlank { DEFAULT_LANGUAGE_TAG }}"

    private fun legacyCacheKey(
        repoId: Long,
        provider: AiSummaryProvider,
        language: String,
    ): String = "ai-summary:$repoId:${provider.name}:$language"

    private fun buildPrompt(
        repoName: String,
        repoTopics: List<String>,
        repoDescription: String?,
        language: String,
    ): String =
        buildString {
            appendLine("Output language: ${languageLabel(language)}")
            appendLine("Repository name: $repoName")
            val topics =
                repoTopics
                    .filter { it.isNotBlank() }
                    .take(MAX_TOPIC_COUNT)
                    .joinToString(", ")
            appendLine("Repository tags: ${topics.ifBlank { "none" }}")
            append("Repository description: ")
            append(repoDescription?.takeIf { it.isNotBlank() } ?: "No description provided.")
        }

    private fun summarySystemPrompt(language: String): String =
        """
        你是应用商店的编辑，为开源项目写一句话功能介绍。
        必须用${languageLabel(language)}输出，不要逐字直译英文简介。
        综合项目名称、标签和描述，提炼这个软件的“核心用途”和“主要功能亮点”。
        用普通用户一眼能看懂的大白话，控制在 60 字以内，先说用途再说亮点，直击重点。
        只输出纯文本一句话，不要 Markdown、标题、项目符号、引号或额外说明。
        信息不足时只依据已有内容谨慎概括，不要编造功能。
        """.trimIndent()

    private fun languageLabel(language: String): String {
        val tag = language.trim().ifBlank { DEFAULT_LANGUAGE_TAG }
        return AppLanguages.findByTag(tag)?.displayName ?: tag
    }

    private companion object {
        const val SUMMARY_TTL_MS = 30L * 24 * 60 * 60 * 1000
        const val SUMMARY_CACHE_PREFIX = "ai-summary:"
        const val SUMMARY_SCHEMA_KEY = "ai-summary-schema-version"
        const val SUMMARY_SCHEMA_VERSION = "llm-summaries-v1"
        const val SUMMARY_SCHEMA_TTL_MS = 10L * 365 * 24 * 60 * 60 * 1000
        const val MAX_TOPIC_COUNT = 10
        const val DEFAULT_LANGUAGE_TAG = "zh-CN"
        const val POLLINATIONS_CHAT_URL = "https://text.pollinations.ai/openai/chat/completions"
        const val POLLINATIONS_MODEL = "openai"
        const val POLLINATIONS_BACKUP_MODEL = "openai-fast"
        const val OLLAMA_CHAT_URL = "http://127.0.0.1:11434/v1/chat/completions"
        const val OLLAMA_MODEL = "llama3.2"
        const val REQUEST_INTERVAL_MS = 4_000L
        const val RETRY_DELAY_MS = 4_000L
        const val RATE_LIMIT_RETRY_COUNT = 3
        const val PRIORITY_POLL_DELAY_MS = 100L
    }
}

private suspend fun postAndReadCompletion(
    client: io.ktor.client.HttpClient,
    json: Json,
    endpoint: Endpoint,
    systemPrompt: String,
    prompt: String,
): Result<String> {
    val request =
        ChatCompletionRequest(
            model = endpoint.model,
            messages =
                listOf(
                    ChatMessageDto(role = "system", content = systemPrompt),
                    ChatMessageDto(role = "user", content = prompt),
                ),
            temperature = 0.3,
        )
    val bodyText = json.encodeToString(ChatCompletionRequest.serializer(), request)
    val response =
        client.post(endpoint.url) {
            contentType(ContentType.Application.Json)
            if (endpoint.apiKey.isNotBlank()) {
                header(HttpHeaders.Authorization, "Bearer ${endpoint.apiKey}")
            }
            setBody(TextContent(bodyText, ContentType.Application.Json))
        }
    val responseText = response.bodyAsText()
    return if (!response.status.isSuccess()) {
        val detail =
            try {
                errorMessageOf(json, responseText)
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
        val body =
            try {
                json.decodeFromString(ChatCompletionResponse.serializer(), responseText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return Result.failure(aiSummaryTransportException(e))
            }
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

private fun aiSummaryTransportException(e: Exception): AiSummaryException.Transport {
    val reason = e::class.simpleName ?: "Exception"
    val detail =
        e.message
            ?.trim()
            ?.take(80)
            ?.takeIf { it.isNotBlank() }
    return AiSummaryException.Transport(
        reason = if (detail != null) "$reason: $detail" else reason,
    )
}

private fun errorMessageOf(
    json: Json,
    body: String,
): String? {
    if (body.isBlank()) return null
    val detail =
        try {
            val root = json.parseToJsonElement(body)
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
