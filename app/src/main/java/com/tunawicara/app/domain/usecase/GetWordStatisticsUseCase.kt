package com.tunawicara.app.domain.usecase

import com.tunawicara.app.data.model.WordStatistics
import com.tunawicara.app.domain.repository.DailySessionRepository
import com.tunawicara.app.domain.repository.MateriWicaraRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Calculate word statistics from session history
 */
class GetWordStatisticsUseCase @Inject constructor(
    private val sessionRepository: DailySessionRepository,
    private val materiRepository: MateriWicaraRepository
) {
    /**
     * Get statistics for user
     * @param userId User's ID
     * @return Word statistics (mastered, in-progress, untried)
     */
    suspend operator fun invoke(userId: String): WordStatistics {
        return try {
            // Get all sessions
            val sessions = sessionRepository.getUserSessions(userId).first()
            
            // Get total available words
            val allWords = materiRepository.getMateriList().first()
            val totalWords = allWords.size
            
            // Find mastered words (100% score) and attempted words
            val masteredWords = mutableSetOf<String>()
            val attemptedWords = mutableSetOf<String>()
            
            sessions.forEach { session ->
                session.results.forEach { result ->
                    attemptedWords.add(result.targetWord)
                    
                    if (result.score >= 100) {
                        masteredWords.add(result.targetWord)
                    }
                }
            }
            
            // Calculate in-progress words (attempted but not 100%)
            val inProgressWords = attemptedWords - masteredWords
            
            // Calculate untried words
            val untriedWords = totalWords - attemptedWords.size
            
            val stats = WordStatistics(
                mastered = masteredWords.size,
                inProgress = inProgressWords.size,
                untried = untriedWords.coerceAtLeast(0)
            )
            
            println("📊 Word Statistics: Mastered=${stats.mastered}, InProgress=${stats.inProgress}, Untried=${stats.untried}")
            
            stats
        } catch (e: Exception) {
            println("⚠️ Failed to get statistics: ${e.message}")
            WordStatistics()
        }
    }
}
