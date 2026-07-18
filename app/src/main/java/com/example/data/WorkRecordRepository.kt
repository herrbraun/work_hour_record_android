package com.example.data

import com.example.data.preferences.PreferencesManager
import kotlinx.coroutines.flow.Flow

class WorkRecordRepository(
    private val workRecordDao: WorkRecordDao,
    private val preferencesManager: PreferencesManager
) {
    // Database actions
    val allRecords: Flow<List<WorkRecord>> = workRecordDao.getAllRecords()

    suspend fun insert(record: WorkRecord) {
        workRecordDao.insertRecord(record)
    }

    suspend fun delete(id: Long) {
        workRecordDao.deleteRecord(id)
    }

    suspend fun clearAll() {
        workRecordDao.deleteAllRecords()
    }

    // Settings preferences actions
    val defaultMorningHours: Flow<Double> = preferencesManager.defaultMorningHours
    val defaultAfternoonHours: Flow<Double> = preferencesManager.defaultAfternoonHours
    val refreshCycle: Flow<String> = preferencesManager.refreshCycle

    suspend fun saveDefaultMorningHours(hours: Double) {
        preferencesManager.saveDefaultMorningHours(hours)
    }

    suspend fun saveDefaultAfternoonHours(hours: Double) {
        preferencesManager.saveDefaultAfternoonHours(hours)
    }

    suspend fun saveRefreshCycle(cycle: String) {
        preferencesManager.saveRefreshCycle(cycle)
    }
}
