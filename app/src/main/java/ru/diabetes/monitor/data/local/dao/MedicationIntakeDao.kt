package ru.diabetes.monitor.data.local.dao

import androidx.room.*
import ru.diabetes.monitor.data.local.entities.MedicationIntakeEntity

@Dao
interface MedicationIntakeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(intake: MedicationIntakeEntity): Long

    @Update
    suspend fun update(intake: MedicationIntakeEntity)

    @Query("SELECT * FROM medication_intakes WHERE medicationId = :medId ORDER BY scheduledTime DESC")
    suspend fun getByMedication(medId: Long): List<MedicationIntakeEntity>

    @Query("SELECT * FROM medication_intakes WHERE synced = 0")
    suspend fun getUnsynced(): List<MedicationIntakeEntity>

    @Query("SELECT * FROM medication_intakes WHERE id = :id")
    suspend fun getById(id: Long): MedicationIntakeEntity?   // <-- добавить

    @Query("SELECT * FROM medication_intakes WHERE medicationId = :medId AND status = 'pending'")
    suspend fun getPendingByMedication(medId: Long): List<MedicationIntakeEntity>   // <-- добавить
}