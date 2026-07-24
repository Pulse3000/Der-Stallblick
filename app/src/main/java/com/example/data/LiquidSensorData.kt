package com.example.data

import java.io.Serializable

data class LiquidTelemetryPoint(
    val timestamp: String, // e.g. "00:00", "01:00", ...
    val levelPercent: Float,
    val volumeLiters: Int,
    val tempCelsius: Float
) : Serializable

data class LiquidSensorConfig(
    val ipAddress: String = "47.64.115.149",
    val deviceId: String = "bf64d423d5dcabf99de5qz",
    val productId: String = "mgxzoh5cfyrq5eqx",
    val macAddress: String = "bc351e8c16d9",
    val tankName: String = "Güllegrube & Flüssigdünger",
    val location: String = "Hauptstall Stollenhof - Sektor B",
    val maxCapacityLiters: Int = 10000,
    val maxHeightCm: Float = 200.0f,
    val highAlertPercent: Int = 85,
    val lowAlertPercent: Int = 15,
    val notificationsEnabled: Boolean = true
) : Serializable
