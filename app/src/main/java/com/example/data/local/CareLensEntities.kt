package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.HealthChatMessage
import com.example.model.Medication
import com.example.model.MedicationLog
import com.example.model.SymptomRecord
import com.example.model.UserProfile
import com.example.model.WellnessLog
import org.json.JSONArray

internal fun encodeStringList(items: List<String>): String =
    JSONArray().apply { items.forEach { put(it) } }.toString()

internal fun decodeStringList(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i)
                if (item.isNotEmpty()) add(item)
            }
        }
    }.getOrDefault(emptyList())
}

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = "local_user",
    val displayName: String,
    val age: Long,
    val wellnessGoal: String,
    val dailyStepGoal: Long,
    val dailyWaterGoalMl: Long,
    val sleepGoalHours: Double,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val cameraConsentGranted: Boolean,
    val voiceConsentGranted: Boolean,
    val shareAnalyticsWithAi: Boolean,
    val darkModeEnabled: Boolean,
    val seededSampleData: Boolean,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): UserProfile = UserProfile(
        id = id,
        displayName = displayName,
        age = age,
        wellnessGoal = wellnessGoal,
        dailyStepGoal = dailyStepGoal,
        dailyWaterGoalMl = dailyWaterGoalMl,
        sleepGoalHours = sleepGoalHours,
        emergencyContactName = emergencyContactName,
        emergencyContactPhone = emergencyContactPhone,
        cameraConsentGranted = cameraConsentGranted,
        voiceConsentGranted = voiceConsentGranted,
        shareAnalyticsWithAi = shareAnalyticsWithAi,
        darkModeEnabled = darkModeEnabled,
        seededSampleData = seededSampleData,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "medications")
data class MedicationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val activeIngredient: String,
    val strength: String,
    val scheduleLabel: String,
    val reminderTimesJson: String,
    val instructions: String,
    val safetyWarnings: String,
    val source: String,
    val remindersEnabled: Boolean,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): Medication = Medication(
        id = id,
        name = name,
        activeIngredient = activeIngredient,
        strength = strength,
        scheduleLabel = scheduleLabel,
        reminderTimes = decodeStringList(reminderTimesJson),
        instructions = instructions,
        safetyWarnings = safetyWarnings,
        source = source,
        remindersEnabled = remindersEnabled,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "medication_logs")
data class MedicationLogEntity(
    @PrimaryKey val id: String,
    val medicationId: String,
    val medicationName: String,
    val scheduledTime: String,
    val dateKey: String,
    val status: String,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): MedicationLog = MedicationLog(
        id = id,
        medicationId = medicationId,
        medicationName = medicationName,
        scheduledTime = scheduledTime,
        dateKey = dateKey,
        status = status,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "symptoms")
data class SymptomRecordEntity(
    @PrimaryKey val id: String,
    val description: String,
    val duration: String,
    val severity: Long,
    val notes: String,
    val aiSummary: String,
    val possibleExplanationsJson: String,
    val warningSignsJson: String,
    val recommendedNextStepsJson: String,
    val whenToSeekCare: String,
    val emergencyEscalation: Boolean,
    val inputSource: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): SymptomRecord = SymptomRecord(
        id = id,
        description = description,
        duration = duration,
        severity = severity,
        notes = notes,
        aiSummary = aiSummary,
        possibleExplanations = decodeStringList(possibleExplanationsJson),
        warningSigns = decodeStringList(warningSignsJson),
        recommendedNextSteps = decodeStringList(recommendedNextStepsJson),
        whenToSeekCare = whenToSeekCare,
        emergencyEscalation = emergencyEscalation,
        inputSource = inputSource,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "wellness_logs")
data class WellnessLogEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val steps: Long,
    val activeMinutes: Long,
    val waterMl: Long,
    val sleepHours: Double,
    val mood: String,
    val notes: String,
    val sampleData: Boolean,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): WellnessLog = WellnessLog(
        id = id,
        dateKey = dateKey,
        steps = steps,
        activeMinutes = activeMinutes,
        waterMl = waterMl,
        sleepHours = sleepHours,
        mood = mood,
        notes = notes,
        sampleData = sampleData,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val role: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): HealthChatMessage = HealthChatMessage(
        id = id,
        role = role,
        content = content,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
