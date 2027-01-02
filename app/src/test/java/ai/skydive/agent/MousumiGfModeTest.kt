package ai.skydive.agent

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ai.skydive.agent.core.AgentPrefs
import ai.skydive.agent.core.GfModeSwitch
import ai.skydive.agent.core.MousumiGfMood
import ai.skydive.agent.core.MousumiGfMoodState
import ai.skydive.agent.core.MousumiGfPersonaEngine
import ai.skydive.agent.service.McpState
import ai.skydive.agent.voice.SmartLocalBrain
import ai.skydive.agent.voice.WakePhraseDetector
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MousumiGfModeTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        AgentPrefs.setUserName(context, "")
        AgentPrefs.setGfModeActive(context, false)
        McpState.setGfModeActive(false)
        McpState.updateGfMoodState(MousumiGfMoodState())
    }

    @After
    fun tearDown() {
        AgentPrefs.setUserName(context, "")
        AgentPrefs.setGfModeActive(context, false)
        McpState.setGfModeActive(false)
        McpState.updateGfMoodState(MousumiGfMoodState())
    }

    @Test
    fun appNameAndDefaultAnupSonaIdentityHold() {
        assertEquals("Mousumi", context.getString(R.string.app_name))
        assertEquals("Anup Sona", AgentPrefs.getUserDisplayOrDefaultName(context))

        // Legacy default "Lucky" automatically resolves to Anup Sona
        AgentPrefs.setUserName(context, "Lucky")
        assertEquals("Anup Sona", AgentPrefs.getUserDisplayOrDefaultName(context))

        AgentPrefs.setUserName(context, "Anup")
        assertEquals("Anup", AgentPrefs.getUserDisplayOrDefaultName(context))
    }

    @Test
    fun modeSwitchDetectsBengaliAndEnglishGfAndNormalPhrases() {
        assertEquals(GfModeSwitch.ENTER_GF, MousumiGfPersonaEngine.detectModeSwitch("gf মোড on কর"))
        assertEquals(GfModeSwitch.ENTER_GF, MousumiGfPersonaEngine.detectModeSwitch("আমার মৌসুমি কে ডাক"))
        assertEquals(GfModeSwitch.ENTER_GF, MousumiGfPersonaEngine.detectModeSwitch("আমার মৌসুমীকে ডাক"))
        assertEquals(GfModeSwitch.ENTER_GF, MousumiGfPersonaEngine.detectModeSwitch("Call my Mousumi"))
        assertEquals(GfModeSwitch.ENTER_GF, MousumiGfPersonaEngine.detectModeSwitch("GF mode on"))

        assertEquals(GfModeSwitch.EXIT_GF, MousumiGfPersonaEngine.detectModeSwitch("নরমাল মোড অন কর"))
        assertEquals(GfModeSwitch.EXIT_GF, MousumiGfPersonaEngine.detectModeSwitch("gf মোড বন্ধ কর"))
        assertEquals(GfModeSwitch.EXIT_GF, MousumiGfPersonaEngine.detectModeSwitch("Normal mode on"))
        assertEquals(null, MousumiGfPersonaEngine.detectModeSwitch("open youtube"))
    }

    @Test
    fun gfModeActivationMoodPunishmentAndApologyResolutionWorkEndToEnd() {
        val enterReply = MousumiGfPersonaEngine.applyModeSwitch(context, GfModeSwitch.ENTER_GF)
        assertTrue(McpState.gfModeActive.value)
        assertTrue(AgentPrefs.isGfModeActive(context))
        assertTrue(enterReply.contains("অনুপ সোনা") || enterReply.contains("Anup Sona"))
        assertTrue(enterReply.contains("Anup H4X"))

        // Harsh / rude cue triggers ANGRY/PUNISHING mood and assigns punishment
        val punishReply = MousumiGfPersonaEngine.generateLocalGfReply(context, "চুপ কর বিরক্ত")
        val afterPunish = McpState.gfMoodState.value
        assertEquals(MousumiGfMood.PUNISHING, afterPunish.mood)
        assertTrue(afterPunish.activePunishment.isNotBlank())
        assertTrue(afterPunish.punishmentRemaining > 0)
        assertTrue(punishReply.contains("শাস্তি") || punishReply.contains("সরি"))

        // Apologies melt the punishment countdown back to LOVING
        val targetCount = afterPunish.punishmentRemaining
        for (i in 1..targetCount) {
            MousumiGfPersonaEngine.generateLocalGfReply(context, "সরি সোনা, আই লাভ ইউ মৌসুমি")
        }
        val cleared = McpState.gfMoodState.value
        assertEquals("", cleared.activePunishment)
        assertEquals(0, cleared.punishmentRemaining)
        assertEquals(MousumiGfMood.LOVING, cleared.mood)

        // Switching back to Normal Mode restores clean assistant state
        MousumiGfPersonaEngine.applyModeSwitch(context, GfModeSwitch.EXIT_GF)
        assertFalse(McpState.gfModeActive.value)
        assertFalse(AgentPrefs.isGfModeActive(context))
    }

    @Test
    fun smartLocalBrainSwitchesGfModeInstantlyAndRespectsPromptPersona() {
        val enterOut = SmartLocalBrain.tryInstantSmallTalk(context, "আমার মৌসুমি কে ডাক")
        assertTrue(enterOut != null && McpState.gfModeActive.value)

        val livePrompt = MousumiGfPersonaEngine.buildGfLiveSystemPrompt(
            context = context,
            userName = "Anup Sona"
        )
        assertTrue(livePrompt.contains("Anup H4X"))
        assertTrue(livePrompt.contains("Anup Sona"))
        assertTrue(livePrompt.contains("GF"))

        val exitOut = SmartLocalBrain.tryInstantSmallTalk(context, "gf মোড বন্ধ কর")
        assertTrue(exitOut != null && !McpState.gfModeActive.value)
    }

    @Test
    fun wakePhraseDetectorRecognizesMousumiInEnglishBanglaAndHindi() {
        assertEquals(
            WakePhraseDetector.Gate.Accept("ইউটিউব খোলো"),
            WakePhraseDetector.gate("ওই মৌসুমি ইউটিউব খোলো")
        )
        assertEquals(WakePhraseDetector.Gate.WakeOnly, WakePhraseDetector.gate("মৌসুমি"))
        assertEquals(
            WakePhraseDetector.Gate.Accept("open Chrome"),
            WakePhraseDetector.gate("Hey Mousumi, open Chrome")
        )
        assertEquals(
            WakePhraseDetector.Gate.Accept("अलार्म लगाओ"),
            WakePhraseDetector.gate("मौसुमी अलार्म लगाओ")
        )
        assertEquals(
            WakePhraseDetector.Gate.Ignore,
            WakePhraseDetector.gate("আজকে আবহাওয়া কেমন")
        )
    }

    @Test
    fun smartLocalBrainAnswersMousumiCallsInstantlyInBengali() {
        val presenceReply = SmartLocalBrain.tryInstantSmallTalk(context, "মৌসুমি শুনছো")
        assertTrue(presenceReply != null && presenceReply.handled)
        assertTrue(presenceReply!!.fastSpeech)
        assertTrue(
            presenceReply.reply.contains("Anup") ||
                presenceReply.reply.contains("অনুপ") ||
                presenceReply.reply.contains("শুন")
        )

        val callReply = SmartLocalBrain.tryInstantSmallTalk(context, "ওই মৌসুমি")
        assertTrue(callReply != null && callReply.handled)
        assertTrue(callReply!!.fastSpeech)
        assertTrue(
            callReply.reply.contains("Anup") ||
                callReply.reply.contains("অনুপ") ||
                callReply.reply.contains("শুন")
        )
    }
}
