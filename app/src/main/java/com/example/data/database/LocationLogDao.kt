package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationLogDao {
    @Query("SELECT * FROM location_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<LocationLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: LocationLog)

    @Query("DELETE FROM location_logs WHERE id = :id")
    suspend fun deleteLogById(id: Int)

    @Query("DELETE FROM location_logs")
    suspend fun clearAllLogs()
}
