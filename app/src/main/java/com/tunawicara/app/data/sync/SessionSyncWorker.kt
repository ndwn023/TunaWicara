package com.tunawicara.app.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.tunawicara.app.data.local.room.dao.PendingSessionDao
import com.tunawicara.app.data.local.room.entity.PendingSessionEntity
import com.tunawicara.app.data.model.DailySession
import com.tunawicara.app.data.model.WordResultFirestore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.tasks.await
import org.json.JSONArray

class SessionSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SyncEntryPoint {
        fun pendingSessionDao(): PendingSessionDao
        fun firestore(): FirebaseFirestore
    }

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            SyncEntryPoint::class.java
        )
        val dao = entryPoint.pendingSessionDao()
        val firestore = entryPoint.firestore()

        val pending = dao.getUnsyncedSessions()
        if (pending.isEmpty()) return Result.success()

        println("SessionSyncWorker: ${pending.size} sesi pending ditemukan, mulai sync...")

        var anyFailed = false
        for (entity in pending) {
            try {
                val session = entity.toDailySession()
                firestore.collection("daily_sessions")
                    .document(entity.document_id)
                    .set(session)
                    .await()
                dao.markAsSynced(entity.document_id)
                println("✅ Synced: ${entity.document_id} (avg ${entity.average_score}%)")
            } catch (e: Exception) {
                println("❌ Gagal sync ${entity.document_id}: ${e.message}")
                anyFailed = true
            }
        }

        return if (anyFailed) Result.retry() else Result.success()
    }

    companion object {
        private const val WORK_NAME = "session_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<SessionSyncWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)

            println("SessionSyncWorker: dijadwalkan, akan jalan saat ada koneksi")
        }
    }
}

private fun PendingSessionEntity.toDailySession(): DailySession {
    val arr = JSONArray(results_json)
    val results = (0 until arr.length()).map { i ->
        val obj = arr.getJSONObject(i)
        WordResultFirestore(
            targetWord = obj.getString("targetWord"),
            recognizedWord = obj.getString("recognizedWord"),
            score = obj.getInt("score")
        )
    }
    return DailySession(
        userId = user_id,
        date = date,
        timestamp = Timestamp(timestamp_ms / 1000, 0),
        averageScore = average_score,
        totalWords = total_words,
        results = results
    )
}
