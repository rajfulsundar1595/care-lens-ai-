package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        MedicationEntity::class,
        MedicationLogEntity::class,
        SymptomRecordEntity::class,
        WellnessLogEntity::class,
        ChatMessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CareLensDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun medicationDao(): MedicationDao
    abstract fun medicationLogDao(): MedicationLogDao
    abstract fun symptomDao(): SymptomDao
    abstract fun wellnessLogDao(): WellnessLogDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun clearDao(): CareLensClearDao

    companion object {
        @Volatile
        private var INSTANCE: CareLensDatabase? = null

        fun getInstance(context: Context): CareLensDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CareLensDatabase::class.java,
                    "carelens_health.db"
                ).build().also { INSTANCE = it }
            }
    }
}
