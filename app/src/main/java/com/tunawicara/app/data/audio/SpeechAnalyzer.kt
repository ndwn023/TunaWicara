package com.tunawicara.app.data.audio

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.RequiresApi
import com.tunawicara.app.domain.model.SpeechRecognitionResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpeechAnalyzer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var currentRecognizer: SpeechRecognizer? = null
    
    fun startListening(languageCode: String = "id-ID"): Flow<SpeechRecognitionResult> = callbackFlow {
        println("SpeechAnalyzer: Starting listening...")

        // Check if Speech Recognition is available on this device
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            val errorMsg = "ERROR: Speech recognition tidak tersedia di perangkat ini. Pastikan Google app terinstall."
            println("SpeechAnalyzer: $errorMsg")
            trySend(SpeechRecognitionResult(errorMsg, -1f, isFinal = true))
            close()
            return@callbackFlow
        }

        val speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)

        // Critical: Check if SpeechRecognizer was created successfully
        if (speechRecognizer == null) {
            val errorMsg = "ERROR: Tidak bisa mengakses speech recognition. Pastikan Google app terinstall."
            println("SpeechAnalyzer: $errorMsg")
            trySend(SpeechRecognitionResult(errorMsg, -1f, isFinal = true))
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
                trySend(SpeechRecognitionResult("ERROR: $errorMessage", -1f, isFinal = true))
                close()
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                println("SpeechRecognizer Final Results: $matches")
                if (!matches.isNullOrEmpty()) {
                    val confidenceScores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                    val confidence = confidenceScores?.getOrNull(0) ?: -1f
                    trySend(SpeechRecognitionResult(matches[0], confidence, isFinal = true))
                } else {
                    println("SpeechRecognizer: No matches found in results")
                    trySend(SpeechRecognitionResult("ERROR: Tidak mendengar apa-apa. Coba lagi.", -1f, isFinal = true))
                }
                close()
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                println("SpeechRecognizer Partial Results: $matches")
                if (!matches.isNullOrEmpty()) {
                    trySend(SpeechRecognitionResult(matches[0], -1f, isFinal = false))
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

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun recognizeFromFile(wavFile: File, languageCode: String = "id-ID"): Flow<SpeechRecognitionResult> = callbackFlow {
        println("SpeechAnalyzer.recognizeFromFile: file=${wavFile.absolutePath} size=${wavFile.length()}")

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            trySend(SpeechRecognitionResult("ERROR: STT tidak tersedia", -1f, true))
            close(); return@callbackFlow
        }
        val speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context) ?: run {
            trySend(SpeechRecognitionResult("ERROR: Tidak bisa membuat SpeechRecognizer", -1f, true))
            close(); return@callbackFlow
        }

        // Create a pipe: read end → STT service, write end → kita isi raw PCM
        val pipes = ParcelFileDescriptor.createPipe()
        val readFd = pipes[0]
        val writeFd = pipes[1]

        // Stream raw PCM ke pipe di background thread (skip 44-byte WAV header)
        val writeThread = Thread {
            try {
                ParcelFileDescriptor.AutoCloseOutputStream(writeFd).use { out ->
                    wavFile.inputStream().use { input ->
                        input.skip(44) // skip WAV header, kirim raw PCM saja
                        input.copyTo(out, bufferSize = 4096)
                    }
                }
                println("SpeechAnalyzer.recognizeFromFile: selesai streaming PCM ke pipe")
            } catch (e: Exception) {
                println("SpeechAnalyzer.recognizeFromFile: error streaming ke pipe: ${e.message}")
            }
        }

        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                println("SpeechAnalyzer.recognizeFromFile: onReadyForSpeech → mulai streaming")
                writeThread.start()
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { println("SpeechAnalyzer.recognizeFromFile: onEndOfSpeech") }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH  -> "ERROR: Tidak ada kecocokan ($error)"
                    SpeechRecognizer.ERROR_NETWORK   -> "ERROR: Tidak ada internet ($error)"
                    SpeechRecognizer.ERROR_AUDIO     -> "ERROR: Masalah audio ($error)"
                    SpeechRecognizer.ERROR_SERVER    -> "ERROR: Server error ($error)"
                    SpeechRecognizer.ERROR_CLIENT    -> "ERROR: Client error ($error)"
                    else -> "ERROR: Kode $error"
                }
                println("SpeechAnalyzer.recognizeFromFile error: $error - $msg")
                trySend(SpeechRecognitionResult(msg, -1f, true))
                close()
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                println("SpeechAnalyzer.recognizeFromFile results: $matches")
                if (!matches.isNullOrEmpty()) {
                    val confidence = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)?.getOrNull(0) ?: -1f
                    trySend(SpeechRecognitionResult(matches[0], confidence, true))
                } else {
                    trySend(SpeechRecognitionResult("ERROR: Tidak ada hasil", -1f, true))
                }
                close()
            }
        }

        speechRecognizer.setRecognitionListener(listener)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, readFd)
            // Format hints wajib saat kirim raw PCM (bukan WAV)
            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, 16000)
            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        speechRecognizer.startListening(intent)

        awaitClose {
            println("SpeechAnalyzer.recognizeFromFile: awaitClose — cleanup")
            runCatching { readFd.close() }
            runCatching { writeFd.close() }
            runCatching { writeThread.interrupt() }
            speechRecognizer.destroy()
        }
    }
}
