package ai.skydive.agent.permissions

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import ai.skydive.agent.core.JarvisPolicy
import ai.skydive.agent.overlay.OverlayService
import ai.skydive.agent.service.McpService
import ai.skydive.agent.service.McpState

class DeepxDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        JarvisPolicy.wake(context)
        McpService.start(context.applicationContext)
        OverlayService.start(context.applicationContext)
        McpState.appendLog("Device Admin permission enabled — system controls unlocked")
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        McpState.appendLog("Device Admin permission disabled")
    }
}
