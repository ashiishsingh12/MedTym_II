package com.example.ui.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

@Composable
fun MedicineScannerDialog(
    onDismiss: () -> Unit,
    onMedicineScanned: (bestName: String, candidates: List<String>) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var isProcessingCapture by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var liveDetectedResult by remember { mutableStateOf<MedicineScanResult?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val textRecognizer = remember {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
        if (!granted) {
            statusMessage = "Camera permission denied. You can allow camera access or pick a packet photo from Gallery."
        } else {
            statusMessage = null
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isProcessingCapture = true
        statusMessage = null
        try {
            val image = InputImage.fromFilePath(context, uri)
            textRecognizer.process(image)
                .addOnSuccessListener { visionText ->
                    isProcessingCapture = false
                    val parsed = MedicinePacketTextParser.parse(visionText)
                    val best = parsed.bestName
                    if (best != null) {
                        onMedicineScanned(best, parsed.candidates)
                    } else {
                        statusMessage = "Could not detect a clear medicine name in that photo. Try a closer shot."
                    }
                }
                .addOnFailureListener {
                    isProcessingCapture = false
                    statusMessage = "Could not read text from the selected photo."
                }
        } catch (_: Exception) {
            isProcessingCapture = false
            statusMessage = "Unable to open the selected image."
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { textRecognizer.close() }
            runCatching { analysisExecutor.shutdown() }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A1419))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("medicine_scanner_dialog")
        ) {
            if (hasCameraPermission) {
                val cameraController = remember(context) {
                    LifecycleCameraController(context).apply {
                        cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                        setEnabledUseCases(
                            CameraController.IMAGE_CAPTURE or CameraController.IMAGE_ANALYSIS
                        )
                    }
                }

                val isAnalyzingFrame = remember { AtomicBoolean(false) }
                val lastAnalysisMs = remember { AtomicLong(0L) }

                DisposableEffect(cameraController, lifecycleOwner) {
                    cameraController.setImageAnalysisAnalyzer(analysisExecutor) { imageProxy: ImageProxy ->
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastAnalysisMs.get() < 600L || !isAnalyzingFrame.compareAndSet(false, true)) {
                            imageProxy.close()
                            return@setImageAnalysisAnalyzer
                        }
                        lastAnalysisMs.set(now)

                        @OptIn(ExperimentalGetImage::class)
                        val mediaImage = imageProxy.image
                        if (mediaImage == null) {
                            isAnalyzingFrame.set(false)
                            imageProxy.close()
                            return@setImageAnalysisAnalyzer
                        }

                        val inputImage = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )
                        textRecognizer.process(inputImage)
                            .addOnSuccessListener { visionText ->
                                val parsed = MedicinePacketTextParser.parse(visionText)
                                if (parsed.bestName != null) {
                                    liveDetectedResult = parsed
                                }
                            }
                            .addOnCompleteListener {
                                isAnalyzingFrame.set(false)
                                imageProxy.close()
                            }
                    }

                    runCatching {
                        cameraController.bindToLifecycle(lifecycleOwner)
                    }.onFailure {
                        statusMessage = "Camera preview unavailable on this device. Use Gallery to scan a packet photo."
                    }

                    onDispose {
                        runCatching {
                            cameraController.clearImageAnalysisAnalyzer()
                            cameraController.unbind()
                        }
                    }
                }

                LaunchedEffect(torchEnabled, cameraController) {
                    runCatching { cameraController.enableTorch(torchEnabled) }
                }

                // Live CameraX Preview
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            controller = cameraController
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Viewfinder Reticle & Animated Scan Line
                ScannerViewfinderOverlay(
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxSize()
                )

                // Top Bar Controls (Close + Title + Torch)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.48f)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("scanner_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close scanner",
                                tint = Color.White
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.52f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DocumentScanner,
                                contentDescription = null,
                                tint = Color(0xFF7AD6AE),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Scan Medicine Packet",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (torchEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Black.copy(alpha = 0.48f)
                        }
                    ) {
                        IconButton(
                            onClick = { torchEnabled = !torchEnabled },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("scanner_torch_button")
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                contentDescription = if (torchEnabled) "Turn flash off" else "Turn flash on",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Bottom Action Deck
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    val liveCandidate = liveDetectedResult
                    AnimatedVisibility(
                        visible = liveCandidate?.bestName != null && !isProcessingCapture,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val best = liveCandidate?.bestName.orEmpty()
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (best.isNotBlank()) {
                                        onMedicineScanned(best, liveCandidate?.candidates.orEmpty())
                                    }
                                }
                                .testTag("scanner_live_detected_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = "Detected — Tap to Auto-Fill",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        text = best,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (!statusMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = statusMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFD6D6),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "Align the medicine name inside the frame and tap Scan",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingCapture,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.48f),
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.42f)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .semantics(mergeDescendants = true) {}
                                .testTag("scanner_gallery_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gallery")
                        }

                        Button(
                            onClick = {
                                if (isProcessingCapture) return@Button
                                isProcessingCapture = true
                                statusMessage = null
                                val mainExecutor = ContextCompat.getMainExecutor(context)
                                cameraController.takePicture(
                                    mainExecutor,
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            @OptIn(ExperimentalGetImage::class)
                                            val mediaImage = image.image
                                            if (mediaImage == null) {
                                                image.close()
                                                isProcessingCapture = false
                                                statusMessage = "Captured frame was empty. Please try again."
                                                return
                                            }
                                            val inputImage = InputImage.fromMediaImage(
                                                mediaImage,
                                                image.imageInfo.rotationDegrees
                                            )
                                            textRecognizer.process(inputImage)
                                                .addOnSuccessListener { visionText ->
                                                    val parsed = MedicinePacketTextParser.parse(visionText)
                                                    val best = parsed.bestName ?: liveDetectedResult?.bestName
                                                    val allCandidates = parsed.candidates.ifEmpty {
                                                        liveDetectedResult?.candidates.orEmpty()
                                                    }
                                                    if (best != null) {
                                                        onMedicineScanned(best, allCandidates)
                                                    } else {
                                                        statusMessage =
                                                            "No medicine name detected. Hold closer to the packet text and retry."
                                                    }
                                                }
                                                .addOnFailureListener {
                                                    statusMessage = "Failed to recognize packet text. Please try again."
                                                }
                                                .addOnCompleteListener {
                                                    isProcessingCapture = false
                                                    image.close()
                                                }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            isProcessingCapture = false
                                            val fallback = liveDetectedResult
                                            if (fallback?.bestName != null) {
                                                onMedicineScanned(fallback.bestName, fallback.candidates)
                                            } else {
                                                statusMessage = "Could not capture image. Try again or pick from Gallery."
                                            }
                                        }
                                    }
                                )
                            },
                            enabled = !isProcessingCapture,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .semantics(mergeDescendants = true) {}
                                .testTag("scanner_capture_button")
                        ) {
                            if (isProcessingCapture) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Reading Packet...")
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Scan & Fill Name", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                // Camera Permission Denied / Fallback UI with Gallery Photo Picker
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close scanner",
                                tint = Color.White
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            modifier = Modifier.size(84.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.DocumentScanner,
                                    contentDescription = null,
                                    tint = Color(0xFF7AD6AE),
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }

                        Text(
                            text = "Scan Medicine Packet",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = statusMessage
                                ?: "Allow camera permission to scan a medicine strip or box directly, or choose an existing photo from your gallery.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.80f),
                            textAlign = TextAlign.Center
                        )

                        if (isProcessingCapture) {
                            Spacer(modifier = Modifier.height(6.dp))
                            CircularProgressIndicator(color = Color(0xFF7AD6AE))
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            enabled = !isProcessingCapture,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("scanner_request_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enable Camera Scanner")
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingCapture,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("scanner_pick_photo_fallback_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pick Packet Photo from Gallery")
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun ScannerViewfinderOverlay(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "scanner_line_anim")
    val lineProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_sweep"
    )

    Canvas(modifier = modifier) {
        val boxWidth = (size.width * 0.80f).coerceAtMost(340.dp.toPx())
        val boxHeight = (boxWidth * 0.56f).coerceAtLeast(160.dp.toPx())
        val left = (size.width - boxWidth) / 2f
        val top = (size.height - boxHeight) / 2f - 28.dp.toPx()
        val right = left + boxWidth
        val bottom = top + boxHeight
        val radius = 20.dp.toPx()

        val cutout = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(left, top, right, bottom),
                    cornerRadius = CornerRadius(radius, radius)
                )
            )
        }

        clipPath(cutout, clipOp = ClipOp.Difference) {
            drawRect(color = Color.Black.copy(alpha = 0.54f))
        }

        // Subtle frame border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.32f),
            topLeft = Offset(left, top),
            size = Size(boxWidth, boxHeight),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 1.2.dp.toPx())
        )

        // Corner brackets
        val bracketLen = 26.dp.toPx()
        val strokeW = 3.5.dp.toPx()
        val bracketColor = Color(0xFF7AD6AE)

        // Top-left
        drawLine(bracketColor, Offset(left, top + radius), Offset(left, top + bracketLen), strokeW, StrokeCap.Round)
        drawLine(bracketColor, Offset(left + radius, top), Offset(left + bracketLen, top), strokeW, StrokeCap.Round)
        // Top-right
        drawLine(bracketColor, Offset(right, top + radius), Offset(right, top + bracketLen), strokeW, StrokeCap.Round)
        drawLine(bracketColor, Offset(right - radius, top), Offset(right - bracketLen, top), strokeW, StrokeCap.Round)
        // Bottom-left
        drawLine(bracketColor, Offset(left, bottom - radius), Offset(left, bottom - bracketLen), strokeW, StrokeCap.Round)
        drawLine(bracketColor, Offset(left + radius, bottom), Offset(left + bracketLen, bottom), strokeW, StrokeCap.Round)
        // Bottom-right
        drawLine(bracketColor, Offset(right, bottom - radius), Offset(right, bottom - bracketLen), strokeW, StrokeCap.Round)
        drawLine(bracketColor, Offset(right - radius, bottom), Offset(right - bracketLen, bottom), strokeW, StrokeCap.Round)

        // Animated laser sweep line inside viewfinder
        val scanY = top + 14.dp.toPx() + lineProgress * (boxHeight - 28.dp.toPx())
        drawLine(
            color = accentColor.copy(alpha = 0.85f),
            start = Offset(left + 16.dp.toPx(), scanY),
            end = Offset(right - 16.dp.toPx(), scanY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
