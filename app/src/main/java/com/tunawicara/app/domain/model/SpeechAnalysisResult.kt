package com.tunawicara.app.domain.model

data class SpeechAnalysisResult(
    val accuracy: Int,      // 0-100%
    val clarity: Int,       // 0-100%
    val overallScore: Int,  // 0-100%
    val feedback: String,   // e.g. "Bagus!", "Coba lagi"
    val recognizedText: String
)
