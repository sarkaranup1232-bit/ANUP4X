package ai.skydive.agent.permissions

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import ai.skydive.agent.accessibility.SkydiveAccessibilityService
import ai.skydive.agent.overlay.OverlayService
import ai.skydive.agent.service.SkydiveNotificationService

data class SkydivePermissionsState(
    val allFilesAndMedia: Boolean = false,
    val screenControl: Boolean = false,
    val floatingHelper: Boolean = false,
    val microphone: Boolean = false,
    val backgroundAlert: Boolean = false,
    val contacts: Boolean = false,
    val callPhone: Boolean = false,
    val writeSettings: Boolean = false,
    val dndPolicy: Boolean = false,
    val sendSms: Boolean = false,
    val notificationReader: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val deviceAdmin: Boolean = false,
    val usageAccess: Boolean = false,
    val camera: Boolean = false,
    val location: Boolean = false,
    val defaultAssistant: Boolean = false,
    val mediaProjectionActive: Boolean = false
) {
    val canContinue: Boolean
        get() = if (!ai.skydive.agent.BuildConfig.ENABLE_SCREEN_CONTROL) {
            microphone
        } else {
            screenControl && floatingHelper && microphone
        }

    val coreReadyCount: Int
        get() = if (!ai.skydive.agent.BuildConfig.ENABLE_SCREEN_CONTROL) {
            if (microphone) 1 else 0
        } else {
            listOf(screenControl, floatingHelper, microphone).count { it }
        }

    val missingCoreLabels: List<String>
        get() = buildList {
            if (ai.skydive.agent.BuildConfig.ENABLE_SCREEN_CONTROL) {
                if (!screenControl) add("Screen Control")
                if (!floatingHelper) add("Floating Overlay")
            }
            if (!microphone) add("Microphone")
        }
}

object PermissionChecker {

    private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
    private const val EXTRA_SHOW_FRAGMENT_ARGS = ":settings:show_fragment_args"

    fun checkAll(context: Context): SkydivePermissionsState = SkydivePermissionsState(
        allFilesAndMedia = false,
        screenControl = ai.skydive.agent.BuildConfig.ENABLE_SCREEN_CONTROL && isAccessibilityEnabled(context),
        floatingHelper = ai.skydive.agent.BuildConfig.ENABLE_SCREEN_CONTROL && Settings.canDrawOverlays(context),
        microphone = hasPermission(context, Manifest.permission.RECORD_AUDIO),
        backgroundAlert = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        },
        contacts = hasPermission(context, Manifest.permission.READ_CONTACTS),
        callPhone = hasPermission(context, Manifest.permission.CALL_PHONE),
        writeSettings = Settings.System.canWrite(context),
        dndPolicy = isDndPolicyGranted(context),
        sendSms = false,
        notificationReader = SkydiveNotificationService.isEnabled(context),
        batteryUnrestricted = isIgnoringBatteryOptimizations(context),
        deviceAdmin = isDeviceAdminActive(context),
        usageAccess = ai.skydive.agent.intelligence.UsageIntelligenceManager.hasUsageAccess(context),
        camera = hasPermission(context, Manifest.permission.CAMERA),
        location = hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION),
        defaultAssistant = ai.skydive.agent.assistant.DefaultAssistantManager.status(context).isDefault,
        mediaProjectionActive = ai.skydive.agent.service.McpState.screenShareActive.value
    )

    fun hasAllFilesOrMedia(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()) {
            return true
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPermission(context, Manifest.permission.READ_MEDIA_VIDEO) ||
                hasPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ||
                hasPermission(context, Manifest.permission.READ_MEDIA_AUDIO) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                    hasPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED))
        } else {
            hasPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        if (SkydiveAccessibilityService.instance != null) return true
        val cn = ComponentName(context, SkydiveAccessibilityService::class.java)
        val expectedFull = cn.flattenToString()
        val expectedShort = cn.flattenToShortString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        return enabled.split(':').any { raw ->
            val entry = raw.trim()
            entry.equals(expectedFull, ignoreCase = true) ||
                entry.equals(expectedShort, ignoreCase = true) ||
                (entry.startsWith("${context.packageName}/", ignoreCase = true) &&
                    entry.endsWith("SkydiveAccessibilityService", ignoreCase = true))
        }
    }

    fun isDndPolicyGranted(context: Context): Boolean = runCatching {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.isNotificationPolicyAccessGranted == true
    }.getOrDefault(false)

    fun hasPermission(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /**
     * Suspends Deepx's floating overlay before opening sensitive system Settings screens so Android's
     * tapjacking protection ("an app is obscuring a permission request") never blocks the
     * Accessibility switch or App Info restricted-settings menu.
     */
    fun pauseOverlayForSystemSettings(context: Context) {
        if (ai.skydive.agent.BuildConfig.ENABLE_SCREEN_CONTROL) {
            OverlayService.stop(context.applicationContext)
        }
    }

    fun buildAccessibilitySettingsIntent(context: Context): Intent {
        val componentKey = ComponentName(context, SkydiveAccessibilityService::class.java).flattenToString()
        val args = Bundle().apply {
            putString(EXTRA_FRAGMENT_ARG_KEY, componentKey)
        }
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(EXTRA_FRAGMENT_ARG_KEY, componentKey)
            putExtra(EXTRA_SHOW_FRAGMENT_ARGS, args)
        }
    }

    fun openAllFilesSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }.onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }

    fun openAccessibilitySettings(context: Context) {
        if (!isAccessibilityEnabled(context)) {
            pauseOverlayForSystemSettings(context)
        }
        val deepLinkOk = runCatching {
            context.startActivity(buildAccessibilitySettingsIntent(context))
            true
        }.getOrDefault(false)
        if (!deepLinkOk) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    fun openOverlaySettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openWriteSettings(context: Context) {
        pauseOverlayForSystemSettings(context)
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openDndSettings(context: Context) {
        pauseOverlayForSystemSettings(context)
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openNotificationReaderSettings(context: Context) {
        pauseOverlayForSystemSettings(context)
        SkydiveNotificationService.openSettings(context)
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean = runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
        pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    }.getOrDefault(false)

    fun openBatteryOptimizationSettings(context: Context) {
        pauseOverlayForSystemSettings(context)
        val intent = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    fun openAppInfoSettings(context: Context) {
        if (!isAccessibilityEnabled(context)) {
            pauseOverlayForSystemSettings(context)
        }
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun isDeviceAdminActive(context: Context): Boolean = runCatching {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? android.app.admin.DevicePolicyManager
        val admin = ComponentName(context, DeepxDeviceAdminReceiver::class.java)
        dpm?.isAdminActive(admin) == true
    }.getOrDefault(false)

    fun buildDeviceAdminIntent(context: Context): Intent {
        val admin = ComponentName(context, DeepxDeviceAdminReceiver::class.java)
        return Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
            putExtra(
                android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Enables system-level assistant wake, screen-lock shortcuts, and reliable background control."
            )
        }
    }
}
