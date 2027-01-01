package ai.skydive.agent

import ai.skydive.agent.assistant.DefaultAssistantManager
import ai.skydive.agent.capabilities.InstantIntentRouter
import ai.skydive.agent.intelligence.AppInventoryManager
import ai.skydive.agent.intelligence.AppInventorySnapshot
import ai.skydive.agent.intelligence.FileInventoryManager
import ai.skydive.agent.intelligence.FileInventorySnapshot
import ai.skydive.agent.intelligence.UsageIntelligenceManager
import ai.skydive.agent.intelligence.UsagePeriod
import ai.skydive.agent.intelligence.UsageSummaryResult
import ai.skydive.agent.screen.ScreenTargetResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceIntelligenceAndRoutingTest {

    @Test
    fun defaultAssistantDetectsOemVoiceInteractionWhenAssistantKeyIsBlank() {
        val status = DefaultAssistantManager.resolveStatus(
            packageName = "ai.skydive.agent",
            roleSupported = true,
            roleHeld = false,
            secureAssistant = "",
            voiceInteractionService = "ai.skydive.agent/.assistant.JarvisVoiceInteractionService"
        )
        assertTrue(status.isDefault)
        assertTrue(status.voiceInteractionActive)
    }

    @Test
    fun instantIntentRouterSupportsMapsNavigationDialerAndBengaliApps() {
        val nav = InstantIntentRouter.parseAction("navigate to Howrah Station")
        assertNotNull(nav)
        assertEquals("maps_navigate", nav!!.kind)
        assertEquals("howrah station", nav.target)

        val dial = InstantIntentRouter.parseAction("call +91 9876543210")
        assertNotNull(dial)
        assertEquals("dial_number", dial!!.kind)
        assertEquals("+919876543210", dial.target)

        val fb = InstantIntentRouter.parseAction("ফেসবুক খোলো")
        assertNotNull(fb)
        assertEquals("app", fb!!.kind)
        assertEquals("com.facebook.katana", fb.target)

        val maps = InstantIntentRouter.parseAction("ম্যাপস খোলো")
        assertNotNull(maps)
        assertEquals("app", maps!!.kind)
        assertEquals("com.google.android.apps.maps", maps.target)

        assertNull(InstantIntentRouter.parseAction("don't open facebook"))
    }

    @Test
    fun screenTargetResolverSupportsBengaliAliases() {
        assertEquals("reels", ScreenTargetResolver.canonicalAlias("রিলস"))
        assertEquals("messages", ScreenTargetResolver.canonicalAlias("মেসেজ"))
        assertEquals("send", ScreenTargetResolver.canonicalAlias("পাঠান"))
        assertEquals("directions", ScreenTargetResolver.canonicalAlias("নেভিগেশন"))
    }

    @Test
    fun intelligenceSummariesAreScopeHonestAndNeverFabricateData() {
        val permReq = UsageIntelligenceManager.formatSummary(UsageSummaryResult.PermissionRequired, bengali = true)
        assertTrue(permReq.contains("Usage Access"))

        val emptyUsage = UsageIntelligenceManager.formatSummary(UsageSummaryResult.Empty(UsagePeriod.LAST_7_DAYS, 0L), bengali = true)
        assertTrue(emptyUsage.contains("পাওয়া যায়নি"))

        val appSnap = AppInventorySnapshot(
            apps = emptyList(),
            visibleCount = 42,
            userAppCount = 30,
            systemAppCount = 12,
            scannedAtMs = 0L,
            scopeNote = AppInventoryManager.VISIBLE_SCOPE_NOTE
        )
        val appBn = AppInventoryManager.formatSummary(appSnap, bengali = true)
        assertTrue(appBn.contains("42"))
        assertTrue(appBn.contains("দৃশ্যমান"))

        val fileSnap = FileInventorySnapshot(
            totalAccessibleCount = 10,
            imagesCount = 5,
            videoCount = 2,
            audioCount = 1,
            docsCount = 2,
            recentSamples = emptyList(),
            scannedAtMs = 0L,
            scopeNote = FileInventoryManager.SCOPED_NOTE
        )
        val fileEn = FileInventoryManager.formatSummary(fileSnap, bengali = false)
        assertTrue(fileEn.contains("accessible"))
        assertFalse(fileEn.contains("all files on phone", ignoreCase = true))
    }
}
