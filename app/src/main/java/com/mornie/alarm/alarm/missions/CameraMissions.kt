package com.mornie.alarm.alarm.missions

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.SystemClock
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.mornie.alarm.core.AppContainer
import com.mornie.alarm.data.MissionConfig
import com.mornie.alarm.data.MissionDifficulty
import com.mornie.alarm.data.RegisteredPhotoEntity
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ProgressPill
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.util.ImageSignature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.sqrt

@Composable
private fun CameraGate(
    title: String,
    body: String,
    granted: Boolean,
    onRequest: () -> Unit,
    onAlternative: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    if (granted) {
        content()
    } else {
        MissionFrame(
            title = title,
            hint = body,
            onAlternative = onAlternative,
        ) {
            Text(
                "Camera access is used only while this mission is open. Frames are analysed on the device and are never recorded or uploaded.",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalMorniePalette.current.onSurfaceMuted,
            )
            Spacer(Modifier.height(10.dp))
            PillButton(text = "Allow camera", onClick = onRequest)
        }
    }
}

@Composable
fun QrMission(config: MissionConfig, container: AppContainer, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalMorniePalette.current
    val codes by container.db.codeDao().observeAll().collectAsStateWithLifecycle(emptyList())
    val expected = remember(codes, config.codeIds) {
        if (config.codeIds.isNotEmpty()) codes.filter { it.id in config.codeIds } else codes
    }
    var scanned by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraGranted = it }
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val onDoneState by rememberUpdatedState(onDone)
    var camera by remember { mutableStateOf<Camera?>(null) }

    if (expected.isEmpty()) {
        MissionFrame(
            title = "No registered code",
            hint = "A QR/barcode mission needs a code saved in Mornie first.",
            onAlternative = onAlternative,
        ) {
            Text(
                "Open Mornie → QR & barcode and register the code printed on your bathroom door, your coffee jar, or anywhere you will physically reach in the morning. Then set it as this alarm's mission.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onSurfaceMuted,
            )
        }
        return
    }

    CameraGate(
        title = "Scan your code",
        body = "Point the camera at one of your registered codes.",
        granted = cameraGranted,
        onRequest = { cameraPermission.launch(Manifest.permission.CAMERA) },
        onAlternative = onAlternative,
    ) {
        MissionFrame(
            title = "Scan your code",
            hint = "Registered: ${expected.joinToString(", ") { it.label }}",
            onAlternative = onAlternative,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.surfaceAlt),
            ) {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxWidth().height(280.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(190.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(androidx.compose.ui.graphics.Color.Transparent),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                scanned ?: error ?: "Hold steady. Common formats: QR, EAN, UPC, Code 128, Code 39, Data Matrix.",
                style = MaterialTheme.typography.bodySmall,
                color = if (scanned != null) palette.success else if (error != null) palette.danger else palette.onSurfaceMuted,
            )
            Spacer(Modifier.height(8.dp))
            PillButton(
                text = if (torchOn) "Turn flashlight off" else "Turn flashlight on",
                style = PillStyle.Ghost,
                onClick = {
                    torchOn = !torchOn
                    camera?.cameraControl?.enableTorch(torchOn)
                },
            )
        }
    }

    if (cameraGranted) {
        DisposableEffect(previewView) {
            val executor = Executors.newSingleThreadExecutor()
            val providerFuture = ProcessCameraProvider.getInstance(context)
            var provider: ProcessCameraProvider? = null
            val reader = MultiFormatReader().apply {
                setHints(
                    mapOf(
                        DecodeHintType.POSSIBLE_FORMATS to listOf(
                            BarcodeFormat.QR_CODE, BarcodeFormat.EAN_13, BarcodeFormat.EAN_8,
                            BarcodeFormat.UPC_A, BarcodeFormat.UPC_E, BarcodeFormat.CODE_128,
                            BarcodeFormat.CODE_39, BarcodeFormat.DATA_MATRIX,
                        ),
                        DecodeHintType.TRY_HARDER to true,
                    ),
                )
            }
            var lastAnalysis = 0L
            var completed = false
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analyzer ->
                    analyzer.setAnalyzer(executor) { proxy ->
                        try {
                            val now = SystemClock.elapsedRealtime()
                            if (completed || now - lastAnalysis < 220) return@setAnalyzer
                            lastAnalysis = now
                            val value = decode(reader, proxy)
                            if (value != null) {
                                if (expected.any { it.codeValue.trim() == value.trim() }) {
                                    completed = true
                                    scanned = value
                                    onDoneState()
                                } else {
                                    scanned = value
                                    error = "That code is not registered for this alarm."
                                }
                            }
                        } finally {
                            proxy.close()
                        }
                    }
                }
            providerFuture.addListener({
                runCatching {
                    provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    provider?.unbindAll()
                    val bound = provider?.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                    camera = bound
                }.onFailure { error = "Camera could not start. Use the alternative task." }
            }, ContextCompat.getMainExecutor(context))
            onDispose {
                completed = true
                runCatching { provider?.unbindAll() }
                runCatching { analysis.clearAnalyzer() }
                runCatching { camera = null }
                executor.shutdown()
            }
        }
    }
}

