package com.tunawicara.app.data.model

/**
 * Result of a single word practice attempt
 */
data class WordResult(
    val targetWord: String,
    val recognizedWord: String,
    val score: Int // 0-100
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
