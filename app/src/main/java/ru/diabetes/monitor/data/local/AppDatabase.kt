package ru.diabetes.monitor.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import ru.diabetes.monitor.data.local.dao.*
import ru.diabetes.monitor.data.local.entities.*

@Database(
    entities = [
        SurveyEntity::class,
        MedicationEntity::class,
        MedicationIntakeEntity::class
    ],
    version = 2,   // увеличиваем версию, т.к. добавили новые таблицы
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun surveyDao(): SurveyDao
    abstract fun medicationDao(): MedicationDao
    abstract fun medicationIntakeDao(): MedicationIntakeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "diabetes_database"
                ).fallbackToDestructiveMigration() // для разработки – удалит старую БД при изменении схемы
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}