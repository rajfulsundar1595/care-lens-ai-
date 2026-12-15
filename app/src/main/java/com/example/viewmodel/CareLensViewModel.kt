package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.CareLensPreferences
import com.example.data.AiHealthRepository
import com.example.data.HealthRepository
import com.example.model.HealthChatMessage
import com.example.model.Medication
import com.example.model.MedicationLog
import com.example.model.MedicationLogStatus
import com.example.model.MedicineScanAnalysis
import com.example.model.SymptomAiAnalysis
import com.example.model.SymptomRecord
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WellnessDigest
import com.example.model.WellnessLog
import com.example.model.WellnessMood
import com.example.util.DateUtils
import com.example.util.PdfReportGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CareLensVM"
private const val STOP_TIMEOUT_MS = 5000L

class CareLensViewModel(
    private val healthRepository: HealthRepository,
    private val aiRepository: AiHealthRepository,
    private val preferences: CareLensPreferences
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing $label", error)
                emit(UiState.Error(error.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val hasEnteredApp: StateFlow<Boolean?> = preferences.hasEnteredApp
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val profileState: StateFlow<UiState<UserProfile?>> =
        healthRepository.observeProfile().toUiStateFlow("profile")

    val medicationsState: StateFlow<UiState<List<Medication>>> =
        healthRepository.observeMedications().toUiStateFlow("medications")

    val medicationLogsState: StateFlow<UiState<List<MedicationLog>>> =
        healthRepository.observeMedicationLogs().toUiStateFlow("medication logs")

    val symptomsState: StateFlow<UiState<List<SymptomRecord>>> =
        healthRepository.observeSymptoms().toUiStateFlow("symptoms")

    val wellnessLogsState: StateFlow<UiState<List<WellnessLog>>> =
        healthRepository.observeWellnessLogs().toUiStateFlow("wellness logs")

    val chatMessagesState: StateFlow<UiState<List<HealthChatMessage>>> =
        healthRepository.observeChatMessages().toUiStateFlow("chat messages")

    val stepSensorEnabled: StateFlow<Boolean> = preferences.stepSensorEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    // AI Feature States
    private val _medicineScanState = MutableStateFlow<UiState<MedicineScanAnalysis>?>(null)
    val medicineScanState: StateFlow<UiState<MedicineScanAnalysis>?> = _medicineScanState.asStateFlow()

    private val _symptomAnalysisState = MutableStateFlow<UiState<SymptomAiAnalysis>?>(null)
    val symptomAnalysisState: StateFlow<UiState<SymptomAiAnalysis>?> = _symptomAnalysisState.asStateFlow()

    private val _chatStreamingText = MutableStateFlow("")
    val chatStreamingText: StateFlow<String> = _chatStreamingText.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _weeklyDigestState = MutableStateFlow<UiState<WellnessDigest>?>(null)
    val weeklyDigestState: StateFlow<UiState<WellnessDigest>?> = _weeklyDigestState.asStateFlow()

    private val _pendingAssistantPrompt = MutableStateFlow<String?>(null)
    val pendingAssistantPrompt: StateFlow<String?> = _pendingAssistantPrompt.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isDeletingRecords = MutableStateFlow(false)
    val isDeletingRecords: StateFlow<Boolean> = _isDeletingRecords.asStateFlow()

    init {
        viewModelScope.launch {
            healthRepository.ensureInitialProfileAndSampleData().onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not initialize local health profile."
            }
        }
    }

    fun enterApp() {
        viewModelScope.launch {
            healthRepository.ensureInitialProfileAndSampleData()
            preferences.setHasEnteredApp(true)
        }
    }

    fun showWelcomeOverview() {
        viewModelScope.launch {
            preferences.setHasEnteredApp(false)
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun clearMedicineScan() {
        _medicineScanState.value = null
    }

    fun clearSymptomAnalysis() {
        _symptomAnalysisState.value = null
    }

    fun clearChatError() {
        _chatError.value = null
    }

    fun askAssistantAbout(prompt: String) {
        _pendingAssistantPrompt.value = prompt.trim()
    }

    fun consumePendingAssistantPrompt(): String? {
        val current = _pendingAssistantPrompt.value
        _pendingAssistantPrompt.value = null
        return current
    }

    fun refreshWeeklyWellnessDigest() {
        viewModelScope.launch {
            _weeklyDigestState.value = UiState.Loading
            try {
                val profile = (profileState.value as? UiState.Success)?.data
                val wellness = (wellnessLogsState.value as? UiState.Success)?.data.orEmpty().take(7)
                val medLogs = (medicationLogsState.value as? UiState.Success)?.data.orEmpty()
                val symptoms = (symptomsState.value as? UiState.Success)?.data.orEmpty()

                val avgSteps = if (wellness.isNotEmpty()) wellness.map { it.steps }.average().toInt() else 0
                val avgWater = if (wellness.isNotEmpty()) wellness.map { it.waterMl }.average().toInt() else 0
                val avgSleep = if (wellness.isNotEmpty()) wellness.map { it.sleepHours }.average() else 0.0
                val takenCount = medLogs.count { it.status == "taken" }
                val adherencePct = if (medLogs.isNotEmpty()) (takenCount * 100 / medLogs.size) else 100

                val digest = aiRepository.generateWeeklyWellnessInsight(
                    avgSteps = avgSteps,
                    stepGoal = profile?.dailyStepGoal?.toInt() ?: 8000,
                    avgWaterMl = avgWater,
                    waterGoalMl = profile?.dailyWaterGoalMl?.toInt() ?: 2200,
                    avgSleepHours = avgSleep,
                    sleepGoalHours = profile?.sleepGoalHours ?: 7.5,
                    adherencePct = adherencePct,
                    recentSymptomCount = symptoms.size,
                    includesSampleData = wellness.any { it.sampleData }
                )
                _weeklyDigestState.value = UiState.Success(digest)
            } catch (e: TimeoutCancellationException) {
                _weeklyDigestState.value = UiState.Error("Wellness insight timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to generate weekly digest", e)
                _weeklyDigestState.value = UiState.Error(e.localizedMessage ?: "Could not generate AI wellness insight.")
            }
        }
    }

    // --- Medicine Scanner ---

    fun analyzeMedicine(bitmap: Bitmap?, manualLabelText: String) {
        viewModelScope.launch {
            _medicineScanState.value = UiState.Loading
            try {
                val analysis = aiRepository.analyzeMedicineLabel(bitmap, manualLabelText)
                _medicineScanState.value = UiState.Success(analysis)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Medicine scan timed out", e)
                _medicineScanState.value = UiState.Error("Analysis timed out. Please try a clearer photo or shorter text.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Medicine analysis failed", e)
                _medicineScanState.value = UiState.Error(e.localizedMessage ?: "Failed to analyze medicine label.")
            }
        }
    }

    // --- Symptom Checker ---

    fun analyzeAndSaveSymptom(
        description: String,
        duration: String,
        severity: Int,
        notes: String,
        inputSource: String
    ) {
        viewModelScope.launch {
            _symptomAnalysisState.value = UiState.Loading
            try {
                val analysis = aiRepository.analyzeSymptoms(description, duration, severity, notes)
                _symptomAnalysisState.value = UiState.Success(analysis)

                healthRepository.addSymptomRecord(
                    description = description,
                    duration = duration,
                    severity = severity,
                    notes = notes,
                    aiSummary = analysis.summary,
                    possibleExplanations = analysis.possibleExplanations,
                    warningSigns = analysis.warningSigns,
                    recommendedNextSteps = analysis.recommendedNextSteps,
                    whenToSeekCare = analysis.whenToSeekCare,
                    emergencyEscalation = analysis.emergencyEscalation,
                    inputSource = inputSource
                ).onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Analyzed, but failed to save symptom log."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Symptom analysis timed out", e)
                _symptomAnalysisState.value = UiState.Error("Symptom analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Symptom analysis failed", e)
                _symptomAnalysisState.value = UiState.Error(e.localizedMessage ?: "Failed to analyze symptoms.")
            }
        }
    }

    fun deleteSymptom(symptomId: String) {
        viewModelScope.launch {
            healthRepository.deleteSymptomRecord(symptomId).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not delete symptom."
            }
        }
    }

    // --- Health Assistant ---

    fun sendChatMessage(question: String) {
        val clean = question.trim()
        if (clean.isEmpty() || _isChatStreaming.value) return

        viewModelScope.launch {
            _chatError.value = null
            _isChatStreaming.value = true
            _chatStreamingText.value = ""

            val currentMessages = (chatMessagesState.value as? UiState.Success)?.data.orEmpty()
            val profile = (profileState.value as? UiState.Success)?.data
            val shareContext = profile?.shareAnalyticsWithAi ?: false

            val contextSummary = if (shareContext) {
                val meds = (medicationsState.value as? UiState.Success)?.data.orEmpty()
                val logs = (wellnessLogsState.value as? UiState.Success)?.data.orEmpty()
                val recentSym = (symptomsState.value as? UiState.Success)?.data.orEmpty()
                buildString {
                    profile.let {
                        appendLine("Age: ${it.age}, Goal: ${it.wellnessGoal}")
                    }
                    if (meds.isNotEmpty()) {
                        appendLine("Tracked medications: ${meds.joinToString { "${it.name} (${it.strength})" }}")
                    }
                    logs.firstOrNull()?.let { today ->
                        appendLine("Latest wellness log (${today.dateKey}): ${today.steps} steps, ${today.waterMl}ml water, ${today.sleepHours}h sleep, mood ${today.mood}")
                    }
                    recentSym.firstOrNull()?.let { sym ->
                        appendLine("Recent symptom: ${sym.description} (severity ${sym.severity}/10, duration ${sym.duration})")
                    }
                }
            } else null

            val saveUserResult = healthRepository.addChatMessage("user", clean)
            if (saveUserResult.isFailure) {
                _isChatStreaming.value = false
                _chatError.value = saveUserResult.exceptionOrNull()?.localizedMessage ?: "Failed to send message."
                return@launch
            }

            try {
                var fullReply = ""
                aiRepository.streamHealthAssistantReply(
                    historyMessages = currentMessages,
                    userQuestion = clean,
                    healthContextSummary = contextSummary
                ).collect { accumulated ->
                    fullReply = accumulated
                    _chatStreamingText.value = accumulated
                }

                if (fullReply.isNotBlank()) {
                    healthRepository.addChatMessage("assistant", fullReply).onFailure { err ->
                        _chatError.value = err.localizedMessage ?: "Could not save assistant reply."
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat response timed out", e)
                _chatError.value = "Assistant timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat streaming failed", e)
                _chatError.value = e.localizedMessage ?: "Assistant failed to respond."
            } finally {
                _isChatStreaming.value = false
                _chatStreamingText.value = ""
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            healthRepository.clearChatHistory().onFailure {
                _chatError.value = it.localizedMessage ?: "Could not clear chat history."
            }
        }
    }

    // --- Medications & Adherence ---

    fun addMedication(
        name: String,
        activeIngredient: String,
        strength: String,
        scheduleLabel: String,
        reminderTimes: List<String>,
        instructions: String,
        safetyWarnings: String,
        source: String = "User Entered"
    ) {
        viewModelScope.launch {
            healthRepository.addMedication(
                name = name,
                activeIngredient = activeIngredient,
                strength = strength,
                scheduleLabel = scheduleLabel,
                reminderTimes = reminderTimes,
                instructions = instructions,
                safetyWarnings = safetyWarnings,
                source = source
            ).onSuccess {
                _statusBanner.value = "Saved reminder for $name"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not save medication."
            }
        }
    }

    fun updateMedication(
        medicationId: String,
        name: String,
        activeIngredient: String,
        strength: String,
        scheduleLabel: String,
        reminderTimes: List<String>,
        instructions: String,
        safetyWarnings: String,
        remindersEnabled: Boolean
    ) {
        viewModelScope.launch {
            healthRepository.updateMedication(
                medicationId = medicationId,
                name = name,
                activeIngredient = activeIngredient,
                strength = strength,
                scheduleLabel = scheduleLabel,
                reminderTimes = reminderTimes,
                instructions = instructions,
                safetyWarnings = safetyWarnings,
                remindersEnabled = remindersEnabled
            ).onSuccess {
                _statusBanner.value = "Updated $name"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to update medication."
            }
        }
    }

    fun toggleMedicationReminder(medicationId: String, enabled: Boolean) {
        viewModelScope.launch {
            healthRepository.toggleMedicationReminder(medicationId, enabled).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not update reminder toggle."
            }
        }
    }

    fun deleteMedication(medicationId: String) {
        viewModelScope.launch {
            healthRepository.deleteMedication(medicationId).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not delete medication."
            }
        }
    }

    fun logMedicationDose(
        medication: Medication,
        scheduledTime: String,
        status: MedicationLogStatus
    ) {
        viewModelScope.launch {
            healthRepository.logMedicationDose(
                medicationId = medication.id,
                medicationName = medication.name,
                scheduledTime = scheduledTime,
                status = status
            ).onSuccess {
                _statusBanner.value = "${medication.name} marked ${status.displayLabel.lowercase()}"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not log medication dose."
            }
        }
    }

    // --- Wellness Tracking ---

    fun saveTodayWellness(
        steps: Int,
        activeMinutes: Int,
        waterMl: Int,
        sleepHours: Double,
        mood: WellnessMood,
        notes: String
    ) {
        viewModelScope.launch {
            healthRepository.upsertWellnessLog(
                dateKey = DateUtils.todayKey(),
                steps = steps,
                activeMinutes = activeMinutes,
                waterMl = waterMl,
                sleepHours = sleepHours,
                mood = mood,
                notes = notes
            ).onSuccess {
                _statusBanner.value = "Today's wellness metrics saved"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Could not save wellness entry."
            }
        }
    }

    fun quickAddWater(deltaMl: Int) {
        val logs = (wellnessLogsState.value as? UiState.Success)?.data.orEmpty()
        val today = logs.firstOrNull { it.dateKey == DateUtils.todayKey() }
        val currentSteps = today?.steps?.toInt() ?: 0
        val currentActive = today?.activeMinutes?.toInt() ?: 0
        val currentWater = (today?.waterMl?.toInt() ?: 0) + deltaMl
        val currentSleep = today?.sleepHours ?: 7.5
        val currentMood = WellnessMood.fromRaw(today?.mood)
        val currentNotes = if (today?.sampleData == true) "" else today?.notes.orEmpty()

        saveTodayWellness(currentSteps, currentActive, currentWater, currentSleep, currentMood, currentNotes)
    }

    fun setStepSensorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setStepSensorEnabled(enabled)
        }
    }

    // --- Profile, Consents, PDF Export & Local Record Deletion ---

    fun setCameraConsent(granted: Boolean) {
        viewModelScope.launch {
            healthRepository.setCameraConsent(granted)
        }
    }

    fun setVoiceConsent(granted: Boolean) {
        viewModelScope.launch {
            healthRepository.setVoiceConsent(granted)
        }
    }

    fun updateProfile(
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
    ) {
        viewModelScope.launch {
            healthRepository.updateUserProfile(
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
                darkModeEnabled = darkModeEnabled
            ).onSuccess {
                _statusBanner.value = "Profile & privacy settings updated"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to update settings."
            }
        }
    }

    fun exportPdfReport(context: Context, onUriReady: (Uri) -> Unit) {
        val profile = (profileState.value as? UiState.Success)?.data
        val meds = (medicationsState.value as? UiState.Success)?.data.orEmpty()
        val medLogs = (medicationLogsState.value as? UiState.Success)?.data.orEmpty()
        val symptoms = (symptomsState.value as? UiState.Success)?.data.orEmpty()
        val wellness = (wellnessLogsState.value as? UiState.Success)?.data.orEmpty()

        PdfReportGenerator.generateHealthReportPdf(
            context = context,
            profile = profile,
            medications = meds,
            medicationLogs = medLogs,
            symptoms = symptoms,
            wellnessLogs = wellness
        ).onSuccess { uri ->
            onUriReady(uri)
        }.onFailure { err ->
            _statusBanner.value = err.localizedMessage ?: "Could not generate PDF report."
        }
    }

    fun clearSampleDemoData() {
        viewModelScope.launch {
            healthRepository.clearSampleDemoData()
                .onSuccess {
                    _weeklyDigestState.value = null
                    _statusBanner.value = "Sample demo records cleared. Your profile and real logs were kept."
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not clear sample data."
                }
        }
    }

    fun deleteAllLocalRecords() {
        viewModelScope.launch {
            _isDeletingRecords.value = true
            healthRepository.deleteAllUserData()
                .onSuccess {
                    // Re-initialize clean profile without sample records or return to welcome
                    preferences.setHasEnteredApp(false)
                    _isDeletingRecords.value = false
                    _statusBanner.value = "All personal health records erased from this device."
                }
                .onFailure { err ->
                    _isDeletingRecords.value = false
                    _statusBanner.value = err.localizedMessage ?: "Failed to delete health records."
                }
        }
    }
}
