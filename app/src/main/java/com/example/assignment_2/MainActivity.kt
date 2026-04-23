package com.example.assignment_2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.assignment_2.har.HarSensorPipeline
import com.example.assignment_2.ui.theme.Assignment_2Theme
import java.util.Locale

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
    val pipeline = remember(context) { HarSensorPipeline(context.applicationContext) }

    var isRunning by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Idle") }
    var sampleCount by remember { mutableStateOf(0) }
    var windowCount by remember { mutableStateOf(0) }
    var latestSampleText by remember { mutableStateOf("x=-, y=-, z=-") }

    DisposableEffect(pipeline) {
        onDispose {
            pipeline.stop()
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
                        },
                        onWindowReady = {
                            windowCount += 1
                        },
                        onError = { message ->
                            statusText = message
                            isRunning = false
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
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        Text(
            text = "Prediction: -",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Confidence: -",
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text("Line chart area")
            }
        }
    }
}

@Composable
private fun ClassificationScreenSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Button(
            onClick = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("CAPTURE")
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text("Camera preview area")
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text("Captured image area")
            }
        }

        Text(
            text = "Prediction: -",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Confidence: -",
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
