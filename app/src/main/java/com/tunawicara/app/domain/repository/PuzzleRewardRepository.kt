package com.tunawicara.app.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for puzzle reward functionality
 * Supports multiple independent puzzles
 */
interface PuzzleRewardRepository {
    
    /**
     * Get flow of unlocked piece indices for a specific puzzle
     */
    fun getUnlockedPieces(puzzleId: Int): Flow<Set<Int>>
    
    /**
     * Unlock the next random piece for a specific puzzle
     * @param puzzleId The ID of the puzzle to unlock (0-6 for 7 puzzles)
     * @return Result containing the index of the unlocked piece, or error if all pieces are unlocked
     */
    suspend fun unlockNextPiece(puzzleId: Int): Result<Int>
    
    /**
     * Reset a specific puzzle progress
     */
    suspend fun resetPuzzle(puzzleId: Int)
    
    /**
     * Get the total number of pieces in the puzzle
     */
    fun getTotalPieces(): Int
    
    /**
     * Get flow of available practice session count (tokens)
     */
    fun getPracticeSessionCount(): Flow<Int>
    
    /**
     * Increment available practice session count
     */
    suspend fun incrementPracticeSessionCount()
    
    /**
     * Decrement available practice session count
     */
    suspend fun decrementPracticeSessionCount()
}
