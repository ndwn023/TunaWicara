package com.tunawicara.app.data.local.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.tunawicara.app.data.local.room.entity.TestingResultEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TestingResultDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(result: TestingResultEntity): Long

    @Query("SELECT * FROM testing_results ORDER BY timestamp DESC")
    fun getAllResults(): Flow<List<TestingResultEntity>>

    @Query("SELECT * FROM testing_results WHERE target_kata = :kata ORDER BY timestamp DESC")
    fun getResultsByWord(kata: String): Flow<List<TestingResultEntity>>
}
