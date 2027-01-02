package ai.skydive.agent

import ai.skydive.agent.assistant.JarvisVoiceInteractionSession
import ai.skydive.agent.brain.BriefMetric
import ai.skydive.agent.brain.BriefSource
import ai.skydive.agent.brain.BriefingRequest
import ai.skydive.agent.brain.RichExplanationHub
import ai.skydive.agent.holo.SkydivePhotoItem
import ai.skydive.agent.holo.SkydiveWebResearchEngine
import ai.skydive.agent.holo.SkydiveWebResearchResult
import ai.skydive.agent.service.McpState
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.service.voice.VoiceInteractionSession
import android.util.Base64
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SkydiveAssistantAndWebResearchTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        McpState.setAssistantSheetVisible(false)
    }

    @After
    fun tearDown() {
        McpState.setAssistantSheetVisible(false)
        McpState.clearHoloDossier()
    }

    @Test
    fun touchableInsetsStayBoundedToSheetNeverBlockingFullHomeScreen() {
        val measured = Rect(24, 980, 1056, 2180)
        val exact = JarvisVoiceInteractionSession.computeTouchableInsetsRect(measured, 1080, 2400)
        assertEquals(measured, exact)

        val fallback = JarvisVoiceInteractionSession.computeTouchableInsetsRect(null, 1080, 2000)
        assertTrue(fallback.top >= 900)
        assertEquals(2000, fallback.bottom)
        assertEquals(1080, fallback.right)
    }

    @Test
    fun autoStartListeningRequiresMicConsentAndAwakeIdleSession() {
        assertTrue(
            JarvisVoiceInteractionSession.shouldAutoStartListening(
                hasMicPermission = true,
                aiConsentAccepted = true,
                sleeping = false,
                inLiveCall = false
            )
        )
        assertFalse(
            JarvisVoiceInteractionSession.shouldAutoStartListening(
                hasMicPermission = false,
                aiConsentAccepted = true,
                sleeping = false,
                inLiveCall = false
            )
        )
        assertFalse(
            JarvisVoiceInteractionSession.shouldAutoStartListening(
                hasMicPermission = true,
                aiConsentAccepted = false,
                sleeping = false,
                inLiveCall = false
            )
        )
        assertFalse(
            JarvisVoiceInteractionSession.shouldAutoStartListening(
                hasMicPermission = true,
                aiConsentAccepted = true,
                sleeping = true,
                inLiveCall = false
            )
        )
    }

    @Test
    fun sessionContentViewAttachesLifecycleAndDoesNotRedirectIntoMainActivity() {
        val session = JarvisVoiceInteractionSession(context)
        val contentView = session.onCreateContentView()
        assertNotNull(contentView)
        assertNotNull(contentView.findViewTreeLifecycleOwner())
        assertNotNull(contentView.findViewTreeSavedStateRegistryOwner())
        assertNotNull(contentView.findViewTreeViewModelStoreOwner())
        assertNotNull(contentView.findViewTreeOnBackPressedDispatcherOwner())

        val insets = VoiceInteractionSession.Insets()
        val rect = Rect(20, 1100, 1060, 2100)
        session.updateSheetBounds(rect)
        session.onComputeInsets(insets)
        assertEquals(VoiceInteractionSession.Insets.TOUCHABLE_INSETS_REGION, insets.touchableInsets)
        assertEquals(rect, session.currentTouchableRect())

        val app = context as android.app.Application
        Shadows.shadowOf(app).clearStartedServices()
        // Verify no MainActivity intent was queued just by creating the floating assistant view
        assertNull(Shadows.shadowOf(app).nextStartedActivity)

        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        session.onDestroy()
        assertFalse(McpState.assistantSheetVisible.value)
    }

    @Test
    fun multiRegionTouchableInsetsAllowPassThroughInEmptyGaps() {
        val session = JarvisVoiceInteractionSession(context)
        val closeRect = Rect(930, 80, 1050, 200)
        val orbRect = Rect(260, 740, 820, 1300)
        val dockRect = Rect(48, 2040, 1032, 2240)
        val emptyRect = Rect(0, 0, 0, 0)

        session.updateTouchableRegions(listOf(closeRect, emptyRect, orbRect, dockRect))
        val insets = VoiceInteractionSession.Insets()
        session.onComputeInsets(insets)

        assertEquals(VoiceInteractionSession.Insets.TOUCHABLE_INSETS_REGION, insets.touchableInsets)
        val activeRegions = session.currentTouchableRegions()
        assertEquals(listOf(closeRect, orbRect, dockRect), activeRegions)
        assertTrue(JarvisVoiceInteractionSession.isPointInTouchableRegions(activeRegions, closeRect.centerX(), closeRect.centerY()))
        assertTrue(JarvisVoiceInteractionSession.isPointInTouchableRegions(activeRegions, orbRect.centerX(), orbRect.centerY()))
        assertTrue(JarvisVoiceInteractionSession.isPointInTouchableRegions(activeRegions, dockRect.centerX(), dockRect.centerY()))
        // Gaps between floating chrome must stay transparent to touches so Home screen remains interactive
        assertFalse(JarvisVoiceInteractionSession.isPointInTouchableRegions(activeRegions, 80, 400))
        assertFalse(JarvisVoiceInteractionSession.isPointInTouchableRegions(activeRegions, 120, 1600))
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        session.onDestroy()
    }

    @Test
    fun detectsAndExtractsBengaliAndEnglishWebResearchTopicsCleanly() {
        val bnPrompt = "সুন্দরবন ওয়েবসাইটে রিসার্চ করে তার ছবি সহকারে স্কাইড ড্রাইভ এর স্টাইলে দেখাও"
        assertTrue(SkydiveWebResearchEngine.isWebResearchQuery(bnPrompt))
        assertEquals("সুন্দরবন", SkydiveWebResearchEngine.extractResearchTopic(bnPrompt))

        val bnBrief = BriefingRequest.parse(bnPrompt)
        assertNotNull(bnBrief)
        assertEquals("bn", bnBrief?.language)
        assertTrue(bnBrief?.explicitVisual == true)
        assertEquals("সুন্দরবন", bnBrief?.subject)

        val enPrompt = "Research James Webb Space Telescope with photos in Skydive style"
        assertTrue(SkydiveWebResearchEngine.isWebResearchQuery(enPrompt))
        assertEquals("James Webb Space Telescope", SkydiveWebResearchEngine.extractResearchTopic(enPrompt))

        // Pure device control must stay on instant device router, not hijack into web research
        assertFalse(SkydiveWebResearchEngine.isWebResearchQuery("call mom"))
        assertFalse(SkydiveWebResearchEngine.isWebResearchQuery("open youtube"))
    }

    @Test
    fun sanitizesResearchUrlsAndDecodesDataUriImages() {
        assertEquals(
            "https://en.wikipedia.org/wiki/Sundarbans",
            SkydiveWebResearchEngine.sanitizeHttpsUrl("https://en.wikipedia.org/wiki/Sundarbans")
        )
        assertNull(SkydiveWebResearchEngine.sanitizeHttpsUrl("http://example.com/page"))
        assertNull(SkydiveWebResearchEngine.sanitizeHttpsUrl("javascript:alert(1)"))
        assertNull(SkydiveWebResearchEngine.sanitizeHttpsUrl("https://localhost/admin"))
        assertNull(SkydiveWebResearchEngine.sanitizeHttpsUrl("https://user:pass@example.com/secret"))

        // Encode a small real PNG bitmap into a data:image URI and verify RichExplanationHub decodes it
        val sample = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        assertTrue(sample.compress(Bitmap.CompressFormat.PNG, 100, out))
        val dataUri = "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)

        val decoded = RichExplanationHub.loadBitmap(dataUri, 128)
        assertNotNull(decoded)
        assertEquals(24, decoded?.width)

        val result = SkydiveWebResearchResult(
            query = "Sundarbans",
            topic = "Sundarbans",
            subtitle = "Mangrove forest",
            headlineSummary = "The Sundarbans is the largest mangrove forest in the world.",
            bullets = listOf("Located in the delta of the Padma, Meghna and Brahmaputra rivers."),
            heroMetric = "10,000 km²",
            heroUnit = "AREA",
            metrics = listOf(BriefMetric("Rivers", 3.0, "major")),
            photos = listOf(SkydivePhotoItem(dataUri, "Sundarbans delta", decoded)),
            sources = listOf(BriefSource("Wikipedia", "https://en.wikipedia.org/wiki/Sundarbans")),
            providerLabel = "Wikipedia · Wikimedia Commons"
        )
        val dossier = result.toHoloDossier()
        assertEquals("Sundarbans", dossier.title)
        assertEquals(1, dossier.photos.size)
        assertEquals("https://en.wikipedia.org/wiki/Sundarbans", dossier.sourceUrl)

        val loadedPhotos = runBlocking {
            SkydiveWebResearchEngine.loadSafeBitmaps(dossier.photos)
        }
        assertEquals(1, loadedPhotos.size)
        assertNotNull(loadedPhotos.first().bitmap)
    }
}
