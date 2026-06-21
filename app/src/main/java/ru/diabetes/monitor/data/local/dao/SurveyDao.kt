package ru.diabetes.monitor.data.local.dao

import androidx.room.*
import ru.diabetes.monitor.data.local.entities.SurveyEntity

@Dao
interface SurveyDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(survey: SurveyEntity): Long   // <-- возвращает id

    @Update
    suspend fun update(survey: SurveyEntity)

    @Query("SELECT * FROM surveys WHERE patientId = :patientId ORDER BY timestamp DESC")
    suspend fun getAll(patientId: String): List<SurveyEntity>

    @Query("SELECT * FROM surveys WHERE synced = 0")
    suspend fun getUnsynced(): List<SurveyEntity>
}