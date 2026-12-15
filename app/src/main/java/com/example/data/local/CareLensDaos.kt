package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    @Query("UPDATE user_profile SET cameraConsentGranted = :granted, updatedAt = :updatedAt WHERE id = 'local_user'")
    suspend fun updateCameraConsent(granted: Boolean, updatedAt: Long)

    @Query("UPDATE user_profile SET voiceConsentGranted = :granted, updatedAt = :updatedAt WHERE id = 'local_user'")
    suspend fun updateVoiceConsent(granted: Boolean, updatedAt: Long)

    @Query("DELETE FROM user_profile")
    suspend fun deleteAll()
}

@Dao
interface MedicationDao {
    @Query("SELECT * FROM medications ORDER BY LOWER(name) ASC")
    fun observeAll(): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MedicationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(medication: MedicationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(medications: List<MedicationEntity>)

    @Query("UPDATE medications SET remindersEnabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateReminderEnabled(id: String, enabled: Boolean, updatedAt: Long)

    @Query("DELETE FROM medications WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM medications")
    suspend fun deleteAll()
}

@Dao
interface MedicationLogDao {
    @Query("SELECT * FROM medication_logs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MedicationLogEntity>>

    @Query("SELECT * FROM medication_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MedicationLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: MedicationLogEntity)

    @Query("DELETE FROM medication_logs")
    suspend fun deleteAll()
}

@Dao
interface SymptomDao {
    @Query("SELECT * FROM symptoms ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SymptomRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(symptom: SymptomRecordEntity)

    @Query("DELETE FROM symptoms WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM symptoms")
    suspend fun deleteAll()
}

@Dao
interface WellnessLogDao {
    @Query("SELECT * FROM wellness_logs ORDER BY dateKey DESC")
    fun observeAll(): Flow<List<WellnessLogEntity>>

    @Query("SELECT * FROM wellness_logs WHERE id = :dateKey LIMIT 1")
    suspend fun getByDateKey(dateKey: String): WellnessLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: WellnessLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(logs: List<WellnessLogEntity>)

    @Query("DELETE FROM wellness_logs")
    suspend fun deleteAll()
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAll()
}

@Dao
interface CareLensClearDao {
    @Query("DELETE FROM user_profile")
    suspend fun clearProfiles()

    @Query("DELETE FROM medications")
    suspend fun clearMedications()

    @Query("DELETE FROM medication_logs")
    suspend fun clearMedicationLogs()

    @Query("DELETE FROM symptoms")
    suspend fun clearSymptoms()

    @Query("DELETE FROM wellness_logs")
    suspend fun clearWellnessLogs()

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatMessages()

    @Query("DELETE FROM medications WHERE id LIKE 'sample_%'")
    suspend fun clearSampleMedications()

    @Query("DELETE FROM medication_logs WHERE id LIKE 'sample_%'")
    suspend fun clearSampleMedicationLogs()

    @Query("DELETE FROM symptoms WHERE id LIKE 'sample_%'")
    suspend fun clearSampleSymptoms()

    @Query("DELETE FROM wellness_logs WHERE sampleData = 1")
    suspend fun clearSampleWellnessLogs()

    @Transaction
    suspend fun clearSampleDemoData() {
        clearSampleMedicationLogs()
        clearSampleMedications()
        clearSampleSymptoms()
        clearSampleWellnessLogs()
    }

    @Transaction
    suspend fun clearAllHealthData() {
        clearChatMessages()
        clearMedicationLogs()
        clearMedications()
        clearSymptoms()
        clearWellnessLogs()
        clearProfiles()
    }
}
