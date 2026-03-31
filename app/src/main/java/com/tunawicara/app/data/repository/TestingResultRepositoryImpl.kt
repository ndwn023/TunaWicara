package com.tunawicara.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.tunawicara.app.data.local.room.dao.TestingResultDao
import com.tunawicara.app.data.local.room.entity.TestingResultEntity
import com.tunawicara.app.domain.repository.TestingResultRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class TestingResultRepositoryImpl @Inject constructor(
    private val dao: TestingResultDao,
    private val firestore: FirebaseFirestore
) : TestingResultRepository {

    override suspend fun saveTestingResult(
        userId: String,
        targetKata: String,
        tflitePrediksi: String,
        tfliteConfidence: Float,
        voskTranskripsi: String,
        voskConfidence: Float,
        audioPath: String
    ): Long {
        val timestamp = System.currentTimeMillis()
        
        // 1. Simpan ke Room DB lokal
        val localId = dao.insert(
            TestingResultEntity(
                user_id = userId,
                timestamp = timestamp,
                target_kata = targetKata,
                tflite_prediksi = tflitePrediksi,
                tflite_confidence = tfliteConfidence,
                vosk_transkripsi = voskTranskripsi,
                vosk_confidence = voskConfidence,
                audio_path = audioPath
            )
        )

        // 2. Simpan ke Firestore (Collection Baru: testing_comparisons)
        saveToFirestore(
            userId = userId,
            timestamp = timestamp,
            targetKata = targetKata,
            tflitePrediksi = tflitePrediksi,
            tfliteConfidence = tfliteConfidence,
            voskTranskripsi = voskTranskripsi,
            audioPath = audioPath
        )

        return localId
    }

    private fun saveToFirestore(
        userId: String,
        timestamp: Long,
        targetKata: String,
        tflitePrediksi: String,
        tfliteConfidence: Float,
        voskTranskripsi: String,
        audioPath: String
    ) {
        val data = hashMapOf(
            "userId" to userId,
            "timestamp" to com.google.firebase.Timestamp.now(), // Gunakan server timestamp
            "localTimestamp" to timestamp,
            "targetKata" to targetKata,
            "tflitePrediksi" to tflitePrediksi,
            "tfliteConfidence" to tfliteConfidence,
            "vttTranskripsi" to voskTranskripsi,
            "audioPath" to audioPath,
            "deviceInfo" to "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"
        )

        println("🚀 Mencoba mengirim data komparasi untuk kata: $targetKata")

        // Gunakan set() dengan documentId unik agar tidak terjadi duplikasi dan lebih reliabel
        val docId = "${userId}_${timestamp}"
        firestore.collection("testing_comparisons")
            .document(docId)
            .set(data)
            .addOnSuccessListener {
                println("✅ [SUCCESS] Data komparasi '$targetKata' masuk ke Firestore (testing_comparisons)")
            }
            .addOnFailureListener { e ->
                println("❌ [FAILED] Data komparasi '$targetKata' gagal: ${e.message}")
            }
    }

    override fun getAllResults(): Flow<List<TestingResultEntity>> = dao.getAllResults()
}
