package com.tunawicara.app.data.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manager for Text-to-Speech functionality
 * Supports Indonesian language for word pronunciation
 */
@Singleton
class TextToSpeechManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var textToSpeech: TextToSpeech? = null
    private var isInitialized = false
    
    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()
    
    init {
        initializeTts()
    }
    
    private fun initializeTts() {
        textToSpeech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                // Set language to Indonesian
                val result = textToSpeech?.setLanguage(Locale("id", "ID"))
                
                if (result == TextToSpeech.LANG_MISSING_DATA || 
                    result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    println("TTS: Indonesian language not supported, falling back to default")
                    textToSpeech?.language = Locale.getDefault()
                }
                
                // Set speech rate (slightly slower for learning)
                textToSpeech?.setSpeechRate(0.8f)
                
                isInitialized = true
                println("TTS initialized successfully")
            } else {
                println("TTS initialization failed")
            }
        }
        
        // Set progress listener
        textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }
            
            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
            }
            
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                println("TTS Error for utterance: $utteranceId")
            }
        })
    }
    
    /**
     * Speak the given text
     * @param text Text to speak
     * @param queueMode QUEUE_ADD or QUEUE_FLUSH
     */
    fun speak(text: String, queueMode: Int = TextToSpeech.QUEUE_FLUSH) {
        if (!isInitialized) {
            println("TTS not initialized yet")
            return
        }
        
        val params = hashMapOf(
            TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID to "tts_${System.currentTimeMillis()}"
        )
        
        textToSpeech?.speak(text, queueMode, params)
    }
    
    /**
     * Stop current speech
     */
    fun stop() {
        textToSpeech?.stop()
        _isSpeaking.value = false
    }
    
    /**
     * Release TTS resources
     */
    fun release() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        isInitialized = false
    }
    
    /**
     * Check if TTS is available
     */
    fun isAvailable(): Boolean = isInitialized
}
