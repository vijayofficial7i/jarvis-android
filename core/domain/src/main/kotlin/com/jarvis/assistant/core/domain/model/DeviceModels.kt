package com.jarvis.assistant.core.domain.model

data class DeviceTelemetry(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val isNetworkConnected: Boolean,
    val networkTransport: String,
    val availableStorageMb: Long,
    val totalStorageMb: Long,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val timezoneId: String,
    val deviceModel: String,
    val androidVersionLabel: String
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

enum class SystemShortcut(val displayName: String) {
    WIFI("Wi-Fi Settings"),
    BLUETOOTH("Bluetooth Settings"),
    SOUND("Sound & Volume"),
    DISPLAY("Display Settings"),
    BATTERY_OPTIMIZATION("Battery Optimization"),
    APP_DETAILS("App Info & Restricted Settings"),
    NOTIFICATIONS("Notification Settings"),
    DATE_TIME("Date & Time Settings")
}

data class PermissionSnapshot(
    val notificationsGranted: Boolean,
    val exactAlarmsAllowed: Boolean,
    val batteryOptimizationIgnored: Boolean,
    val microphoneGranted: Boolean,
    val cameraGranted: Boolean,
    val notificationListenerEnabled: Boolean
)
