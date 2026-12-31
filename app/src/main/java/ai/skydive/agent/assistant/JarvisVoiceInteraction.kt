package ai.skydive.agent.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import androidx.core.content.ContextCompat
import ai.skydive.agent.MainActivity
import ai.skydive.agent.VoiceLaunch
import ai.skydive.agent.core.AgentPrefs
import ai.skydive.agent.core.JarvisPolicy
import ai.skydive.agent.voice.VoiceAssistantEngine

/**
 * System Default Assistant entry point.
 *
 * The system binds this service (protected by BIND_VOICE_INTERACTION, which only the OS can hold)
 * when the user picks DeepX as the default assistant. It currently needs no long-lived state;
 * [JarvisVoiceInteractionSessionService] creates the session that handles an invocation.
 */
class JarvisVoiceInteractionService : VoiceInteractionService() {

    override fun onReady() {
        super.onReady()
        // The service being bound is enough; all work happens per-invocation in the session.
    }
}

/** Creates a fresh [JarvisVoiceInteractionSession] for every assistant gesture. */
class JarvisVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession =
        JarvisVoiceInteractionSession(this)
}

/**
 * Handles the assistant invocation (home-button long-press / gesture / "Hey …" system trigger).
 *
 * We deliberately route through [MainActivity] with a one-time [VoiceLaunch] nonce so the exact
 * same consent, microphone-permission and setup gates as a manual Tap-to-Talk are enforced.
 * The nonce proves the launch came from this in-process system assistant component; an arbitrary
 * exported intent can never auto-start the microphone.
 */
class JarvisVoiceInteractionSession(context: android.content.Context) : VoiceInteractionSession(context) {

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        launchDeepXListening()
        // Dismiss the empty system session surface so Deepx's animated Aura stage & floating doll lead cleanly.
        runCatching { finish() }
    }

    private fun launchDeepXListening() {
        JarvisPolicy.wake(context)
        if (android.provider.Settings.canDrawOverlays(context)) {
            runCatching { ai.skydive.agent.overlay.OverlayService.start(context.applicationContext) }
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_ASSIST
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        // Grants a single 30s auto-listen token to this in-process, system-bound invocation.
        VoiceLaunch.authorize(intent)

        val launched = runCatching { context.startActivity(intent) }.isSuccess
        if (!launched) {
            runCatching {
                val micGranted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (micGranted && AgentPrefs.isAiConsentAccepted(context)) {
                    val (_, engine) = VoiceAssistantEngine.getShared(context)
                    engine.startLiveCall()
                }
            }
        }
    }
}
