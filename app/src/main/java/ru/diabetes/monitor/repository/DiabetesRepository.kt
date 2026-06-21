package ru.diabetes.monitor.repository

import android.util.Log
import ru.diabetes.monitor.data.local.AppDatabase
import ru.diabetes.monitor.data.local.entities.*
import ru.diabetes.monitor.data.remote.ApiService
import ru.diabetes.monitor.data.remote.models.IntakeRequest
import ru.diabetes.monitor.data.remote.models.SurveyRequest

class DiabetesRepository(
    private val db: AppDatabase,
    private val api: ApiService
) {
    // --- Survey ---
    suspend fun insertSurvey(survey: SurveyEntity): Long {
        val id = db.surveyDao().insert(survey)
        Log.d("REPO", "insertSurvey: inserted id = $id")
        return id
    }

    suspend fun updateSurvey(survey: SurveyEntity) {
        Log.d("REPO", "updateSurvey: updating id ${survey.id}, synced = ${survey.synced}")
        db.surveyDao().update(survey)
    }

    suspend fun getAllSurveys(): List<SurveyEntity> {
        val list = db.surveyDao().getAll("1")
        Log.d("REPO", "getAllSurveys: found ${list.size} records")
        return list
    }

    suspend fun syncUnsyncedSurveys() {
        val unsynced = db.surveyDao().getUnsynced()
        for (survey in unsynced) {
            try {
                val response = api.submitSurvey(
                    SurveyRequest(
                        sugar_level = survey.sugarLevel,
                        carbs_grams = survey.carbsGrams,
                        calories_burned = survey.caloriesBurned,
                        feeling = survey.feeling,
                        is_morning = survey.isMorning
                    )
                )
                if (response.isSuccessful) {
                    survey.synced = true
                    db.surveyDao().update(survey)
                    Log.d("REPO", "syncUnsyncedSurveys: synced survey id ${survey.id}")
                }
            } catch (e: Exception) {
                Log.e("REPO", "syncUnsyncedSurveys: failed for id ${survey.id}", e)
            }
        }
    }

    // --- Medication ---
    suspend fun insertMedication(medication: MedicationEntity): Long {
        return db.medicationDao().insert(medication)
    }

    suspend fun updateMedication(medication: MedicationEntity) {
        db.medicationDao().update(medication)
    }

    suspend fun getAllMedications(): List<MedicationEntity> {
        return db.medicationDao().getAll()
    }

    suspend fun getMedicationById(id: Long): MedicationEntity? {
        return db.medicationDao().getById(id)
    }

    // --- Medication Intake ---
    suspend fun insertIntake(intake: MedicationIntakeEntity): Long {
        return db.medicationIntakeDao().insert(intake)
    }

    suspend fun updateIntake(intake: MedicationIntakeEntity) {
        db.medicationIntakeDao().update(intake)
    }

    suspend fun getIntakesByMedication(medId: Long): List<MedicationIntakeEntity> {
        return db.medicationIntakeDao().getByMedication(medId)
    }

    suspend fun syncUnsyncedIntakes() {
        Log.d("REPO", "syncUnsyncedIntakes() called")
        val unsynced = db.medicationIntakeDao().getUnsynced()
        Log.d("REPO", "Найдено несинхронизированных записей: ${unsynced.size}")
        for (intake in unsynced) {
            Log.d("REPO", "Обработка intake id=${intake.id}, status=${intake.status}")
            try {
                val response = api.recordIntake(
                    IntakeRequest(
                        schedule_id = intake.medicationId,
                        scheduled_time = intake.scheduledTime,
                        taken_time = intake.takenTime,
                        status = intake.status,
                        reason_skip = intake.reasonSkip
                    )
                )
                if (response.isSuccessful) {
                    intake.synced = true
                    db.medicationIntakeDao().update(intake)
                    Log.d("REPO", "syncUnsyncedIntakes: synced intake ${intake.id}")
                } else {
                    Log.e("REPO", "Сервер вернул ошибку: ${response.code()} для intake ${intake.id}")
                    Log.e("REPO", "Тело ошибки: ${response.errorBody()?.string()}")
                }
            } catch (e: Exception) {
                Log.e("REPO", "syncUnsyncedIntakes: failed for id ${intake.id}", e)
            }
        }
    }
}