private fun decode(reader: MultiFormatReader, proxy: ImageProxy): String? {
    val plane = proxy.planes.firstOrNull() ?: return null
    val buffer = plane.buffer
    val width = proxy.width
    val height = proxy.height
    val rowStride = plane.rowStride
    if (width <= 0 || height <= 0 || buffer.remaining() < rowStride * height) return null
    val data = ByteArray(rowStride * height)
    buffer.get(data, 0, minOf(buffer.remaining(), data.size))
    val source = PlanarYUVLuminanceSource(data, rowStride, height, 0, 0, width, height, false)
    return runCatching {
        reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
    }.getOrNull().also { reader.reset() }
}

@Composable
fun PhotoMission(config: MissionConfig, container: AppContainer, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalMorniePalette.current
    var reference by remember { mutableStateOf<RegisteredPhotoEntity?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraGranted = it }
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var capture by remember { mutableStateOf<ImageCapture?>(null) }
    val onDoneState by rememberUpdatedState(onDone)

    LaunchedEffect(Unit) {
        val photos = withContext(Dispatchers.IO) { container.db.codeDao().photos() }
        reference = photos.firstOrNull { it.id == config.photoId } ?: photos.firstOrNull()
        loaded = true
    }

    CameraGate(
        title = "Take your morning photo",
        body = "Photograph the place or object you set up in Mornie.",
        granted = cameraGranted,
        onRequest = { cameraPermission.launch(Manifest.permission.CAMERA) },
        onAlternative = onAlternative,
    ) {
        MissionFrame(
            title = "Take your morning photo",
            hint = "Frame the same scene you registered. Mornie compares a tiny local fingerprint, not the image content.",
            onAlternative = onAlternative,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.surfaceAlt),
            ) {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxWidth().height(280.dp))
            }
            Spacer(Modifier.height(8.dp))
            when {
                !loaded -> Text("Loading your reference photo…", style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
                reference == null -> Text(
                    "No reference photo is registered. Add one in Mornie → QR & barcode → Morning photos, or use the alternative task.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.danger,
                )
                else -> Text(
                    "Reference: ${reference?.label ?: "morning scene"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
            }
            Spacer(Modifier.height(8.dp))
            PillButton(
                text = if (busy) "Comparing…" else "Take photo",
                enabled = !busy && reference != null,
                onClick = {
                    val captureUseCase = capture ?: return@PillButton
                    busy = true
                    message = null
                    val file = File(context.cacheDir, "photo_mission_${System.currentTimeMillis()}.jpg")
                    val options = ImageCapture.OutputFileOptions.Builder(file).build()
                    captureUseCase.takePicture(
                        options,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                val ref = reference ?: return
                                Thread {
                                    val signature = ImageSignature.fromFile(file.absolutePath)
                                    file.delete()
                                    val threshold = when (config.difficultyEnum) {
                                        MissionDifficulty.EASY -> 16
                                        MissionDifficulty.MEDIUM -> 10
                                        MissionDifficulty.HARD -> 6
                                    }
                                    val distance = if (signature == null || ref.signature.isBlank()) Int.MAX_VALUE
                                    else ImageSignature.distance(ref.signature, signature)
                                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                                        busy = false
                                        if (distance <= threshold) {
                                            message = "That looks like your scene. Good morning."
                                            onDoneState()
                                        } else {
                                            message = "That does not match closely enough yet. Step back and try the same view."
                                        }
                                    }
                                }.start()
                            }

                            override fun onError(exception: ImageCaptureException) {
                                busy = false
                                message = "The photo could not be taken. Try again or use the alternative."
                            }
                        },
                    )
                },
            )
        }
    }

    if (cameraGranted) {
        DisposableEffect(previewView) {
            val executor = Executors.newSingleThreadExecutor()
            val providerFuture = ProcessCameraProvider.getInstance(context)
            var provider: ProcessCameraProvider? = null
            providerFuture.addListener({
                runCatching {
                    provider = providerFuture.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                    val imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    capture = imageCapture
                    provider?.unbindAll()
                    provider?.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
                }.onFailure { message = "Camera could not start. Use the alternative task." }
            }, ContextCompat.getMainExecutor(context))
            onDispose {
                runCatching { provider?.unbindAll() }
                capture = null
                executor.shutdown()
            }
        }
    }
}

