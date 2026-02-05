package com.tunawicara.app.presentation.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tunawicara.app.domain.model.SpeechAnalysisResult
import com.tunawicara.app.domain.usecase.AnalyzeSpeechUseCase
import com.tunawicara.app.domain.usecase.RecordSpeechUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SpeechPracticeViewModel @Inject constructor(
    private val recordSpeechUseCase: RecordSpeechUseCase,
    private val analyzeSpeechUseCase: AnalyzeSpeechUseCase
) : ViewModel() {

    // UI State
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recognizedText = MutableStateFlow("")
    val recognizedText: StateFlow<String> = _recognizedText.asStateFlow()

    private val _analysisResult = MutableStateFlow<SpeechAnalysisResult?>(null)
    val analysisResult: StateFlow<SpeechAnalysisResult?> = _analysisResult.asStateFlow()
    
    // For MVP, hardcode target text or pass via argument. 
    // Ideally this comes from navigation arguments or a separate UseCase to get current lesson.
    private val _targetText = MutableStateFlow("Pisang") 
    val targetText: StateFlow<String> = _targetText.asStateFlow()

    private var recordingJob: Job? = null

    fun setTargetText(text: String) {
        _targetText.value = text
    }

    fun toggleRecording() {
        if (_isRecording.value) {
            stopRecording()
        } else {
            startRecording()
        }
    }

    private fun startRecording() {
        _isRecording.value = true
        _analysisResult.value = null // Reset previous result
        _recognizedText.value = "" // Reset text
        
        recordingJob = viewModelScope.launch {
            recordSpeechUseCase.startListening()
                .catch { e ->
                    // Handle error (e.g. permission denied or recognizer error)
                    _isRecording.value = false
                    e.printStackTrace()
                }
                .collect { text ->
                    _recognizedText.value = text
                    // If we get a result, we assume recording "finished" for that phrase in simple mode
                    // But we wait for user to Stop explicitly or allow overwriting?
                    // User requirement: "User bisa merekam ... dan stop. ketika stop akan keluar hasil"
                    // So we just collect text here.
                }
        }
    }

    private fun stopRecording() {
        if (!_isRecording.value) return
        
        _isRecording.value = false
        recordingJob?.cancel()
        
        viewModelScope.launch {
            recordSpeechUseCase.stopListening()
            
            // Perform analysis
            val result = analyzeSpeechUseCase(
                targetText = _targetText.value,
                recordedText = _recognizedText.value
            )
            _analysisResult.value = result
        }
    }
    
    fun dismissResult() {
        _analysisResult.value = null
        _recognizedText.value = ""
    }
}
