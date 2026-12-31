package ai.skydive.agent.assistant

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi

/**
 * Real integration with Android's Default Digital Assistant system.
 *
 * On Android 10+ the app requests [RoleManager.ROLE_ASSISTANT] (the same role the system
 * Settings → Apps → Default apps → Assistant uses). The app also declares a real
 * [android.service.voice.VoiceInteractionService] so the system accepts it as an assistant
 * candidate and the assistant gesture / home-button long-press opens DeepX and starts a
 * voice session.
 *
 * No permission is silently granted: the user always confirms the role in a system dialog or
 * in Settings. This class only reads state and builds the correct Intents.
 */
object DefaultAssistantManager {

    data class AssistantStatus(
        /** True when DeepX is the current default assistant (role or secure setting). */
        val isDefault: Boolean,
        /** True when this OS version supports the Assistant role request API. */
        val roleSupported: Boolean,
        /** True when DeepX's VoiceInteractionService is the active voice interaction service. */
        val voiceInteractionActive: Boolean,
        /** Human-readable current assistant component, when available. */
        val currentAssistant: String?
    )

    /**
     * Pure decision function (no framework calls) so the default-assistant resolution can be
     * unit tested. [roleHeld] comes from RoleManager, [secureAssistant] from
     * Settings.Secure "assistant", and [voiceInteractionService] from
     * Settings.Secure "voice_interaction_service".
     */
    fun resolveStatus(
        packageName: String,
        roleSupported: Boolean,
        roleHeld: Boolean,
        secureAssistant: String?,
        voiceInteractionService: String?
    ): AssistantStatus {
        val pkg = packageName.lowercase()
        val assistantHit = secureAssistant?.lowercase()?.contains(pkg) == true
        val visHit = voiceInteractionService?.lowercase()?.contains(pkg) == true
        val isDefault = roleHeld || assistantHit
        val current = secureAssistant?.takeIf { it.isNotBlank() }
            ?: voiceInteractionService?.takeIf { it.isNotBlank() }
        return AssistantStatus(
            isDefault = isDefault,
            roleSupported = roleSupported,
            voiceInteractionActive = visHit,
            currentAssistant = current
        )
    }

    fun status(context: Context): AssistantStatus {
        val roleSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val roleHeld = if (roleSupported) RoleAssistantApi29.isAssistantRoleHeld(context) else false
        val secureAssistant = readSecureString(context, "assistant")
        val voiceInteraction = readSecureString(context, "voice_interaction_service")
        return resolveStatus(
            packageName = context.packageName,
            roleSupported = roleSupported,
            roleHeld = roleHeld,
            secureAssistant = secureAssistant,
            voiceInteractionService = voiceInteraction
        )
    }

    private fun readSecureString(context: Context, key: String): String? = runCatching {
        Settings.Secure.getString(context.contentResolver, key)
    }.getOrNull()

    /**
     * System role-request intent for ROLE_ASSISTANT, or null when the OS does not support it.
     * Launch with an Activity result launcher; the user must approve.
     */
    fun buildRoleRequestIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return RoleAssistantApi29.buildRequestIntent(context)
    }

    /**
     * Opens the best available system screen for choosing the default assistant:
     * 1. Role request dialog (Android 10+), 2. Voice input / assistant settings,
     * 3. Default apps settings, 4. App info as a last resort.
     */
    fun openAssistantSettings(context: Context) {
        val intent = Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val started = runCatching { context.startActivity(intent) }.isSuccess
        if (!started) {
            val fallback = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            val fallbackOk = runCatching { context.startActivity(fallback) }.isSuccess
            if (!fallbackOk) {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse("package:${context.packageName}")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }

    /** ComponentName of our VoiceInteractionService (used by the session service / tests). */
    fun voiceInteractionServiceComponent(context: Context): ComponentName =
        ComponentName(context, JarvisVoiceInteractionService::class.java)

    @RequiresApi(Build.VERSION_CODES.Q)
    private object RoleAssistantApi29 {
        fun isAssistantRoleHeld(context: Context): Boolean {
            val rm = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager ?: return false
            return runCatching { rm.isRoleHeld(RoleManager.ROLE_ASSISTANT) }.getOrDefault(false)
        }

        fun buildRequestIntent(context: Context): Intent? {
            val rm = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager ?: return null
            return runCatching {
                if (rm.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                    rm.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT)
                } else null
            }.getOrNull()
        }
    }
}
