package com.spacemishka.app.shutterlover.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.material3.MenuAnchorType
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spacemishka.app.shutterlover.ConnectionStatus
import com.spacemishka.app.shutterlover.SerialViewModel
import com.spacemishka.app.shutterlover.data.Camera
import com.spacemishka.app.shutterlover.data.CameraObject
import com.spacemishka.app.shutterlover.data.ShutterMeasurement
import com.spacemishka.app.shutterlover.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log2

sealed class Screen {
    object CameraList : Screen()
    data class CameraDetails(val camera: Camera) : Screen()
    data class MeasurementSession(val camera: Camera, val cameraObject: CameraObject) : Screen()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShutterScreen(viewModel: SerialViewModel) {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.CameraList) }
    var showAddCameraDialog by remember { mutableStateOf(false) }

    // Intercept back button
    BackHandler(enabled = currentScreen != Screen.CameraList) {
        currentScreen = when (val screen = currentScreen) {
            is Screen.CameraDetails -> Screen.CameraList
            is Screen.MeasurementSession -> Screen.CameraDetails(screen.camera)
            else -> Screen.CameraList
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (val screen = currentScreen) {
                            is Screen.CameraList -> "Shutter Lover"
                            is Screen.CameraDetails -> "${screen.camera.manufacturer} ${screen.camera.model}"
                            is Screen.MeasurementSession -> "Messung: SN ${screen.cameraObject.serialNumber}"
                        },
                        fontWeight = FontWeight.Bold,
                        color = BrightWhite
                    )
                },
                navigationIcon = {
                    if (currentScreen != Screen.CameraList) {
                        IconButton(onClick = {
                            currentScreen = when (val screen = currentScreen) {
                                is Screen.CameraDetails -> Screen.CameraList
                                is Screen.MeasurementSession -> Screen.CameraDetails(screen.camera)
                                else -> Screen.CameraList
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Zurück",
                                tint = BrightWhite
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBlack,
                    titleContentColor = BrightWhite
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(ObsidianBlack)
        ) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                },
                label = "ScreenTransition"
            ) { targetScreen ->
                when (targetScreen) {
                    is Screen.CameraList -> {
                        CameraListScreen(
                            viewModel = viewModel,
                            onCameraClick = { camera -> currentScreen = Screen.CameraDetails(camera) },
                            onAddCameraClick = { showAddCameraDialog = true }
                        )
                    }
                    is Screen.CameraDetails -> {
                        CameraDetailsScreen(
                            camera = targetScreen.camera,
                            viewModel = viewModel,
                            onSelectInstance = { cameraObject ->
                                currentScreen = Screen.MeasurementSession(targetScreen.camera, cameraObject)
                            }
                        )
                    }
                    is Screen.MeasurementSession -> {
                        MeasurementSessionScreen(
                            camera = targetScreen.camera,
                            cameraObject = targetScreen.cameraObject,
                            viewModel = viewModel
                        )
                    }
                }
            }

            if (showAddCameraDialog) {
                AddCameraDialog(
                    onDismiss = { showAddCameraDialog = false },
                    onAdd = { camera ->
                        viewModel.addCamera(camera)
                        showAddCameraDialog = false
                    }
                )
            }
        }
    }
}

