package zed.rainxch.core.domain.model.ai

data class AiSummarySettings(
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "",
    val language: String = "zh-CN",
)