@Composable
fun DanceMission(config: MissionConfig, onDone: () -> Unit, onAlternative: (() -> Unit)?) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalMorniePalette.current
    val targetSeconds = config.amount.coerceIn(5, 300)
    var movedMs by remember { mutableLongStateOf(0L) }
    var motion by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Start moving your upper body") }
    var showPreview by remember { mutableStateOf(true) }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraGranted = it }
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val onDoneState by rememberUpdatedState(onDone)

    LaunchedEffect(movedMs, targetSeconds) {
        if (movedMs >= targetSeconds * 1000L) onDoneState()
    }

    CameraGate(
        title = "Dance or move",
        body = "Mornie only checks whether the camera sees enough movement. It does not judge your dancing.",
        granted = cameraGranted,
        onRequest = { cameraPermission.launch(Manifest.permission.CAMERA) },
        onAlternative = onAlternative,
    ) {
        MissionFrame(
            title = "Move for ${targetSeconds}s",
            hint = "Stand up, stretch, sway or dance. Progress advances only while movement is detected.",
            onAlternative = onAlternative,
        ) {
            if (showPreview) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.surfaceAlt),
                ) {
                    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxWidth().height(220.dp))
                }
                Spacer(Modifier.height(8.dp))
            }
            Text("${movedMs / 1000} / ${targetSeconds}s", style = MaterialTheme.typography.displaySmall, color = palette.onSurface)
            ProgressPill(progress = (movedMs.toFloat() / (targetSeconds * 1000f)).coerceIn(0f, 1f), color = palette.mint)
            Spacer(Modifier.height(8.dp))
            Text(status, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted)
            Spacer(Modifier.height(8.dp))
            PillButton(
                text = if (showPreview) "Hide camera preview" else "Show camera preview",
                style = PillStyle.Ghost,
                onClick = { showPreview = !showPreview },
            )
            Text(
                "Sensitivity: ${config.difficulty.name.lowercase()}. Seated movement works too. No video is recorded or stored.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted,
            )
        }
    }

    if (cameraGranted) {
        DisposableEffect(previewView) {
            val executor = Executors.newSingleThreadExecutor()
            val providerFuture = ProcessCameraProvider.getInstance(context)
            var provider: ProcessCameraProvider? = null
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            var previous: FloatArray? = null
            var lastFrameAt = 0L
            var lastUiAt = 0L
            val threshold = when (config.difficultyEnum) {
                MissionDifficulty.EASY -> 7.0f
                MissionDifficulty.MEDIUM -> 4.5f
                MissionDifficulty.HARD -> 3.0f
            }
            analysis.setAnalyzer(executor) { proxy ->
                try {
                    val now = SystemClock.elapsedRealtime()
                    val dt = if (lastFrameAt == 0L) 0L else (now - lastFrameAt).coerceAtMost(300)
                    lastFrameAt = now
                    val current = sampleLuma(proxy)
                    val previousFrame = previous
                    previous = current
                    if (previousFrame != null && current.size == previousFrame.size && dt > 0) {
                        var diff = 0.0
                        var meanCurrent = 0.0
                        var meanPrevious = 0.0
                        for (i in current.indices) {
                            meanCurrent += current[i]
                            meanPrevious += previousFrame[i]
                        }
                        meanCurrent /= current.size
                        meanPrevious /= previousFrame.size
                        for (i in current.indices) {
                            diff += abs((current[i] - meanCurrent) - (previousFrame[i] - meanPrevious))
                        }
                        val normalized = (diff / current.size).toFloat()
                        val isMoving = normalized > threshold
                        if (isMoving) {
                            movedMs += dt
                            if (now - lastUiAt > 120) {
                                lastUiAt = now
                                motion = (normalized / (threshold * 4f) * 100).toInt().coerceIn(0, 100)
                                status = "Movement detected — keep going"
                            }
                        } else if (now - lastUiAt > 250) {
                            lastUiAt = now
                            motion = 0
                            status = "Keep moving — progress is paused"
                        }
                    }
                } finally {
                    proxy.close()
                }
            }
            providerFuture.addListener({
                runCatching {
                    provider = providerFuture.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                    provider?.unbindAll()
                    provider?.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis)
                }.onFailure {
                    // Fall back to the rear camera if there is no selfie camera.
                    runCatching {
                        provider?.unbindAll()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                        provider?.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                    }.onFailure { status = "Camera could not start. Use the alternative task." }
                }
            }, ContextCompat.getMainExecutor(context))
            onDispose {
                runCatching { provider?.unbindAll() }
                runCatching { analysis.clearAnalyzer() }
                executor.shutdown()
            }
        }
    }
}

/** Samples the Y plane into a small normalized grid; cheap on budget phones. */
private fun sampleLuma(proxy: ImageProxy): FloatArray {
    val plane = proxy.planes.firstOrNull() ?: return FloatArray(0)
    val width = proxy.width
    val height = proxy.height
    val rowStride = plane.rowStride
    val buffer = plane.buffer
    if (width <= 0 || height <= 0 || buffer.remaining() < rowStride * height) return FloatArray(0)
    val gridW = 24
    val gridH = 18
    val out = FloatArray(gridW * gridH)
    val bytes = ByteArray(rowStride * height)
    buffer.get(bytes, 0, minOf(buffer.remaining(), bytes.size))
    for (y in 0 until gridH) {
        val sourceY = (y * height / gridH).coerceIn(0, height - 1)
        for (x in 0 until gridW) {
            val sourceX = (x * width / gridW).coerceIn(0, width - 1)
            val index = sourceY * rowStride + sourceX
            out[y * gridW + x] = if (index < bytes.size) (bytes[index].toInt() and 0xFF).toFloat() else 0f
        }
    }
    return out
}
