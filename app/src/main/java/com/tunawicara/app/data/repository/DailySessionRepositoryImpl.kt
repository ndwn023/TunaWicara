package com.tunawicara.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.tunawicara.app.data.model.DailySession
import com.tunawicara.app.domain.repository.DailySessionRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Implementation of DailySessionRepository using Firestore
 */
class DailySessionRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : DailySessionRepository {
    
    private val sessionsCollection = firestore.collection("daily_sessions")
    
    override suspend fun saveDailySession(session: DailySession): Result<Unit> {
        return try {
            sessionsCollection
                .document(session.documentId)
                .set(session)
                .await()
            
            println("✅ Session saved to Firestore: ${session.documentId}")
            println("   Average: ${session.averageScore}%, Words: ${session.totalWords}")
            Result.success(Unit)
        } catch (e: Exception) {
            println("❌ Failed to save session: ${e.message}")
            e.printStackTrace()
            Result.failure(e)
        }
    }
    
    override suspend fun getSessionByDate(
        userId: String, 
        date: String
    ): DailySession? {
        return try {
            val docId = "${userId}_${date}"
            val document = sessionsCollection
                .document(docId)
                .get()
                .await()
            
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
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        println("Error listening to sessions: ${error.message}")
                        close(error)
                        return@addSnapshotListener
                    }
                    
                    val sessions = snapshot?.toObjects(DailySession::class.java) 
                        ?: emptyList()
                    trySend(sessions)
                }
            
            awaitClose { listener.remove() }
        }
    }
    
    override fun getRecentSessions(
        userId: String, 
        limit: Int
    ): Flow<List<DailySession>> {
        return callbackFlow {
            val listener = sessionsCollection
                .whereEqualTo("userId", userId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        println("Error getting recent sessions: ${error.message}")
                        close(error)
                        return@addSnapshotListener
                    }
                    
                    val sessions = snapshot?.toObjects(DailySession::class.java) 
                        ?: emptyList()
                    trySend(sessions)
                }
            
            awaitClose { listener.remove() }
        }
    }
}
