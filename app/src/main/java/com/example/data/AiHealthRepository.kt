package com.example.data

import android.graphics.Bitmap
import com.example.model.HealthChatMessage
import com.example.model.MedicineScanAnalysis
import com.example.model.SymptomAiAnalysis
import com.example.model.WellnessDigest
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

/** Offline health-literacy helpers. Nothing is sent to a cloud AI service. */
class AiHealthRepository {
    private val emergencyKeywords = listOf(
        "chest pain", "chest pressure", "difficulty breathing", "shortness of breath",
        "can't breathe", "cannot breathe", "trouble breathing", "stroke", "slurred speech",
        "facial droop", "one-sided weakness", "sudden weakness", "severe bleeding",
        "unconscious", "anaphylaxis", "throat swelling", "suicidal", "self-harm"
    )

    suspend fun analyzeMedicineLabel(bitmap: Bitmap?, manualLabelText: String): MedicineScanAnalysis = withContext(Dispatchers.IO) {
        require(bitmap != null || manualLabelText.isNotBlank()) { "Capture a medicine photo or enter label text to analyze." }
        val imageText = bitmap?.let {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try { Tasks.await(recognizer.process(InputImage.fromBitmap(it, 0))).text }
            finally { recognizer.close() }
        }.orEmpty()
        val extracted = listOf(imageText.trim(), manualLabelText.trim()).filter { it.isNotBlank() }.joinToString("\n")
        val name = extracted.lineSequence().map(String::trim).firstOrNull { it.length in 3..70 }
            ?: "Unclear Label"
        val strength = Regex("(?i)\\b\\d+(?:\\.\\d+)?\\s?(?:mg|mcg|g|ml|mL|%)\\b").find(extracted)?.value ?: "Not clearly visible"
        MedicineScanAnalysis(
            medicineName = name,
            activeIngredient = "Not reliably identified — verify the package",
            strength = strength,
            extractedLabelText = extracted.ifBlank { "No readable text detected." },
            plainLanguageInstructions = "This offline tool can extract label text but cannot confirm how you should take this medicine. Follow the directions from your prescriber and the package; ask a pharmacist if anything is unclear.",
            safetyWarnings = "Do not start, stop, or change a medicine based on this scan. Verify the medicine, strength, and directions with a pharmacist or prescriber.",
            needsPharmacistVerification = true,
            informationSource = "On-device label text recognition; not a medical identification service"
        )
    }

    suspend fun analyzeSymptoms(description: String, duration: String, severity: Int, notes: String): SymptomAiAnalysis {
        val clean = description.trim()
        require(clean.isNotEmpty()) { "Please describe your symptoms first." }
        val urgent = emergencyKeywords.any { it in "$clean $notes".lowercase() } || severity >= 9
        return SymptomAiAnalysis(
            summary = "You reported: $clean${if (duration.isNotBlank()) " (duration: $duration)" else ""}. This offline tool cannot determine the cause.",
            possibleExplanations = listOf("Many different conditions or everyday factors can cause similar symptoms; an in-person clinician can assess your situation."),
            warningSigns = listOf("Seek urgent help for severe or rapidly worsening symptoms, trouble breathing, chest pain, fainting, confusion, or new weakness."),
            recommendedNextSteps = if (urgent) listOf("Contact local emergency services or seek urgent medical care now.") else listOf("Note when symptoms began, what makes them better or worse, and any medicines taken.", "Contact a healthcare professional if symptoms persist, worsen, or concern you."),
            whenToSeekCare = if (urgent) "Because you reported a potential red flag or very high severity, seek urgent medical care now. Call your local emergency number for immediate danger." else "Seek urgent care for severe or rapidly worsening symptoms. Otherwise contact a clinician if symptoms persist or you are concerned.",
            emergencyEscalation = urgent
        )
    }

    fun streamHealthAssistantReply(historyMessages: List<HealthChatMessage>, userQuestion: String, healthContextSummary: String?): Flow<String> = flow {
        val question = userQuestion.trim()
        require(question.isNotEmpty()) { "Please enter a question." }
        val lower = question.lowercase()
        val answer = when {
            emergencyKeywords.any { it in lower } -> "Your message may describe an emergency. Please contact your local emergency services now or go to the nearest emergency department. I cannot assess or diagnose emergencies."
            listOf("medicine", "medication", "dose", "dosage", "pill").any { it in lower } -> "I can provide general health-literacy information, but I can’t identify a medicine or recommend a dose. Follow your prescription label and ask a pharmacist or prescriber before changing how you take it."
            listOf("symptom", "pain", "fever", "sick", "rash", "headache").any { it in lower } -> "I can’t diagnose symptoms. Similar symptoms can have many causes. Keep track of when they started and whether they are changing, and contact a healthcare professional if they persist, worsen, or concern you. Seek urgent help for severe symptoms or trouble breathing."
            else -> "I’m CareLens’ offline health-literacy helper. I can offer general wellness reminders, but I can’t diagnose or replace a clinician. For personal medical advice, medication decisions, or symptoms that persist or worsen, please contact a qualified healthcare professional."
        }
        emit(answer)
    }

    suspend fun generateWeeklyWellnessInsight(
        avgSteps: Int, stepGoal: Int, avgWaterMl: Int, waterGoalMl: Int,
        avgSleepHours: Double, sleepGoalHours: Double, adherencePct: Int,
        recentSymptomCount: Int, includesSampleData: Boolean
    ): WellnessDigest {
        val movement = if (avgSteps >= stepGoal) "You met your average movement goal" else "Your movement averaged $avgSteps steps against a $stepGoal-step goal"
        val hydration = if (avgWaterMl >= waterGoalMl) "hydration was near your goal" else "hydration averaged ${avgWaterMl}ml against a ${waterGoalMl}ml goal"
        val sleep = if (avgSleepHours >= sleepGoalHours) "sleep averaged ${"%.1f".format(avgSleepHours)} hours" else "sleep averaged ${"%.1f".format(avgSleepHours)} hours, below your ${"%.1f".format(sleepGoalHours)}-hour goal"
        return WellnessDigest(
            headline = "Your Weekly Wellness Check-in",
            observation = "$movement; $hydration; and $sleep. Medication logs show $adherencePct% adherence.${if (recentSymptomCount > 0) " You recorded $recentSymptomCount symptom entries." else ""}${if (includesSampleData) " Some records are sample data." else ""}",
            actionTip = when { avgWaterMl < waterGoalMl -> "Try pairing a glass of water with a routine you already follow."; avgSleepHours < sleepGoalHours -> "A consistent wind-down time may support a steadier sleep routine."; avgSteps < stepGoal -> "Consider a short, comfortable walk if it is appropriate for you."; else -> "Keep tracking the habits that help you feel well, without aiming for perfection." },
            encouragement = "These logs are general wellness information, not a medical assessment. Ask a clinician about health concerns."
        )
    }
}
