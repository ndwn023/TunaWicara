package com.tunawicara.app.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.tunawicara.app.data.local.room.entity.PendingSessionEntity

@Dao
interface PendingSessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: PendingSessionEntity)

    @Query("SELECT * FROM pending_sessions WHERE is_synced = 0")
    suspend fun getUnsyncedSessions(): List<PendingSessionEntity>

    @Query("UPDATE pending_sessions SET is_synced = 1 WHERE document_id = :documentId")
    suspend fun markAsSynced(documentId: String)
}
