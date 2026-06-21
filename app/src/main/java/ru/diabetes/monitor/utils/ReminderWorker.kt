package ru.diabetes.monitor.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import kotlinx.coroutines.runBlocking
import ru.diabetes.monitor.MainActivity
import ru.diabetes.monitor.data.local.AppDatabase
import ru.diabetes.monitor.data.local.entities.MedicationIntakeEntity
import ru.diabetes.monitor.receivers.MedicationReceiver

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        Log.d("ReminderWorker", "doWork() started")
        val medId = inputData.getLong("medication_id", -1)
        val medName = inputData.getString("medication_name") ?: "Лекарство"
        val dosage = inputData.getString("dosage") ?: ""

        if (medId == -1L) {
            Log.e("ReminderWorker", "medication_id is -1, returning failure")
            return Result.failure()
        }

        return try {
            runBlocking {
                Log.d("ReminderWorker", "Inside runBlocking")
                val db = AppDatabase.getInstance(applicationContext)
                val intake = MedicationIntakeEntity(
                    medicationId = medId,
                    scheduledTime = System.currentTimeMillis(),
                    status = "pending",
                    synced = false
                )
                val intakeId = db.medicationIntakeDao().insert(intake)
                Log.d("ReminderWorker", "Создана запись о приёме id=$intakeId для лекарства $medName")

                showNotification(medName, dosage, intakeId)
            }
            Log.d("ReminderWorker", "doWork() finished successfully")
            Result.success()
        } catch (e: Exception) {
            Log.e("ReminderWorker", "Exception in doWork: ${e.message}", e)
            Result.failure()
        }
    }

    private fun showNotification(medName: String, dosage: String, intakeId: Long) {
        Log.d("ReminderWorker", "showNotification() called")
        try {
            val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    "medication_channel",
                    "Напоминания о лекарствах",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Уведомления о времени приёма лекарств"
                }
                notificationManager.createNotificationChannel(channel)
                Log.d("ReminderWorker", "Канал уведомлений создан")
            }

            val takenIntent = Intent(applicationContext, MedicationReceiver::class.java).apply {
                action = MedicationReceiver.ACTION_TAKEN
                putExtra("intake_id", intakeId)
            }
            val takenPendingIntent = PendingIntent.getBroadcast(
                applicationContext,
                intakeId.toInt(),
                takenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val skippedIntent = Intent(applicationContext, MedicationReceiver::class.java).apply {
                action = MedicationReceiver.ACTION_SKIPPED
                putExtra("intake_id", intakeId)
            }
            val skippedPendingIntent = PendingIntent.getBroadcast(
                applicationContext,
                intakeId.toInt() + 1000,
                skippedIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val openPendingIntent = PendingIntent.getActivity(
                applicationContext,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(applicationContext, "medication_channel")
                .setContentTitle("Напоминание о приёме лекарства")
                .setContentText("Примите $medName ($dosage)")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setAutoCancel(true)
                .setContentIntent(openPendingIntent)
                .addAction(android.R.drawable.ic_menu_edit, "Принял", takenPendingIntent)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Пропустил", skippedPendingIntent)
                .build()

            notificationManager.notify(intakeId.toInt(), notification)
            Log.d("ReminderWorker", "Уведомление показано, id=${intakeId.toInt()}")
        } catch (e: Exception) {
            Log.e("ReminderWorker", "Ошибка при показе уведомления: ${e.message}", e)
        }
    }
}