package ru.diabetes.monitor.data.remote.models

data class SurveyRequest(
    val sugar_level: Double,
    val carbs_grams: Int?,
    val calories_burned: Int?,
    val feeling: Int,
    val is_morning: Boolean
)