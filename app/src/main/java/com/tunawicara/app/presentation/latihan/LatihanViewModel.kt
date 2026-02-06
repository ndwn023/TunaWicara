package com.tunawicara.app.presentation.latihan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.tunawicara.app.data.audio.AudioPlayerManager
import com.tunawicara.app.data.audio.AudioRecorderManager
import com.tunawicara.app.data.model.MateriWicara
import com.tunawicara.app.domain.repository.MateriWicaraRepository
import com.tunawicara.app.domain.repository.PuzzleRewardRepository
import com.tunawicara.app.domain.usecase.GetMateriWithProgressUseCase
import com.tunawicara.app.domain.usecase.MateriWithProgress
import com.tunawicara.app.domain.usecase.AnalyzeSpeechUseCase
import com.tunawicara.app.domain.usecase.RecordSpeechUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.time.LocalDate
import javax.inject.Inject
import kotlin.random.Random

@HiltViewModel
class LatihanViewModel @Inject constructor(
    private val getMateriWithProgressUseCase: GetMateriWithProgressUseCase,
    private val materiWicaraRepository: MateriWicaraRepository,
    private val audioRecorderManager: AudioRecorderManager,
    private val audioPlayerManager: AudioPlayerManager,
    private val firebaseAuth: FirebaseAuth,
    private val puzzleRewardRepository: PuzzleRewardRepository,
    private val analyzeSpeechUseCase: AnalyzeSpeechUseCase,
    private val recordSpeechUseCase: RecordSpeechUseCase,
    private val saveDailySessionUseCase: com.tunawicara.app.domain.usecase.SaveDailySessionUseCase,
    private val getMasteredWordsUseCase: com.tunawicara.app.domain.usecase.GetMasteredWordsUseCase,
    private val textToSpeechManager: com.tunawicara.app.data.audio.TextToSpeechManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<LatihanState>(LatihanState.Loading)
    val uiState: StateFlow<LatihanState> = _uiState.asStateFlow()

    // Manual recording state tracking (since AudioRecorder is disabled)
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()
    
    // Fake recording duration (since AudioRecorder is disabled)
    private val _recordingDuration = MutableStateFlow(0L)
    val recordingDuration: StateFlow<Long> = _recordingDuration.asStateFlow()
    
    private var durationJob: Job? = null
    
    // Audio playback state
    private val _lastRecordedFilePath = MutableStateFlow<String?>(null)
    val lastRecordedFilePath: StateFlow<String?> = _lastRecordedFilePath.asStateFlow()
    
    // Similarity Score State (percentage 0-100, null if not calculated yet)
    private val _similarityScore = MutableStateFlow<Int?>(null)
    val similarityScore: StateFlow<Int?> = _similarityScore.asStateFlow()
    
    // Recognized Text State
    private val _recognizedText = MutableStateFlow<String?>(null)
    val recognizedText: StateFlow<String?> = _recognizedText.asStateFlow()
    
    // Result dialog state - show results before auto-advancing
    private val _showResultDialog = MutableStateFlow(false)
    val showResultDialog: StateFlow<Boolean> = _showResultDialog.asStateFlow()
    
    // Session tracking for one-attempt feature
    private val _sessionResults = mutableListOf<com.tunawicara.app.data.model.WordResult>()
    private val _sessionReport = MutableStateFlow<com.tunawicara.app.data.model.SessionReport?>(null)
    val sessionReport: StateFlow<com.tunawicara.app.data.model.SessionReport?> = _sessionReport.asStateFlow()
    
    val isPlaying = audioPlayerManager.isPlaying
    val playbackPosition = audioPlayerManager.currentPosition
    val playbackDuration = audioPlayerManager.duration
    
    // Text-to-Speech speaking state
    val isSpeaking = textToSpeechManager.isSpeaking

    // Variable to hold recognized text
    private var recognizedTextBuilder = StringBuilder()
    private var recordingJob: Job? = null

    init {
        loadMateriWicara()
    }

    /**
     * Load materi wicara with user progress
     */
    fun loadMateriWicara() {
        val userId = firebaseAuth.currentUser?.uid
        
        // If user is not logged in, we might get PERMISSION_DENIED depending on rules.
        // We still attempt to fetch, using a dummy ID only if necessary for the flow logic, 
        // but awareness that Firestore might reject it is needed.
        val effectiveUserId = userId ?: "guest_user"
        
        viewModelScope.launch {
            _uiState.value = LatihanState.Loading
            
            // Try to fetch real data
            getMateriWithProgressUseCase(effectiveUserId)
                .catch { e ->
                    // Log the error for debugging
                    println("Error loading Firestore data: ${e.message}. Switching to MOCK data.")
                    
                    // Fallback to Mock Data if Firestore fails
                    val mockList = listOf(
                        MateriWithProgress(
                             MateriWicara(
                                 "1", "Laba-Laba", "kata", 1, "https://img.freepik.com/free-vector/spider-cartoon-character_1308-133065.jpg"
                             ), false
                        ),
                        MateriWithProgress(
                             MateriWicara(
                                 "2", "Kupu-Kupu", "kata", 2, "https://img.freepik.com/free-vector/butterfly-cartoon-character_1308-133066.jpg"
                             ), false
                        ),
                        MateriWithProgress(
                             MateriWicara(
                                 "3", "Bola", "kata", 3, null
                             ), true
                        )
                    )
                    
                    val currentState = _uiState.value
                    val currentIndex = if (currentState is LatihanState.Success) {
                        currentState.currentIndex
                    } else {
                        0
                    }
                    
                    _uiState.value = LatihanState.Success(
                        materiList = mockList,
                        currentIndex = currentIndex.coerceIn(0, (mockList.size - 1).coerceAtLeast(0))
                    )
                }
                .collect { materiList ->
                    if (materiList.isEmpty()) {
                        println("Firestore returned empty list. Check collection 'materi_wicara'.")
                    }
                    
                    // Filter to daily 5 words (excluding mastered words)
                    val dailyWords = selectDailyWords(materiList, 5)
                    
                    // Check if all words mastered
                    if (dailyWords.isEmpty() && materiList.isNotEmpty()) {
                        println("🎉 All words have been mastered!")
                        val userId = firebaseAuth.currentUser?.uid
                        val masteredWords = if (userId != null) {
                            getMasteredWordsUseCase(userId)
                        } else {
                            emptySet()
                        }
                        
                        _uiState.value = LatihanState.AllMastered(
                            totalWords = materiList.size,
                            masteredWords = masteredWords.size
                        )
                        return@collect
                    }
                    
                    println("Total words: ${materiList.size}, Daily words: ${dailyWords.size}")
                    
                    val currentState = _uiState.value
                    val currentIndex = if (currentState is LatihanState.Success) {
                        currentState.currentIndex.coerceIn(0, (dailyWords.size - 1).coerceAtLeast(0))
                    } else {
                        0
                    }
                    _uiState.value = LatihanState.Success(
                        materiList = dailyWords,  // Only show daily selected words (non-mastered)
                        currentIndex = currentIndex
                    )
                }
        }
    }
    
    /**
     * Navigate to next materi
     */
    fun nextMateri() {
        val currentState = _uiState.value
        if (currentState is LatihanState.Success && currentState.hasNext) {
            _uiState.value = currentState.copy(currentIndex = currentState.currentIndex + 1)
            // Reset score for new materi
            _similarityScore.value = null
        }
    }
    
    /**
     * Navigate to previous materi
     */
    fun previousMateri() {
        val currentState = _uiState.value
        if (currentState is LatihanState.Success && currentState.hasPrevious) {
            _uiState.value = currentState.copy(currentIndex = currentState.currentIndex - 1)
            // Reset score for new materi
            _similarityScore.value = null
        }
    }
    
    /**
     * Select daily words based on current date, excluding mastered words
     * Uses date as seed to ensure consistent selection throughout the day
     * @param allWords All available words
     * @param dailyCount Number of words to select (default 5)
     * @return List of selected words for today (excluding 100% mastered words)
     */
    private suspend fun selectDailyWords(
        allWords: List<MateriWithProgress>,
        dailyCount: Int = 5
    ): List<MateriWithProgress> {
        if (allWords.isEmpty()) return emptyList()
        
        // Get mastered words (100% score) for current user
        val userId = firebaseAuth.currentUser?.uid
        val masteredWords = if (userId != null) {
            getMasteredWordsUseCase(userId)
        } else {
            emptySet()  // Guest users see all words
        }
        
        // Filter out mastered words
        val wordsToLearn = allWords.filter { materiWithProgress ->
            materiWithProgress.materi.teks !in masteredWords
        }
        
        println("📚 Total words: ${allWords.size}")
        println("✅ Mastered words: ${masteredWords.size} - $masteredWords")
        println("📖 Words to learn: ${wordsToLearn.size}")
        
        // Check if all words mastered
        if (wordsToLearn.isEmpty()) {
            println("🎉 All words mastered!")
            return emptyList()
        }
        
        // Get current date as string (e.g., "2026-02-05")
        val today = LocalDate.now().toString()
        
        // Use date hashCode as seed for consistent randomization
        val seed = today.hashCode().toLong()
        val random = Random(seed)
        
        // Shuffle remaining words and take first N
        val selectedWords = wordsToLearn
            .shuffled(random)
            .take(dailyCount.coerceAtMost(wordsToLearn.size))
        
        println("🎯 Selected ${selectedWords.size} words for today: ${selectedWords.map { it.materi.teks }}")
        
        return selectedWords
    }

    
    /**
     * Mark current materi as recorded and save the recording path
     */
    fun markMateriAsRecorded(recordingPath: String?) {
        val userId = firebaseAuth.currentUser?.uid ?: return
        val currentState = _uiState.value
        
        if (currentState is LatihanState.Success) {
            val currentMateri = currentState.currentMateri ?: return
            
            viewModelScope.launch {
                materiWicaraRepository.updateMateriProgress(
                    userId = userId,
                    materiId = currentMateri.materi.id,
                    recordingPath = recordingPath
                )
            }
        }
    }
    
    /**
     * Toggle recording with permission check
     */
    fun toggleRecordingWithPermission(onPermissionNeeded: () -> Unit) {
        if (!audioRecorderManager.hasRecordPermission()) {
            onPermissionNeeded()
            return
        }
        
        toggleRecording()
    }
    
    /**
     * Toggle recording state (start/stop)
     */
    fun toggleRecording() {
        viewModelScope.launch {
            if (_isRecording.value) {
                // Stop recording
                stopRecording()
            } else {
                // Start recording
                startRecording()
            }
        }
    }

    private suspend fun startRecording() {
        recognizedTextBuilder.clear()
        _similarityScore.value = null
        _recognizedText.value = "Mendengarkan..."
        
        // Set recording state manually
        _isRecording.value = true
        _recordingDuration.value = 0L
        
        // Start duration counter
        durationJob?.cancel()
        durationJob = viewModelScope.launch {
            while (_isRecording.value) {
                delay(100)
                _recordingDuration.value += 100
            }
        }
        
        recordingJob = viewModelScope.launch {
            try {
                // Add timeout - 15 seconds
                withTimeout(15000L) {
                    recordSpeechUseCase.startListening()
                        .collect { partialText ->
                            println("Recognized text: $partialText")
                            
                            // Check if it's an error message from SpeechAnalyzer
                            if (partialText.startsWith("ERROR: ")) {
                                _recognizedText.value = partialText.removePrefix("ERROR: ")
                                println("Speech recognition error: $partialText")
                            } else {
                                // Store partial result internally, but DON'T show to user yet
                                recognizedTextBuilder.setLength(0)
                                recognizedTextBuilder.append(partialText)
                                // Keep showing "Mendengarkan..." until user clicks stop
                                // _recognizedText.value = partialText  // DISABLED: Don't show partial
                            }
                        }
                }
            } catch (e: TimeoutCancellationException) {
                println("Speech recognition timeout")
                _recognizedText.value = "Timeout: Tidak mendengar suara. Coba lagi."
            } catch (e: Exception) {
                println("Speech recognition exception: ${e.message}")
                e.printStackTrace()
                _recognizedText.value = "Error: ${e.message ?: "Terjadi kesalahan"}"
            }
        }
    }

    private suspend fun stopRecording() {
        // Stop duration counter
        durationJob?.cancel()
        _isRecording.value = false
        
        // STEP 1: Stop speech recognition properly (triggers onResults)
        println("Stopping speech recognition...")
        recordSpeechUseCase.stopSpeechRecognition()
        
        // STEP 2: Wait for final results to arrive
        delay(500)
        
        // STEP 3: Stop audio recording (returns null now since AudioRecorder is disabled)
        val filePath = recordSpeechUseCase.stopListening()
        
        // STEP 4: Cancel the job (flow should already be closed naturally)
        recordingJob?.cancel()
        
        _lastRecordedFilePath.value = filePath  // Will be null
        if (filePath != null) {
            println("Recording saved to: $filePath")
        } else {
            println("No audio file saved (AudioRecorder disabled to avoid mic conflict)")
        }
        
        // Get the final recognized text from buffer
        val recognizedText = recognizedTextBuilder.toString()
        
        println("Final recognized text: '$recognizedText'")
        
        // Check if we have valid text
        if (recognizedText.isEmpty()) {
            println("No valid speech recognized. Score will be 0%")
            _similarityScore.value = 0
            _recognizedText.value = "Tidak ada suara yang terdengar"
            return
        }
        
        // NOW show the final recognized text to user
        _recognizedText.value = recognizedText
        
        // Check if there was an error in the text
        if (recognizedText.startsWith("ERROR") || 
            recognizedText.contains("Timeout") || 
            recognizedText.contains("Error") ||
            recognizedText.contains("cancelled")) {
            println("Error in recognized text. Score will be 0%")
            _similarityScore.value = 0
            
            // Still store result even if error
            storeWordResult(recognizedText, 0)
            return
        }

        // Mark current materi as recorded (even without audio file, we have speech recognition)
        // Using a dummy path since we only care about marking progress
        markMateriAsRecorded(filePath ?: "speech_recognized_${System.currentTimeMillis()}")
        
        // NOTE: Puzzle unlock moved to session completion (after 5 words with avg >= 80%)
        // puzzleRewardRepository.incrementPracticeSessionCount()
        
        // Calculate score
        calculateSimilarity()
        
        // Store result and handle auto-next or report
        val finalScore = _similarityScore.value ?: 0
        storeWordResult(recognizedText, finalScore)
    }
    
    /**
     * Store word result and handle auto-next or show report
     */
    private suspend fun storeWordResult(recognizedWord: String, score: Int) {
        val currentState = _uiState.value
        if (currentState !is LatihanState.Success) return
        
        val currentMateri = currentState.currentMateri ?: return
        
        // Create and store result
        val result = com.tunawicara.app.data.model.WordResult(
            targetWord = currentMateri.materi.teks,
            recognizedWord = recognizedWord,
            score = score
        )
        _sessionResults.add(result)
        
        println("Stored result ${_sessionResults.size}/5: ${result.targetWord} = ${result.score}%")
        
        // Check if session complete (all 5 words done)
        if (_sessionResults.size >= 5) {
            // Generate final report
            val report = com.tunawicara.app.data.model.SessionReport(
                results = _sessionResults.toList(),
                date = LocalDate.now().toString()
            )
            _sessionReport.value = report
            println("Session complete! Average: ${report.averageScore}%")
            
            // Unlock puzzle piece if average score >= 80%
            if (report.averageScore >= 80) {
                puzzleRewardRepository.incrementPracticeSessionCount()
                println("✅ Puzzle piece unlocked! (Average: ${report.averageScore}%)")
            } else {
                println("⚠️ No puzzle unlock - score too low (${report.averageScore}% < 80%)")
            }
            
            // Save to Firestore
            saveSessionToFirestore(report)
        } else {
            // Show result dialog instead of auto-advancing immediately
            _showResultDialog.value = true
        }
    }
    
    /**
     * Save session results to Firestore
     */
    private fun saveSessionToFirestore(report: com.tunawicara.app.data.model.SessionReport) {
        val userId = firebaseAuth.currentUser?.uid
        
        if (userId == null) {
            println("⚠️ User not logged in, session not saved to Firestore")
            return
        }
        
        viewModelScope.launch {
            val result = saveDailySessionUseCase(userId, report)
            
            result.onSuccess {
                println("✅ Session successfully saved to Firestore")
            }.onFailure { error ->
                println("❌ Failed to save session to Firestore: ${error.message}")
                error.printStackTrace()
            }
        }
    }
    
    /**
     * Reset session for new day
     */
    fun resetSession() {
        _sessionResults.clear()
        _sessionReport.value = null
        _similarityScore.value = null
        _recognizedText.value = null
        _showResultDialog.value = false
    }
    
    /**
     * Proceed to next word after user confirms result dialog
     */
    fun proceedToNextWord() {
        _showResultDialog.value = false
        nextMateri()
        // Reset for next word
        _similarityScore.value = null
        _recognizedText.value = null
    }
    
    /**
     * Retry current word - clear results but stay on same word
     */
    fun retryCurrentWord() {
        _showResultDialog.value = false
        _similarityScore.value = null
        _recognizedText.value = null
        // Don't advance to next word, just clear results
    }

    private fun calculateSimilarity() {
        val currentState = _uiState.value
        if (currentState is LatihanState.Success) {
            val targetText = currentState.currentMateri?.materi?.teks ?: ""
            val recordedText = recognizedTextBuilder.toString()
            
            viewModelScope.launch {
                val result = analyzeSpeechUseCase(targetText, recordedText)
                _similarityScore.value = result.overallScore
                
                // Also update progress logic if needed
                 if (result.overallScore >= 70) { // Example threshold
                     // markMateriAsRecorded(filePath?) // We need file path for this
                     // puzzleRewardRepository.incrementPracticeSessionCount()
                 }
            }
        }
    }

    
    /**
     * Play the last recorded audio
     */
    fun playRecording() {
        _lastRecordedFilePath.value?.let { filePath ->
            audioPlayerManager.play(filePath)
        }
    }
    
    fun pausePlayback() {
        audioPlayerManager.pause()
    }
    
    fun resumePlayback() {
        audioPlayerManager.resume()
    }

    fun stopPlayback() {
        audioPlayerManager.stop()
    }
    
    /**
     * Speak the current word using Text-to-Speech
     */
    fun speakCurrentWord() {
        val currentState = _uiState.value
        if (currentState is LatihanState.Success) {
            val currentMateri = currentState.currentMateri
            if (currentMateri != null) {
                val text = currentMateri.materi.teks
                println("TTS: Speaking word: $text")
                textToSpeechManager.speak(text)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            if (isRecording.value) {
                audioRecorderManager.stopRecording()
            }
        }
        audioPlayerManager.release()
        textToSpeechManager.release()
    }
}
