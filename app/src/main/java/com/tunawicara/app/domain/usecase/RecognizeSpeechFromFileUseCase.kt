package com.tunawicara.app.domain.usecase

import android.os.Build
import com.tunawicara.app.data.audio.SpeechAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import javax.inject.Inject

class RecognizeSpeechFromFileUseCase @Inject constructor(
    private val speechAnalyzer: SpeechAnalyzer
) {
    suspend operator fun invoke(wavPath: String): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val wavFile = File(wavPath)
        if (!wavFile.exists()) return null

        return withContext(Dispatchers.Main) {
            withTimeoutOrNull(15_000L) {
                speechAnalyzer.recognizeFromFile(wavFile)
                    .filter { it.isFinal }
                    .firstOrNull()
                    ?.takeIf { !it.transcript.startsWith("ERROR:") }
                    ?.transcript
            }
        }
    }
}
