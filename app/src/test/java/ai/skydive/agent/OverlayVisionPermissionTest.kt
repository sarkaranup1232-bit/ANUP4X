package ai.skydive.agent

import ai.skydive.agent.accessibility.UiNodeSnapshot
import ai.skydive.agent.overlay.FeatheredBorderLightView
import ai.skydive.agent.service.McpState
import ai.skydive.agent.service.VoiceOrbState
import ai.skydive.agent.vision.ScreenShareConsentActivity
import ai.skydive.agent.vision.ScreenShareForegroundService
import ai.skydive.agent.vision.ScreenShareManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OverlayVisionPermissionTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        McpState.setScreenShareActive(false)
        McpState.setBorderLightEnabled(true)
        McpState.setPointerStatusChip("")
    }

    @Test
    fun manifestDeclaresMediaProjectionFgsPermissionAndComponents() {
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES or PackageManager.GET_ACTIVITIES
        )
        val permissions = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(permissions.contains("android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION"))
        assertTrue(permissions.contains("android.permission.SYSTEM_ALERT_WINDOW"))

        val fgsInfo = context.packageManager.getServiceInfo(
            ComponentName(context, ScreenShareForegroundService::class.java),
            0
        )
        assertNotNull(fgsInfo)
        assertTrue(
            "ScreenShareForegroundService must use mediaProjection FGS type",
            (fgsInfo.foregroundServiceType and ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION) != 0
        )

        val consentInfo = context.packageManager.getActivityInfo(
            ComponentName(context, ScreenShareConsentActivity::class.java),
            0
        )
        assertNotNull(consentInfo)
    }

    @Test
    fun redactSensitiveNodesMasksPasswordValuesCompletely() {
        val rawNodes = listOf(
            UiNodeSnapshot(
                id = "n1",
                label = "my_secret_pass_123",
                hint = "Enter password",
                className = "android.widget.EditText",
                viewIdResourceName = "id/password",
                leftPx = 10, topPx = 100, rightPx = 500, bottomPx = 180,
                normCenterX = 0.5f, normCenterY = 0.2f,
                clickable = true, editable = true, scrollable = false,
                checked = false, focused = true, password = true
            ),
            UiNodeSnapshot(
                id = "n2",
                label = "Submit",
                hint = "",
                className = "android.widget.Button",
                viewIdResourceName = "id/submit",
                leftPx = 10, topPx = 220, rightPx = 500, bottomPx = 300,
                normCenterX = 0.5f, normCenterY = 0.3f,
                clickable = true, editable = false, scrollable = false,
                checked = false, focused = false, password = false
            )
        )
        val masked = ScreenShareManager.redactSensitiveNodes(rawNodes)
        assertFalse(masked[0].label.contains("secret"))
        assertEquals("••••••••", masked[0].label)
        assertEquals("password field", masked[0].hint)
        assertEquals("Submit", masked[1].label)
    }

    @Test
    fun parseDecisionHandlesClickTypeScrollAndAnswerJson() {
        val clickJson = """{"reply":"ক্লিক করছি","action":"click","nodeId":"btn_1","x":0.42,"y":0.75}"""
        val click = ScreenShareManager.parseDecision(clickJson)
        assertNotNull(click)
        assertEquals("click", click!!.actionType)
        assertEquals("btn_1", click.nodeId)
        assertEquals("Clicking…", click.statusChip)

        val typeJson = """{"reply":"লিখে দিচ্ছি","action":"type","text":"Hello Anup","x":0.5,"y":0.4}"""
        val type = ScreenShareManager.parseDecision(typeJson)
        assertNotNull(type)
        assertEquals("Typing…", type!!.statusChip)
        assertEquals("Hello Anup", type.textToType)

        val scrollJson = """{"reply":"নিচে স্ক্রল করছি","action":"scroll","direction":"down"}"""
        val scroll = ScreenShareManager.parseDecision(scrollJson)
        assertNotNull(scroll)
        assertEquals("Scrolling…", scroll!!.statusChip)
        assertEquals("down", scroll.direction)
    }

    @Test
    fun featheredBorderLightResolvesReactivePulseModesCorrectly() {
        assertEquals(
            FeatheredBorderLightView.PulseMode.IDLE,
            FeatheredBorderLightView.resolvePulseMode(VoiceOrbState.IDLE, screenShareActive = false)
        )
        assertEquals(
            FeatheredBorderLightView.PulseMode.LISTENING,
            FeatheredBorderLightView.resolvePulseMode(VoiceOrbState.LISTENING, screenShareActive = false)
        )
        assertEquals(
            FeatheredBorderLightView.PulseMode.LISTENING,
            FeatheredBorderLightView.resolvePulseMode(VoiceOrbState.IDLE, screenShareActive = true)
        )
        assertEquals(
            FeatheredBorderLightView.PulseMode.SPEAKING,
            FeatheredBorderLightView.resolvePulseMode(VoiceOrbState.SPEAKING, screenShareActive = true)
        )
    }
}
