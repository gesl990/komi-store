package zed.rainxch.core.domain.model.ai

data class AiSummarySettings(
    val provider: AiSummaryProvider = AiSummaryProvider.GOOGLE_TRANSLATE,
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "",
    val language: String = "zh-CN",
) {
    val isConfigured: Boolean
        get() =
            provider != AiSummaryProvider.CUSTOM ||
                (baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank())
}
