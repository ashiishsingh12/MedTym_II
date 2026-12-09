package com.example.ui.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun MedicineScannerDialog(
    onDismiss: () -> Unit,
    onMedicineScanned: (name: String, power: String) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var isProcessingManualScan by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var liveDetected by remember { mutableStateOf<OcrMedicineResult?>(null) }
    var autoFillTriggered by remember { mutableStateOf(false) }

    val isFrameBusy = remember { AtomicBoolean(false) }
    var lastAnalyzedMs by remember { mutableLongStateOf(0L) }
    var lastCandidateName by remember { mutableStateOf("") }
    var lastCandidatePower by remember { mutableStateOf("") }
    var stableHitCount by remember { mutableStateOf(0) }

    val deliverScanResult: (OcrMedicineResult) -> Unit = { result ->
        if (!autoFillTriggered && result.name.isNotBlank()) {
            autoFillTriggered = true
            onMedicineScanned(result.name, result.power)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
        statusMessage = if (!granted) {
            "Camera access declined. Pick a strip photo from Gallery to scan with OCR."
        } else {
            null
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isProcessingManualScan = true
        statusMessage = "OCR Reader is scanning photo..."
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()
            }
            if (bitmap == null) {
                isProcessingManualScan = false
                statusMessage = "Could not load selected image."
                return@launch
            }

            val result = OcrPacketScanner.recognizeFromBitmap(bitmap)
            isProcessingManualScan = false
            result.onSuccess { data ->
                deliverScanResult(data)
            }.onFailure { err ->
                statusMessage = err.localizedMessage ?: "OCR scan could not read text. Try a clearer photo."
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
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
                val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
                val cameraController = remember(context) {
                    LifecycleCameraController(context).apply {
                        cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                        setEnabledUseCases(
                            CameraController.IMAGE_ANALYSIS or CameraController.IMAGE_CAPTURE
                        )
                    }
                }

                DisposableEffect(cameraController, lifecycleOwner, analysisExecutor) {
                    cameraController.setImageAnalysisAnalyzer(analysisExecutor) { imageProxy ->
                        val now = SystemClock.elapsedRealtime()
                        if (
                            autoFillTriggered ||
                            isProcessingManualScan ||
                            now - lastAnalyzedMs < 420L ||
                            !isFrameBusy.compareAndSet(false, true)
                        ) {
                            imageProxy.close()
                            return@setImageAnalysisAnalyzer
                        }

                        lastAnalyzedMs = now
                        OcrPacketScanner.processImageProxy(imageProxy) { parsed ->
                            mainExecutor.execute {
                                isFrameBusy.set(false)
                                if (autoFillTriggered || isProcessingManualScan || parsed == null) {
                                    return@execute
                                }

                                liveDetected = parsed
                                val matchesPrevName = parsed.name.equals(lastCandidateName, ignoreCase = true)
                                val resolvedPower = parsed.power.ifBlank {
                                    if (matchesPrevName) lastCandidatePower else ""
                                }

                                if (matchesPrevName) {
                                    stableHitCount += 1
                                    if (parsed.power.isNotBlank()) {
                                        lastCandidatePower = parsed.power
                                    }
                                } else {
                                    lastCandidateName = parsed.name
                                    lastCandidatePower = parsed.power
                                    stableHitCount = 1
                                }

                                val shouldAutoFill = (resolvedPower.isNotBlank() && stableHitCount >= 2) ||
                                    stableHitCount >= 3
                                if (shouldAutoFill) {
                                    deliverScanResult(
                                        OcrMedicineResult(
                                            name = parsed.name,
                                            power = resolvedPower
                                        )
                                    )
                                }
                            }
                        }
                    }

                    runCatching {
                        cameraController.bindToLifecycle(lifecycleOwner)
                    }.onFailure {
                        statusMessage = "Camera preview unavailable. Use Gallery to scan a strip photo."
                    }

                    onDispose {
                        runCatching { cameraController.clearImageAnalysisAnalyzer() }
                        runCatching { cameraController.unbind() }
                        runCatching { analysisExecutor.shutdown() }
                    }
                }

                LaunchedEffect(torchEnabled, cameraController) {
                    runCatching { cameraController.enableTorch(torchEnabled) }
                }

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

                OcrViewfinderOverlay(
                    accentColor = primaryColor,
                    cornerColor = secondaryColor,
                    modifier = Modifier.fillMaxSize()
                )

                // Top Bar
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
                        color = Color.Black.copy(alpha = 0.50f)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("scanner_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close OCR scanner",
                                tint = Color.White
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Black.copy(alpha = 0.64f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DocumentScanner,
                                contentDescription = null,
                                tint = secondaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "OCR Reader",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = primaryColor.copy(alpha = 0.28f)
                            ) {
                                Text(
                                    text = "Auto-Fill",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (torchEnabled) Color(0xFFFBBC05).copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.50f)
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
                                tint = if (torchEnabled) Color.Black else Color.White
                            )
                        }
                    }
                }

                // Bottom Deck
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    AnimatedVisibility(
                        visible = liveDetected != null && !isProcessingManualScan,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        liveDetected?.let { detected ->
                            Surface(
                                onClick = { deliverScanResult(detected) },
                                shape = RoundedCornerShape(14.dp),
                                color = primaryColor.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("scanner_live_detected_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val summary = if (detected.power.isNotBlank()) {
                                        "Detected: ${detected.name} • ${detected.power}"
                                    } else {
                                        "Detected: ${detected.name} (tap to fill)"
                                    }
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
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
                            color = Color.Black.copy(alpha = 0.76f)
                        ) {
                            Text(
                                text = statusMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isProcessingManualScan) Color(0xFFD2E3FC) else Color(0xFFFFD6D6),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.56f)
                        ) {
                            Text(
                                text = "Point camera at medicine strip — Name & Power will auto-fill automatically",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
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
                            enabled = !isProcessingManualScan,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.50f),
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.42f)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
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
                                if (isProcessingManualScan) return@Button
                                isProcessingManualScan = true
                                statusMessage = "Reading medicine name & power..."
                                try {
                                    cameraController.takePicture(
                                        mainExecutor,
                                        object : ImageCapture.OnImageCapturedCallback() {
                                            override fun onCaptureSuccess(image: ImageProxy) {
                                                scope.launch(Dispatchers.IO) {
                                                    val bitmap = try {
                                                        imageProxyToBitmap(image)
                                                    } finally {
                                                        runCatching { image.close() }
                                                    }
                                                    if (bitmap == null) {
                                                        withContext(Dispatchers.Main) {
                                                            isProcessingManualScan = false
                                                            statusMessage = "Failed to capture image. Please retry."
                                                        }
                                                        return@launch
                                                    }

                                                    val result = OcrPacketScanner.recognizeFromBitmap(bitmap)
                                                    withContext(Dispatchers.Main) {
                                                        isProcessingManualScan = false
                                                        result.onSuccess { data ->
                                                            deliverScanResult(data)
                                                        }.onFailure { err ->
                                                            statusMessage = err.localizedMessage
                                                                ?: "Could not read text clearly. Hold closer and retry."
                                                        }
                                                    }
                                                }
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                isProcessingManualScan = false
                                                statusMessage = "Camera capture failed. Try picking a photo from Gallery."
                                            }
                                        }
                                    )
                                } catch (_: Throwable) {
                                    isProcessingManualScan = false
                                    statusMessage = "Camera is not ready yet. Please retry or pick from Gallery."
                                }
                            },
                            enabled = !isProcessingManualScan,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryColor,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("scanner_capture_button")
                        ) {
                            if (isProcessingManualScan) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Scanning...")
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.DocumentScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Scan & Fill", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                // Permission Denied / Gallery OCR View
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
                                contentDescription = "Close OCR scanner",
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
                            color = primaryColor.copy(alpha = 0.20f),
                            border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.55f)),
                            modifier = Modifier.size(84.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.DocumentScanner,
                                    contentDescription = null,
                                    tint = secondaryColor,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }

                        Text(
                            text = "OCR Medicine Reader",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = statusMessage
                                ?: "Point at a medicine strip, sachet, or bottle to automatically fill Medicine Name & Power.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.82f),
                            textAlign = TextAlign.Center
                        )

                        if (isProcessingManualScan) {
                            Spacer(modifier = Modifier.height(6.dp))
                            CircularProgressIndicator(color = secondaryColor)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                            enabled = !isProcessingManualScan,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryColor,
                                contentColor = Color.White
                            ),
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
                            Text("Enable Camera OCR")
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingManualScan,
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
                            Text("Pick Strip Photo from Gallery")
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    return try {
        val planeProxy = image.planes.firstOrNull() ?: return null
        val buffer: ByteBuffer = planeProxy.buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null

        val rotation = image.imageInfo.rotationDegrees
        if (rotation == 0) return bitmap

        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    } catch (_: Throwable) {
        null
    }
}

