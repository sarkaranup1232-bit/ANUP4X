package ai.skydive.agent.vision

import ai.skydive.agent.service.McpState
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle

/**
 * Translucent, zero-freeze trampoline Activity that requests Android's MediaProjection consent
 * dialog directly over the user's current app when they tap "Screen Share / Live Vision" on the
 * floating Liquid Glass Pill or Default Assistant visor.
 */
class ScreenShareConsentActivity : Activity() {

    companion object {
        private const val REQ_MEDIA_PROJECTION = 4209
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (mpm == null) {
            McpState.appendLog("Screen Share unavailable on this device")
            finish()
            return
        }
        runCatching {
            @Suppress("DEPRECATION")
            startActivityForResult(mpm.createScreenCaptureIntent(), REQ_MEDIA_PROJECTION)
        }.onFailure {
            McpState.appendLog("Couldn't open screen-share prompt")
            finish()
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_MEDIA_PROJECTION && resultCode == RESULT_OK && data != null) {
            runCatching {
                ScreenShareForegroundService.startWithProjection(applicationContext, resultCode, data)
            }.onFailure {
                McpState.appendLog("Screen Share start failed: ${it.javaClass.simpleName}")
            }
        } else {
            McpState.setScreenShareActive(false)
            McpState.appendLog("Screen Share cancelled by user")
        }
        finish()
        overridePendingTransition(0, 0)
    }
}
