package ai.skydive.agent

import ai.skydive.agent.brain.SourceIllustration
import ai.skydive.agent.capabilities.InstantIntentRouter
import ai.skydive.agent.core.VoiceLanguagePref
import ai.skydive.agent.service.SkydiveNotificationService
import ai.skydive.agent.ui.DEEP_PURIFY_CHAPTER_MS
import ai.skydive.agent.voice.JarvisLoudAudioEngine
import ai.skydive.agent.voice.SmartLocalBrain
import android.content.Context
import android.content.Intent
import android.speech.RecognitionService
import androidx.test.core.app.ApplicationProvider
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
class AssistantAndVoiceEnhancementsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun recognitionServiceResolvesAndVoiceInteractionXmlPointsToIt() {
        val intent = Intent(RecognitionService.SERVICE_INTERFACE).setPackage(context.packageName)
        val resolved = context.packageManager.queryIntentServices(intent, 0)
        assertTrue(
            "DeepxRecognitionService must handle android.speech.RecognitionService",
            resolved.any { it.serviceInfo.name.endsWith("DeepxRecognitionService") }
        )

        val parser = context.resources.getXml(R.xml.voice_interaction_service)
        var recognitionAttr = ""
        var event = parser.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (event == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "voice-interaction-service") {
                recognitionAttr = parser.getAttributeValue(
                    "http://schemas.android.com/apk/res/android",
                    "recognitionService"
                ).orEmpty()
                break
            }
            event = parser.next()
        }
        assertEquals("ai.skydive.agent.assistant.DeepxRecognitionService", recognitionAttr)

        val recInfo = resolved.first { it.serviceInfo.name.endsWith("DeepxRecognitionService") }.serviceInfo
        val speechMeta = context.packageManager.getServiceInfo(
            android.content.ComponentName(recInfo.packageName, recInfo.name),
            android.content.pm.PackageManager.GET_META_DATA
        ).metaData
        assertNotNull("DeepxRecognitionService must expose android.speech metadata", speechMeta)
        assertEquals(R.xml.recognition_service, speechMeta.getInt("android.speech"))
    }

    @Test
    fun instantIntentRouterAndLocalBrainResolveBengaliAppLaunchesInstantly() {
        val ytMatch = InstantIntentRouter.parseAction("আমার জন্য ইউটিউব ওপেন কর")
        assertNotNull(ytMatch)
        assertEquals("youtube_home", ytMatch!!.kind)

        val fbMatch = InstantIntentRouter.parseAction("ফেসবুক ওপেন কর")
        assertNotNull(fbMatch)
        assertEquals("app", fbMatch!!.kind)
        assertEquals("com.facebook.katana", fbMatch.target)

        val waMatch = InstantIntentRouter.parseAction("দয়া করে হোয়াটসঅ্যাপ চালু করো")
        assertNotNull(waMatch)
        assertEquals("app", waMatch!!.kind)
        assertEquals("com.whatsapp", waMatch.target)

        assertNull(InstantIntentRouter.parseAction("ইউটিউব খুলো না"))
        assertNull(InstantIntentRouter.parseAction("ফেসবুক খোলার দরকার নেই"))

        assertEquals("YouTube", SmartLocalBrain.extractAppLaunchTarget("আমার জন্য ইউটিউব ওপেন কর"))
        assertEquals("Facebook", SmartLocalBrain.extractAppLaunchTarget("ফেসবুক ওপেন কর"))
    }

    @Test
    fun noiseThresholdRejectsBackgroundHumAndNotificationAnnouncementFormatsBilingually() {
        assertTrue(JarvisLoudAudioEngine.nearFieldSpeechThreshold(90.0) >= 460.0)
        assertTrue(JarvisLoudAudioEngine.nearFieldSpeechThreshold(300.0) >= 900.0)
        assertTrue(JarvisLoudAudioEngine.nearFieldSpeechThreshold(1200.0) <= 2400.0)

        assertEquals("bn-IN", VoiceLanguagePref.BN_IN.sttTag)

        val bnSpoken = SkydiveNotificationService.formatSpokenAnnouncement(
            appLabel = "WhatsApp",
            title = "Rahim",
            text = "কোথায় আছো?",
            languageTag = VoiceLanguagePref.BN_IN.sttTag
        )
        assertTrue(bnSpoken.contains("WhatsApp থেকে"))
        assertTrue(bnSpoken.contains("Rahim"))

        val enSpoken = SkydiveNotificationService.formatSpokenAnnouncement(
            appLabel = "Gmail",
            title = "Meeting",
            text = "Starts in 10 mins",
            languageTag = VoiceLanguagePref.EN_IN.sttTag
        )
        assertTrue(enSpoken.startsWith("New notification from Gmail"))
    }

    @Test
    fun deepPurifyVerificationShowcaseIsExactFiveMinutes() {
        assertEquals(16, DEEP_PURIFY_CHAPTER_MS.size)
        assertEquals(300_000L, DEEP_PURIFY_CHAPTER_MS.sum())
    }

    @Test
    fun sourceIllustrationMetadataAllExtractsMultiplePublicPhotosWhileFilteringNoise() {
        val html = """
            <html><head>
              <meta property="og:image" content="https://cdn.example.org/hero.jpg" />
              <meta name="twitter:image" content="/banner.png" />
            </head><body>
              <img src="https://cdn.example.org/photo1.jpg" />
              <img data-src="https://cdn.example.org/photo2.webp" />
              <img src="https://cdn.example.org/logo.png" />
              <img src="https://cdn.example.org/icon.svg" />
              <img src="https://127.0.0.1/private.jpg" />
              <img src="/gallery/pic3.jpeg" />
            </body></html>
        """.trimIndent()
        val found = SourceIllustration.metadataAll(html, "https://example.org/article", maxCount = 8)
        assertTrue(found.contains("https://cdn.example.org/hero.jpg"))
        assertTrue(found.contains("https://example.org/banner.png"))
        assertTrue(found.contains("https://cdn.example.org/photo1.jpg"))
        assertTrue(found.contains("https://cdn.example.org/photo2.webp"))
        assertTrue(found.contains("https://example.org/gallery/pic3.jpeg"))
        assertFalse(found.any { it.contains("logo") || it.contains("icon") || it.contains("127.0.0.1") })
    }
}