@Composable
private fun OcrViewfinderOverlay(
    accentColor: Color,
    cornerColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "ocr_scanner_line")
    val lineProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ocr_sweep"
    )

    Canvas(modifier = modifier) {
        val boxWidth = (size.width * 0.86f).coerceAtMost(360.dp.toPx())
        val boxHeight = (boxWidth * 0.56f).coerceAtLeast(180.dp.toPx())
        val left = (size.width - boxWidth) / 2f
        val top = (size.height - boxHeight) / 2f - 28.dp.toPx()
        val right = left + boxWidth
        val bottom = top + boxHeight
        val radius = 22.dp.toPx()

        val cutout = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(left, top, right, bottom),
                    cornerRadius = CornerRadius(radius, radius)
                )
            )
        }

        clipPath(cutout, clipOp = ClipOp.Difference) {
            drawRect(color = Color.Black.copy(alpha = 0.56f))
        }

        drawRoundRect(
            color = Color.White.copy(alpha = 0.30f),
            topLeft = Offset(left, top),
            size = Size(boxWidth, boxHeight),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 1.2.dp.toPx())
        )

        val bracketLen = 30.dp.toPx()
        val strokeW = 4.dp.toPx()

        // Top-left
        drawLine(accentColor, Offset(left, top + radius), Offset(left, top + bracketLen), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(left + radius, top), Offset(left + bracketLen, top), strokeW, StrokeCap.Round)
        // Top-right
        drawLine(cornerColor, Offset(right, top + radius), Offset(right, top + bracketLen), strokeW, StrokeCap.Round)
        drawLine(cornerColor, Offset(right - radius, top), Offset(right - bracketLen, top), strokeW, StrokeCap.Round)
        // Bottom-left
        drawLine(cornerColor, Offset(left, bottom - radius), Offset(left, bottom - bracketLen), strokeW, StrokeCap.Round)
        drawLine(cornerColor, Offset(left + radius, bottom), Offset(left + bracketLen, bottom), strokeW, StrokeCap.Round)
        // Bottom-right
        drawLine(accentColor, Offset(right, bottom - radius), Offset(right, bottom - bracketLen), strokeW, StrokeCap.Round)
        drawLine(accentColor, Offset(right - radius, bottom), Offset(right - bracketLen, bottom), strokeW, StrokeCap.Round)

        val scanY = top + 14.dp.toPx() + lineProgress * (boxHeight - 28.dp.toPx())
        drawLine(
            color = secondaryHighlight(accentColor, cornerColor),
            start = Offset(left + 16.dp.toPx(), scanY),
            end = Offset(right - 16.dp.toPx(), scanY),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun secondaryHighlight(primary: Color, secondary: Color): Color {
    return Color(
        red = (primary.red + secondary.red) / 2f,
        green = (primary.green + secondary.green) / 2f,
        blue = (primary.blue + secondary.blue) / 2f,
        alpha = 0.90f
    )
}
