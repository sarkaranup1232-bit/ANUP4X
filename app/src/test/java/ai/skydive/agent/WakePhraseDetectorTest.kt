package ai.skydive.agent

import ai.skydive.agent.voice.WakePhraseDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WakePhraseDetectorTest {

    @Test fun detectsEnglishAddressAndStripsCommand() {
        val decision = WakePhraseDetector.gate("Hey Jarvis, open YouTube")
        assertTrue(decision is WakePhraseDetector.Gate.Accept)
        assertEquals("open YouTube", (decision as WakePhraseDetector.Gate.Accept).command)

        val withOkay = WakePhraseDetector.gate("okay JARVIS set a timer")
        assertEquals("set a timer", (withOkay as WakePhraseDetector.Gate.Accept).command)
    }

    @Test fun detectsDeepXAliases() {
        val deepx = WakePhraseDetector.gate("DeepX, what's the battery?")
        assertEquals("what's the battery", (deepx as WakePhraseDetector.Gate.Accept).command)

        val combo = WakePhraseDetector.gate("Hey DeepX Jarvis open settings")
        assertEquals("open settings", (combo as WakePhraseDetector.Gate.Accept).command)
    }

    @Test fun detectsIndicScripts() {
        val hindi = WakePhraseDetector.gate("जार्विस, अलार्म सेट करो")
        assertTrue(hindi is WakePhraseDetector.Gate.Accept)
        assertTrue((hindi as WakePhraseDetector.Gate.Accept).command.contains("अलार्म"))

        val bangla = WakePhraseDetector.gate("জার্ভিস ইউটিউব খুলো")
        assertTrue(bangla is WakePhraseDetector.Gate.Accept)
        assertTrue((bangla as WakePhraseDetector.Gate.Accept).command.contains("ইউটিউব"))
    }

    @Test fun wakeOnlyDoesNotProduceACommand() {
        for (utterance in listOf("Jarvis", "Hey Jarvis", "ok DeepX", "जार्विस", "জার্ভিস")) {
            assertTrue(utterance, WakePhraseDetector.gate(utterance) is WakePhraseDetector.Gate.WakeOnly)
            assertEquals("", WakePhraseDetector.stripWakePhrase(utterance))
        }
    }

    @Test fun ambientSpeechWithoutWakeIsIgnored() {
        for (utterance in listOf("open YouTube", "what is the weather", "call mom", "", "  ")) {
            assertTrue(utterance, WakePhraseDetector.gate(utterance) is WakePhraseDetector.Gate.Ignore)
            assertFalse(WakePhraseDetector.containsWakePhrase(utterance))
        }
    }

    @Test fun noSubstringFalsePositives() {
        assertFalse(WakePhraseDetector.containsWakePhrase("this is jarvison"))
        assertFalse(WakePhraseDetector.containsWakePhrase("deepxtra battery"))
    }

    @Test fun trailingWakeIsStrippedToo() {
        val trimmed = WakePhraseDetector.gate("open YouTube jarvis")
        assertEquals("open YouTube", (trimmed as WakePhraseDetector.Gate.Accept).command)
    }
}
