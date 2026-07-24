package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LiquidSensorConfig
import com.example.viewmodel.StallViewModel
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiquidSensorScreen(
    viewModel: StallViewModel,
    modifier: Modifier = Modifier
) {
    val config by viewModel.liquidConfig.collectAsState()
    val levelPercent by viewModel.liquidLevelPercent.collectAsState()
    val volumeLiters by viewModel.liquidVolumeLiters.collectAsState()
    val tempCelsius by viewModel.liquidTempCelsius.collectAsState()
    val batteryPercent by viewModel.liquidBatteryPercent.collectAsState()
    val signalDbm by viewModel.liquidSignalDbm.collectAsState()
    val status by viewModel.liquidStatus.collectAsState()
    val lastSync by viewModel.liquidLastSync.collectAsState()
    val isRefreshing by viewModel.liquidRefreshing.collectAsState()
    val telemetryHistory by viewModel.liquidTelemetryHistory.collectAsState()

    var showEditConfigDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .testTag("liquid_sensor_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- Header Section ---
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
                            text = "Flüssigkeitssensor",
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
                            Text(
                                text = "Tuya IoT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Text(
                        text = "${config.tankName} • ${config.location}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { viewModel.refreshLiquidSensorData() },
                        enabled = !isRefreshing,
                        modifier = Modifier.testTag("refresh_liquid_btn")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Aktualisieren",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = { showEditConfigDialog = true },
                        modifier = Modifier.testTag("edit_liquid_config_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Sensor bearbeiten",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // --- Connection Status Banner ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF0F172A)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse_dot")
                        val dotAlpha by infiniteTransition.animateFloat(
                            initialValue = 0.3f,
                            targetValue = 1.0f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(800, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "dotAlpha"
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E).copy(alpha = dotAlpha))
                        )
                        Column {
                            Text(
                                text = "ONLINE • IP: ${config.ipAddress}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "Letzte Synchronisation: $lastSync",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1E293B))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "MAC: ${config.macAddress}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }
        }

        // --- Main Hero Gauge & Tank Visualizer ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Pegelstand Visualisierung",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Kapazität: ${config.maxCapacityLiters} Liter • Höhe: ${config.maxHeightCm.toInt()} cm",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val alertColor = when {
                            levelPercent >= config.highAlertPercent -> Color(0xFFEF4444)
                            levelPercent <= config.lowAlertPercent -> Color(0xFFF59E0B)
                            else -> Color(0xFF10B981)
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(alertColor.copy(alpha = 0.15f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = when {
                                    levelPercent >= config.highAlertPercent -> "WARNUNG: HOCH"
                                    levelPercent <= config.lowAlertPercent -> "WARNUNG: NIEDRIG"
                                    else -> "PEGEL NORMAL"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = alertColor
                            )
                        }
                    }

                    // --- Wave Animated Tank Canvas ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0F172A))
                            .padding(12.dp)
                    ) {
                        val waveAnim = rememberInfiniteTransition(label = "wave")
                        val waveOffset by waveAnim.animateFloat(
                            initialValue = 0f,
                            targetValue = 2f * Math.PI.toFloat(),
                            animationSpec = infiniteRepeatable(
                                animation = tween(2500, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "waveOffset"
                        )

                        val animatedLevel by animateFloatAsState(
                            targetValue = levelPercent / 100f,
                            animationSpec = spring(stiffness = Spring.StiffnessLow),
                            label = "animatedLevel"
                        )

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height

                            // Draw tank grid background
                            val gridLines = 4
                            for (i in 1 until gridLines) {
                                val y = h * (i.toFloat() / gridLines)
                                drawLine(
                                    color = Color(0xFF334155),
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = 1f
                                )
                            }

                            // Calculate fluid top Y
                            val fluidTopY = h * (1f - animatedLevel)

                            // Fluid gradient
                            val fluidBrush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF38BDF8),
                                    Color(0xFF0284C7),
                                    Color(0xFF0369A1)
                                ),
                                startY = fluidTopY,
                                endY = h
                            )

                            // Path for fluid with wave top
                            val fluidPath = Path().apply {
                                moveTo(0f, h)
                                lineTo(0f, fluidTopY)
                                var x = 0f
                                val step = 10f
                                val amplitude = 8f
                                while (x <= w) {
                                    val waveY = fluidTopY + sin((x / w * 4 * Math.PI) + waveOffset).toFloat() * amplitude
                                    lineTo(x, waveY)
                                    x += step
                                }
                                lineTo(w, h)
                                close()
                            }

                            drawPath(
                                path = fluidPath,
                                brush = fluidBrush
                            )

                            // Draw High Alert Threshold Line (85%)
                            val highLineY = h * (1f - (config.highAlertPercent / 100f))
                            drawLine(
                                color = Color(0xFFEF4444),
                                start = Offset(0f, highLineY),
                                end = Offset(w, highLineY),
                                strokeWidth = 2f
                            )

                            // Draw Low Alert Threshold Line (15%)
                            val lowLineY = h * (1f - (config.lowAlertPercent / 100f))
                            drawLine(
                                color = Color(0xFFF59E0B),
                                start = Offset(0f, lowLineY),
                                end = Offset(w, lowLineY),
                                strokeWidth = 2f
                            )
                        }

                        // Overlay Text on Tank
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .background(Color(0xFF0F172A).copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "%.1f %%".format(levelPercent),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "$volumeLiters / ${config.maxCapacityLiters} L",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF38BDF8)
                            )
                            Text(
                                text = "Höhe: ${(config.maxHeightCm * (levelPercent / 100f)).toInt()} / ${config.maxHeightCm.toInt()} cm",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }
        }

        // --- 4 Metrics Grid ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Metric 1: Temperature
                MetricCard(
                    modifier = Modifier.weight(1f),
                    title = "Temperatur",
                    value = "%.1f °C".format(tempCelsius),
                    subtitle = "Flüssigkeit",
                    icon = Icons.Default.Thermostat,
                    accentColor = Color(0xFFF97316)
                )

                // Metric 2: Volume
                MetricCard(
                    modifier = Modifier.weight(1f),
                    title = "Volumen",
                    value = "$volumeLiters L",
                    subtitle = "von ${config.maxCapacityLiters} L",
                    icon = Icons.Default.Water,
                    accentColor = Color(0xFF0284C7)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Metric 3: Battery
                MetricCard(
                    modifier = Modifier.weight(1f),
                    title = "Batterie",
                    value = "$batteryPercent %",
                    subtitle = "Tuya Low-Power",
                    icon = Icons.Default.BatteryChargingFull,
                    accentColor = Color(0xFF10B981)
                )

                // Metric 4: WiFi Signal
                MetricCard(
                    modifier = Modifier.weight(1f),
                    title = "Signal (WiFi)",
                    value = "$signalDbm dBm",
                    subtitle = "Sehr Gut",
                    icon = Icons.Default.Wifi,
                    accentColor = Color(0xFF8B5CF6)
                )
            }
        }

        // --- Hardware Details & Tuya Metadata Card ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Tuya Hardware & Netzwerk Parameter",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    HardwareDetailRow(label = "IP-Adresse", value = config.ipAddress)
                    HardwareDetailRow(label = "Device ID", value = config.deviceId)
                    HardwareDetailRow(label = "Product ID", value = config.productId)
                    HardwareDetailRow(label = "MAC-Adresse", value = config.macAddress)
                    HardwareDetailRow(label = "Protokoll", value = "Tuya Smart Wi-Fi / Local DP")
                    HardwareDetailRow(label = "DP Mappings", value = "DP 1: Level % • DP 2: Temp • DP 101: Bat")
                }
            }
        }

        // --- 24h Telemetry Trend Chart ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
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
                                imageVector = Icons.Default.ShowChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "24-Stunden Pegelverlauf",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Text(
                            text = "+1.4 % / h Zulauf",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF10B981)
                        )
                    }

                    // Visual Bar Chart for 24h Telemetry
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .padding(top = 8.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val maxVal = 100f
                            val count = telemetryHistory.size
                            if (count == 0) return@Canvas

                            val barWidth = (w / count) * 0.6f
                            val space = (w / count) * 0.4f

                            telemetryHistory.forEachIndexed { idx, point ->
                                val barH = h * (point.levelPercent / maxVal)
                                val x = idx * (barWidth + space) + space / 2
                                val y = h - barH

                                drawRoundRect(
                                    color = Color(0xFF0284C7),
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barH),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                                )
                            }
                        }
                    }

                    // Time Labels Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        telemetryHistory.take(5).forEach { point ->
                            Text(
                                text = point.timestamp,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Edit Config Dialog ---
    if (showEditConfigDialog) {
        var ipInput by remember { mutableStateOf(config.ipAddress) }
        var deviceIdInput by remember { mutableStateOf(config.deviceId) }
        var productIdInput by remember { mutableStateOf(config.productId) }
        var macInput by remember { mutableStateOf(config.macAddress) }
        var tankNameInput by remember { mutableStateOf(config.tankName) }
        var capacityInput by remember { mutableStateOf(config.maxCapacityLiters.toString()) }

        AlertDialog(
            onDismissRequest = { showEditConfigDialog = false },
            title = {
                Text("Sensor & Hardware Parameter", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = ipInput,
                        onValueChange = { ipInput = it },
                        label = { Text("IP-Adresse") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = deviceIdInput,
                        onValueChange = { deviceIdInput = it },
                        label = { Text("Device ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = productIdInput,
                        onValueChange = { productIdInput = it },
                        label = { Text("Product ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = macInput,
                        onValueChange = { macInput = it },
                        label = { Text("MAC-Adresse") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tankNameInput,
                        onValueChange = { tankNameInput = it },
                        label = { Text("Behältername") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = capacityInput,
                        onValueChange = { capacityInput = it },
                        label = { Text("Max. Kapazität (Liter)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cap = capacityInput.toIntOrNull() ?: 10000
                        viewModel.updateLiquidConfig(
                            ip = ipInput,
                            deviceId = deviceIdInput,
                            productId = productIdInput,
                            mac = macInput,
                            tankName = tankNameInput,
                            capacity = cap,
                            maxCm = config.maxHeightCm,
                            highAlert = config.highAlertPercent,
                            lowAlert = config.lowAlertPercent
                        )
                        showEditConfigDialog = false
                    }
                ) {
                    Text("Speichern")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditConfigDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
private fun MetricCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.12f))
                        .padding(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
