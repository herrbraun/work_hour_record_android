package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkRecordDao {
    @Query("SELECT * FROM work_records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<WorkRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: WorkRecord)

    @Query("DELETE FROM work_records WHERE id = :id")
    suspend fun deleteRecord(id: Long)

    @Query("DELETE FROM work_records")
    suspend fun deleteAllRecords()
}
