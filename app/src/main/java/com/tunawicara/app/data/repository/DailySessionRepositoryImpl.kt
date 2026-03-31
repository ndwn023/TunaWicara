package com.tunawicara.app.data.repository

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.tunawicara.app.data.local.room.dao.PendingSessionDao
import com.tunawicara.app.data.local.room.entity.PendingSessionEntity
import com.tunawicara.app.data.model.DailySession
import com.tunawicara.app.data.model.WordResultFirestore
import com.tunawicara.app.data.sync.SessionSyncWorker
import com.tunawicara.app.domain.repository.DailySessionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject

class DailySessionRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val pendingSessionDao: PendingSessionDao,
    @ApplicationContext private val context: Context
) : DailySessionRepository {

    private val sessionsCollection = firestore.collection("daily_sessions")

    override suspend fun saveDailySession(session: DailySession): Result<Unit> {
        // 1. Simpan ke Room DB dulu — selalu berhasil meski offline
        pendingSessionDao.insert(session.toPendingEntity())
        println("💾 Sesi disimpan lokal: ${session.documentId}")

        // 2. Coba langsung push ke Firestore
        return try {
            sessionsCollection
                .document(session.documentId)
                .set(session)
                .await()
            pendingSessionDao.markAsSynced(session.documentId)
            println("✅ Sesi langsung ter-sync ke Firestore: ${session.documentId}")
            Result.success(Unit)
        } catch (e: Exception) {
            // 3. Offline / gagal — jadwalkan WorkManager, return success (data aman di lokal)
            println("⚠️ Offline, menjadwalkan sync otomatis saat ada sinyal...")
            SessionSyncWorker.schedule(context)
            Result.success(Unit)
        }
    }

    override suspend fun getSessionByDate(userId: String, date: String): DailySession? {
        return try {
            val docId = "${userId}_${date}"
            val document = sessionsCollection.document(docId).get().await()
            document.toObject(DailySession::class.java)
        } catch (e: Exception) {
            println("Failed to get session for $date: ${e.message}")
            null
        }
    }

    override fun getUserSessions(userId: String): Flow<List<DailySession>> {
        return callbackFlow {
            val listener = sessionsCollection
                .whereEqualTo("userId", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        println("Error listening to sessions: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val sessions = snapshot?.toObjects(DailySession::class.java) ?: emptyList()
                    trySend(sessions)
                }
            awaitClose { listener.remove() }
        }
    }

    override fun getRecentSessions(userId: String, limit: Int): Flow<List<DailySession>> {
        return callbackFlow {
            val listener = sessionsCollection
                .whereEqualTo("userId", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        println("Error getting recent sessions: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val sessions = (snapshot?.toObjects(DailySession::class.java) ?: emptyList())
                        .sortedByDescending { it.date }
                        .take(limit)
                    trySend(sessions)
                }
            awaitClose { listener.remove() }
        }
    }
}

private fun DailySession.toPendingEntity(): PendingSessionEntity {
    val arr = JSONArray()
    results.forEach { w ->
        val obj = JSONObject()
        obj.put("targetWord", w.targetWord)
        obj.put("recognizedWord", w.recognizedWord)
        obj.put("score", w.score)
        obj.put("tfliteWord", w.tfliteWord)
        obj.put("tfliteScore", w.tfliteScore)
        arr.put(obj)
    }
    return PendingSessionEntity(
        document_id = documentId,
        user_id = userId,
        date = date,
        timestamp_ms = timestamp.toDate().time,
        average_score = averageScore,
        total_words = totalWords,
        results_json = arr.toString(),
        is_synced = false
    )
}
