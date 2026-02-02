package com.tunawicara.app.presentation.trofi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tunawicara.app.domain.repository.PuzzleRewardRepository
import com.tunawicara.app.domain.usecase.UnlockPuzzlePieceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Wrapper ViewModel that manages puzzle state for a specific puzzle ID
 * Uses a simpler approach without AssistedInject
 */
@HiltViewModel
class PuzzleRewardViewModelWrapper @Inject constructor(
    private val repository: PuzzleRewardRepository,
    private val unlockPuzzlePieceUseCase: UnlockPuzzlePieceUseCase
) : ViewModel() {
    
    private val _state = MutableStateFlow(PuzzleRewardState())
    val state: StateFlow<PuzzleRewardState> = _state.asStateFlow()
    
    // Track current puzzle ID and collection job
    private var currentPuzzleId: Int = -1
    private var collectionJob: kotlinx.coroutines.Job? = null
    
    /**
     * Set the puzzle ID and load its data
     * Only reloads if the ID actually changes
     */
    fun setPuzzleId(puzzleId: Int) {
        if (currentPuzzleId != puzzleId) {
            currentPuzzleId = puzzleId
            loadUnlockedPieces()
        }
    }
    
    /**
     * Load unlocked pieces for the current puzzle
     * Cancels any existing collection job first
     */
    /**
     * Load unlocked pieces for the current puzzle
     * Cancels any existing collection job first
     */
    private fun loadUnlockedPieces() {
        // Cancel previous job to avoid multiple collectors
        collectionJob?.cancel()
        
        collectionJob = viewModelScope.launch {
            try {
                // Ensure we have a valid ID
                if (currentPuzzleId < 0) return@launch
                
                // Combine flows or collect separately. For simplicity, we launch a separate coroutine for practice session
                launch {
                    repository.getPracticeSessionCount().collect { count ->
                        _state.update { it.copy(practiceSessionCount = count) }
                    }
                }
                
                repository.getUnlockedPieces(currentPuzzleId).collect { unlockedPieces ->
                    _state.update { currentState ->
                        currentState.copy(
                            unlockedPieces = unlockedPieces,
                            totalPieces = repository.getTotalPieces()
                        )
                    }
                }
            } catch (e: Exception) {
                // Log error or handle it
                e.printStackTrace()
            }
        }
    }
    
    /**
     * Unlock the next random piece for the current puzzle
     */
    fun unlockNextPiece() {
        if (currentPuzzleId < 0) return
        
        // Validation: Check if user has practiced
        if (_state.value.practiceSessionCount <= 0) {
            _state.update { it.copy(error = "Selesaikan latihan berbicara dulu untuk membuka puzzle!") }
            return
        }
        
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            
            try {
                val result = unlockPuzzlePieceUseCase(currentPuzzleId)
                
                result.fold(
                    onSuccess = { unlockedIndex ->
                        // Consume one practice session token
                        repository.decrementPracticeSessionCount()
                        
                         // Success! State will update via flow collection
                        _state.update { currentState ->
                            currentState.copy(
                                lastUnlockedPiece = unlockedIndex,
                                isLoading = false,
                                error = null
                            )
                        }
                        
                        // Reset lastUnlockedPiece after animation completes
                        kotlinx.coroutines.delay(1000L)
                        _state.update { it.copy(lastUnlockedPiece = null) }
                    },
                    onFailure = { exception ->
                        _state.update { currentState ->
                            currentState.copy(
                                isLoading = false,
                                error = "Gagal membuka: ${exception.message}"
                            )
                        }
                    }
                )
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }
    
    /**
     * Reset the current puzzle
     */
    fun resetPuzzle() {
        if (currentPuzzleId < 0) return
        
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            repository.resetPuzzle(currentPuzzleId)
            _state.update { it.copy(isLoading = false, lastUnlockedPiece = null, error = null) }
        }
    }
    
    /**
     * Clear error message
     */
    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}
