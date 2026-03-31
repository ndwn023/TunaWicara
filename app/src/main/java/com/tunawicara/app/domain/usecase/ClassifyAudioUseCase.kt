package com.tunawicara.app.domain.usecase

import com.tunawicara.app.domain.repository.SpeechRepository
import javax.inject.Inject

class ClassifyAudioUseCase @Inject constructor(
    private val speechRepository: SpeechRepository
) {
    suspend operator fun invoke(wavPath: String): Pair<String, Float>? {
        return speechRepository.classifyAudio(wavPath)
    }
}
