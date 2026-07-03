package com.example.data.repository

import com.example.data.database.LocationLog
import com.example.data.database.LocationLogDao
import kotlinx.coroutines.flow.Flow

class LocationRepository(private val locationLogDao: LocationLogDao) {
    val allLogs: Flow<List<LocationLog>> = locationLogDao.getAllLogs()

    suspend fun insertLog(log: LocationLog) {
        locationLogDao.insertLog(log)
    }

    suspend fun deleteLogById(id: Int) {
        locationLogDao.deleteLogById(id)
    }

    suspend fun clearAllLogs() {
        locationLogDao.clearAllLogs()
    }
}
