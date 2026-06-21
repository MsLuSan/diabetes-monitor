package ru.diabetes.monitor.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.AlarmManagerCompat
import androidx.work.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.diabetes.monitor.MainActivity
import ru.diabetes.monitor.data.local.AppDatabase
import ru.diabetes.monitor.data.local.entities.MedicationEntity
import ru.diabetes.monitor.receivers.MedicationReceiver
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {

    private val workManager = WorkManager.getInstance(context)

    fun scheduleReminder(medication: MedicationEntity) {
        val timeParts = medication.time.split(":")
        val hour = timeParts[0].toInt()
        val minute = timeParts[1].toInt()

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val delay = calendar.timeInMillis - System.currentTimeMillis()

        val workRequest = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    "medication_id" to medication.id,
                    "medication_name" to medication.name,
                    "dosage" to medication.dosage
                )
            )
            .addTag("reminder_${medication.id}")
            .build()

        workManager.enqueue(workRequest)
        Log.d("ReminderScheduler", "Запланировано уведомление для ${medication.name} в ${medication.time}")
    }

    fun cancelReminders(medicationId: Long) {
        workManager.cancelAllWorkByTag("reminder_$medicationId")
        Log.d("ReminderScheduler", "Отменены уведомления для лекарства id=$medicationId")
    }

    fun rescheduleAll() {
        workManager.cancelAllWork()
        // Загружаем все лекарства из БД и планируем заново
        CoroutineScope(Dispatchers.IO).launch {
            val db = AppDatabase.getInstance(context)
            val medications = db.medicationDao().getAll()
            for (med in medications) {
                if (med.enabled) {
                    scheduleReminder(med)
                }
            }
            Log.d("ReminderScheduler", "Все уведомления перепланированы")
        }
    }
}