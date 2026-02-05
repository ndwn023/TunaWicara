package com.tunawicara.app.domain.repository

import com.tunawicara.app.data.model.DailySession
import kotlinx.coroutines.flow.Flow

/**
 * Repository for managing daily practice sessions in Firestore
 */
interface DailySessionRepository {
    /**
     * Save daily session to Firestore
     * @param session The session to save
     * @return Result indicating success or failure
     */
    suspend fun saveDailySession(session: DailySession): Result<Unit>
    
    /**
     * Get user's session for specific date
     * @param userId User's ID
     * @param date Date in YYYY-MM-DD format
     * @return Session if found, null otherwise
     */
    suspend fun getSessionByDate(userId: String, date: String): DailySession?
    
    /**
     * Get all user's sessions
     * @param userId User's ID
     * @return Flow of sessions ordered by date (newest first)
     */
    fun getUserSessions(userId: String): Flow<List<DailySession>>
    
    /**
     * Get last N sessions for user
     * @param userId User's ID
     * @param limit Number of sessions to retrieve
     * @return Flow of recent sessions
     */
    fun getRecentSessions(userId: String, limit: Int): Flow<List<DailySession>>
}
