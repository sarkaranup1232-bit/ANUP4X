package ai.skydive.agent.intelligence

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.speech.tts.TextToSpeech
import ai.skydive.agent.BuildConfig
import ai.skydive.agent.assistant.DefaultAssistantManager
import ai.skydive.agent.core.AgentPrefs
import ai.skydive.agent.permissions.PermissionChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class VerificationStatus(val label: String) {
    PASS("PASS"),
    LIMITED("LIMITED"),
    NEEDS_PERMISSION("NEEDS_PERMISSION"),
    OFFLINE("OFFLINE"),
    FAILED("FAILED"),
    NOT_CONFIGURED("NOT_CONFIGURED")
}

data class VerificationItem(
    val id: String,
    val title: String,
    val status: VerificationStatus,
    val detail: String
)

data class DeviceVerificationReport(
    val items: List<VerificationItem>,
    val verifiedAtMs: Long,
    val fullyVerified: Boolean,
    val passCount: Int,
    val totalCount: Int
)

/**
 * Real device verification engine. Never logs API keys and never reports "Fully verified"
 * unless every applicable check passes.
 */
object DeviceVerificationManager {

    suspend fun runVerification(context: Context): DeviceVerificationReport = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val perms = PermissionChecker.checkAll(context)
        val assistant = DefaultAssistantManager.status(context)
        val usageGranted = UsageIntelligenceManager.hasUsageAccess(context)
        val online = isNetworkAvailable(context)
        val hasGeminiKey = AgentPrefs.getEffectiveGeminiApiKey(context).isNotBlank()
        val hasCartesiaKey = AgentPrefs.getCartesiaApiKey(context).isNotBlank()
        val ttsAvailable = isSystemTtsAvailable(context)

        val items = buildList {
            add(
                VerificationItem(
                    id = "os_compat",
                    title = "Android Compatibility",
                    status = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) VerificationStatus.PASS else VerificationStatus.LIMITED,
                    detail = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MODEL}"
                )
            )
            add(
                VerificationItem(
                    id = "app_version",
                    title = "App Build",
                    status = VerificationStatus.PASS,
                    detail = "Deepx v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                )
            )
            add(
                VerificationItem(
                    id = "microphone",
                    title = "Microphone",
                    status = if (perms.microphone) VerificationStatus.PASS else VerificationStatus.NEEDS_PERMISSION,
                    detail = if (perms.microphone) "Granted for voice input" else "Grant Microphone for voice commands"
                )
            )
            if (BuildConfig.ENABLE_SCREEN_CONTROL) {
                add(
                    VerificationItem(
                        id = "accessibility",
                        title = "Accessibility Screen Control",
                        status = if (perms.screenControl) VerificationStatus.PASS else VerificationStatus.NEEDS_PERMISSION,
                        detail = if (perms.screenControl) "Enabled for fast screen actions" else "Enable in Accessibility Settings"
                    )
                )
                add(
                    VerificationItem(
                        id = "overlay",
                        title = "Floating Overlay",
                        status = if (perms.floatingHelper) VerificationStatus.PASS else VerificationStatus.NEEDS_PERMISSION,
                        detail = if (perms.floatingHelper) "Overlay permission active" else "Enable Draw over other apps"
                    )
                )
            }
            add(
                VerificationItem(
                    id = "default_assistant",
                    title = "Default Digital Assistant",
                    status = if (assistant.isDefault) VerificationStatus.PASS else VerificationStatus.LIMITED,
                    detail = if (assistant.isDefault) "Active as Default Assistant" else "Optional: choose Deepx in Default Apps"
                )
            )
            add(
                VerificationItem(
                    id = "usage_access",
                    title = "Usage Access",
                    status = if (usageGranted) VerificationStatus.PASS else VerificationStatus.NEEDS_PERMISSION,
                    detail = if (usageGranted) "Real UsageStats ready" else "Enable in Usage Access for top apps"
                )
            )
            add(
                VerificationItem(
                    id = "notifications",
                    title = "Notifications",
                    status = if (perms.backgroundAlert) VerificationStatus.PASS else VerificationStatus.NEEDS_PERMISSION,
                    detail = if (perms.backgroundAlert) "Active for live alerts" else "Enable Notifications in Permissions"
                )
            )
            add(
                VerificationItem(
                    id = "notification_reader",
                    title = "Notification Reader (Read Aloud)",
                    status = if (perms.notificationReader) VerificationStatus.PASS else VerificationStatus.NEEDS_PERMISSION,
                    detail = if (perms.notificationReader) "Auto read-aloud active" else "Enable Notification Access to read messages aloud"
                )
            )
            add(
                VerificationItem(
                    id = "write_settings",
                    title = "Modify System Settings",
                    status = if (perms.writeSettings) VerificationStatus.PASS else VerificationStatus.LIMITED,
                    detail = if (perms.writeSettings) "Brightness & system write active" else "Optional: allow Modify System Settings"
                )
            )
            add(
                VerificationItem(
                    id = "dnd_policy",
                    title = "Do Not Disturb Access",
                    status = if (perms.dndPolicy) VerificationStatus.PASS else VerificationStatus.LIMITED,
                    detail = if (perms.dndPolicy) "DND mode switching active" else "Optional: allow Do Not Disturb access"
                )
            )
            add(
                VerificationItem(
                    id = "battery_unrestricted",
                    title = "Unrestricted Battery",
                    status = if (perms.batteryUnrestricted) VerificationStatus.PASS else VerificationStatus.LIMITED,
                    detail = if (perms.batteryUnrestricted) "Instant background wake ready" else "Set Battery to Unrestricted for fast wake"
                )
            )
            add(
                VerificationItem(
                    id = "network",
                    title = "Network",
                    status = if (online) VerificationStatus.PASS else VerificationStatus.OFFLINE,
                    detail = if (online) "Connected" else "Offline — local actions remain active"
                )
            )
            add(
                VerificationItem(
                    id = "ai_api",
                    title = "AI Voice / Gemini API",
                    status = when {
                        !hasGeminiKey && !hasCartesiaKey -> VerificationStatus.NOT_CONFIGURED
                        !online -> VerificationStatus.OFFLINE
                        else -> VerificationStatus.PASS
                    },
                    detail = when {
                        hasGeminiKey && online -> "Gemini key configured (key hidden)"
                        hasCartesiaKey && online -> "Cartesia voice key configured (key hidden)"
                        hasGeminiKey || hasCartesiaKey -> "Key configured; waiting for network"
                        else -> "Add Gemini or Cartesia API key in Voice Setup"
                    }
                )
            )
            add(
                VerificationItem(
                    id = "tts_engine",
                    title = "TTS Availability",
                    status = if (ttsAvailable) VerificationStatus.PASS else VerificationStatus.LIMITED,
                    detail = if (ttsAvailable) "Device TTS engine available" else "No TTS service detected"
                )
            )
        }

        val passCount = items.count { it.status == VerificationStatus.PASS }
        val fullyVerified = items.all { it.status == VerificationStatus.PASS }
        DeviceVerificationReport(
            items = items,
            verifiedAtMs = now,
            fullyVerified = fullyVerified,
            passCount = passCount,
            totalCount = items.size
        )
    }

    private fun isNetworkAvailable(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(false)

    private fun isSystemTtsAvailable(context: Context): Boolean = runCatching {
        val intent = android.content.Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE)
        context.packageManager.queryIntentServices(intent, 0).isNotEmpty()
    }.getOrDefault(false)
}
