package com.example.assignment_2

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.example.assignment_2.classification.ImageClassifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.assignment_2.har.HarClassifier
import com.example.assignment_2.har.HarSensorPipeline
import com.example.assignment_2.ui.theme.Assignment_2Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Assignment_2Theme {
                AssignmentApp()
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun AssignmentApp() {
    var currentScreen by remember { mutableStateOf(AppScreen.Menu) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(currentScreen.title) },
                navigationIcon = {
                    if (currentScreen != AppScreen.Menu) {
                        TextButton(onClick = { currentScreen = AppScreen.Menu }) {
                            Text("Back")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentScreen) {
                AppScreen.Menu -> MenuScreen(
                    onActivityRecognitionClick = { currentScreen = AppScreen.ActivityRecognition },
                    onClassificationClick = { currentScreen = AppScreen.Classification }
                )

                AppScreen.ActivityRecognition -> ActivityRecognitionScreenSkeleton()
                AppScreen.Classification -> ClassificationScreenSkeleton()
            }
        }
    }
}

private enum class AppScreen(val title: String) {
    Menu("Assignment #2"),
    ActivityRecognition("Human Activity Recognition"),
    Classification("Object Classification")
}

@Composable
private fun MenuScreen(
    onActivityRecognitionClick: () -> Unit,
    onClassificationClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Mobile Computing and Its Applications",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Assignment #2",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )
        Button(
            onClick = onActivityRecognitionClick,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .height(56.dp)
        ) {
            Text("ACTIVITY RECOGNITION")
        }
        Button(
            onClick = onClassificationClick,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .height(56.dp)
                .padding(top = 12.dp)
        ) {
            Text("CLASSIFICATION")
        }
    }
}

