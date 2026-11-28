package zed.rainxch.core.domain.model.ai

sealed class AiSummaryException : Exception() {
    data class Http(
        val statusCode: Int,
        val detail: String?,
    ) : AiSummaryException()

    data class Transport(
        val reason: String,
    ) : AiSummaryException()

    data object EmptyResponse : AiSummaryException()

    data object MissingDescription : AiSummaryException()

    data object NotConfigured : AiSummaryException()
}
