package ru.diabetes.monitor.data.remote

import retrofit2.Response
import retrofit2.http.*
import ru.diabetes.monitor.data.remote.models.SurveyRequest

interface ApiService {
    @POST("/surveys/")
    suspend fun submitSurvey(@Body survey: SurveyRequest): Response<Unit>
}