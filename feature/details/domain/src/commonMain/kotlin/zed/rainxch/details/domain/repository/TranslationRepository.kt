package zed.rainxch.details.domain.repository

import zed.rainxch.details.domain.model.TranslationResult

interface TranslationRepository {
    suspend fun translate(
        text: String,
        targetLanguage: String,
        sourceLanguage: String = "auto",
    ): TranslationResult

    suspend fun translateWithGoogle(
        text: String,
        targetLanguage: String,
    ): TranslationResult

    fun getDeviceLanguageCode(): String
}
