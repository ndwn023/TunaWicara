package com.tunawicara.app.domain.repository

import com.tunawicara.app.data.local.room.entity.TestingResultEntity
import kotlinx.coroutines.flow.Flow

interface TestingResultRepository {
    suspend fun saveTestingResult(
        userId: String,
        targetKata: String,
        tflitePrediksi: String,
        tfliteConfidence: Float,
        voskTranskripsi: String,
        voskConfidence: Float,
        audioPath: String
    ): Long

    fun getAllResults(): Flow<List<TestingResultEntity>>
}
