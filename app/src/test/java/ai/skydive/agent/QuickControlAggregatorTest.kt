package ai.skydive.agent

import ai.skydive.agent.ui.QuickControlAggregator
import ai.skydive.agent.ui.QuickControlId
import ai.skydive.agent.ui.QuickControlInput
import ai.skydive.agent.ui.QuickStatusTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickControlAggregatorTest {

    private fun fullInput(
        screenControlBuild: Boolean = true,
        micGranted: Boolean = true,
        voiceActive: Boolean = false,
        voiceOrbState: String = QuickControlAggregator.ORB_IDLE,
        accessibilityEnabled: Boolean = true,
        accessibilityConnected: Boolean = true,
        overlayPermission: Boolean = true,
        overlayRunning: Boolean = false,
        notificationsGranted: Boolean = true,
        assistantDefault: Boolean = true,
        assistantSupported: Boolean = true,
        networkConnected: Boolean = true,
        serviceRunning: Boolean = true,
        brainLive: Boolean = true,
        wakePhraseEnabled: Boolean = false
    ) = QuickControlInput(
        screenControlBuild = screenControlBuild,
        micGranted = micGranted,
        voiceActive = voiceActive,
        voiceOrbState = voiceOrbState,
        accessibilityEnabled = accessibilityEnabled,
        accessibilityConnected = accessibilityConnected,
        overlayPermission = overlayPermission,
        overlayRunning = overlayRunning,
        notificationsGranted = notificationsGranted,
        assistantDefault = assistantDefault,
        assistantSupported = assistantSupported,
        networkConnected = networkConnected,
        serviceRunning = serviceRunning,
        brainLive = brainLive,
        wakePhraseEnabled = wakePhraseEnabled
    )

    private fun QuickControlInput.item(id: String) = requireNotNull(
        QuickControlAggregator.aggregate(this).items.firstOrNull { it.id == id }
    ) { "Missing tile $id" }

    @Test fun sideloadReportsEveryRequiredStatus() {
        val state = QuickControlAggregator.aggregate(fullInput())
        val ids = state.items.map { it.id }.toSet()
        for (required in listOf(
            QuickControlId.MICROPHONE,
            QuickControlId.SCREEN_CONTROL,
            QuickControlId.OVERLAY,
            QuickControlId.ASSISTANT,
            QuickControlId.AI_ENGINE,
            QuickControlId.INTERNET,
            QuickControlId.SKYDIVE_ENGINE,
            QuickControlId.NOTIFICATIONS
        )) {
            assertTrue("Missing $required", required in ids)
        }
        assertEquals(state.items.size, ids.size)
        assertTrue(state.coreReady)
        assertEquals(100, state.readinessPercent)
    }

    @Test fun coreReadinessReflectsRealPermissions() {
        assertFalse(QuickControlAggregator.aggregate(fullInput(micGranted = false)).coreReady)
        assertFalse(QuickControlAggregator.aggregate(fullInput(accessibilityEnabled = false, accessibilityConnected = false)).coreReady)
        assertFalse(QuickControlAggregator.aggregate(fullInput(overlayPermission = false)).coreReady)
        assertTrue(QuickControlAggregator.aggregate(fullInput(assistantDefault = false)).coreReady)
    }

    @Test fun tonesMatchLiveState() {
        val micMissing = fullInput(micGranted = false)
        assertEquals(QuickStatusTone.OFF, micMissing.item(QuickControlId.MICROPHONE).tone)
        assertEquals("Microphone needed", QuickControlAggregator.aggregate(micMissing).voiceHeadline)

        assertEquals(
            QuickStatusTone.ACTIVE,
            fullInput(accessibilityConnected = true).item(QuickControlId.SCREEN_CONTROL).tone
        )
        assertEquals(
            QuickStatusTone.WARN,
            fullInput(accessibilityEnabled = true, accessibilityConnected = false)
                .item(QuickControlId.SCREEN_CONTROL).tone
        )
        assertEquals(
            QuickStatusTone.OFF,
            fullInput(networkConnected = false).item(QuickControlId.INTERNET).tone
        )
        assertEquals(
            QuickStatusTone.WARN,
            fullInput(assistantDefault = false, assistantSupported = true)
                .item(QuickControlId.ASSISTANT).tone
        )
        assertEquals(
            QuickStatusTone.ACTIVE,
            fullInput(overlayRunning = true).item(QuickControlId.OVERLAY).tone
        )
    }

    @Test fun voiceOrbStatesProduceRealHeadlines() {
        assertEquals("Listening…", QuickControlAggregator.voiceHeadline(true, "LISTENING", true).first)
        assertEquals("Thinking…", QuickControlAggregator.voiceHeadline(true, "THINKING", true).first)
        assertEquals("Speaking…", QuickControlAggregator.voiceHeadline(true, "SPEAKING", true).first)
        assertEquals("Voice assistant off", QuickControlAggregator.voiceHeadline(false, "IDLE", true).first)
        assertEquals("Microphone needed", QuickControlAggregator.voiceHeadline(true, "LISTENING", false).first)
        assertEquals(QuickStatusTone.ACTIVE, QuickControlAggregator.voiceHeadline(true, "LISTENING", true).second)
    }

    @Test fun nonScreenControlFlavorOmitsInapplicableTiles() {
        val state = QuickControlAggregator.aggregate(fullInput(screenControlBuild = false))
        val ids = state.items.map { it.id }.toSet()
        assertFalse(QuickControlId.SCREEN_CONTROL in ids)
        assertFalse(QuickControlId.OVERLAY in ids)
        assertTrue(state.coreReady)
        assertFalse(QuickControlAggregator.aggregate(
            fullInput(screenControlBuild = false, micGranted = false)
        ).coreReady)
    }
}
