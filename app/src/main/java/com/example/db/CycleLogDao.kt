package com.example.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CycleLogDao {
    @Query("SELECT * FROM cycle_logs ORDER BY start_date DESC")
    fun getAllCycleLogs(): Flow<List<CycleLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(cycleLog: CycleLog)

    @Query("DELETE FROM cycle_logs WHERE id = :id")
    suspend fun deleteById(id: String)
}
