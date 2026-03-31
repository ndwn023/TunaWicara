package com.tunawicara.app.domain.usecase

import com.tunawicara.app.domain.repository.TestingResultRepository
import javax.inject.Inject

class SaveTestingResultUseCase @Inject constructor(
    private val repository: TestingResultRepository
) {
    suspend operator fun invoke(
        userId: String,
        targetKata: String,
        tflitePrediksi: String,
        tfliteConfidence: Float,
        voskTranskripsi: String,
        voskConfidence: Float,
        audioPath: String
    ): Long = repository.saveTestingResult(
        userId = userId,
        targetKata = targetKata,
        tflitePrediksi = tflitePrediksi,
        tfliteConfidence = tfliteConfidence,
        voskTranskripsi = voskTranskripsi,
        voskConfidence = voskConfidence,
        audioPath = audioPath
    )
}
