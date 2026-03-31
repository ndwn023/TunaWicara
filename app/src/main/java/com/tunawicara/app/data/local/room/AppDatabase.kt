package com.tunawicara.app.data.local.room

import androidx.room.Database
import androidx.room.RoomDatabase
import com.tunawicara.app.data.local.room.dao.PendingSessionDao
import com.tunawicara.app.data.local.room.dao.TestingResultDao
import com.tunawicara.app.data.local.room.entity.PendingSessionEntity
import com.tunawicara.app.data.local.room.entity.TestingResultEntity

@Database(
    entities = [TestingResultEntity::class, PendingSessionEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun testingResultDao(): TestingResultDao
    abstract fun pendingSessionDao(): PendingSessionDao

    companion object {
        const val DATABASE_NAME = "tunawicara_db"
    }
}
