package com.tunawicara.app.domain.usecase

import com.tunawicara.app.domain.repository.SpeechRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class RecordSpeechUseCase @Inject constructor(
    private val speechRepository: SpeechRepository
) {
    suspend fun startListening(languageCode: String = "id-ID"): Flow<String> {
        return speechRepository.startListening(languageCode)
    }

    suspend fun stopListening(): String? {
        return speechRepository.stopListening()
    }
    
    fun stopSpeechRecognition() {
        speechRepository.stopSpeechRecognition()
    }
}
