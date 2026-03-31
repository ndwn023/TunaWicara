package com.tunawicara.app.presentation.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tunawicara.app.domain.model.SpeechAnalysisResult
import com.tunawicara.app.domain.usecase.AnalyzeSpeechUseCase
import com.tunawicara.app.domain.usecase.ClassifyAudioUseCase
import com.tunawicara.app.domain.usecase.RecordSpeechUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SpeechPracticeViewModel @Inject constructor(
    private val recordSpeechUseCase: RecordSpeechUseCase,
    private val analyzeSpeechUseCase: AnalyzeSpeechUseCase,
    private val classifyAudioUseCase: ClassifyAudioUseCase
) : ViewModel() {

    // ── Google STT state ──────────────────────────────────────────────────────

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recognizedText = MutableStateFlow("")
    val recognizedText: StateFlow<String> = _recognizedText.asStateFlow()

    private val _analysisResult = MutableStateFlow<SpeechAnalysisResult?>(null)
    val analysisResult: StateFlow<SpeechAnalysisResult?> = _analysisResult.asStateFlow()

    // ── TFLite model state ────────────────────────────────────────────────────

    private val _isModelRecording = MutableStateFlow(false)
    val isModelRecording: StateFlow<Boolean> = _isModelRecording.asStateFlow()

    /** label to confidence (0..1) returned by the TFLite model */
    private val _modelResult = MutableStateFlow<Pair<String, Float>?>(null)
    val modelResult: StateFlow<Pair<String, Float>?> = _modelResult.asStateFlow()

    private val _modelError = MutableStateFlow<String?>(null)
    val modelError: StateFlow<String?> = _modelError.asStateFlow()

    // ── Shared ────────────────────────────────────────────────────────────────

    private val _targetText = MutableStateFlow("Pisang")
    val targetText: StateFlow<String> = _targetText.asStateFlow()

    private var recordingJob: Job? = null

    fun setTargetText(text: String) {
        _targetText.value = text
    }

    // ── Google STT flow ───────────────────────────────────────────────────────

    fun toggleRecording() {
        if (_isRecording.value) stopRecording() else startRecording()
    }

    private fun startRecording() {
        _isRecording.value = true
        _analysisResult.value = null
        _recognizedText.value = ""

        recordingJob = viewModelScope.launch {
            recordSpeechUseCase.startListening()
                .catch { e ->
                    _isRecording.value = false
                    e.printStackTrace()
                }
                .collect { result ->
                    _recognizedText.value = result.transcript
                }
        }
    }

    private fun stopRecording() {
        if (!_isRecording.value) return

        _isRecording.value = false
        recordingJob?.cancel()

        viewModelScope.launch {
            recordSpeechUseCase.stopListening()

            val result = analyzeSpeechUseCase(
                targetText = _targetText.value,
                recordedText = _recognizedText.value
            )
            _analysisResult.value = result
        }
    }

    // ── TFLite model flow ─────────────────────────────────────────────────────

    fun toggleModelRecording() {
        if (_isModelRecording.value) stopModelRecording() else startModelRecording()
    }

    private fun startModelRecording() {
        _isModelRecording.value = true
        _modelResult.value = null
        _modelError.value = null

        viewModelScope.launch {
            val path = recordSpeechUseCase.startAudioRecording()
            if (path == null) {
                _isModelRecording.value = false
                _modelError.value = "Tidak bisa memulai rekaman. Periksa izin mikrofon."
            }
        }
    }

    private fun stopModelRecording() {
        if (!_isModelRecording.value) return
        _isModelRecording.value = false

        viewModelScope.launch {
            val wavPath = recordSpeechUseCase.stopAudioRecording()
            if (wavPath == null) {
                _modelError.value = "Rekaman gagal disimpan."
                return@launch
            }
            val result = classifyAudioUseCase(wavPath)
            if (result == null) {
                _modelError.value = "Model tidak bisa mengklasifikasi audio. Coba rekam ulang."
            } else {
                _modelResult.value = result
            }
        }
    }

    // ── Unified recording (STT + TFLite simultaneously) ───────────────────────

    private val _isUnifiedRecording = MutableStateFlow(false)
    val isUnifiedRecording: StateFlow<Boolean> = _isUnifiedRecording.asStateFlow()

    fun toggleUnifiedRecording() {
        if (_isUnifiedRecording.value) stopUnifiedRecording() else startUnifiedRecording()
    }

    private fun startUnifiedRecording() {
        _isUnifiedRecording.value = true
        _analysisResult.value = null
        _recognizedText.value = ""
        _modelResult.value = null
        _modelError.value = null

        // Start AudioRecord (WAV capture) concurrently
        viewModelScope.launch {
            recordSpeechUseCase.startAudioRecording()
        }

        // Collect STT results; auto-stop on final result
        recordingJob = viewModelScope.launch {
            recordSpeechUseCase.startListening()
                .catch { e -> e.printStackTrace() }
                .collect { result ->
                    _recognizedText.value = result.transcript
                    if (result.isFinal) {
                        stopUnifiedRecording()
                    }
                }
        }
    }

    private fun stopUnifiedRecording() {
        if (!_isUnifiedRecording.value) return
        _isUnifiedRecording.value = false
        recordingJob?.cancel()

        viewModelScope.launch {
            val sttDeferred = async { recordSpeechUseCase.stopListening() }
            val wavDeferred = async { recordSpeechUseCase.stopAudioRecording() }

            val finalText = sttDeferred.await() ?: _recognizedText.value
            if (finalText.isNotBlank()) _recognizedText.value = finalText

            val analysisResult = analyzeSpeechUseCase(
                targetText = _targetText.value,
                recordedText = _recognizedText.value
            )
            _analysisResult.value = analysisResult

            val wavPath = wavDeferred.await()
            if (wavPath == null) {
                _modelError.value = "Rekaman audio tidak tersedia (perangkat lama atau izin kurang)."
            } else {
                val modelRes = classifyAudioUseCase(wavPath)
                if (modelRes == null) {
                    _modelError.value = "Model tidak bisa mengklasifikasi audio. Coba rekam ulang."
                } else {
                    _modelResult.value = modelRes
                }
            }
        }
    }

    // ── Common ────────────────────────────────────────────────────────────────

    fun dismissResult() {
        _analysisResult.value = null
        _recognizedText.value = ""
        _modelResult.value = null
        _modelError.value = null
    }
}
