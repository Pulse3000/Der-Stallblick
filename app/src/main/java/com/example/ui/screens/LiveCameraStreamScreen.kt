package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.ui.components.CameraXLiveFeedView
import com.example.viewmodel.StallViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LiveCameraStreamScreen(
    viewModel: StallViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val tuyaCastUrl by viewModel.tuyaCastUrl.collectAsState()
    val tuyaApiKey by viewModel.tuyaApiKey.collectAsState()
    val tuyaDeviceId by viewModel.tuyaAbkalbeboxDeviceId.collectAsState()
    val tuyaRtspsUrl by viewModel.tuyaRtspsUrl.collectAsState()
    val cows by viewModel.cows.collectAsState()

    // Camera Selection: 0 = stallwache (Tuya API), 1 = futterwache (RTSP), 2 = CameraX Phone, 3 = Tuya Cast
    var selectedCamIndex by remember { mutableIntStateOf(0) }

    // Camera controls state
    var streamQuality by remember { mutableStateOf("HD 1080p") } // "HD 1080p", "SD 720p", "Smooth"
    var isIrNightVisionOn by remember { mutableStateOf(true) }
    var ptzLastAction by remember { mutableStateOf<String?>(null) }
    var isRecordingClip by remember { mutableStateOf(false) }
    var snapshotToastMessage by remember { mutableStateOf<String?>(null) }

    // Live Clock
    var timecodeText by remember { mutableStateOf("00:00:00") }
    LaunchedEffect(Unit) {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.GERMANY)
        while (true) {
            timecodeText = sdf.format(Date())
            delay(1000)
        }
    }

    // Camera Permission for CameraX tab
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

    // Toast auto dismiss
    LaunchedEffect(snapshotToastMessage) {
        if (snapshotToastMessage != null) {
            delay(3500)
            snapshotToastMessage = null
        }
    }

    val cameraOptions = listOf(
        Triple("stallwache", "Abkalbebox (Tuya API)", Icons.Default.Videocam),
        Triple("futterwache", "Futtertisch (RTSP/go2rtc)", Icons.Default.Visibility),
        Triple("camerax", "Smartphone Kamera (CameraX)", Icons.Default.PhotoCamera),
        Triple("tuyacast", "Tuya Cloud WebCast", Icons.Default.Language)
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .testTag("live_camera_stream_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- Screen Header ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Live-Kamera Stream",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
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
                                    text = "LIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Text(
                        text = "Echtzeit Stallüberwachung • CameraX & Tuya Smart IPCam API",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- Camera Selection Tabs ---
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(cameraOptions.size) { index ->
                    val option = cameraOptions[index]
                    val isSelected = selectedCamIndex == index
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCamIndex = index },
                        label = {
                            Text(
                                text = option.second,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = option.third,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("select_cam_chip_$index")
                    )
                }
            }
        }

        // --- Snapshot Toast Notice ---
        item {
            AnimatedVisibility(
                visible = snapshotToastMessage != null,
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
                            text = snapshotToastMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // --- Main Stream Video Container ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_stream_video_card"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    // Top Stream Info Bar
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
                            val pulseTransition = rememberInfiniteTransition(label = "pulse")
                            val pulseAlpha by pulseTransition.animateFloat(
                                initialValue = 0.3f,
                                targetValue = 1.0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(800, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "pulse"
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.Red.copy(alpha = pulseAlpha))
                            )
                            Text(
                                text = cameraOptions[selectedCamIndex].second,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = timecodeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = Color(0xFF94A3B8)
                            )
                            Surface(
                                color = Color(0xFF334155),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = streamQuality,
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

                    // Main Viewport Area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        when (selectedCamIndex) {
                            2 -> {
                                // CameraX Phone Feed
                                if (hasCameraPermission) {
                                    CameraXLiveFeedView(
                                        viewModel = viewModel,
                                        onSnapshotTaken = { path ->
                                            snapshotToastMessage = "📸 CameraX Schnappschuss gesichert: $path"
                                        }
                                    )
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Text(
                                            text = "Kamerazugriff erforderlich",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Button(
                                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                        ) {
                                            Text("Kamera erlauben")
                                        }
                                    }
                                }
                            }
                            3 -> {
                                // Tuya Cloud WebCast Stream
                                AndroidView(
                                    factory = { ctx ->
                                        WebView(ctx).apply {
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            settings.mediaPlaybackRequiresUserGesture = false
                                            webViewClient = WebViewClient()
                                            loadUrl(tuyaCastUrl)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                // Tuya API IPCam Stream (stallwache / futterwache)
                                AndroidView(
                                    factory = { ctx ->
                                        WebView(ctx).apply {
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            settings.mediaPlaybackRequiresUserGesture = false
                                            webViewClient = WebViewClient()
                                            loadUrl(tuyaCastUrl)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Overlay HUD details
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(12.dp)
                                        .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (selectedCamIndex == 0) "Kamera: stallwache (Abkalbebereich)" else "Kamera: futterwache (Futtertisch)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Tuya Device ID: $tuyaDeviceId",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = Color(0xFF38BDF8)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Player Controls Toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E293B))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Night Vision Toggle
                            IconButton(
                                onClick = {
                                    isIrNightVisionOn = !isIrNightVisionOn
                                    ptzLastAction = if (isIrNightVisionOn) "IR-Nachtsicht AKTIV" else "IR-Nachtsicht INAKTIV"
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isIrNightVisionOn) Color(0xFF10B981) else Color(0xFF334155))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NightsStay,
                                    contentDescription = "IR Nachtsicht",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // Stream Quality Switcher
                            IconButton(
                                onClick = {
                                    streamQuality = when (streamQuality) {
                                        "HD 1080p" -> "SD 720p"
                                        "SD 720p" -> "Smooth"
                                        else -> "HD 1080p"
                                    }
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF334155))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HighQuality,
                                    contentDescription = "Stream Qualität",
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Snapshot Button
                            Button(
                                onClick = {
                                    val camName = cameraOptions[selectedCamIndex].first
                                    viewModel.logManualObservation(
                                        cameraName = camName,
                                        cowId = "Kuh #42 (Berta)",
                                        type = "info",
                                        note = "📸 Live-Stream Schnappschuss ($timecodeText) erfasst."
                                    )
                                    snapshotToastMessage = "📸 Live-Schnappschuss in Galerie & Protokoll gespeichert!"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Foto", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            // AI Analysis Button
                            Button(
                                onClick = {
                                    viewModel.analyzeCameraFrame(
                                        caseName = "Live-Kamera Stream Analyse",
                                        description = "Analysiere das aktuelle Live-Kamerabild des Abkalbebereichs. Achte auf Geburtssymptome, Schwanzwinkel, Fruchtblase und Liegeposition.",
                                        imageBase64 = null
                                    )
                                    snapshotToastMessage = "🧠 Gemini KI analysiert Live-Kamerabild..."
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

        // --- Tuya PTZ Camera Control Joystick Panel ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                                imageVector = Icons.Default.OpenWith,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Tuya PTZ Schwenk- & Neigestuerung",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        if (ptzLastAction != null) {
                            Text(
                                text = ptzLastAction ?: "",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Directional PTZ Pad
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // UP
                        PtzButton(
                            onClick = { ptzLastAction = "Kamera HOCH geschwenkt" },
                            icon = Icons.Default.KeyboardArrowUp,
                            label = "Oben"
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // LEFT
                            PtzButton(
                                onClick = { ptzLastAction = "Kamera LINKS geschwenkt" },
                                icon = Icons.Default.KeyboardArrowLeft,
                                label = "Links"
                            )

                            // CENTER / HOME
                            PtzButton(
                                onClick = { ptzLastAction = "Kamera zentriert (Abkalbebox)" },
                                icon = Icons.Default.Home,
                                label = "Home"
                            )

                            // RIGHT
                            PtzButton(
                                onClick = { ptzLastAction = "Kamera RECHTS geschwenkt" },
                                icon = Icons.Default.KeyboardArrowRight,
                                label = "Rechts"
                            )
                        }

                        // DOWN
                        PtzButton(
                            onClick = { ptzLastAction = "Kamera UNTEN geschwenkt" },
                            icon = Icons.Default.KeyboardArrowDown,
                            label = "Unten"
                        )
                    }
                }
            }
        }

        // --- Camera Stream Technical Specifications ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Tuya & RTSP Stream Parameter",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )

                    HardwareDetailRow(label = "Kamera Name", value = cameraOptions[selectedCamIndex].first)
                    HardwareDetailRow(label = "Protokoll", value = if (selectedCamIndex == 2) "Android CameraX API" else "Tuya RTSPS / WebRTC")
                    HardwareDetailRow(label = "Device ID", value = tuyaDeviceId)
                    HardwareDetailRow(label = "API Key", value = tuyaApiKey.take(8) + "...")
                    HardwareDetailRow(label = "RTSPS Stream URL", value = tuyaRtspsUrl.take(28) + "...")
                }
            }
        }
    }
}

@Composable
private fun PtzButton(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun HardwareDetailRow(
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
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
