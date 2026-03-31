package com.tunawicara.app.domain.repository

import com.tunawicara.app.domain.model.SpeechAnalysisResult
import com.tunawicara.app.domain.model.SpeechRecognitionResult
import kotlinx.coroutines.flow.Flow

interface SpeechRepository {
    suspend fun startListening(languageCode: String = "id-ID"): Flow<SpeechRecognitionResult>
    suspend fun stopListening(): String?
    fun stopSpeechRecognition()
    suspend fun analyzeSpeech(targetText: String, recordedText: String): SpeechAnalysisResult
    suspend fun classifyAudio(wavPath: String): Pair<String, Float>?
    suspend fun startAudioRecording(): String?
    suspend fun stopAudioRecording(): String?
}
