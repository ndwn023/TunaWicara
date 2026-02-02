package com.tunawicara.app.data.repository

import com.tunawicara.app.data.local.PuzzleRewardDataStore
import com.tunawicara.app.domain.repository.PuzzleRewardRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Implementation of PuzzleRewardRepository
 * Handles puzzle reward business logic and persistence for multiple independent puzzles
 */
@Singleton
class PuzzleRewardRepositoryImpl @Inject constructor(
    private val dataStore: PuzzleRewardDataStore
) : PuzzleRewardRepository {
    
    override fun getUnlockedPieces(puzzleId: Int): Flow<Set<Int>> {
        return dataStore.getUnlockedPieces(puzzleId)
    }
    
    override suspend fun unlockNextPiece(puzzleId: Int): Result<Int> {
        return try {
            val currentUnlocked = dataStore.getUnlockedPieces(puzzleId).first()
            
            // Check if all pieces are already unlocked
            if (currentUnlocked.size >= PuzzleRewardDataStore.TOTAL_PIECES) {
                return Result.failure(Exception("All puzzle pieces are already unlocked"))
            }
            
            // Get all locked pieces
            val allIndices = (0 until PuzzleRewardDataStore.TOTAL_PIECES).toSet()
            val lockedPieces = allIndices - currentUnlocked
            
            // Randomly select one locked piece
            val randomLockedPiece = lockedPieces.random(Random.Default)
            
            // Unlock it
            dataStore.addUnlockedPiece(puzzleId, randomLockedPiece)
            
            Result.success(randomLockedPiece)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun resetPuzzle(puzzleId: Int) {
        dataStore.resetPuzzle(puzzleId)
    }
    
    override fun getTotalPieces(): Int = PuzzleRewardDataStore.TOTAL_PIECES

    override fun getPracticeSessionCount(): Flow<Int> {
        return dataStore.getPracticeSessionCount()
    }

    override suspend fun incrementPracticeSessionCount() {
        dataStore.incrementPracticeSessionCount()
    }

    override suspend fun decrementPracticeSessionCount() {
        dataStore.decrementPracticeSessionCount()
    }
}
