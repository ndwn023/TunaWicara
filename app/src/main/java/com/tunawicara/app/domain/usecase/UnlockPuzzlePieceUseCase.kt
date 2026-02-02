package com.tunawicara.app.domain.usecase

import com.tunawicara.app.domain.repository.PuzzleRewardRepository
import javax.inject.Inject

/**
 * Use case for unlocking a puzzle piece
 */
class UnlockPuzzlePieceUseCase @Inject constructor(
    private val repository: PuzzleRewardRepository
) {
    /**
     * Unlock a random piece for a specific puzzle
     * @param puzzleId The ID of the puzzle (0-6 for 7 puzzles)
     * @return Result containing the unlocked piece index
     */
    suspend operator fun invoke(puzzleId: Int): Result<Int> {
        return repository.unlockNextPiece(puzzleId)
    }
}
