package ru.diabetes.monitor.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.diabetes.monitor.data.local.AppDatabase
import ru.diabetes.monitor.data.remote.RetrofitClient
import ru.diabetes.monitor.repository.DiabetesRepository

class MedicationReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TAKEN = "ru.diabetes.monitor.ACTION_TAKEN"
        const val ACTION_SKIPPED = "ru.diabetes.monitor.ACTION_SKIPPED"
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d("MedicationReceiver", "onReceive вызван, action=${intent.action}")
        val intakeId = intent.getLongExtra("intake_id", -1)
        Log.d("MedicationReceiver", "intakeId = $intakeId")

        if (intakeId == -1L) {
            Log.e("MedicationReceiver", "intakeId не найден, выход")
            return
        }

        val db = AppDatabase.getInstance(context)
        val repository = DiabetesRepository(db, RetrofitClient.apiService)

        CoroutineScope(Dispatchers.IO).launch {
            val intake = db.medicationIntakeDao().getById(intakeId)
            if (intake != null) {
                Log.d("MedicationReceiver", "Найдена запись: id=${intake.id}, status=${intake.status}")
                when (intent.action) {
                    ACTION_TAKEN -> {
                        intake.takenTime = System.currentTimeMillis()
                        intake.status = "taken"
                        Log.d("MedicationReceiver", "Обновлено: ПРИНЯЛ")
                    }
                    ACTION_SKIPPED -> {
                        intake.status = "skipped"
                        intake.reasonSkip = "Пропущено пользователем"
                        Log.d("MedicationReceiver", "Обновлено: ПРОПУСТИЛ")
                    }
                    else -> {
                        Log.w("MedicationReceiver", "Неизвестное действие: ${intent.action}")
                        return@launch
                    }
                }
                db.medicationIntakeDao().update(intake)
                Log.d("MedicationReceiver", "Запись обновлена, запускаем синхронизацию")
                repository.syncUnsyncedIntakes()
                Log.d("MedicationReceiver", "Синхронизация завершена")
            } else {
                Log.e("MedicationReceiver", "Запись с id=$intakeId не найдена в БД")
            }
        }
    }
}