@Composable
fun CameraListScreen(
    viewModel: SerialViewModel,
    onCameraClick: (Camera) -> Unit,
    onAddCameraClick: () -> Unit
) {
    val cameras by viewModel.allCamerasFlow.collectAsState(initial = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Ihre Kameras",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = BrightWhite,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (cameras.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Keine Kameras vorhanden.\nFügen Sie eine neue Kamera hinzu, um zu starten.",
                    textAlign = TextAlign.Center,
                    color = MutedSlate
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(cameras) { camera ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCameraClick(camera) },
                        colors = CardDefaults.cardColors(containerColor = CardGrey)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = camera.manufacturer,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentOrange
                                )
                                Text(
                                    text = camera.model,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SoftIvory
                                )
                            }
                            IconButton(onClick = { viewModel.deleteCamera(camera.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Löschen",
                                    tint = StatusRed.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onAddCameraClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = ObsidianBlack)
        ) {
            Text(text = "Neue Kamera hinzufügen", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun CameraDetailsScreen(
    camera: Camera,
    viewModel: SerialViewModel,
    onSelectInstance: (CameraObject) -> Unit
) {
    val cameraObjects by viewModel.getCameraObjectsFlow(camera.id).collectAsState(initial = emptyList())
    var serialNumberInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Geräte-Instanzen (Seriennummern)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = BrightWhite,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = CardGrey)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Registrieren Sie eine neue Seriennummer für diese Kamera, um individuelle Messungen zu speichern.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftIvory
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = serialNumberInput,
                        onValueChange = { serialNumberInput = it },
                        label = { Text("Seriennummer") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentOrange,
                            unfocusedBorderColor = MutedSlate,
                            focusedLabelColor = AccentOrange,
                            unfocusedLabelColor = MutedSlate,
                            focusedTextColor = BrightWhite,
                            unfocusedTextColor = SoftIvory
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (serialNumberInput.isNotBlank()) {
                                viewModel.addCameraObject(serialNumberInput.trim(), camera.id)
                                serialNumberInput = ""
                            }
                        },
                        enabled = serialNumberInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentOrange,
                            contentColor = ObsidianBlack,
                            disabledContainerColor = MutedSlate.copy(alpha = 0.3f),
                            disabledContentColor = MutedSlate
                        )
                    ) {
                        Text("Hinzufügen", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (cameraObjects.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Keine Seriennummern für dieses Modell vorhanden.",
                    color = MutedSlate
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(cameraObjects) { obj ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectInstance(obj) },
                        colors = CardDefaults.cardColors(containerColor = CardGrey)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "S/N: ${obj.serialNumber}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = SoftIvory,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.deleteCameraObject(obj.serialNumber) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Löschen",
                                    tint = StatusRed.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementSessionScreen(
    camera: Camera,
    cameraObject: CameraObject,
    viewModel: SerialViewModel
) {
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val serialLogs by viewModel.serialLogs.collectAsState()
    val lastMeasurement by viewModel.lastMeasurement.collectAsState()
    val measurements by viewModel.getMeasurementsFlow(cameraObject.serialNumber).collectAsState(initial = emptyList())
    val targetSpeedDenominator by viewModel.targetShutterSpeedDenominator.collectAsState()

    var showLogs by remember { mutableStateOf(false) }

    // Shutter Flash Animation variables
    val flashAlpha = remember { Animatable(0f) }

    // Active serial lifecycle cleanup
    DisposableEffect(cameraObject.serialNumber) {
        viewModel.activeCameraObjectSerial = cameraObject.serialNumber
        onDispose {
            viewModel.activeCameraObjectSerial = null
        }
    }

    // Trigger flash animation on new measurement
    LaunchedEffect(lastMeasurement) {
        if (lastMeasurement != null) {
            flashAlpha.snapTo(0.9f)
            flashAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 250)
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Device info Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CardGrey)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${camera.manufacturer} ${camera.model}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AccentOrange
                    )
                    Text(
                        text = "Seriennummer: ${cameraObject.serialNumber}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftIvory
                    )
                }

                // Connection Status indicator
                val (color, text) = when (connectionStatus) {
                    ConnectionStatus.DISCONNECTED -> MutedSlate to "Offline"
                    ConnectionStatus.CONNECTING -> StatusYellow to "Verbinden..."
                    ConnectionStatus.CONNECTED -> StatusGreen to "Verbunden"
                    ConnectionStatus.ERROR -> StatusRed to "Fehler"
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(color.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Connection Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (connectionStatus != ConnectionStatus.CONNECTED) {
                Button(
                    onClick = { viewModel.connectSerial() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = ObsidianBlack)
                ) {
                    Text("USB Verbinden", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = { viewModel.disconnectSerial() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed, contentColor = BrightWhite)
                ) {
                    Text("USB Trennen", fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = { viewModel.simulateMeasurement() },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = CardGrey, contentColor = AccentOrange)
            ) {
                Text("Test-Messung", fontWeight = FontWeight.Bold)
            }
        }

        // Target Speed Selection
        Text(
            text = "Ziel-Belichtungszeit (Nominal)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = BrightWhite
        )

        val targetSpeeds = listOf(1000, 500, 250, 125, 60, 30, 15, 8, 4, 2, 1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        readOnly = true,
                        value = if (targetSpeedDenominator != null) "1/${targetSpeedDenominator}s" else "Kein Ziel gewählt",
                        onValueChange = {},
                        label = { Text("Belichtungszeit") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = BrightWhite,
                            unfocusedTextColor = SoftIvory,
                            focusedBorderColor = AccentOrange,
                            unfocusedBorderColor = MutedSlate
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Kein Ziel gewählt") },
                            onClick = {
                                viewModel.setTargetShutterSpeedDenominator(null)
                                expanded = false
                            }
                        )
                        targetSpeeds.forEach { speed ->
                            DropdownMenuItem(
                                text = { Text("1/${speed}s") },
                                onClick = {
                                    viewModel.setTargetShutterSpeedDenominator(speed)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Real-Time Shutter speed Visualizer Dashboard (WOW Factor)
        Text(
            text = "Aktuelle Shutter-Analyse",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = BrightWhite
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CardGrey)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                lastMeasurement?.let { measurement ->
                    val leftSpeed = measurement.bottomLeftClose - measurement.bottomLeftOpen
                    val centerSpeed = measurement.centerClose - measurement.centerOpen
                    val rightSpeed = measurement.topRightClose - measurement.topRightOpen

                    // Film gate mockup (3:2 Aspect Ratio) with animated white flash overlay
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.5f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF070708))
                            .border(1.5.dp, Color(0xFF2C2C35), RoundedCornerShape(8.dp))
                            .padding(16.dp)
                    ) {
                        // Horizontal sensor line represent the sensor layout
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.5.dp)
                                .background(Color(0xFF1E1E24))
                                .align(Alignment.Center)
                        )

                        // 3 Sensors overlays
                        SensorCircle(
                            label = "Links",
                            speedUs = leftSpeed,
                            targetDenominator = targetSpeedDenominator,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )

                        SensorCircle(
                            label = "Mitte",
                            speedUs = centerSpeed,
                            targetDenominator = targetSpeedDenominator,
                            modifier = Modifier.align(Alignment.Center)
                        )

                        SensorCircle(
                            label = "Rechts",
                            speedUs = rightSpeed,
                            targetDenominator = targetSpeedDenominator,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )

                        // Visual flash effect Box overlay
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = flashAlpha.value))
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Dynamic breakdown statistics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Curtain Travel Speed calculation
                        val travelOpen = Math.abs(measurement.topRightOpen - measurement.bottomLeftOpen)
                        val travelClose = Math.abs(measurement.topRightClose - measurement.bottomLeftClose)

                        Column(horizontalAlignment = Alignment.Start) {
                            Text("Vorhang-Laufzeiten:", color = MutedSlate, fontSize = 11.sp)
                            Text("Öffnen: ${formatUsToMillis(travelOpen)}", color = SoftIvory, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Schließen: ${formatUsToMillis(travelClose)}", color = SoftIvory, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        // Exposure uniformity / deviation
                        val speedsUs = listOf(leftSpeed, centerSpeed, rightSpeed)
                        val minSpeed = speedsUs.minOrNull() ?: 1
                        val maxSpeed = speedsUs.maxOrNull() ?: 1
                        val deviationPercent = if (minSpeed > 0) ((maxSpeed - minSpeed).toFloat() / minSpeed * 100).toInt() else 0

                        Column(horizontalAlignment = Alignment.End) {
                            Text("Abweichung L/R:", color = MutedSlate, fontSize = 11.sp)
                            Text(
                                text = "$deviationPercent%",
                                color = if (deviationPercent < 15) StatusGreen else if (deviationPercent < 30) StatusYellow else StatusRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text("Gleichmäßigkeit", color = MutedSlate, fontSize = 9.sp)
                        }
                    }
                } ?: run {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Bereit für Shutter-Auslösung...\n(Auslösen oder auf Test-Messung klicken)",
                            textAlign = TextAlign.Center,
                            color = MutedSlate
                        )
                    }
                }
            }
        }

        // Stats Card Dashboard
        if (measurements.isNotEmpty()) {
            Text(
                text = "Messreihen-Statistiken (Mitte)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = BrightWhite
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardGrey)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val centerSpeeds = measurements.map { it.centerClose - it.centerOpen }
                    val avgSpeed = centerSpeeds.average()
                    val minSpeed = centerSpeeds.minOrNull() ?: 0
                    val maxSpeed = centerSpeeds.maxOrNull() ?: 0

                    // Calculate Standard Deviation
                    val stdDevUs = if (centerSpeeds.size > 1) {
                        val variance = centerSpeeds.map { (it - avgSpeed) * (it - avgSpeed) }.sum() / centerSpeeds.size
                        Math.sqrt(variance)
                    } else 0.0

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Messungen gesamt", color = MutedSlate, fontSize = 11.sp)
                            Text("${measurements.size}", color = SoftIvory, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Mittelwert", color = MutedSlate, fontSize = 11.sp)
                            Text(formatUsToSpeed(avgSpeed.toInt()) + " (${formatUsToMillis(avgSpeed.toInt())})", color = SoftIvory, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Spanne (Min / Max)", color = MutedSlate, fontSize = 11.sp)
                            Text("${formatUsToSpeed(minSpeed)} / ${formatUsToSpeed(maxSpeed)}", color = SoftIvory, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Konsistenz (Std.-Abw.)", color = MutedSlate, fontSize = 11.sp)
                            Text(
                                String.format(Locale.US, "%.2f ms", stdDevUs / 1000.0),
                                color = if (stdDevUs < 600) StatusGreen else if (stdDevUs < 1500) StatusYellow else StatusRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // Clipboard Copy & Reset Buttons
        if (measurements.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val context = LocalContext.current
                Button(
                    onClick = {
                        val csv = exportToCsv(measurements)
                        val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("ShutterLover Measurements", csv)
                        clipboardManager.setPrimaryClip(clip)
                        Toast.makeText(context, "CSV in Zwischenablage kopiert", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = ObsidianBlack)
                ) {
                    Text("CSV kopieren", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        viewModel.clearMeasurementsForActiveObject()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed.copy(alpha = 0.2f), contentColor = StatusRed)
                ) {
                    Text("Daten löschen", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Historical measurements list
        Text(
            text = "Historische Messwerte",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = BrightWhite
        )

        if (measurements.isEmpty()) {
            Text(
                text = "Noch keine Messungen gespeichert.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                measurements.take(15).forEach { item ->
                    MeasurementHistoryItem(
                        item,
                        targetDenominator = targetSpeedDenominator,
                        onDelete = { viewModel.deleteShutterMeasurement(item.id) }
                    )
                }
            }
        }

        // Debug Console toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showLogs = !showLogs }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (showLogs) "▼ Terminal-Protokoll ausblenden" else "▶ Terminal-Protokoll einblenden",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = AccentOrange
            )
        }

        AnimatedVisibility(visible = showLogs) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF08080C))
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Terminal", color = StatusGreen, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Text(
                        text = "Leeren",
                        color = MutedSlate,
                        modifier = Modifier.clickable { viewModel.clearLogs() },
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Column {
                        serialLogs.forEach { log ->
                            Text(
                                text = log,
                                color = if (log.contains("RX:")) Color(0xFF3498DB) else if (log.contains("error") || log.contains("failed")) StatusRed else StatusGreen,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SensorCircle(
    label: String,
    speedUs: Int,
    targetDenominator: Int?,
    modifier: Modifier = Modifier
) {
    var devText = ""
    var devColor = Color.White
    var evText = ""

    if (targetDenominator != null && speedUs > 0) {
        val targetUs = 1_000_000.0 / targetDenominator
        val devPercent = ((speedUs - targetUs) / targetUs * 100).toInt()
        val evError = log2(speedUs / targetUs)

        devText = if (devPercent >= 0) "+$devPercent%" else "$devPercent%"
        evText = String.format(Locale.US, "%+.2f EV", evError)

        val absEv = Math.abs(evError)
        devColor = when {
            absEv < 0.25 -> StatusGreen
            absEv < 0.5 -> StatusYellow
            else -> StatusRed
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(Color(0xFF131317))
                .border(1.5.dp, if (targetDenominator != null && speedUs > 0) devColor else AccentOrange, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatUsToSpeed(speedUs),
                    color = BrightWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = formatUsToMillis(speedUs),
                    color = MutedSlate,
                    fontSize = 9.sp
                )
                if (evText.isNotEmpty()) {
                    Text(
                        text = evText,
                        color = devColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, color = SoftIvory, fontSize = 11.sp)
        if (devText.isNotEmpty()) {
            Text(text = devText, color = devColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun MeasurementHistoryItem(
    measurement: ShutterMeasurement,
    targetDenominator: Int?,
    onDelete: () -> Unit
) {
    val df = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault())
    val dateString = df.format(Date(measurement.timestamp))

    val left = measurement.bottomLeftClose - measurement.bottomLeftOpen
    val center = measurement.centerClose - measurement.centerOpen
    val right = measurement.topRightClose - measurement.topRightOpen

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardGrey)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = dateString, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "L: ${formatUsToSpeed(left)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = getHistoryItemColor(left, targetDenominator)
                    )
                    Text(
                        text = "M: ${formatUsToSpeed(center)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = getHistoryItemColor(center, targetDenominator)
                    )
                    Text(
                        text = "R: ${formatUsToSpeed(right)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = getHistoryItemColor(right, targetDenominator)
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Löschen",
                    tint = StatusRed.copy(alpha = 0.6f)
                )
            }
        }
    }
}

private fun getHistoryItemColor(speedUs: Int, targetDenominator: Int?): Color {
    if (targetDenominator == null || speedUs <= 0) return SoftIvory
    val targetUs = 1_000_000.0 / targetDenominator
    val evError = log2(speedUs / targetUs)
    val absEv = Math.abs(evError)
    return when {
        absEv < 0.25 -> StatusGreen
        absEv < 0.5 -> StatusYellow
        else -> StatusRed
    }
}

private fun exportToCsv(measurements: List<ShutterMeasurement>): String {
    val sb = java.lang.StringBuilder()
    sb.append("Timestamp,Speed Left (us),Speed Center (us),Speed Right (us),Travel Open (us),Travel Close (us)\n")
    val df = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    measurements.forEach { m ->
        val dateString = df.format(Date(m.timestamp))
        val left = m.bottomLeftClose - m.bottomLeftOpen
        val center = m.centerClose - m.centerOpen
        val right = m.topRightClose - m.topRightOpen
        val travelOpen = Math.abs(m.topRightOpen - m.bottomLeftOpen)
        val travelClose = Math.abs(m.topRightClose - m.bottomLeftClose)
        sb.append("$dateString,$left,$center,$right,$travelOpen,$travelClose\n")
    }
    return sb.toString()
}

private fun formatUsToSpeed(us: Int): String {
    if (us <= 0) return "N/A"
    val seconds = us / 1_000_000.0
    val denominator = 1.0 / seconds
    return if (denominator >= 1.0) {
        val rounded = Math.round(denominator)
        "1/$rounded"
    } else {
        String.format(Locale.US, "%.2fs", seconds)
    }
}

private fun formatUsToMillis(us: Int): String {
    if (us <= 0) return "N/A"
    return String.format(Locale.US, "%.2f ms", us / 1000.0)
}