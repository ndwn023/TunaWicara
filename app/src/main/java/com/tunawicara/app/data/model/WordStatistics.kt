package com.tunawicara.app.data.model

/**
 * Statistics of user's word practice progress
 */
data class WordStatistics(
    val mastered: Int = 0,      // Words with 100% score
    val inProgress: Int = 0,    // Words with < 100% score
    val untried: Int = 0        // Words never attempted
) {
    val total: Int
        get() = mastered + inProgress + untried
    
    val percentageComplete: Int
        get() = if (total == 0) 0 else (mastered * 100 / total)
}
