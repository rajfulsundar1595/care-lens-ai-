package com.example.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class WellnessMood(val label: String) {
    GREAT("Great"),
    GOOD("Good"),
    OKAY("Okay"),
    LOW("Low"),
    STRESSED("Stressed");

    companion object {
        fun fromRaw(raw: String?): WellnessMood =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) } ?: GOOD
    }
}

enum class MedicationLogStatus(val wireValue: String, val displayLabel: String) {
    TAKEN("taken", "Taken"),
    MISSED("missed", "Missed"),
    SKIPPED("skipped", "Skipped");

    companion object {
        fun fromRaw(raw: String?): MedicationLogStatus =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: TAKEN
    }
}

data class UserProfile(
    val id: String = "local_user",
    val displayName: String = "CareLens Member",
    val age: Long = 30L,
    val wellnessGoal: String = "Daily hydration, steady sleep & medication adherence",
    val dailyStepGoal: Long = 8000L,
    val dailyWaterGoalMl: Long = 2200L,
    val sleepGoalHours: Double = 7.5,
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val cameraConsentGranted: Boolean = false,
    val voiceConsentGranted: Boolean = false,
    val shareAnalyticsWithAi: Boolean = true,
    val darkModeEnabled: Boolean = false,
    val seededSampleData: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class Medication(
    val id: String = "",
    val name: String = "",
    val activeIngredient: String = "",
    val strength: String = "",
    val scheduleLabel: String = "",
    val reminderTimes: List<String> = emptyList(),
    val instructions: String = "",
    val safetyWarnings: String = "",
    val source: String = "User Entered",
    val remindersEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class MedicationLog(
    val id: String = "",
    val medicationId: String = "",
    val medicationName: String = "",
    val scheduledTime: String = "",
    val dateKey: String = "",
    val status: String = "taken",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class SymptomRecord(
    val id: String = "",
    val description: String = "",
    val duration: String = "",
    val severity: Long = 3L,
    val notes: String = "",
    val aiSummary: String = "",
    val possibleExplanations: List<String> = emptyList(),
    val warningSigns: List<String> = emptyList(),
    val recommendedNextSteps: List<String> = emptyList(),
    val whenToSeekCare: String = "",
    val emergencyEscalation: Boolean = false,
    val inputSource: String = "text",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class WellnessLog(
    val id: String = "",
    val dateKey: String = "",
    val steps: Long = 0L,
    val activeMinutes: Long = 0L,
    val waterMl: Long = 0L,
    val sleepHours: Double = 7.0,
    val mood: String = "Good",
    val notes: String = "",
    val sampleData: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class HealthChatMessage(
    val id: String = "",
    val role: String = "user",
    val content: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class MedicineScanAnalysis(
    val medicineName: String,
    val activeIngredient: String,
    val strength: String,
    val extractedLabelText: String,
    val plainLanguageInstructions: String,
    val safetyWarnings: String,
    val needsPharmacistVerification: Boolean,
    val informationSource: String
)

data class SymptomAiAnalysis(
    val summary: String,
    val possibleExplanations: List<String>,
    val warningSigns: List<String>,
    val recommendedNextSteps: List<String>,
    val whenToSeekCare: String,
    val emergencyEscalation: Boolean
)

data class WellnessDigest(
    val headline: String,
    val observation: String,
    val actionTip: String,
    val encouragement: String
)

