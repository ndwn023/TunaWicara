package com.tunawicara.app.domain.usecase

import com.tunawicara.app.domain.model.SpeechAnalysisResult
import com.tunawicara.app.domain.repository.SpeechRepository
import javax.inject.Inject

class AnalyzeSpeechUseCase @Inject constructor(
    private val speechRepository: SpeechRepository
) {
    suspend operator fun invoke(targetText: String, recordedText: String): SpeechAnalysisResult {
        return speechRepository.analyzeSpeech(targetText, recordedText)
    }
}
