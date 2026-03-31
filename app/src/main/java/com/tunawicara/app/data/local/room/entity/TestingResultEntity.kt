package com.tunawicara.app.data.local.room.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "testing_results")
data class TestingResultEntity(
    @PrimaryKey(autoGenerate = true) val id_testing: Long = 0,
    val user_id: String = "",
    val timestamp: Long,
    val target_kata: String,
    val tflite_prediksi: String,
    val tflite_confidence: Float,
    val vosk_transkripsi: String,
    val vosk_confidence: Float,
    val audio_path: String
)
