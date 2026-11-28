package zed.rainxch.core.domain.repository

import zed.rainxch.core.domain.model.ai.AiSummarySettings

interface AiSummaryRepository {
    suspend fun getCachedSummary(
        repoId: Long,
        language: String,
    ): String?

    suspend fun generateSummary(
        repoId: Long,
        repoName: String,
        repoTopics: List<String>,
        repoDescription: String?,
        settings: AiSummarySettings,
        priority: Boolean = false,
    ): Result<String>

    suspend fun saveSummary(
        repoId: Long,
        language: String,
        summary: String,
    )
}
