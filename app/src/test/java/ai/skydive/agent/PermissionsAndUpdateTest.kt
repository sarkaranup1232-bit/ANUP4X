package ai.skydive.agent

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import ai.skydive.agent.core.AppUpdateChecker
import ai.skydive.agent.permissions.PermissionChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PermissionsAndUpdateTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun manifestIncludesRequestedSystemPermissionsRecognitionAndNotificationServices() {
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES
        )
        val perms = info.requestedPermissions.orEmpty().map { it.substringAfterLast('.') }.toSet()
        val services = info.services.orEmpty()

        // Broad storage & SMS permissions must remain excluded for Google Play Policy compliance
        val forbiddenPerms = setOf(
            "SEND_SMS",
            "READ_SMS",
            "RECEIVE_SMS",
            "MANAGE_EXTERNAL_STORAGE",
            "READ_MEDIA_IMAGES",
            "READ_MEDIA_VIDEO",
            "READ_MEDIA_AUDIO",
            "READ_MEDIA_VISUAL_USER_SELECTED",
            "READ_EXTERNAL_STORAGE",
            "WRITE_EXTERNAL_STORAGE",
            "REQUEST_INSTALL_PACKAGES"
        )
        val unexpected = perms.intersect(forbiddenPerms)
        assertTrue("Manifest must not declare Play-restricted storage/SMS permissions: $unexpected", unexpected.isEmpty())

        // Core & requested system permissions present
        assertTrue("RECORD_AUDIO required for voice", "RECORD_AUDIO" in perms)
        assertTrue("POST_NOTIFICATIONS required for notifications", "POST_NOTIFICATIONS" in perms)
        assertTrue("WRITE_SETTINGS required for system brightness/settings", "WRITE_SETTINGS" in perms)
        assertTrue("ACCESS_NOTIFICATION_POLICY required for DND control", "ACCESS_NOTIFICATION_POLICY" in perms)
        assertTrue("REQUEST_IGNORE_BATTERY_OPTIMIZATIONS required for always-on assistant", "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" in perms)
        assertTrue("CALL_PHONE required for calling actions", "CALL_PHONE" in perms)
        assertTrue("READ_CONTACTS required for contact lookup", "READ_CONTACTS" in perms)
        assertTrue("CAMERA required for visual capture", "CAMERA" in perms)
        assertTrue("BLUETOOTH_CONNECT required for headset routing", "BLUETOOTH_CONNECT" in perms)

        val notifService = services.firstOrNull { it.name.endsWith("SkydiveNotificationService") }
        assertNotNull("SkydiveNotificationService must be registered for notification reading", notifService)
        assertEquals(
            android.Manifest.permission.BIND_NOTIFICATION_LISTENER_SERVICE,
            notifService!!.permission
        )

        val recogService = services.firstOrNull { it.name.endsWith("DeepxRecognitionService") }
        assertNotNull("DeepxRecognitionService must be registered for default assistant selection", recogService)
        assertTrue("DeepxRecognitionService must be exported for Android system binding", recogService!!.exported)

        val visService = services.firstOrNull { it.name.endsWith("JarvisVoiceInteractionService") }
        assertNotNull("JarvisVoiceInteractionService must be registered", visService)
        assertEquals(android.Manifest.permission.BIND_VOICE_INTERACTION, visService!!.permission)

        if (BuildConfig.ENABLE_SCREEN_CONTROL) {
            assertTrue("SYSTEM_ALERT_WINDOW required for floating overlay", "SYSTEM_ALERT_WINDOW" in perms)
            val a11yService = services.firstOrNull { it.name.endsWith("SkydiveAccessibilityService") }
            assertNotNull("SkydiveAccessibilityService must be declared in sideload", a11yService)
            assertTrue(
                "AccessibilityService MUST be exported=true for Android 12-16 OEM binding",
                a11yService!!.exported
            )
            assertEquals(
                android.Manifest.permission.BIND_ACCESSIBILITY_SERVICE,
                a11yService.permission
            )
        }
    }

    @Test
    fun accessibilitySettingsIntentIncludesComponentDeepLink() {
        val intent = PermissionChecker.buildAccessibilitySettingsIntent(context)
        assertEquals(Settings.ACTION_ACCESSIBILITY_SETTINGS, intent.action)
        val key = intent.getStringExtra(":settings:fragment_args_key")
        assertNotNull(key)
        assertTrue(key!!.contains("SkydiveAccessibilityService"))
    }

    @Test
    fun appUpdateCheckerComparesSemverAndParsesGithubRelease() {
        assertTrue(AppUpdateChecker.isNewerVersion("v4.7.1", "4.7.0"))
        assertTrue(AppUpdateChecker.isNewerVersion("4.8.0", "4.7.0"))
        assertTrue(AppUpdateChecker.isNewerVersion("5.0.0", "4.9.9"))
        assertFalse(AppUpdateChecker.isNewerVersion("v4.7.0", "4.7.0"))
        assertFalse(AppUpdateChecker.isNewerVersion("v4.6.3", "4.7.0"))

        val sampleRelease = """
            {
              "tag_name": "v4.8.0",
              "name": "DeepX Jarvis v4.8.0",
              "html_url": "https://github.com/Dipeshkrydv/deepx-jarvis-releases/releases/tag/v4.8.0",
              "body": "## What's New\n- Simple 4-permission setup\n- Faster Screen Control unlock\n- SHA-256: abc123",
              "assets": [
                {
                  "name": "DeepX-Jarvis-v4.8.0.apk",
                  "browser_download_url": "https://github.com/Dipeshkrydv/deepx-jarvis-releases/releases/download/v4.8.0/DeepX-Jarvis-v4.8.0.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = AppUpdateChecker.parseReleaseJson(sampleRelease, currentVersion = "4.7.0")
        assertNotNull(parsed)
        assertEquals("v4.8.0", parsed!!.versionTag)
        assertEquals("4.8.0", parsed.versionName)
        assertEquals(
            "https://github.com/Dipeshkrydv/deepx-jarvis-releases/releases/download/v4.8.0/DeepX-Jarvis-v4.8.0.apk",
            parsed.downloadUrl
        )
        assertFalse(parsed.summary.contains("SHA-256"))

        // Same or older version returns null
        assertNull(AppUpdateChecker.parseReleaseJson(sampleRelease, currentVersion = "4.8.0"))
        assertNull(AppUpdateChecker.parseReleaseJson(sampleRelease, currentVersion = "4.9.0"))
    }
}
