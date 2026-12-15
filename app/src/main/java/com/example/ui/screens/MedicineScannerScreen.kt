package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.MedicineScanAnalysis
import com.example.model.UiState
import com.example.ui.components.CareLensCard
import com.example.ui.components.ExplicitPermissionConsentDialog
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmergencyContainer
import com.example.ui.theme.OnEmergencyContainer
import com.example.ui.theme.WarningContainer
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicineScannerScreen(
    cameraConsentGranted: Boolean,
    scanState: UiState<MedicineScanAnalysis>?,
    onGrantCameraConsent: () -> Unit,
    onAnalyzeMedicine: (Bitmap?, String) -> Unit,
    onClearScan: () -> Unit,
    onSaveReminder: (name: String, ingredient: String, strength: String, schedule: String, times: List<String>, instructions: String, warnings: String) -> Unit,
    onAskAssistant: (String) -> Unit
) {
    val context = LocalContext.current
    var showConsentDialog by remember { mutableStateOf(false) }
    var showCameraPreview by remember { mutableStateOf(false) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var manualLabelText by remember { mutableStateOf("") }
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }
    var showSaveDialogFor by remember { mutableStateOf<MedicineScanAnalysis?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = null
            showCameraPreview = true
        } else {
            permissionDeniedNote = "Camera permission was denied. You can pick a label photo from your gallery or type label text below."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            capturedBitmap = loadBitmapFromUri(context, it)
            permissionDeniedNote = null
        }
    }

    fun launchCameraFlow() {
        if (!cameraConsentGranted) {
            showConsentDialog = true
            return
        }
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (hasPerm) showCameraPreview = true
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    if (showConsentDialog) {
        ExplicitPermissionConsentDialog(
            title = "Camera Privacy Consent",
            description = "CareLens processes medicine-label photos on your device to extract visible text. It cannot identify medicines or verify dosing. Photos are not stored permanently.",
            confirmLabel = "Allow Camera Access",
            onConfirm = {
                showConsentDialog = false
                onGrantCameraConsent()
                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                if (hasPerm) showCameraPreview = true
                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onDismiss = { showConsentDialog = false }
        )
    }

    showSaveDialogFor?.let { analysis ->
        SaveScannedMedicationDialog(
            analysis = analysis,
            onDismiss = { showSaveDialogFor = null },
            onSave = { name, ingredient, strength, schedule, times, instructions, warnings ->
                onSaveReminder(name, ingredient, strength, schedule, times, instructions, warnings)
                showSaveDialogFor = null
            }
        )
    }

    if (showCameraPreview) {
        CameraXCaptureView(
            onCaptured = { bmp ->
                capturedBitmap = bmp
                showCameraPreview = false
            },
            onCancel = { showCameraPreview = false },
            onError = { msg ->
                permissionDeniedNote = msg
                showCameraPreview = false
            }
        )
        return
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        item {
            Text(
                text = "Medicine Label Scanner",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Capture or upload a medicine label to extract text, identify active ingredients, and get plain-language instruction explanations.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            CareLensCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { launchCameraFlow() },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("scanner_open_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Camera")
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("scanner_pick_photo_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                }

                if (!permissionDeniedNote.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = WarningContainer) {
                        Text(
                            text = permissionDeniedNote.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF92400E),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                capturedBitmap?.let { bmp ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Box {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Captured medicine label",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = { capturedBitmap = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove photo", tint = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = manualLabelText,
                    onValueChange = { manualLabelText = it },
                    label = { Text("Label Text / Additional Notes (Optional)") },
                    placeholder = { Text("e.g., Ibuprofen 200 mg tablets — take 1 tablet every 6 hours with food...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_label_text_input")
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Sample Label Presets (for demo)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = {
                            manualLabelText = "Ibuprofen 200 mg Coated Tablets (NSAID). Adults: Take 1 tablet every 4 to 6 hours while symptoms last. Do not exceed 6 tablets in 24 hours. Take with food or milk if stomach upset occurs."
                        },
                        label = { Text("Sample: Ibuprofen 200mg") }
                    )
                    AssistChip(
                        onClick = {
                            manualLabelText = "Amoxicillin 500 mg Capsules — Rx Label. Take 1 capsule by mouth three times daily for 7 days until finished. Store at room temperature."
                        },
                        label = { Text("Sample: Amoxicillin 500mg") }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onAnalyzeMedicine(capturedBitmap, manualLabelText) },
                        enabled = (capturedBitmap != null || manualLabelText.isNotBlank()) && scanState !is UiState.Loading,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("scanner_analyze_button")
                    ) {
                        if (scanState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analyzing...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Analyze Label")
                        }
                    }
                    if (scanState != null) {
                        OutlinedButton(
                            onClick = {
                                onClearScan()
                                capturedBitmap = null
                                manualLabelText = ""
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }
        }

        when (scanState) {
            is UiState.Error -> {
                item {
                    Surface(shape = RoundedCornerShape(16.dp), color = EmergencyContainer) {
                        Text(
                            text = scanState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnEmergencyContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val result = scanState.data
                item {
                    CareLensCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scanner_result_card"),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = result.medicineName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Strength: ${result.strength}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (result.needsPharmacistVerification) {
                                StatusBadge(
                                    label = "Verify Label",
                                    containerColor = WarningContainer,
                                    contentColor = Color(0xFF92400E),
                                    icon = Icons.Rounded.Warning
                                )
                            }
                        }

                        if (result.needsPharmacistVerification) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(shape = RoundedCornerShape(12.dp), color = WarningContainer) {
                                Text(
                                    text = "Some label details may be unclear. Please verify exact dosage instructions with your pharmacist or prescribing doctor.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF92400E),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        ScanDetailField("Active Ingredient", result.activeIngredient)
                        ScanDetailField("Extracted Label Text (OCR)", result.extractedLabelText)
                        ScanDetailField("Plain-Language Explanation", result.plainLanguageInstructions)
                        ScanDetailField("Safety Warnings", result.safetyWarnings)
                        ScanDetailField("Information Source", result.informationSource)

                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { showSaveDialogFor = result },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("scanner_save_reminder_button")
                        ) {
                            Icon(Icons.Rounded.AddAlert, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save as Medication Reminder")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                onAskAssistant(
                                    "Can you explain in simple terms what ${result.medicineName} (${result.strength}) is generally used for and what safety precautions or questions I should ask my pharmacist?"
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("scanner_ask_assistant_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ask Offline Assistant About This Label")
                        }
                    }
                }
            }

            else -> Unit
        }

        item {
            MedicalDisclaimerBanner(
                text = "CareLens never invents dosage schedules. Always confirm exact dosing with your pharmacy label or clinician."
            )
        }
        }
    }
}

@Composable
private fun ScanDetailField(title: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SaveScannedMedicationDialog(
    analysis: MedicineScanAnalysis,
    onDismiss: () -> Unit,
    onSave: (name: String, ingredient: String, strength: String, schedule: String, times: List<String>, instructions: String, warnings: String) -> Unit
) {
    var name by remember { mutableStateOf(analysis.medicineName) }
    var strength by remember { mutableStateOf(analysis.strength) }
    var schedule by remember { mutableStateOf("") }
    var timeInput by remember { mutableStateOf("08:00") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter Your Prescribed Schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "For your safety, enter the exact schedule from your prescription or clinician—CareLens never guesses dosage schedules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Medicine Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = strength,
                    onValueChange = { strength = it },
                    label = { Text("Strength") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("Prescribed Schedule *") },
                    placeholder = { Text("e.g., 1 tablet once daily with food") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = timeInput,
                    onValueChange = { timeInput = it },
                    label = { Text("Reminder Time(s) comma-separated") },
                    placeholder = { Text("08:00, 20:00") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val times = timeInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(
                        name,
                        analysis.activeIngredient,
                        strength,
                        schedule,
                        times.ifEmpty { listOf("08:00") },
                        analysis.plainLanguageInstructions,
                        analysis.safetyWarnings
                    )
                },
                enabled = name.isNotBlank() && schedule.isNotBlank()
            ) {
                Text("Save Reminder")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CameraXCaptureView(
    onCaptured: (Bitmap) -> Unit,
    onCancel: () -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val imageCapture = remember { ImageCapture.Builder().build() }
    var isCapturing by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
            } catch (e: Exception) {
                onError("Camera preview unavailable on this device (${e.localizedMessage ?: "error"}). Use Pick Photo instead.")
            }
        }, executor)

        onDispose {
            try {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onCancel,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Text("Cancel")
            }
            Button(
                enabled = !isCapturing,
                onClick = {
                    isCapturing = true
                    val captureDir = File(context.cacheDir, "captures").apply { mkdirs() }
                    val file = File(captureDir, "med_scan_${System.currentTimeMillis()}.jpg")
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()
                    imageCapture.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                isCapturing = false
                                val uri = Uri.fromFile(file)
                                val bmp = loadBitmapFromUri(context, uri)
                                if (bmp != null) onCaptured(bmp)
                                else onError("Could not decode captured photo.")
                            }

                            override fun onError(exception: ImageCaptureException) {
                                isCapturing = false
                                onError(exception.localizedMessage ?: "Photo capture failed.")
                            }
                        }
                    )
                }
            ) {
                Text(if (isCapturing) "Capturing..." else "Capture Label")
            }
        }
    }
}

private fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        null
    }
}
