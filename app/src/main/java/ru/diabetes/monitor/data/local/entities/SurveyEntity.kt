package ru.diabetes.monitor.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "surveys")
data class SurveyEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val patientId: String,
    val timestamp: Long,
    val sugarLevel: Double,
    val carbsGrams: Int?,
    val caloriesBurned: Int?,
    val feeling: Int,
    val isMorning: Boolean,
    var synced: Boolean = false   // изменили val -> var
)