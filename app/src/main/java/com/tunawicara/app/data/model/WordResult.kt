package com.tunawicara.app.data.model

/**
 * Result of a single word practice attempt
 */
data class WordResult(
    val targetWord: String,
    val recognizedWord: String, // This will be the VTT result (primary)
    val score: Int,             // VTT score
    val tfliteWord: String = "", // TFLite result
    val tfliteScore: Int = 0     // TFLite score
)

/**
 * Complete session report for all daily words
 */
data class SessionReport(
    val results: List<WordResult>,
    val date: String
) {
    /**
     * Calculate average score across all words
     */
    val averageScore: Int
        get() = if (results.isEmpty()) 0 
                else results.map { it.score }.average().toInt()
    
    /**
     * Check if session is complete (all words attempted)
     */
    val isComplete: Boolean
        get() = results.size >= 5
}
