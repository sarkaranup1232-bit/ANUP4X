package ai.skydive.agent

import ai.skydive.agent.assistant.DefaultAssistantManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultAssistantStatusTest {

    @Test fun roleHeldMeansDefault() {
        val status = DefaultAssistantManager.resolveStatus(
            packageName = "ai.skydive.agent",
            roleSupported = true,
            roleHeld = true,
            secureAssistant = "com.google.android.googlequicksearchbox/.Search",
            voiceInteractionService = null
        )
        assertTrue(status.isDefault)
        assertTrue(status.roleSupported)
        assertFalse(status.voiceInteractionActive)
    }

    @Test fun secureAssistantSettingAlsoIndicatesDefault() {
        val status = DefaultAssistantManager.resolveStatus(
            packageName = "ai.skydive.agent",
            roleSupported = true,
            roleHeld = false,
            secureAssistant = "ai.skydive.agent/.assistant.JarvisVoiceInteractionService",
            voiceInteractionService = "ai.skydive.agent/.assistant.JarvisVoiceInteractionService"
        )
        assertTrue(status.isDefault)
        assertTrue(status.voiceInteractionActive)
    }

    @Test fun otherAppAsAssistantIsNotDefault() {
        val status = DefaultAssistantManager.resolveStatus(
            packageName = "ai.skydive.agent",
            roleSupported = true,
            roleHeld = false,
            secureAssistant = "com.google.android.googlequicksearchbox/.Search",
            voiceInteractionService = "ai.skydive.agent/.assistant.JarvisVoiceInteractionService"
        )
        assertFalse(status.isDefault)
        assertTrue(status.voiceInteractionActive)
        assertEquals("com.google.android.googlequicksearchbox/.Search", status.currentAssistant)
    }

    @Test fun roleUnsupportedOnOlderAndroid() {
        val status = DefaultAssistantManager.resolveStatus(
            packageName = "ai.skydive.agent",
            roleSupported = false,
            roleHeld = false,
            secureAssistant = null,
            voiceInteractionService = null
        )
        assertFalse(status.isDefault)
        assertFalse(status.roleSupported)
    }
}
