package com.tunawicara.app.domain.usecase

import com.tunawicara.app.domain.repository.DailySessionRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Get list of words that user has mastered (scored 100%)
 */
class GetMasteredWordsUseCase @Inject constructor(
    private val repository: DailySessionRepository
) {
    /**
     * Get all words where user scored 100% at least once
     * @param userId User's ID
     * @return Set of mastered word texts
     */
    suspend operator fun invoke(userId: String): Set<String> {
        return try {
            val sessions = repository.getUserSessions(userId).first()
            
            val masteredWords = mutableSetOf<String>()
            
            // Iterate through all sessions
            sessions.forEach { session ->
                // Check each word result
                session.results.forEach { result ->
                    // If scored 100%, add to mastered list
                    if (result.score >= 100) {
                        masteredWords.add(result.targetWord)
                    }
                }
            }
            
            println("📊 User has mastered ${masteredWords.size} words: $masteredWords")
            masteredWords
        } catch (e: Exception) {
            println("⚠️ Failed to get mastered words: ${e.message}")
            emptySet()
        }
    }
}
