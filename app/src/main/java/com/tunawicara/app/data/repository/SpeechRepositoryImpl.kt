package com.tunawicara.app.data.repository

import com.tunawicara.app.data.audio.AudioRecorderManager
import com.tunawicara.app.data.audio.SpeechAnalyzer
import com.tunawicara.app.data.audio.SpeechClassifier
import com.tunawicara.app.domain.model.SpeechAnalysisResult
import com.tunawicara.app.domain.model.SpeechRecognitionResult
import com.tunawicara.app.domain.repository.SpeechRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

class SpeechRepositoryImpl @Inject constructor(
    private val speechAnalyzer: SpeechAnalyzer,
    private val audioRecorderManager: AudioRecorderManager,
    private val speechClassifier: SpeechClassifier
) : SpeechRepository {

    override suspend fun startListening(languageCode: String): Flow<SpeechRecognitionResult> {
        // IMPORTANT: AudioRecorder and SpeechRecognizer CANNOT run simultaneously!
        // Android only allows ONE app to access microphone at a time.
        // We prioritize SpeechRecognizer for speech-to-text feedback.
        // Audio recording is disabled during speech recognition.
        
        // DISABLED: Causes microphone conflict with SpeechRecognizer
        // audioRecorderManager.startRecording() 
        
        return speechAnalyzer.startListening(languageCode)
    }

    override suspend fun stopListening(): String? {
        // Since we're not recording audio, return null
        // val path = audioRecorderManager.stopRecording()
        return null
    }
    
    override fun stopSpeechRecognition() {
        println("SpeechRepositoryImpl: Stopping speech recognition")
        speechAnalyzer.stopListening()
    }

    override suspend fun analyzeSpeech(targetText: String, recordedText: String): SpeechAnalysisResult {
        println("Analyzing speech - Target: '$targetText', Recorded: '$recordedText'")
        
        // Calculate Accuracy (Levenshtein Distance)
        val accuracy = calculateAccuracy(targetText, recordedText)
        
        // Calculate Clarity
        // In a real implementation, we would analyze the audio file from audioRecorderManager.
        // For MVP, we use a placeholder or derived simple metric (e.g. length ratio)
        // Let's assume clarity is related to how close the length of recognized text is to target text
        // (This is a naive heuristic for "did they say the whole thing?")
        val lengthRatio = if (targetText.isNotEmpty()) {
            min(1.0, recordedText.length.toDouble() / targetText.length.toDouble())
        } else 0.0
        val clarity = (lengthRatio * 100).toInt().coerceIn(0, 100)
        
        // Overall Score
        val overallScore = (accuracy + clarity) / 2
        
        println("Analysis result - Accuracy: $accuracy%, Clarity: $clarity%, Overall: $overallScore%")
        
        // Feedback
        val feedback = when {
            overallScore >= 80 -> "Luar biasa! Pengucapan sangat jelas."
            overallScore >= 60 -> "Bagus, tapi masih bisa ditingkatkan."
            overallScore >= 40 -> "Cukup baik, ayo coba lagi!"
            else -> "Terus berlatih, jangan menyerah!"
        }

        return SpeechAnalysisResult(
            accuracy = accuracy,
            clarity = clarity,
            overallScore = overallScore,
            feedback = feedback,
            recognizedText = recordedText
        )
    }

    private fun calculateAccuracy(target: String, recorded: String): Int {
        if (target.isEmpty() && recorded.isEmpty()) return 100
        if (target.isEmpty() || recorded.isEmpty()) return 0
        
        val t = target.lowercase().trim()
        val r = recorded.lowercase().trim()
        
        val distance = levenshteinDistance(t, r)
        val maxLength = max(t.length, r.length)
        
        val accuracy = (1.0 - distance.toDouble() / maxLength) * 100
        return accuracy.toInt().coerceIn(0, 100)
    }

    override suspend fun classifyAudio(wavPath: String): Pair<String, Float>? {
        val result = speechClassifier.classify(wavPath) ?: return null
        return result.label to result.confidence
    }

    override suspend fun startAudioRecording(): String? {
        return audioRecorderManager.startRecording()
    }

    override suspend fun stopAudioRecording(): String? {
        return audioRecorderManager.stopRecording()
    }

    private fun levenshteinDistance(lhs: CharSequence, rhs: CharSequence): Int {
        val lhsLen = lhs.length
        val rhsLen = rhs.length

        var costs = IntArray(rhsLen + 1) { it }
        var newCosts = IntArray(rhsLen + 1)

        for (i in 1..lhsLen) {
            newCosts[0] = i
            for (j in 1..rhsLen) {
                val match = if (lhs[i - 1] == rhs[j - 1]) 0 else 1
                newCosts[j] = min(min(newCosts[j - 1] + 1, costs[j] + 1), costs[j - 1] + match)
            }
            val swap = costs
            costs = newCosts
            newCosts = swap
        }

        return costs[rhsLen]
    }
}
