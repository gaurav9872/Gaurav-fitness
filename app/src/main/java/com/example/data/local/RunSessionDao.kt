package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RunSessionDao {

    @Query("SELECT * FROM run_sessions ORDER BY startTimeMillis DESC")
    fun observeAllRuns(): Flow<List<RunSessionEntity>>

    @Query("SELECT * FROM run_sessions WHERE id = :runId LIMIT 1")
    fun observeRunById(runId: Long): Flow<RunSessionEntity?>

    @Query("SELECT * FROM run_sessions ORDER BY startTimeMillis DESC")
    suspend fun getAllRunsSnapshot(): List<RunSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRun(run: RunSessionEntity): Long

    @Query("UPDATE run_sessions SET notes = :notes WHERE id = :runId")
    suspend fun updateRunNotes(runId: Long, notes: String)

    @Query("DELETE FROM run_sessions WHERE id = :runId")
    suspend fun deleteRunById(runId: Long)

    @Query("DELETE FROM run_sessions")
    suspend fun deleteAllRuns()
}

@Dao
interface WellnessDao {

    @Query("SELECT * FROM water_logs WHERE dateKey = :dateKey ORDER BY timestampMillis DESC")
    fun observeWaterForDate(dateKey: String): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs ORDER BY timestampMillis DESC")
    fun observeAllWaterLogs(): Flow<List<WaterLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLog(log: WaterLogEntity): Long

    @Query("DELETE FROM water_logs WHERE id = (SELECT id FROM water_logs WHERE dateKey = :dateKey ORDER BY timestampMillis DESC LIMIT 1)")
    suspend fun deleteLatestWaterForDate(dateKey: String)

    @Query("SELECT * FROM rest_days ORDER BY dateKey DESC")
    fun observeAllRestDays(): Flow<List<RestDayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRestDay(restDay: RestDayEntity)

    @Query("DELETE FROM rest_days WHERE dateKey = :dateKey")
    suspend fun deleteRestDay(dateKey: String)
}
