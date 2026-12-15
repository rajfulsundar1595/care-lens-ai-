package com.example.data

import androidx.room.withTransaction
import com.example.data.local.CareLensDatabase
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.MedicationLogEntity
import com.example.data.local.SymptomRecordEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WellnessLogEntity
import com.example.data.local.encodeStringList
import com.example.model.HealthChatMessage
import com.example.model.Medication
import com.example.model.MedicationLog
import com.example.model.MedicationLogStatus
import com.example.model.SymptomRecord
import com.example.model.UserProfile
import com.example.model.WellnessLog
import com.example.model.WellnessMood
import com.example.util.DateUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class HealthRepository(
    private val db: CareLensDatabase
) {
    private val profileDao = db.userProfileDao()
    private val medicationDao = db.medicationDao()
    private val medicationLogDao = db.medicationLogDao()
    private val symptomDao = db.symptomDao()
    private val wellnessLogDao = db.wellnessLogDao()
    private val chatMessageDao = db.chatMessageDao()
    private val clearDao = db.clearDao()

    fun observeProfile(): Flow<UserProfile?> =
        profileDao.observeProfile().map { it?.toDomain() }

    fun observeMedications(): Flow<List<Medication>> =
        medicationDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeMedicationLogs(): Flow<List<MedicationLog>> =
        medicationLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeSymptoms(): Flow<List<SymptomRecord>> =
        symptomDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeWellnessLogs(): Flow<List<WellnessLog>> =
        wellnessLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeChatMessages(): Flow<List<HealthChatMessage>> =
        chatMessageDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun ensureInitialProfileAndSampleData(): Result<Unit> = try {
        db.withTransaction {
            val existing = profileDao.getProfileOnce()
            if (existing != null) return@withTransaction

            val now = System.currentTimeMillis()
            profileDao.upsert(
                UserProfileEntity(
                    id = "local_user",
                    displayName = "CareLens Member",
                    age = 30L,
                    wellnessGoal = "Daily hydration, steady sleep & medication adherence",
                    dailyStepGoal = 8000L,
                    dailyWaterGoalMl = 2200L,
                    sleepGoalHours = 7.5,
                    emergencyContactName = "",
                    emergencyContactPhone = "",
                    cameraConsentGranted = false,
                    voiceConsentGranted = false,
                    shareAnalyticsWithAi = true,
                    darkModeEnabled = false,
                    seededSampleData = true,
                    createdAt = now,
                    updatedAt = now
                )
            )

            // Seed 2 sample medications for first-time demonstration
            medicationDao.upsertAll(
                listOf(
                    MedicationEntity(
                        id = "sample_med_vitd",
                        name = "Vitamin D3 (Sample)",
                        activeIngredient = "Cholecalciferol",
                        strength = "1000 IU",
                        scheduleLabel = "Once daily with morning meal",
                        reminderTimesJson = encodeStringList(listOf("08:30")),
                        instructions = "Sample entry: take with breakfast. Replace with your own clinician-directed supplements or prescriptions.",
                        safetyWarnings = "Verify supplement doses with your healthcare provider.",
                        source = "Sample Demo Data",
                        remindersEnabled = true,
                        createdAt = now,
                        updatedAt = now
                    ),
                    MedicationEntity(
                        id = "sample_med_omega",
                        name = "Omega-3 Fish Oil (Sample)",
                        activeIngredient = "EPA / DHA",
                        strength = "1000 mg",
                        scheduleLabel = "Once daily with dinner",
                        reminderTimesJson = encodeStringList(listOf("19:30")),
                        instructions = "Sample entry: swallow whole with water during an evening meal.",
                        safetyWarnings = "Consult a doctor if taking blood thinners.",
                        source = "Sample Demo Data",
                        remindersEnabled = true,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            )

            // Seed 1 sample medication log for today
            val today = DateUtils.todayKey()
            medicationLogDao.upsert(
                MedicationLogEntity(
                    id = "sample_log_$today",
                    medicationId = "sample_med_vitd",
                    medicationName = "Vitamin D3 (Sample)",
                    scheduledTime = "08:30",
                    dateKey = today,
                    status = "taken",
                    notes = "Sample adherence log",
                    createdAt = now,
                    updatedAt = now
                )
            )

            // Seed 7 days of sample wellness logs clearly flagged as sampleData = true
            val sampleSteps = listOf(7840L, 8450L, 6210L, 9120L, 7430L, 8890L, 6950L)
            val sampleWater = listOf(2100L, 2300L, 1800L, 2400L, 1950L, 2200L, 1750L)
            val sampleSleep = listOf(7.4, 7.8, 6.6, 8.1, 7.2, 7.6, 7.5)
            val sampleMoods = listOf("Good", "Great", "Okay", "Great", "Good", "Good", "Good")
            val wellnessSeed = (0 until 7).map { i ->
                val dateKey = DateUtils.dateKeyDaysAgo(6 - i)
                WellnessLogEntity(
                    id = dateKey,
                    dateKey = dateKey,
                    steps = sampleSteps[i],
                    activeMinutes = (sampleSteps[i] / 180L).coerceAtLeast(15L),
                    waterMl = sampleWater[i],
                    sleepHours = sampleSleep[i],
                    mood = sampleMoods[i],
                    notes = if (i == 6) {
                        "Sample Demo Data — tap Edit to log your own daily stats."
                    } else {
                        "Sample Demo Data"
                    },
                    sampleData = true,
                    createdAt = now,
                    updatedAt = now
                )
            }
            wellnessLogDao.upsertAll(wellnessSeed)

            // Seed 1 sample symptom record
            symptomDao.upsert(
                SymptomRecordEntity(
                    id = "sample_symptom_1",
                    description = "Sample: Mild afternoon eye strain after screen work",
                    duration = "3 hours",
                    severity = 3L,
                    notes = "Sample demonstration record. Improved after 20-minute screen break.",
                    aiSummary = "Non-diagnostic sample summary: mild visual fatigue often improves with regular screen breaks and hydration.",
                    possibleExplanationsJson = encodeStringList(
                        listOf("Prolonged near-focus screen exposure", "Low ambient hydration or dry eyes")
                    ),
                    warningSignsJson = encodeStringList(
                        listOf("Sudden vision loss", "Severe eye pain or halo vision")
                    ),
                    recommendedNextStepsJson = encodeStringList(
                        listOf("Practice the 20-20-20 visual rest rule", "Ensure comfortable room lighting")
                    ),
                    whenToSeekCare = "Consult an optometrist or physician if headaches or blurred vision persist.",
                    emergencyEscalation = false,
                    inputSource = "text",
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateUserProfile(
        displayName: String,
        age: Int,
        wellnessGoal: String,
        dailyStepGoal: Int,
        dailyWaterGoalMl: Int,
        sleepGoalHours: Double,
        emergencyContactName: String,
        emergencyContactPhone: String,
        cameraConsentGranted: Boolean,
        voiceConsentGranted: Boolean,
        shareAnalyticsWithAi: Boolean,
        darkModeEnabled: Boolean
    ): Result<Unit> = try {
        val now = System.currentTimeMillis()
        val existing = profileDao.getProfileOnce()
        val safeName = displayName.trim().ifBlank { "CareLens Member" }.take(80)
        profileDao.upsert(
            UserProfileEntity(
                id = "local_user",
                displayName = safeName,
                age = age.coerceIn(0, 120).toLong(),
                wellnessGoal = wellnessGoal.trim().take(120),
                dailyStepGoal = dailyStepGoal.coerceIn(1000, 50000).toLong(),
                dailyWaterGoalMl = dailyWaterGoalMl.coerceIn(500, 6000).toLong(),
                sleepGoalHours = sleepGoalHours.coerceIn(4.0, 12.0),
                emergencyContactName = emergencyContactName.trim().take(80),
                emergencyContactPhone = emergencyContactPhone.trim().take(30),
                cameraConsentGranted = cameraConsentGranted,
                voiceConsentGranted = voiceConsentGranted,
                shareAnalyticsWithAi = shareAnalyticsWithAi,
                darkModeEnabled = darkModeEnabled,
                seededSampleData = existing?.seededSampleData ?: true,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun setCameraConsent(granted: Boolean): Result<Unit> = try {
        profileDao.updateCameraConsent(granted, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun setVoiceConsent(granted: Boolean): Result<Unit> = try {
        profileDao.updateVoiceConsent(granted, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun addMedication(
        name: String,
        activeIngredient: String,
        strength: String,
        scheduleLabel: String,
        reminderTimes: List<String>,
        instructions: String,
        safetyWarnings: String,
        source: String
    ): Result<Unit> = try {
        val cleanName = name.trim().take(120)
        require(cleanName.isNotEmpty()) { "Medication name is required." }
        val cleanSchedule = scheduleLabel.trim().take(120)
        require(cleanSchedule.isNotEmpty()) { "Prescribed schedule is required." }
        val cleanTimes = reminderTimes.map { it.trim().take(20) }.filter { it.isNotEmpty() }.take(8)
        val now = System.currentTimeMillis()

        medicationDao.upsert(
            MedicationEntity(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                activeIngredient = activeIngredient.trim().take(120),
                strength = strength.trim().take(60),
                scheduleLabel = cleanSchedule,
                reminderTimesJson = encodeStringList(cleanTimes),
                instructions = instructions.trim().take(600),
                safetyWarnings = safetyWarnings.trim().take(600),
                source = source.trim().ifBlank { "User Entered" }.take(80),
                remindersEnabled = true,
                createdAt = now,
                updatedAt = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateMedication(
        medicationId: String,
        name: String,
        activeIngredient: String,
        strength: String,
        scheduleLabel: String,
        reminderTimes: List<String>,
        instructions: String,
        safetyWarnings: String,
        remindersEnabled: Boolean
    ): Result<Unit> = try {
        require(medicationId.isNotBlank()) { "Medication ID is required." }
        val cleanName = name.trim().take(120)
        require(cleanName.isNotEmpty()) { "Medication name is required." }
        val cleanSchedule = scheduleLabel.trim().take(120)
        require(cleanSchedule.isNotEmpty()) { "Prescribed schedule is required." }
        val cleanTimes = reminderTimes.map { it.trim().take(20) }.filter { it.isNotEmpty() }.take(8)
        val existing = medicationDao.getById(medicationId)
        val now = System.currentTimeMillis()

        medicationDao.upsert(
            MedicationEntity(
                id = medicationId,
                name = cleanName,
                activeIngredient = activeIngredient.trim().take(120),
                strength = strength.trim().take(60),
                scheduleLabel = cleanSchedule,
                reminderTimesJson = encodeStringList(cleanTimes),
                instructions = instructions.trim().take(600),
                safetyWarnings = safetyWarnings.trim().take(600),
                source = existing?.source ?: "User Entered",
                remindersEnabled = remindersEnabled,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleMedicationReminder(medicationId: String, enabled: Boolean): Result<Unit> = try {
        medicationDao.updateReminderEnabled(medicationId, enabled, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteMedication(medicationId: String): Result<Unit> = try {
        medicationDao.deleteById(medicationId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun logMedicationDose(
        medicationId: String,
        medicationName: String,
        scheduledTime: String,
        status: MedicationLogStatus,
        notes: String = ""
    ): Result<Unit> = try {
        val dateKey = DateUtils.todayKey()
        val cleanTime = scheduledTime.ifBlank { "Anytime" }.take(20)
        val safeId = "${medicationId}_${dateKey}_${cleanTime.replace(":", "")}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(128)
        val existing = medicationLogDao.getById(safeId)
        val now = System.currentTimeMillis()

        medicationLogDao.upsert(
            MedicationLogEntity(
                id = safeId,
                medicationId = medicationId.take(128),
                medicationName = medicationName.trim().take(120),
                scheduledTime = cleanTime,
                dateKey = dateKey,
                status = status.wireValue,
                notes = notes.trim().take(300),
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun addSymptomRecord(
        description: String,
        duration: String,
        severity: Int,
        notes: String,
        aiSummary: String,
        possibleExplanations: List<String>,
        warningSigns: List<String>,
        recommendedNextSteps: List<String>,
        whenToSeekCare: String,
        emergencyEscalation: Boolean,
        inputSource: String
    ): Result<Unit> = try {
        val cleanDesc = description.trim().take(1000)
        require(cleanDesc.isNotEmpty()) { "Symptom description cannot be empty." }
        val cleanDuration = duration.trim().ifBlank { "Today" }.take(60)
        val cleanSource = if (inputSource == "voice") "voice" else "text"
        val now = System.currentTimeMillis()

        symptomDao.upsert(
            SymptomRecordEntity(
                id = UUID.randomUUID().toString(),
                description = cleanDesc,
                duration = cleanDuration,
                severity = severity.coerceIn(1, 10).toLong(),
                notes = notes.trim().take(600),
                aiSummary = aiSummary.trim().take(1500),
                possibleExplanationsJson = encodeStringList(
                    possibleExplanations.map { it.trim().take(300) }.filter { it.isNotEmpty() }.take(6)
                ),
                warningSignsJson = encodeStringList(
                    warningSigns.map { it.trim().take(300) }.filter { it.isNotEmpty() }.take(8)
                ),
                recommendedNextStepsJson = encodeStringList(
                    recommendedNextSteps.map { it.trim().take(300) }.filter { it.isNotEmpty() }.take(8)
                ),
                whenToSeekCare = whenToSeekCare.trim().take(600),
                emergencyEscalation = emergencyEscalation,
                inputSource = cleanSource,
                createdAt = now,
                updatedAt = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteSymptomRecord(symptomId: String): Result<Unit> = try {
        symptomDao.deleteById(symptomId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun upsertWellnessLog(
        dateKey: String,
        steps: Int,
        activeMinutes: Int,
        waterMl: Int,
        sleepHours: Double,
        mood: WellnessMood,
        notes: String
    ): Result<Unit> = try {
        val safeDateKey = dateKey.take(10)
        require(safeDateKey.length == 10) { "Invalid date key." }
        val existing = wellnessLogDao.getByDateKey(safeDateKey)
        val now = System.currentTimeMillis()

        wellnessLogDao.upsert(
            WellnessLogEntity(
                id = safeDateKey,
                dateKey = safeDateKey,
                steps = steps.coerceIn(0, 200000).toLong(),
                activeMinutes = activeMinutes.coerceIn(0, 1440).toLong(),
                waterMl = waterMl.coerceIn(0, 15000).toLong(),
                sleepHours = sleepHours.coerceIn(0.0, 24.0),
                mood = mood.label,
                notes = notes.trim().take(600),
                sampleData = false,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun addChatMessage(role: String, content: String): Result<Unit> = try {
        val cleanRole = if (role == "assistant") "assistant" else "user"
        val cleanContent = content.trim().take(4000)
        require(cleanContent.isNotEmpty()) { "Message cannot be empty." }
        val now = System.currentTimeMillis()

        chatMessageDao.insert(
            ChatMessageEntity(
                id = UUID.randomUUID().toString(),
                role = cleanRole,
                content = cleanContent,
                createdAt = now,
                updatedAt = now
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun clearChatHistory(): Result<Unit> = try {
        chatMessageDao.deleteAll()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun clearSampleDemoData(): Result<Unit> = try {
        clearDao.clearSampleDemoData()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteAllUserData(): Result<Unit> = try {
        clearDao.clearAllHealthData()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
