package com.tunawicara.app.data.model

import com.google.firebase.Timestamp

/**
 * Daily practice session stored in Firestore
 */
data class DailySession(
    val userId: String = "",
    val date: String = "",
    val timestamp: Timestamp = Timestamp.now(),
    val averageScore: Int = 0,
    val totalWords: Int = 0,
    val results: List<WordResultFirestore> = emptyList()
) {
    /**
     * Firestore document ID format: "userId_date"
     * Example: "user123_2026-02-05"
     */
    val documentId: String
        get() = "${userId}_${date}"
}

/**
 * Word result for Firestore storage
 * Must have default values for Firestore serialization
 */
data class WordResultFirestore(
    val targetWord: String = "",
    val recognizedWord: String = "",
    val score: Int = 0
)
