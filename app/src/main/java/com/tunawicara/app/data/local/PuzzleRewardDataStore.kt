package com.tunawicara.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * DataStore for managing puzzle reward state persistence
 * Supports multiple puzzles with independent progress
 */
@Singleton
class PuzzleRewardDataStore @Inject constructor(
    private val context: Context
) {
    companion object {
        private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
            name = "puzzle_reward_preferences"
        )
        
        private const val PUZZLE_PREFIX = "puzzle_"
        private val PRACTICE_SESSION_COUNT = intPreferencesKey("practice_session_count")
        
        // Grid configuration
        const val TOTAL_PIECES = 9  // 3 columns x 3 rows
        
        private fun getKeyForPuzzle(puzzleId: Int) = 
            stringPreferencesKey("${PUZZLE_PREFIX}${puzzleId}")
    }
    
    /**
     * Get flow of unlocked piece indices for a specific puzzle
     */
    fun getUnlockedPieces(puzzleId: Int): Flow<Set<Int>> {
        return context.dataStore.data.map { preferences ->
            val jsonString = preferences[getKeyForPuzzle(puzzleId)] ?: ""
            parseJsonArray(jsonString)
        }
    }

    /**
     * Get number of available practice sessions (tokens)
     */
    fun getPracticeSessionCount(): Flow<Int> {
        return context.dataStore.data.map { preferences ->
            preferences[PRACTICE_SESSION_COUNT] ?: 0
        }
    }
    
    /**
     * Increment practice session count (add token)
     */
    suspend fun incrementPracticeSessionCount() {
        context.dataStore.edit { preferences ->
            val current = preferences[PRACTICE_SESSION_COUNT] ?: 0
            preferences[PRACTICE_SESSION_COUNT] = current + 1
        }
    }
    
    /**
     * Decrement practice session count (consume token)
     */
    suspend fun decrementPracticeSessionCount() {
        context.dataStore.edit { preferences ->
            val current = preferences[PRACTICE_SESSION_COUNT] ?: 0
            if (current > 0) {
                preferences[PRACTICE_SESSION_COUNT] = current - 1
            }
        }
    }
    
    /**
     * Save unlocked piece indices for a specific puzzle
     */
    suspend fun saveUnlockedPieces(puzzleId: Int, unlockedPieces: Set<Int>) {
        context.dataStore.edit { preferences ->
            preferences[getKeyForPuzzle(puzzleId)] = formatJsonArray(unlockedPieces)
        }
    }
    
    /**
     * Add a single unlocked piece to a specific puzzle
     */
    suspend fun addUnlockedPiece(puzzleId: Int, pieceIndex: Int) {
        context.dataStore.edit { preferences ->
            val currentJson = preferences[getKeyForPuzzle(puzzleId)] ?: ""
            val currentSet = parseJsonArray(currentJson)
            val newSet = currentSet + pieceIndex
            preferences[getKeyForPuzzle(puzzleId)] = formatJsonArray(newSet)
        }
    }
    
    /**
     * Reset a specific puzzle
     */
    suspend fun resetPuzzle(puzzleId: Int) {
        context.dataStore.edit { preferences ->
            preferences[getKeyForPuzzle(puzzleId)] = "[]"
        }
    }
    
    /**
     * Reset all puzzles
     */
    suspend fun resetAllPuzzles() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
    
    // Helper functions
    private fun parseJsonArray(jsonString: String): Set<Int> {
        if (jsonString.isEmpty()) return emptySet()
        
        return jsonString
            .removeSurrounding("[", "]")
            .split(",")
            .filter { it.isNotBlank() }
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it < TOTAL_PIECES } // Ensure strictly within bounds
            .toSet()
    }
    
    private fun formatJsonArray(set: Set<Int>): String {
        return set.sorted().joinToString(
            prefix = "[",
            postfix = "]",
            separator = ","
        )
    }
}
