package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.CareLensPreferences
import com.example.data.AiHealthRepository
import com.example.data.HealthRepository
import com.example.data.local.CareLensDatabase
import com.example.model.UiState
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LandingScreen
import com.example.ui.screens.MedicineScannerScreen
import com.example.ui.screens.MedicationsScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SymptomCheckerScreen
import com.example.ui.screens.WellnessTrackerScreen
import com.example.ui.theme.CareLensTheme
import com.example.util.MedicationReminderScheduler
import com.example.viewmodel.CareLensViewModel

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_SCANNER = "scanner"
const val ROUTE_SYMPTOMS = "symptoms"
const val ROUTE_ASSISTANT = "assistant"
const val ROUTE_WELLNESS = "wellness"
const val ROUTE_MEDICATIONS = "medications"
const val ROUTE_REPORTS = "reports"
const val ROUTE_PROFILE = "profile"

private data class NavDest(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private val mobileNavDestinations = listOf(
    NavDest(ROUTE_DASHBOARD, "Home", Icons.Rounded.Home, "nav_dashboard"),
    NavDest(ROUTE_SCANNER, "Scanner", Icons.Rounded.CameraAlt, "nav_scanner"),
    NavDest(ROUTE_SYMPTOMS, "Symptoms", Icons.Rounded.MonitorHeart, "nav_symptoms"),
    NavDest(ROUTE_ASSISTANT, "Assistant", Icons.Rounded.AutoAwesome, "nav_assistant"),
    NavDest(ROUTE_WELLNESS, "Wellness", Icons.AutoMirrored.Rounded.DirectionsWalk, "nav_wellness")
)

private val sidebarDestinations = listOf(
    NavDest(ROUTE_DASHBOARD, "Home", Icons.Rounded.Home, "rail_dashboard"),
    NavDest(ROUTE_SCANNER, "Scanner", Icons.Rounded.CameraAlt, "rail_scanner"),
    NavDest(ROUTE_SYMPTOMS, "Symptoms", Icons.Rounded.MonitorHeart, "rail_symptoms"),
    NavDest(ROUTE_ASSISTANT, "Assistant", Icons.Rounded.AutoAwesome, "rail_assistant"),
    NavDest(ROUTE_WELLNESS, "Wellness", Icons.AutoMirrored.Rounded.DirectionsWalk, "rail_wellness"),
    NavDest(ROUTE_MEDICATIONS, "Meds", Icons.Rounded.Medication, "rail_medications"),
    NavDest(ROUTE_REPORTS, "Reports", Icons.Rounded.Assessment, "rail_reports"),
    NavDest(ROUTE_PROFILE, "Profile", Icons.Rounded.Person, "rail_profile")
)

@Composable
fun CareLensApp() {
    val viewModel: CareLensViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = CareLensDatabase.getInstance(app)
                val healthRepo = HealthRepository(db = db)
                val aiRepo = AiHealthRepository()
                val prefs = CareLensPreferences(app)
                CareLensViewModel(
                    healthRepository = healthRepo,
                    aiRepository = aiRepo,
                    preferences = prefs
                )
            }
        }
    )

    val hasEnteredApp by viewModel.hasEnteredApp.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data

    CareLensTheme(darkTheme = profile?.darkModeEnabled == true) {
        when (hasEnteredApp) {
            null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            false -> {
                LandingScreen(onGetStarted = { viewModel.enterApp() })
            }
            true -> {
                CareLensMainShell(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CareLensMainShell(viewModel: CareLensViewModel) {
    val context = LocalContext.current

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val medicationsState by viewModel.medicationsState.collectAsStateWithLifecycle()
    val medicationLogsState by viewModel.medicationLogsState.collectAsStateWithLifecycle()
    val symptomsState by viewModel.symptomsState.collectAsStateWithLifecycle()
    val wellnessLogsState by viewModel.wellnessLogsState.collectAsStateWithLifecycle()
    val chatMessagesState by viewModel.chatMessagesState.collectAsStateWithLifecycle()

    val medicineScanState by viewModel.medicineScanState.collectAsStateWithLifecycle()
    val symptomAnalysisState by viewModel.symptomAnalysisState.collectAsStateWithLifecycle()
    val chatStreamingText by viewModel.chatStreamingText.collectAsStateWithLifecycle()
    val isChatStreaming by viewModel.isChatStreaming.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val weeklyDigestState by viewModel.weeklyDigestState.collectAsStateWithLifecycle()
    val pendingAssistantPrompt by viewModel.pendingAssistantPrompt.collectAsStateWithLifecycle()
    val stepSensorEnabled by viewModel.stepSensorEnabled.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isDeletingRecords by viewModel.isDeletingRecords.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val medications = (medicationsState as? UiState.Success)?.data.orEmpty()
    val medicationLogs = (medicationLogsState as? UiState.Success)?.data.orEmpty()
    val symptoms = (symptomsState as? UiState.Success)?.data.orEmpty()
    val wellnessLogs = (wellnessLogsState as? UiState.Success)?.data.orEmpty()
    val chatMessages = (chatMessagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(medications) {
        MedicationReminderScheduler.syncReminders(context, medications)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "CareLens",
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    actions = {
                        IconButton(
                            onClick = { navigateTo(ROUTE_MEDICATIONS) },
                            modifier = Modifier.testTag("topbar_medications_button")
                        ) {
                            Icon(Icons.Rounded.Medication, contentDescription = "Medication Reminders")
                        }
                        IconButton(
                            onClick = { navigateTo(ROUTE_REPORTS) },
                            modifier = Modifier.testTag("topbar_reports_button")
                        ) {
                            Icon(Icons.Rounded.Assessment, contentDescription = "Health Reports")
                        }
                        IconButton(
                            onClick = { navigateTo(ROUTE_PROFILE) },
                            modifier = Modifier.testTag("topbar_profile_button")
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = "Profile & Settings")
                        }
                    }
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar {
                        mobileNavDestinations.forEach { dest ->
                            NavigationBarItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTo(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        sidebarDestinations.forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTo(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                profile = profile,
                                medications = medications,
                                medicationLogs = medicationLogs,
                                symptoms = symptoms,
                                wellnessLogs = wellnessLogs,
                                weeklyDigestState = weeklyDigestState,
                                onNavigateScanner = { navigateTo(ROUTE_SCANNER) },
                                onNavigateSymptoms = { navigateTo(ROUTE_SYMPTOMS) },
                                onNavigateAssistant = { navigateTo(ROUTE_ASSISTANT) },
                                onNavigateReports = { navigateTo(ROUTE_REPORTS) },
                                onNavigateMedications = { navigateTo(ROUTE_MEDICATIONS) },
                                onNavigateWellness = { navigateTo(ROUTE_WELLNESS) },
                                onLogDose = { med, time, status ->
                                    viewModel.logMedicationDose(med, time, status)
                                },
                                onQuickAddWater = { viewModel.quickAddWater(it) },
                                onRefreshDigest = { viewModel.refreshWeeklyWellnessDigest() },
                                onClearSampleData = { viewModel.clearSampleDemoData() }
                            )
                        }

                        composable(ROUTE_SCANNER) {
                            MedicineScannerScreen(
                                cameraConsentGranted = profile?.cameraConsentGranted == true,
                                scanState = medicineScanState,
                                onGrantCameraConsent = { viewModel.setCameraConsent(true) },
                                onAnalyzeMedicine = { bmp, text -> viewModel.analyzeMedicine(bmp, text) },
                                onClearScan = { viewModel.clearMedicineScan() },
                                onSaveReminder = { name, ing, str, sched, times, inst, warn ->
                                    viewModel.addMedication(
                                        name = name,
                                        activeIngredient = ing,
                                        strength = str,
                                        scheduleLabel = sched,
                                        reminderTimes = times,
                                        instructions = inst,
                                        safetyWarnings = warn,
                                        source = "Scanned Label + User Schedule"
                                    )
                                    navigateTo(ROUTE_MEDICATIONS)
                                },
                                onAskAssistant = { prompt ->
                                    viewModel.askAssistantAbout(prompt)
                                    navigateTo(ROUTE_ASSISTANT)
                                }
                            )
                        }

                        composable(ROUTE_SYMPTOMS) {
                            SymptomCheckerScreen(
                                voiceConsentGranted = profile?.voiceConsentGranted == true,
                                emergencyContactPhone = profile?.emergencyContactPhone.orEmpty(),
                                symptoms = symptoms,
                                analysisState = symptomAnalysisState,
                                onGrantVoiceConsent = { viewModel.setVoiceConsent(true) },
                                onAnalyzeAndSave = { desc, dur, sev, notes, src ->
                                    viewModel.analyzeAndSaveSymptom(desc, dur, sev, notes, src)
                                },
                                onDeleteSymptom = { viewModel.deleteSymptom(it) },
                                onDiscussWithAssistant = { prompt ->
                                    viewModel.askAssistantAbout(prompt)
                                    navigateTo(ROUTE_ASSISTANT)
                                }
                            )
                        }

                        composable(ROUTE_ASSISTANT) {
                            AssistantScreen(
                                messages = chatMessages,
                                streamingText = chatStreamingText,
                                isStreaming = isChatStreaming,
                                chatError = chatError,
                                voiceConsentGranted = profile?.voiceConsentGranted == true,
                                shareContextEnabled = profile?.shareAnalyticsWithAi == true,
                                pendingPrompt = pendingAssistantPrompt,
                                onConsumePendingPrompt = { viewModel.consumePendingAssistantPrompt() },
                                onGrantVoiceConsent = { viewModel.setVoiceConsent(true) },
                                onSendMessage = { viewModel.sendChatMessage(it) },
                                onClearHistory = { viewModel.clearChatHistory() }
                            )
                        }

                        composable(ROUTE_WELLNESS) {
                            WellnessTrackerScreen(
                                profile = profile,
                                wellnessLogs = wellnessLogs,
                                stepSensorEnabled = stepSensorEnabled,
                                onToggleStepSensor = { viewModel.setStepSensorEnabled(it) },
                                onSaveToday = { steps, active, water, sleep, mood, notes ->
                                    viewModel.saveTodayWellness(steps, active, water, sleep, mood, notes)
                                },
                                onQuickAddWater = { viewModel.quickAddWater(it) },
                                onClearSampleData = { viewModel.clearSampleDemoData() }
                            )
                        }

                        composable(ROUTE_MEDICATIONS) {
                            MedicationsScreen(
                                medications = medications,
                                medicationLogs = medicationLogs,
                                onAddMedication = { name, ing, str, sched, times, inst, warn ->
                                    viewModel.addMedication(name, ing, str, sched, times, inst, warn)
                                },
                                onUpdateMedication = { id, name, ing, str, sched, times, inst, warn, enabled ->
                                    viewModel.updateMedication(id, name, ing, str, sched, times, inst, warn, enabled)
                                },
                                onToggleReminder = { id, enabled -> viewModel.toggleMedicationReminder(id, enabled) },
                                onDeleteMedication = { viewModel.deleteMedication(it) },
                                onLogDose = { med, time, status -> viewModel.logMedicationDose(med, time, status) }
                            )
                        }

                        composable(ROUTE_REPORTS) {
                            ReportsScreen(
                                profile = profile,
                                medications = medications,
                                medicationLogs = medicationLogs,
                                symptoms = symptoms,
                                wellnessLogs = wellnessLogs,
                                weeklyDigestState = weeklyDigestState,
                                onRefreshDigest = { viewModel.refreshWeeklyWellnessDigest() },
                                onExportPdf = { onUri -> viewModel.exportPdfReport(context, onUri) }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileSettingsScreen(
                                profile = profile,
                                isDeletingRecords = isDeletingRecords,
                                onSaveProfile = { name, age, goal, steps, water, sleep, eName, ePhone, cam, mic, aiCtx, dark ->
                                    viewModel.updateProfile(
                                        displayName = name,
                                        age = age,
                                        wellnessGoal = goal,
                                        dailyStepGoal = steps,
                                        dailyWaterGoalMl = water,
                                        sleepGoalHours = sleep,
                                        emergencyContactName = eName,
                                        emergencyContactPhone = ePhone,
                                        cameraConsentGranted = cam,
                                        voiceConsentGranted = mic,
                                        shareAnalyticsWithAi = aiCtx,
                                        darkModeEnabled = dark
                                    )
                                },
                                onShowWelcomeOverview = { viewModel.showWelcomeOverview() },
                                onClearSampleData = { viewModel.clearSampleDemoData() },
                                onDeleteAllRecords = { viewModel.deleteAllLocalRecords() }
                            )
                        }
                    }
                }
            }
        }
    }
}
