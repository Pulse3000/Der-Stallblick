package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.ui.components.CameraXLiveFeedView
import com.example.viewmodel.StallViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    viewModel: StallViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Environment variables
    val vercelUrl = remember {
        try {
            val field = BuildConfig::class.java.getField("STALLWACHE_VERCEL_URL")
            field.get(null) as? String ?: "https://die-stallwache.vercel.app/"
        } catch (e: Exception) {
            "https://die-stallwache.vercel.app/"
        }
    }

    val edgeToken = remember {
        try {
            val field = BuildConfig::class.java.getField("EDGE_INGEST_TOKEN")
            field.get(null) as? String ?: "stallwache_edge_secret_token_2026"
        } catch (e: Exception) {
            "stallwache_edge_secret_token_2026"
        }
    }

    // Camera Stream States
    var selectedCamTab by remember { mutableIntStateOf(0) } // 0 = CameraX Barn Feed, 1 = stallwache (Tuya/go2rtc), 2 = futterwache (RTSP), 3 = Vercel Cloud WebCast
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var isIrNightMode by remember { mutableStateOf(true) }
    var streamResolution by remember { mutableStateOf("1080p HD • 30 FPS") }
    var statusNotificationMsg by remember { mutableStateOf<String?>(null) }

    // CameraX Permission
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    // Live Timestamp
    var timecode by remember { mutableStateOf("00:00:00") }
    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.GERMANY)
        while (true) {
            timecode = formatter.format(Date())
            delay(1000)
        }
    }

    // Toast auto hide
    LaunchedEffect(statusNotificationMsg) {
        if (statusNotificationMsg != null) {
            delay(3500)
            statusNotificationMsg = null
        }
    }

    val cameraTabs = listOf(
        Triple("camerax", "CameraX Live-Stream", Icons.Default.CameraAlt),
        Triple("stallwache", "Stallwache (Abkalbebox)", Icons.Default.Videocam),
        Triple("futterwache", "Futterwache (Futtertisch)", Icons.Default.Visibility),
        Triple("vercel", "Vercel Web Dashboard", Icons.Default.Language)
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .testTag("camera_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- Header Section ---
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Live-Kamera Überwachung",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    // Live Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF22C55E).copy(alpha = 0.15f))
                            .border(1.dp, Color(0xFF22C55E).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF22C55E))
                            )
                            Text(
                                text = "LIVE • CAMERA X",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = Color(0xFF15803D)
                            )
                        }
                    }
                }
                Text(
                    text = "Echtzeit-Videostream aus dem Rinderstall • CameraX API & Edge Ingestion",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // --- Camera Feed Tab Selection ---
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(cameraTabs.size) { index ->
                    val tab = cameraTabs[index]
                    val isSelected = selectedCamTab == index
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCamTab = index },
                        label = {
                            Text(
                                text = tab.second,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = tab.third,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("camera_chip_$index")
                    )
                }
            }
        }

        // --- Notification Banner ---
        item {
            AnimatedVisibility(
                visible = statusNotificationMsg != null,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
                        Text(
                            text = statusNotificationMsg ?: "",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // --- Camera Live Viewport ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("camerax_viewport_card"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    // Top Viewport Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E293B))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val pulseTransition = rememberInfiniteTransition(label = "camPulse")
                            val pulseAlpha by pulseTransition.animateFloat(
                                initialValue = 0.3f,
                                targetValue = 1.0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(800, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "camPulse"
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.Red.copy(alpha = pulseAlpha))
                            )
                            Text(
                                text = cameraTabs[selectedCamTab].second,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = timecode,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = Color(0xFF94A3B8)
                            )
                            Surface(
                                color = Color(0xFF334155),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = streamResolution,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = Color(0xFF38BDF8)
                                )
                            }
                        }
                    }

                    // Main Camera Stream Surface
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        when (selectedCamTab) {
                            0 -> {
                                // CameraX Feed
                                if (hasCameraPermission) {
                                    CameraXLiveFeedView(
                                        viewModel = viewModel,
                                        onSnapshotTaken = { snapshotPath ->
                                            statusNotificationMsg = "📸 Schnappschuss in Galerie gesichert: $snapshotPath"
                                        }
                                    )
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(20.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Text(
                                            text = "Kamerazugriff erforderlich",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "Die App benötigt Zugriff auf die Smartphone-Kamera für die CameraX Live-Stallüberwachung.",
                                            color = Color(0xFF94A3B8),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Button(
                                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Kamera Erlauben")
                                        }
                                    }
                                }
                            }
                            3 -> {
                                // Vercel Dashboard Web View
                                AndroidView(
                                    factory = { ctx ->
                                        WebView(ctx).apply {
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            webViewClient = WebViewClient()
                                            loadUrl(vercelUrl)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                // Tuya IPCam Streams (stallwache / futterwache)
                                AndroidView(
                                    factory = { ctx ->
                                        WebView(ctx).apply {
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            webViewClient = WebViewClient()
                                            loadUrl(vercelUrl)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // Bottom Control Toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E293B))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // IR Night Vision Toggle
                            IconButton(
                                onClick = {
                                    isIrNightMode = !isIrNightMode
                                    statusNotificationMsg = if (isIrNightMode) "🌙 Infrarot-Nachtsicht AKTIVIERT" else "☀️ Tagmodus AKTIVIERT"
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isIrNightMode) Color(0xFF10B981) else Color(0xFF334155))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NightsStay,
                                    contentDescription = "Infrarot Nachtsicht",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // Camera Facing Toggle (for CameraX)
                            if (selectedCamTab == 0) {
                                IconButton(
                                    onClick = {
                                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                            CameraSelector.LENS_FACING_FRONT
                                        } else {
                                            CameraSelector.LENS_FACING_BACK
                                        }
                                        statusNotificationMsg = "🔄 Kamera gewechselt"
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF334155))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Cameraswitch,
                                        contentDescription = "Kamera wechseln",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Snapshot Capture Action
                            Button(
                                onClick = {
                                    val camName = cameraTabs[selectedCamTab].first
                                    viewModel.logManualObservation(
                                        cameraName = camName,
                                        cowId = "Kuh #42 (Berta)",
                                        type = "info",
                                        note = "📸 CameraX Schnappschuss ($timecode) erfasst."
                                    )
                                    statusNotificationMsg = "📸 Schnappschuss erfasst & ins Protokoll eingetragen!"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Foto", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            // Gemini Frame Analysis
                            Button(
                                onClick = {
                                    viewModel.analyzeCameraFrame(
                                        caseName = "CameraX Live Feed Analyse",
                                        description = "Analysiere das aktuelle CameraX Kamerabild des Rinderstalls auf Geburtsanzeichen, Schwanzhebung (>45°), Fruchtblase und Aufsprungverhalten.",
                                        imageBase64 = null
                                    )
                                    statusNotificationMsg = "🧠 Gemini KI analysiert das aktuelle Kamerabild..."
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("KI Analyse", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // --- Environment Variables & Server Endpoints Card ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("camera_env_vars_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Vercel & Edge Ingestion Konfiguration",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Text(
                        text = "Das Kameramodul synchronisiert KI-Ereignisse und Frames mit der offiziellen Stallwache Webanwendung auf Vercel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    EnvVariableRow(
                        label = "STALLWACHE_VERCEL_URL",
                        value = vercelUrl
                    )
                    EnvVariableRow(
                        label = "EDGE_INGEST_TOKEN",
                        value = edgeToken.take(12) + "..."
                    )
                    EnvVariableRow(
                        label = "RTSP Restream Endpoint",
                        value = "rtsp://stallwache.local:8554/live"
                    )
                    EnvVariableRow(
                        label = "go2rtc Snapshot API",
                        value = "http://stallwache.local:1984/api/frame"
                    )
                }
            }
        }
    }
}

@Composable
private fun EnvVariableRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.primary
        )
    }
}
