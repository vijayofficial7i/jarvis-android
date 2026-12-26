package com.jarvis.assistant.feature.actions

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import com.jarvis.assistant.core.domain.interfaces.ConnectivityMonitor
import com.jarvis.assistant.core.domain.interfaces.DeviceActionGateway
import com.jarvis.assistant.core.domain.model.*
import com.jarvis.assistant.core.domain.validation.InputSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.TimeZone

class AndroidDeviceGateway(
    private val context: Context,
    private val connectivityMonitor: ConnectivityMonitor,
    private val permissionProvider: () -> PermissionSnapshot
) : DeviceActionGateway {

    private val appContext = context.applicationContext

    override suspend fun getTelemetry(): DeviceTelemetry = withContext(Dispatchers.IO) {
        val batteryStatus = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else -1
        val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val statFs = StatFs(Environment.getDataDirectory().path)
        val availStorageMb = statFs.availableBytes / (1024L * 1024L)
        val totalStorageMb = statFs.totalBytes / (1024L * 1024L)

        val actManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager.getMemoryInfo(memInfo)

        DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            isNetworkConnected = connectivityMonitor.isCurrentlyOnline(),
            networkTransport = connectivityMonitor.currentNetworkLabel(),
            availableStorageMb = availStorageMb,
            totalStorageMb = totalStorageMb,
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            timezoneId = TimeZone.getDefault().id,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        )
    }

    override suspend fun getPermissionSnapshot(): PermissionSnapshot = permissionProvider()

    override suspend fun listInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }
        resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isEmpty() || pkg == appContext.packageName) null
                else InstalledAppInfo(pkg, label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    override suspend fun openApplication(query: String): ToolExecutionResult {
        val sanitized = InputSanitizer.sanitizeLabel(query, 80)
        if (sanitized.isBlank()) {
            return ToolExecutionResult(ToolExecutionStatus.VALIDATION_FAILED, "Application name is empty.")
        }

        val normalized = sanitized.lowercase()
        val aliasPackages = mapOf(
            "youtube" to "com.google.android.youtube",
            "gmail" to "com.google.android.gm",
            "chrome" to "com.android.chrome",
            "whatsapp" to "com.whatsapp",
            "spotify" to "com.spotify.music",
            "maps" to "com.google.android.apps.maps",
            "google maps" to "com.google.android.apps.maps",
            "calendar" to "com.google.android.calendar",
            "drive" to "com.google.android.apps.docs",
            "play store" to "com.android.vending",
            "settings" to "com.android.settings"
        )

        val pm = appContext.packageManager
        val directAliasPkg = aliasPackages.entries.firstOrNull { normalized.contains(it.key) }?.value
        if (directAliasPkg != null) {
            val launch = pm.getLaunchIntentForPackage(directAliasPkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(launch)
                return ToolExecutionResult(
                    status = ToolExecutionStatus.SUCCESS,
                    outputMessage = "Opened $sanitized ($directAliasPkg)."
                )
            }
        }

        if (InputSanitizer.isValidPackageName(sanitized)) {
            val launch = pm.getLaunchIntentForPackage(sanitized)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(launch)
                return ToolExecutionResult(
                    status = ToolExecutionStatus.SUCCESS,
                    outputMessage = "Opened package $sanitized."
                )
            }
        }

        val apps = listInstalledApps()
        val matched = apps.firstOrNull { it.label.equals(sanitized, ignoreCase = true) }
            ?: apps.firstOrNull { it.label.lowercase().contains(normalized) }
            ?: return ToolExecutionResult(
                status = ToolExecutionStatus.FAILED,
                outputMessage = "Could not find an installed app matching \"$sanitized\"."
            )

        val launchIntent = pm.getLaunchIntentForPackage(matched.packageName)
            ?: return ToolExecutionResult(
                status = ToolExecutionStatus.FAILED,
                outputMessage = "${matched.label} does not expose a launcher activity."
            )

        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(launchIntent)
        return ToolExecutionResult(
            status = ToolExecutionStatus.SUCCESS,
            outputMessage = "Opened ${matched.label}."
        )
    }

    override suspend fun openSystemShortcut(shortcut: SystemShortcut): ToolExecutionResult {
        val intent = when (shortcut) {
            SystemShortcut.WIFI -> Intent(Settings.ACTION_WIFI_SETTINGS)
            SystemShortcut.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            SystemShortcut.SOUND -> Intent(Settings.ACTION_SOUND_SETTINGS)
            SystemShortcut.DISPLAY -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            SystemShortcut.BATTERY_OPTIMIZATION ->
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            SystemShortcut.APP_DETAILS -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", appContext.packageName, null)
            }
            SystemShortcut.NOTIFICATIONS -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
            }
            SystemShortcut.DATE_TIME -> Intent(Settings.ACTION_DATE_SETTINGS)
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

        return runCatching {
            appContext.startActivity(intent)
            ToolExecutionResult(
                status = ToolExecutionStatus.SUCCESS,
                outputMessage = "Opened ${shortcut.displayName}."
            )
        }.getOrElse {
            ToolExecutionResult(
                status = ToolExecutionStatus.FAILED,
                outputMessage = "Unable to open ${shortcut.displayName} on this device."
            )
        }
    }

    override suspend fun openCamera(): ToolExecutionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            ToolExecutionResult(ToolExecutionStatus.SUCCESS, "Opened Android Camera app.")
        }.getOrElse {
            ToolExecutionResult(ToolExecutionStatus.FAILED, "No camera app available to handle intent.")
        }
    }

    override suspend fun shareText(title: String, text: String): ToolExecutionResult {
        val cleanTitle = InputSanitizer.sanitizeLabel(title, 80).ifBlank { "Share from J.A.R.V.I.S." }
        val cleanText = InputSanitizer.sanitizePrompt(text, 4000)
        if (cleanText.isBlank()) {
            return ToolExecutionResult(ToolExecutionStatus.VALIDATION_FAILED, "Cannot share empty text.")
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, cleanTitle)
            putExtra(Intent.EXTRA_TEXT, cleanText)
        }
        val chooser = Intent.createChooser(sendIntent, cleanTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(chooser)
        return ToolExecutionResult(ToolExecutionStatus.SUCCESS, "Opened Android Sharesheet.")
    }

    override suspend fun setSystemAlarm(hour: Int, minute: Int, label: String): ToolExecutionResult {
        if (hour !in 0..23 || minute !in 0..59) {
            return ToolExecutionResult(ToolExecutionStatus.VALIDATION_FAILED, "Invalid alarm time $hour:$minute.")
        }
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, InputSanitizer.sanitizeLabel(label, 60).ifBlank { "J.A.R.V.I.S. Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            ToolExecutionResult(
                ToolExecutionStatus.SUCCESS,
                "Opened Clock app to confirm alarm for %02d:%02d.".format(hour, minute)
            )
        }.getOrElse {
            ToolExecutionResult(ToolExecutionStatus.FAILED, "No Clock app found to schedule system alarm.")
        }
    }

    override suspend fun scheduleReminderNotification(reminder: ReminderItem): Boolean {
        ReminderAlarmReceiver.ensureChannel(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(appContext, ReminderAlarmReceiver::class.java).apply {
            putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_TITLE, reminder.title)
            putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_NOTES, reminder.notes)
        }
        val pending = PendingIntent.getBroadcast(
            appContext,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        return runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pending)
                true
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pending)
                false
            }
        }.getOrDefault(false)
    }

    override suspend fun cancelReminderNotification(reminderId: String) {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(appContext, ReminderAlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            appContext,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }
}
