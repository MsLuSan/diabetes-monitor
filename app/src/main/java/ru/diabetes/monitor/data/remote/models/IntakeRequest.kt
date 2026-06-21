package ru.diabetes.monitor.data.remote.models

data class IntakeRequest(
    val schedule_id: Long,
    val scheduled_time: Long,
    val taken_time: Long?,
    val status: String,
    val reason_skip: String?
)