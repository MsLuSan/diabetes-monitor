package ru.diabetes.monitor.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medications")
data class MedicationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val dosage: String,
    val time: String,   // "HH:MM" в 24-часовом формате
    val enabled: Boolean = true
)