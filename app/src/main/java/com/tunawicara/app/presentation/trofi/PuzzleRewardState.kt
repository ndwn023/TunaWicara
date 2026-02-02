package com.tunawicara.app.presentation.trofi

/**
 * UI state for the puzzle reward screen
 */
data class PuzzleRewardState(
    val unlockedPieces: Set<Int> = emptySet(),
    val lastUnlockedPiece: Int? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val totalPieces: Int = 20,
    val practiceSessionCount: Int = 0
) {
    /**
     * Calculate progress percentage
     */
    val progressPercentage: Float
        get() = if (totalPieces > 0) {
            (unlockedPieces.size.toFloat() / totalPieces.toFloat()) * 100f
        } else 0f
    
    /**
     * Check if a specific piece is unlocked
     */
    fun isPieceUnlocked(index: Int): Boolean {
        return unlockedPieces.contains(index)
    }
    
    /**
     * Check if the puzzle is complete
     */
    val isComplete: Boolean
        get() = unlockedPieces.size >= totalPieces
}
