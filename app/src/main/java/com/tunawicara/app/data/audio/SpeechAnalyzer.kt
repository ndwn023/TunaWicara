package com.tunawicara.app.data.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpeechAnalyzer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var currentRecognizer: SpeechRecognizer? = null
    
    fun startListening(languageCode: String = "id-ID"): Flow<String> = callbackFlow {
        println("SpeechAnalyzer: Starting listening...")
        
        // Check if Speech Recognition is available on this device
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            val errorMsg = "ERROR: Speech recognition tidak tersedia di perangkat ini. Pastikan Google app terinstall."
            println("SpeechAnalyzer: $errorMsg")
            trySend(errorMsg)
            close()
            return@callbackFlow
        }
        
        val speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
        
        // Critical: Check if SpeechRecognizer was created successfully
        // This can fail on Android 11+ if <queries> is not declared in AndroidManifest.xml
        if (speechRecognizer == null) {
            val errorMsg = "ERROR: Tidak bisa mengakses speech recognition. Pastikan Google app terinstall dan aplikasi ini memiliki izin yang diperlukan."
            println("SpeechAnalyzer: $errorMsg")
            trySend(errorMsg)
            close()
            return@callbackFlow
        }
        
        currentRecognizer = speechRecognizer

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                println("SpeechRecognizer: Ready for speech")
            }
            
            override fun onBeginningOfSpeech() {
                println("SpeechRecognizer: Beginning of speech detected")
            }
            
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            
            override fun onEndOfSpeech() {
                println("SpeechRecognizer: End of speech")
            }
            
            override fun onError(error: Int) {
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Tidak ada suara yang terdeteksi. Coba bicara lebih jelas."
                    SpeechRecognizer.ERROR_NETWORK -> "Tidak ada koneksi internet. Voice recognition memerlukan internet."
                    SpeechRecognizer.ERROR_AUDIO -> "Masalah dengan mikrofon."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permission mikrofon tidak diberikan."
                    SpeechRecognizer.ERROR_CLIENT -> "Error client."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Waktu habis, tidak mendengar suara."
                    else -> "Error pada voice recognition (kode: $error)"
                }
                println("SpeechRecognizer Error: $error - $errorMessage")
                trySend("ERROR: $errorMessage")
                close() 
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                println("SpeechRecognizer Final Results: $matches")
                if (!matches.isNullOrEmpty()) {
                    trySend(matches[0]) 
                } else {
                    println("SpeechRecognizer: No matches found in results")
                    trySend("ERROR: Tidak mendengar apa-apa. Coba lagi.")
                }
                close()
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                println("SpeechRecognizer Partial Results: $matches")
                if (!matches.isNullOrEmpty()) {
                    trySend(matches[0])
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        }

        speechRecognizer.setRecognitionListener(listener)
        speechRecognizer.startListening(intent)

        awaitClose {
            println("SpeechAnalyzer: Closing flow and cleaning up")
            speechRecognizer.stopListening()
            Thread.sleep(300)  // Give time for final results (using Thread.sleep instead of delay)
            speechRecognizer.destroy()
            currentRecognizer = null
        }
    }
    
    fun stopListening() {
        println("SpeechAnalyzer: Manually stopping listening")
        currentRecognizer?.stopListening()
    }
}
