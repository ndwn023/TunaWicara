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
import com.tunawicara.app.domain.usecase.ClassifyAudioUseCase
import com.tunawicara.app.domain.usecase.RecognizeSpeechFromFileUseCase
import com.tunawicara.app.domain.usecase.RecordSpeechUseCase
import com.tunawicara.app.domain.usecase.SaveTestingResultUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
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
    private val classifyAudioUseCase: ClassifyAudioUseCase,
    private val recognizeSpeechFromFileUseCase: RecognizeSpeechFromFileUseCase,
    private val recordSpeechUseCase: RecordSpeechUseCase,
    private val saveTestingResultUseCase: SaveTestingResultUseCase,
    private val saveDailySessionUseCase: com.tunawicara.app.domain.usecase.SaveDailySessionUseCase,
    private val getMasteredWordsUseCase: com.tunawicara.app.domain.usecase.GetMasteredWordsUseCase,
    private val textToSpeechManager: com.tunawicara.app.data.audio.TextToSpeechManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<LatihanState>(LatihanState.Loading)
    val uiState: StateFlow<LatihanState> = _uiState.asStateFlow()

    // ── Recording phase: tracks whether user is on recording 1 (TFLite) or 2 (STT) ──
    enum class RecordingPhase { PHASE_1_TFLITE, PHASE_2_STT, DONE }
    private val _recordingPhase = MutableStateFlow(RecordingPhase.PHASE_1_TFLITE)
    val recordingPhase: StateFlow<RecordingPhase> = _recordingPhase.asStateFlow()

    // Temporary storage for TFLite result from Phase 1, used when Phase 2 completes
    private var phase1TfliteLabel: String = ""
    private var phase1TfliteConfidence: Float = 0f
    private var phase1TfliteScore: Int = 0
    private var phase1WavPath: String? = null

    // Manual recording state tracking
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()
    
    // Recording duration
    private val _recordingDuration = MutableStateFlow(0L)
    val recordingDuration: StateFlow<Long> = _recordingDuration.asStateFlow()
    
    private var durationJob: Job? = null
    
    // Audio playback state
    private val _lastRecordedFilePath = MutableStateFlow<String?>(null)
    val lastRecordedFilePath: StateFlow<String?> = _lastRecordedFilePath.asStateFlow()
    
    // Similarity Score State — from TFLite (Phase 1)
    private val _similarityScore = MutableStateFlow<Int?>(null)
    val similarityScore: StateFlow<Int?> = _similarityScore.asStateFlow()

    // Full speech analysis result from TFLite (accuracy, clarity, feedback)
    private val _speechAnalysisResult = MutableStateFlow<com.tunawicara.app.domain.model.SpeechAnalysisResult?>(null)
    val speechAnalysisResult: StateFlow<com.tunawicara.app.domain.model.SpeechAnalysisResult?> = _speechAnalysisResult.asStateFlow()

    // Google/Vosk STT transcript and analysis result — from Phase 2
    private val _sttTranscript = MutableStateFlow<String?>(null)
    val sttTranscript: StateFlow<String?> = _sttTranscript.asStateFlow()

    private val _sttAnalysisResult = MutableStateFlow<com.tunawicara.app.domain.model.SpeechAnalysisResult?>(null)
    val sttAnalysisResult: StateFlow<com.tunawicara.app.domain.model.SpeechAnalysisResult?> = _sttAnalysisResult.asStateFlow()

    // Recognized Text State (dari TFLite Phase 1)
    private val _recognizedText = MutableStateFlow<String?>(null)
    val recognizedText: StateFlow<String?> = _recognizedText.asStateFlow()

    // Status text untuk Phase 2 STT (saat menganalisis rekaman 2)
    private val _phase2StatusText = MutableStateFlow<String?>(null)
    val phase2StatusText: StateFlow<String?> = _phase2StatusText.asStateFlow()
    
    // Result dialog state - show results after BOTH recordings done
    private val _showResultDialog = MutableStateFlow(false)
    val showResultDialog: StateFlow<Boolean> = _showResultDialog.asStateFlow()
    
    // Session tracking
    private val _sessionResults = mutableListOf<com.tunawicara.app.data.model.WordResult>()
    // Hasil kata saat ini — di-commit ke _sessionResults hanya saat user tekan "Lanjut"
    private var pendingWordResult: com.tunawicara.app.data.model.WordResult? = null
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
        val phase = _recordingPhase.value

        // Hanya clear state yang relevan untuk fase ini
        if (phase == RecordingPhase.PHASE_1_TFLITE) {
            recognizedTextBuilder.clear()
            _similarityScore.value = null
            _speechAnalysisResult.value = null
            _sttTranscript.value = null
            _sttAnalysisResult.value = null
            _phase2StatusText.value = null
            _recognizedText.value = "🎙️ Merekam (Rekaman 1)..."
        } else {
            _phase2StatusText.value = "🎙️ Merekam (Rekaman 2)..."
        }

        _isRecording.value = true
        _recordingDuration.value = 0L

        durationJob?.cancel()
        durationJob = viewModelScope.launch {
            while (_isRecording.value) {
                delay(100)
                _recordingDuration.value += 100
            }
        }

        // Start Speech Recognition (VTT/STT)
        recordingJob = viewModelScope.launch {
            recordSpeechUseCase.startListening().collect { result ->
                if (phase == RecordingPhase.PHASE_1_TFLITE) {
                    _recognizedText.value = result.transcript
                    if (result.isFinal) {
                        println("Phase 1 Live STT (Final): ${result.transcript}")
                    }
                } else {
                    _sttTranscript.value = result.transcript
                    if (result.isFinal) {
                        println("Phase 2 Live STT (Final): ${result.transcript}")
                    }
                }
            }
        }

        if (phase == RecordingPhase.PHASE_1_TFLITE) {
            val recordingPath = recordSpeechUseCase.startAudioRecording()
            if (recordingPath == null) {
                _isRecording.value = false
                durationJob?.cancel()
                recordingJob?.cancel()
                _recognizedText.value = "Gagal memulai rekaman. Periksa izin mikrofon."
            }
        } else {
            // In Phase 2, we rely only on startListening (STT) which already started above
            // We just ensure it's still alive
            if (recordingJob == null || !recordingJob!!.isActive) {
                _isRecording.value = false
                durationJob?.cancel()
                _phase2StatusText.value = "Gagal memulai voice recognition."
            }
        }
    }

    private suspend fun stopRecording() {
        val phase = _recordingPhase.value
        if (phase == RecordingPhase.PHASE_1_TFLITE) {
            stopRecordingPhase1()
        } else if (phase == RecordingPhase.PHASE_2_STT) {
            stopRecordingPhase2()
        }
    }

    /**
     * Stop Phase 1: only TFLite classification.
     * Sets phase to PHASE_2_STT so the next recording goes to Vosk STT.
     */
    private suspend fun stopRecordingPhase1() {
        durationJob?.cancel()
        _isRecording.value = true // Keep true briefly to allow final collect

        // Stop the recognition service, but wait for the flow to finish
        recordSpeechUseCase.stopSpeechRecognition()
        
        // Wait up to 1 second for the final result from the flow
        withTimeoutOrNull(1000L) { 
            recordingJob?.join() 
        }
        
        _isRecording.value = false
        recordingJob?.cancel()

        val wavPath = recordSpeechUseCase.stopAudioRecording()
        _lastRecordedFilePath.value = wavPath
        println("Phase1 stopRecording: wavPath=$wavPath")

        if (wavPath == null) {
            _recognizedText.value = "Rekaman 1 gagal disimpan."
            _similarityScore.value = 0
            phase1TfliteLabel = "tidak terdeteksi"
            phase1TfliteConfidence = 0f
            phase1TfliteScore = 0
            phase1WavPath = null
            _recordingPhase.value = RecordingPhase.PHASE_2_STT
            return
        }

        _recognizedText.value = "⏳ Menganalisis Rekaman 1 (TFLite)..."

        val tfliteResult = withContext(Dispatchers.Default) { classifyAudioUseCase(wavPath) }

        if (tfliteResult == null) {
            _recognizedText.value = "Rekaman 1: Audio tidak dikenali model TFLite."
            phase1TfliteLabel = "tidak terklasifikasi"
            phase1TfliteConfidence = 0f
            phase1TfliteScore = 0
        } else {
            val (label, confidence) = tfliteResult
            val confidencePercent = (confidence * 100).toInt()
            phase1TfliteLabel = label
            phase1TfliteConfidence = confidence
            phase1WavPath = wavPath

            val currentState = _uiState.value
            val targetText = (currentState as? LatihanState.Success)?.currentMateri?.materi?.teks ?: ""
            val analysisResult = analyzeSpeechUseCase(targetText, label)
            phase1TfliteScore = analysisResult.overallScore

            _similarityScore.value = analysisResult.overallScore
            _speechAnalysisResult.value = analysisResult
            _recognizedText.value = "$label ($confidencePercent%)"

            println("Phase1 TFLite: label=$label confidence=$confidencePercent% score=${analysisResult.overallScore}%")
        }

        // Advance to Phase 2 — user will now record again for STT
        _recordingPhase.value = RecordingPhase.PHASE_2_STT
        _phase2StatusText.value = null
    }

    /**
     * Stop Phase 2: only Vosk STT recognition.
     * After this, both TFLite + STT results are available → show dialog.
     */
    private suspend fun stopRecordingPhase2() {
        durationJob?.cancel()
        _isRecording.value = true // Keep true briefly to allow final collect

        // Stop the recognition service, but wait for the flow to finish
        recordSpeechUseCase.stopSpeechRecognition()
        
        // Wait up to 1 second for the final result from the flow
        withTimeoutOrNull(1000L) { 
            recordingJob?.join() 
        }
        
        _isRecording.value = false
        recordingJob?.cancel()

        // Phase 2 doesn't start AudioRecord, so wavPath will be null here
        val wavPath = recordSpeechUseCase.stopAudioRecording()
        println("Phase2 stopRecording: liveTranscript='${_sttTranscript.value}'")
        _phase2StatusText.value = "⏳ Menganalisis Rekaman 2 (STT)..."

        val currentState = _uiState.value
        val targetText = (currentState as? LatihanState.Success)?.currentMateri?.materi?.teks ?: ""

        // Check if we already have a transcript from live recognition
        var finalTranscript = _sttTranscript.value

        if (finalTranscript.isNullOrBlank() || finalTranscript.startsWith("ERROR:")) {
            // If live failed and we somehow have a wavPath (e.g. if we decided to record it)
            if (wavPath != null) {
                println("Phase2: Live STT empty, trying recognizeFromFile...")
                val voskTranscript = withContext(Dispatchers.Default) { recognizeSpeechFromFileUseCase(wavPath) }
                if (!voskTranscript.isNullOrBlank() && !voskTranscript.startsWith("ERROR:")) {
                    finalTranscript = voskTranscript
                }
            }
        }

        if (!finalTranscript.isNullOrBlank() && !finalTranscript.startsWith("ERROR:")) {
            _sttTranscript.value = finalTranscript
            val sttAnalysis = analyzeSpeechUseCase(targetText, finalTranscript)
            _sttAnalysisResult.value = sttAnalysis
            println("Phase2 STT (Final): transcript='$finalTranscript' score=${sttAnalysis.overallScore}%")
        } else {
            _sttTranscript.value = null
            println("Phase2 STT: no valid transcript detected")
        }

        // Save recordings to local DB and Firestore for comparison data (skripsi)
        val userId = firebaseAuth.currentUser?.uid ?: "anonymous"
        viewModelScope.launch(Dispatchers.IO) {
            saveTestingResultUseCase(
                userId           = userId,
                targetKata       = targetText,
                tflitePrediksi   = phase1TfliteLabel,
                tfliteConfidence = phase1TfliteConfidence,
                voskTranskripsi  = _sttTranscript.value ?: "tidak terdeteksi",
                voskConfidence   = -1f,
                audioPath        = phase1WavPath ?: wavPath ?: ""
            )
        }

        // Use phase 1 wavPath as the permanent recording for this word
        markMateriAsRecorded(phase1WavPath)

        _phase2StatusText.value = null
        _recordingPhase.value = RecordingPhase.DONE

        // Both phases done — store result (Using VTT as primary, but including TFLite for comparison)
        val finalVttWord = _sttTranscript.value ?: "tidak terdeteksi"
        val finalVttScore = _sttAnalysisResult.value?.overallScore ?: 0
        val finalTfliteWord = phase1TfliteLabel.ifBlank { "tidak terdeteksi" }
        val finalTfliteScore = phase1TfliteScore
        
        storeWordResult(
            recognizedWord = finalVttWord, 
            score = finalVttScore,
            tfliteWord = finalTfliteWord,
            tfliteScore = finalTfliteScore
        )
    }


    
    /**
     * Store word result as pending — baru commit ke sesi saat user tekan "Lanjut".
     * Retry hanya overwrite pendingWordResult tanpa mengubah jumlah kata sesi.
     */
    private fun storeWordResult(
        recognizedWord: String, 
        score: Int,
        tfliteWord: String = "",
        tfliteScore: Int = 0
    ) {
        val currentState = _uiState.value
        if (currentState !is LatihanState.Success) return
        val currentMateri = currentState.currentMateri ?: return

        pendingWordResult = com.tunawicara.app.data.model.WordResult(
            targetWord = currentMateri.materi.teks,
            recognizedWord = recognizedWord,
            score = score,
            tfliteWord = tfliteWord,
            tfliteScore = tfliteScore
        )
        println("Pending result (VTT+TFLite) (${_sessionResults.size + 1}/${currentState.materiList.size}): ${currentMateri.materi.teks} = $score% (TFLite: $tfliteScore%)")

        // Selalu tampilkan dialog — user memilih Lanjut atau Ulangi
        _showResultDialog.value = true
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
     * Reset session for new day (keeps current word index)
     */
    fun resetSession() {
        _sessionResults.clear()
        pendingWordResult = null
        _sessionReport.value = null
        _similarityScore.value = null
        _speechAnalysisResult.value = null
        _sttTranscript.value = null
        _sttAnalysisResult.value = null
        _recognizedText.value = null
        _showResultDialog.value = false
        _recordingPhase.value = RecordingPhase.PHASE_1_TFLITE
    }

    /**
     * Reset session AND navigate back to the first word (index 0).
     * Called when user taps "Ayo Coba Lagi" after failing the session.
     */
    fun resetSessionToStart() {
        _sessionResults.clear()
        pendingWordResult = null
        _sessionReport.value = null
        _similarityScore.value = null
        _speechAnalysisResult.value = null
        _sttTranscript.value = null
        _sttAnalysisResult.value = null
        _recognizedText.value = null
        _showResultDialog.value = false
        _recordingPhase.value = RecordingPhase.PHASE_1_TFLITE

        // Reset currentIndex back to 0 so latihan starts from word 1
        val currentState = _uiState.value
        if (currentState is LatihanState.Success) {
            _uiState.value = currentState.copy(currentIndex = 0)
        }
    }
    
    /**
     * Commit hasil kata saat ini ke sesi lalu lanjut ke kata berikutnya (atau selesai sesi).
     */
    fun proceedToNextWord() {
        _showResultDialog.value = false

        // Commit pending result ke sesi
        pendingWordResult?.let { result ->
            _sessionResults.add(result)
            pendingWordResult = null
            println("Committed result ${_sessionResults.size}: ${result.targetWord} = ${result.score}%")
        }

        val totalWords = (_uiState.value as? LatihanState.Success)?.materiList?.size ?: 5

        if (_sessionResults.size >= totalWords) {
            // Sesi selesai — generate laporan
            val report = com.tunawicara.app.data.model.SessionReport(
                results = _sessionResults.toList(),
                date = LocalDate.now().toString()
            )
            _sessionReport.value = report
            println("Session complete! Average: ${report.averageScore}%")

            viewModelScope.launch {
                if (report.averageScore >= 80) {
                    puzzleRewardRepository.incrementPracticeSessionCount()
                    println("✅ Puzzle piece unlocked! (Average: ${report.averageScore}%)")
                } else {
                    println("⚠️ No puzzle unlock - score too low (${report.averageScore}% < 80%)")
                }
            }
            saveSessionToFirestore(report)
        } else {
            // Lanjut ke kata berikutnya
            nextMateri()
            _similarityScore.value = null
            _recognizedText.value = null
            _recordingPhase.value = RecordingPhase.PHASE_1_TFLITE
        }
    }
    
    /**
     * Retry current word - clear results but stay on same word
     */
    fun retryCurrentWord() {
        _showResultDialog.value = false
        _similarityScore.value = null
        _speechAnalysisResult.value = null
        _sttTranscript.value = null
        _sttAnalysisResult.value = null
        _recognizedText.value = null
        _recordingPhase.value = RecordingPhase.PHASE_1_TFLITE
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
