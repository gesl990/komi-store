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

val AiSummaryException.Http.isRateOrCrowded: Boolean
    get() = statusCode == HTTP_TOO_MANY_REQUESTS || statusCode == HTTP_PAYMENT_REQUIRED || statusCode == HTTP_SERVICE_UNAVAILABLE

private const val HTTP_TOO_MANY_REQUESTS = 429
private const val HTTP_PAYMENT_REQUIRED = 402
private const val HTTP_SERVICE_UNAVAILABLE = 503
