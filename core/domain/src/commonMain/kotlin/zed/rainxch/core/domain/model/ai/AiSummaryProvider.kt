package zed.rainxch.core.domain.model.ai

enum class AiSummaryProvider {
    GOOGLE_TRANSLATE,
    POLLINATIONS,
    FREE_AI,
    OLLAMA,
    CUSTOM,
    ;

    companion object {
        fun fromName(raw: String?): AiSummaryProvider = entries.firstOrNull { it.name == raw } ?: GOOGLE_TRANSLATE
    }
}
