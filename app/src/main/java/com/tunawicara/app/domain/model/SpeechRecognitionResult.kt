package com.tunawicara.app.domain.model

data class SpeechRecognitionResult(
    val transcript: String,
    val confidence: Float,  // 0f..1f dari CONFIDENCE_SCORES, atau -1f jika tidak tersedia
    val isFinal: Boolean
)