@Composable
private fun ActivityRecognitionScreenSkeleton() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val pipeline = remember(context) { HarSensorPipeline(context.applicationContext) }
    val xSeries = remember { mutableStateListOf<Float>() }
    val ySeries = remember { mutableStateListOf<Float>() }
    val zSeries = remember { mutableStateListOf<Float>() }

    var classifier by remember { mutableStateOf<HarClassifier?>(null) }
    var isRunning by remember { mutableStateOf(false) }
    var isInferencing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Idle") }
    var sampleCount by remember { mutableStateOf(0) }
    var windowCount by remember { mutableStateOf(0) }
    var latestSampleText by remember { mutableStateOf("x=-, y=-, z=-") }
    var predictionText by remember { mutableStateOf("-") }
    var confidenceText by remember { mutableStateOf("-") }

    DisposableEffect(pipeline) {
        onDispose {
            pipeline.stop()
            classifier?.close()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    if (isRunning) return@Button

                    sampleCount = 0
                    windowCount = 0
                    latestSampleText = "x=-, y=-, z=-"
                    predictionText = "-"
                    confidenceText = "-"
                    xSeries.clear()
                    ySeries.clear()
                    zSeries.clear()

                    val readyClassifier = classifier ?: run {
                        runCatching {
                            HarClassifier(context.applicationContext)
                        }.onFailure { error ->
                            statusText = "Failed to load HAR model: ${error.message}"
                        }.getOrNull()
                    }

                    if (readyClassifier == null) {
                        isRunning = false
                        return@Button
                    }
                    classifier = readyClassifier

                    val started = pipeline.start(
                        onSample = { sample ->
                            sampleCount += 1
                            latestSampleText = String.format(
                                Locale.US,
                                "x=%.3f, y=%.3f, z=%.3f",
                                sample.x,
                                sample.y,
                                sample.z
                            )
                            appendSeriesValue(xSeries, sample.x, HAR_CHART_MAX_POINTS)
                            appendSeriesValue(ySeries, sample.y, HAR_CHART_MAX_POINTS)
                            appendSeriesValue(zSeries, sample.z, HAR_CHART_MAX_POINTS)
                        },
                        onWindowReady = { windowValues ->
                            windowCount += 1
                            if (isInferencing) return@start

                            isInferencing = true
                            coroutineScope.launch(Dispatchers.Default) {
                                val inferenceResult = runCatching {
                                    readyClassifier.predict(windowValues)
                                }
                                withContext(Dispatchers.Main) {
                                    inferenceResult
                                        .onSuccess { prediction ->
                                            predictionText = prediction.label
                                            confidenceText = String.format(
                                                Locale.US,
                                                "%.2f%%",
                                                prediction.confidence * 100f
                                            )
                                        }
                                        .onFailure { error ->
                                            statusText = "Inference failed: ${error.message}"
                                        }
                                    isInferencing = false
                                }
                            }
                        },
                        onError = { message ->
                            statusText = message
                            isRunning = false
                            isInferencing = false
                        }
                    )

                    if (started) {
                        statusText = "Capturing accelerometer data (SENSOR_DELAY_UI)"
                        isRunning = true
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("START")
            }
            Button(
                onClick = {
                    pipeline.stop()
                    isRunning = false
                    statusText = "Idle"
                    sampleCount = 0
                    windowCount = 0
                    latestSampleText = "x=-, y=-, z=-"
                    predictionText = "-"
                    confidenceText = "-"
                    isInferencing = false
                    xSeries.clear()
                    ySeries.clear()
                    zSeries.clear()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("END")
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (isRunning) "Running..." else "Idle")
                    Text(
                        text = if (isInferencing) "Inference running..." else statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        Text(
            text = "Prediction: $predictionText",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Confidence: $confidenceText",
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            text = "Samples: $sampleCount   Windows(90/45): $windowCount",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "Latest: $latestSampleText",
            style = MaterialTheme.typography.bodyMedium
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
        ) {
            HarRealtimeLineChart(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                xValues = xSeries,
                yValues = ySeries,
                zValues = zSeries
            )
        }
    }
}

@Composable
private fun HarRealtimeLineChart(
    modifier: Modifier = Modifier,
    xValues: List<Float>,
    yValues: List<Float>,
    zValues: List<Float>
) {
    val minValue = minOf(
        xValues.minOrNull() ?: 0f,
        yValues.minOrNull() ?: 0f,
        zValues.minOrNull() ?: 0f
    )
    val maxValue = maxOf(
        xValues.maxOrNull() ?: 0f,
        yValues.maxOrNull() ?: 0f,
        zValues.maxOrNull() ?: 0f
    )
    val valueRange = (maxValue - minValue).coerceAtLeast(1f)

    Canvas(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val count = xValues.size
        if (count < 2) return@Canvas

        val stepX = size.width / (count - 1)

        fun valueToY(value: Float): Float {
            val normalized = (value - minValue) / valueRange
            return size.height - (normalized * size.height)
        }

        drawLine(
            color = Color.Gray.copy(alpha = 0.35f),
            start = androidx.compose.ui.geometry.Offset(0f, size.height / 2f),
            end = androidx.compose.ui.geometry.Offset(size.width, size.height / 2f),
            strokeWidth = 1f
        )

        fun drawSeries(values: List<Float>, color: Color) {
            for (index in 1 until values.size) {
                drawLine(
                    color = color,
                    start = androidx.compose.ui.geometry.Offset(
                        x = (index - 1) * stepX,
                        y = valueToY(values[index - 1])
                    ),
                    end = androidx.compose.ui.geometry.Offset(
                        x = index * stepX,
                        y = valueToY(values[index])
                    ),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
        }

        drawSeries(xValues, Color(0xFFD32F2F))
        drawSeries(yValues, Color(0xFF388E3C))
        drawSeries(zValues, Color(0xFF1976D2))

        drawRect(
            color = Color.Gray.copy(alpha = 0.25f),
            style = Stroke(width = 1f)
        )
    }
}

private fun appendSeriesValue(
    target: MutableList<Float>,
    value: Float,
    maxSize: Int
) {
    target.add(value)
    if (target.size > maxSize) {
        target.removeAt(0)
    }
}

private const val HAR_CHART_MAX_POINTS = 180

@Composable
private fun ClassificationScreenSkeleton() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var hasCameraPermission by remember { mutableStateOf(context.hasCameraPermission()) }
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(hasCameraPermission) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val latestFrameRef = remember { AtomicReference<Bitmap?>(null) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var classifier by remember { mutableStateOf<ImageClassifier?>(null) }
    var isInferencing by remember { mutableStateOf(false) }
    var predictionText by remember { mutableStateOf("-") }
    var confidenceText by remember { mutableStateOf("-") }
    var statusText by remember { mutableStateOf("Preparing camera preview...") }

    DisposableEffect(Unit) {
        onDispose {
            classifier?.close()
            latestFrameRef.getAndSet(null)?.safeRecycle()
            capturedBitmap?.safeRecycle()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Button(
            onClick = {
                val current = latestFrameRef.get()
                if (current == null) {
                    statusText = "No frame available yet."
                    return@Button
                }

                val snapshot = current.copy(current.config ?: Bitmap.Config.ARGB_8888, false)
                capturedBitmap?.safeRecycle()
                capturedBitmap = snapshot

                val readyClassifier = classifier ?: runCatching {
                    ImageClassifier(context.applicationContext)
                }.onFailure { error ->
                    statusText = "Failed to load classification model: ${error.message}"
                }.getOrNull()

                if (readyClassifier == null) return@Button
                classifier = readyClassifier

                isInferencing = true
                statusText = "Running image classification..."

                coroutineScope.launch(Dispatchers.Default) {
                    val result = runCatching {
                        readyClassifier.predict(snapshot)
                    }
                    withContext(Dispatchers.Main) {
                        result.onSuccess { prediction ->
                            predictionText = prediction.label
                            confidenceText = String.format(
                                Locale.US,
                                "%.2f%%",
                                prediction.confidence * 100f
                            )
                            statusText = "Done"
                        }.onFailure { error ->
                            statusText = "Inference failed: ${error.message}"
                        }
                        isInferencing = false
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = hasCameraPermission && !isInferencing
        ) {
            Text(if (isInferencing) "INFERRING..." else "CAPTURE")
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            if (hasCameraPermission) {
                ClassificationCameraPreview(
                    modifier = Modifier.fillMaxSize(),
                    onFrameAvailable = { frame ->
                        latestFrameRef.getAndSet(frame)?.safeRecycle()
                    },
                    onCameraReady = {
                        if (!isInferencing) {
                            statusText = "Preview running. Tap CAPTURE."
                        }
                    },
                    onCameraError = { message ->
                        statusText = message
                    }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Camera permission is required.")
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            if (capturedBitmap != null) {
                Image(
                    bitmap = capturedBitmap!!.asImageBitmap(),
                    contentDescription = "Captured frame",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Captured image area")
                }
            }
        }

        Text(
            text = "Prediction: $predictionText",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Confidence: $confidenceText",
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun ClassificationCameraPreview(
    modifier: Modifier = Modifier,
    onFrameAvailable: (Bitmap) -> Unit,
    onCameraReady: () -> Unit,
    onCameraError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val cameraBinding = Runnable {
            val cameraProvider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: run {
                onCameraError("Unable to initialize camera provider.")
                return@Runnable
            }

            val preview = Preview.Builder()
                .build()
                .also { it.surfaceProvider = previewView.surfaceProvider }

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
                .also { analysis ->
                    analysis.setAnalyzer(
                        analysisExecutor,
                        LatestFrameAnalyzer(mainExecutor, onFrameAvailable)
                    )
                }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            runCatching {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageAnalysis
                )
                onCameraReady()
            }.onFailure { error ->
                onCameraError("Camera binding failed: ${error.message}")
            }
        }

        cameraProviderFuture.addListener(cameraBinding, mainExecutor)

        onDispose {
            runCatching { cameraProviderFuture.get().unbindAll() }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { previewView }
    )
}

private class LatestFrameAnalyzer(
    private val mainExecutor: java.util.concurrent.Executor,
    private val onFrameAvailable: (Bitmap) -> Unit
) : ImageAnalysis.Analyzer {
    private var frameCount = 0

    override fun analyze(image: ImageProxy) {
        try {
            frameCount += 1
            if (frameCount % PREVIEW_ANALYSIS_INTERVAL != 0) return

            val bitmap = imageProxyToBitmap(image)
            mainExecutor.execute {
                onFrameAvailable(bitmap)
            }
        } finally {
            image.close()
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
    val buffer = image.planes[0].buffer
    buffer.rewind()

    val bitmap = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
    bitmap.copyPixelsFromBuffer(buffer)

    val rotation = image.imageInfo.rotationDegrees.toFloat()
    if (rotation == 0f) return bitmap

    val matrix = Matrix().apply { postRotate(rotation) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
        bitmap.recycle()
    }
}

private fun Context.hasCameraPermission(): Boolean {
    return ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED
}

private fun Bitmap.safeRecycle() {
    if (!isRecycled) {
        recycle()
    }
}

private const val PREVIEW_ANALYSIS_INTERVAL = 3
