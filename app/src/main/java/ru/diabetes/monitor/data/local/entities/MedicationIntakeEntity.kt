package ru.diabetes.monitor.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medication_intakes")
data class MedicationIntakeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val medicationId: Long,
    val scheduledTime: Long,
    var takenTime: Long? = null,
    var status: String,
    var reasonSkip: String? = null,
    var synced: Boolean = false
)