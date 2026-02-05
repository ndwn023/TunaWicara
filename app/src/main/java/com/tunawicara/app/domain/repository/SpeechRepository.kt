package com.tunawicara.app.domain.repository

import com.tunawicara.app.domain.model.SpeechAnalysisResult
import kotlinx.coroutines.flow.Flow

interface SpeechRepository {
    suspend fun startListening(languageCode: String = "id-ID"): Flow<String>
    suspend fun stopListening(): String?
    fun stopSpeechRecognition()
    suspend fun analyzeSpeech(targetText: String, recordedText: String): SpeechAnalysisResult
}
