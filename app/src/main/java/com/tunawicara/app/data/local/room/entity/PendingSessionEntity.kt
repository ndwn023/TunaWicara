package com.tunawicara.app.data.local.room.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_sessions")
data class PendingSessionEntity(
    @PrimaryKey val document_id: String,  // format: userId_date
    val user_id: String,
    val date: String,
    val timestamp_ms: Long,
    val average_score: Int,
    val total_words: Int,
    val results_json: String,  // JSON serialized List<WordResultFirestore>
    val is_synced: Boolean = false
)
