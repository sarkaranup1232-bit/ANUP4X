package ai.skydive.agent.assistant

import ai.skydive.agent.MainActivity
import ai.skydive.agent.VoiceLaunch
import ai.skydive.agent.brain.BriefingRequest
import ai.skydive.agent.brain.JarvisCommandRouter
import ai.skydive.agent.core.AgentPrefs
import ai.skydive.agent.core.JarvisPolicy
import ai.skydive.agent.holo.SkydiveWebResearchEngine
import ai.skydive.agent.service.McpState
import ai.skydive.agent.service.VoiceOrbState
import ai.skydive.agent.voice.VoiceAssistantEngine
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Rect
import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * System Default Digital Assistant entry point.
 *
 * The Android OS binds this service (protected by BIND_VOICE_INTERACTION) when the user selects
 * Deepx as their Default Digital Assistant. [JarvisVoiceInteractionSessionService] spawns a
 * dedicated lightweight floating Skydive session window right over the Home screen or foreground
 * app without forcing the user inside [MainActivity].
 */
class JarvisVoiceInteractionService : VoiceInteractionService() {
    override fun onReady() {
        super.onReady()
    }
}

/** Creates a fresh [JarvisVoiceInteractionSession] for every assistant gesture. */
class JarvisVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession =
        JarvisVoiceInteractionSession(this)
}

/**
 * Owns the Lifecycle, SavedStateRegistry, and ViewModelStore needed for Jetpack Compose
 * to render cleanly inside an Android [VoiceInteractionSession] window without an Activity.
 */
private class SessionViewTreeOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val viewModelStore: ViewModelStore = ViewModelStore()

    private var created = false

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    fun attachTo(view: View) {
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
        view.setViewTreeViewModelStoreOwner(this)
    }

    fun moveToCreated() {
        if (!created) {
            created = true
            savedStateController.performAttach()
            savedStateController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        }
    }

    fun moveToResumed() {
        moveToCreated()
        if (lifecycleRegistry.currentState < Lifecycle.State.STARTED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }
        if (lifecycleRegistry.currentState < Lifecycle.State.RESUMED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
    }

    fun moveToStopped() {
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
    }

    fun moveToDestroyed() {
        moveToStopped()
        if (created && lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        viewModelStore.clear()
    }
}

/**
 * Floating Skydive Digital Assistant UI over the Home screen / active app.
 *
 * Key anti-freeze design:
 * 1. Renders directly inside [VoiceInteractionSession.onCreateContentView] instead of launching
 *    [MainActivity] (so the user stays on their Home screen or current app).
 * 2. Reports ONLY the floating sheet's exact bounding box in [onComputeInsets] using
 *    [VoiceInteractionSession.Insets.TOUCHABLE_INSETS_REGION], so all touches outside the sheet
 *    pass directly through to the Home screen / underlying app with zero freeze.
 * 3. Supports live voice, typed prompts, and Skydive-style website research with verified photos
 *    and clickable sources directly inside the floating visor sheet.
 */
class JarvisVoiceInteractionSession(context: Context) : VoiceInteractionSession(context) {

    companion object {
        internal fun shouldAutoStartListening(
            hasMicPermission: Boolean,
            aiConsentAccepted: Boolean,
            sleeping: Boolean,
            inLiveCall: Boolean
        ): Boolean = hasMicPermission && aiConsentAccepted && !sleeping && !inLiveCall

        internal fun computeTouchableInsetsRect(
            sheetBounds: Rect?,
            rootWidth: Int,
            rootHeight: Int
        ): Rect {
            if (sheetBounds != null && !sheetBounds.isEmpty && sheetBounds.width() > 0 && sheetBounds.height() > 0) {
                return Rect(sheetBounds)
            }
            if (rootWidth > 0 && rootHeight > 0) {
                val topFallback = (rootHeight * 0.45f).toInt().coerceIn(0, rootHeight)
                return Rect(0, topFallback, rootWidth, rootHeight)
            }
            return Rect()
        }
    }

    private val viewTreeOwner = SessionViewTreeOwner()
    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val uiState = MutableStateFlow(SkydiveAssistantSheetState())

    private var rootContainer: FrameLayout? = null
    private var sheetBounds: Rect? = null
    private var researchJob: Job? = null
    private var commandJob: Job? = null
    private var stateSyncJob: Job? = null
    private var dossierSyncJob: Job? = null
    private var startedMicInSession = false
    private var lastObservedDossierId: String? = null

    override fun onCreate() {
        super.onCreate()
        viewTreeOwner.moveToCreated()
    }

    override fun onCreateContentView(): View {
        viewTreeOwner.moveToCreated()
        val container = FrameLayout(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.TRANSPARENT)
        }
        viewTreeOwner.attachTo(container)

        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.BOTTOM
            )
            setContent {
                val state by uiState.collectAsState()
                val paletteId by McpState.colorPalette.collectAsState()
                val fontPresetId by McpState.fontPreset.collectAsState()

                SkydiveAssistantOverlayRoot(
                    state = state,
                    paletteId = paletteId,
                    fontPresetId = fontPresetId,
                    onDismiss = ::dismissSession,
                    onOpenFullApp = ::openMainActivityExplicitly,
                    onSetupPermissions = ::openMainActivityExplicitly,
                    onToggleMic = ::toggleMicrophoneInSession,
                    onSubmitQuery = ::submitQuery,
                    onSpeakSummary = ::speakSummaryInSession,
                    onStopSpeech = ::stopSpeechInSession,
                    onClearResearch = ::clearResearchResult,
                    onSheetBoundsPx = ::updateSheetBounds
                )
            }
        }
        container.addView(composeView)
        rootContainer = container
        return container
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val root = rootContainer
        val rect = computeTouchableInsetsRect(
            sheetBounds = sheetBounds,
            rootWidth = root?.width ?: 0,
            rootHeight = root?.height ?: 0
        )
        outInsets.contentInsets.set(0, 0, 0, 0)
        if (!rect.isEmpty) {
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
            outInsets.touchableRegion.set(rect)
        } else {
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_CONTENT
        }
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        JarvisPolicy.wake(context)
        McpState.setAssistantSheetVisible(true)
        viewTreeOwner.moveToResumed()

        runCatching {
            window?.window?.apply {
                setBackgroundDrawableResource(android.R.color.transparent)
                androidx.core.view.WindowCompat.setDecorFitsSystemWindows(this, false)
                clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            }
        }

        val micGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val aiConsent = AgentPrefs.isAiConsentAccepted(context)

        uiState.value = uiState.value.copy(
            visible = true,
            micGranted = micGranted,
            aiConsentAccepted = aiConsent,
            caption = if (micGranted && aiConsent) "শুনছি… কিছু বলুন বা ওয়েবসাইট রিসার্চ লিখুন" else McpState.caption.value
        )

        startObservingSharedState()

        if (shouldAutoStartListening(
                hasMicPermission = micGranted,
                aiConsentAccepted = aiConsent,
                sleeping = JarvisPolicy.sleeping,
                inLiveCall = McpState.isInLiveCall.value
            )
        ) {
            rootContainer?.post {
                if (McpState.assistantSheetVisible.value && !startedMicInSession) {
                    runCatching {
                        val (_, engine) = VoiceAssistantEngine.getShared(context)
                        engine.startListeningFromOverlay()
                        startedMicInSession = true
                    }
                }
            }
        }
    }

    override fun onHide() {
        cleanupActiveSessionWork()
        viewTreeOwner.moveToStopped()
        super.onHide()
    }

    override fun onCloseSystemDialogs() {
        super.onCloseSystemDialogs()
        dismissSession()
    }

    override fun onBackPressed() {
        if (uiState.value.researchResult != null || uiState.value.isResearching) {
            clearResearchResult()
            return
        }
        dismissSession()
    }

    override fun onDestroy() {
        cleanupActiveSessionWork()
        viewTreeOwner.moveToDestroyed()
        sessionScope.cancel()
        rootContainer = null
        super.onDestroy()
    }

    internal fun updateSheetBounds(rect: Rect) {
        if (rect.isEmpty || rect == sheetBounds) return
        sheetBounds = Rect(rect)
        rootContainer?.requestLayout()
    }

    internal fun currentTouchableRect(): Rect = computeTouchableInsetsRect(
        sheetBounds = sheetBounds,
        rootWidth = rootContainer?.width ?: 0,
        rootHeight = rootContainer?.height ?: 0
    )

    private fun startObservingSharedState() {
        stateSyncJob?.cancel()
        stateSyncJob = sessionScope.launch {
            kotlinx.coroutines.flow.combine(
                McpState.orbState,
                McpState.caption,
                McpState.micRmsDb
            ) { orb, caption, rms ->
                Triple(orb, caption, rms)
            }.collectLatest { (orb, caption, rms) ->
                uiState.value = uiState.value.copy(
                    orbState = orb,
                    isListening = orb == VoiceOrbState.LISTENING,
                    isSpeaking = orb == VoiceOrbState.SPEAKING,
                    micRms = rms,
                    caption = caption.ifBlank { uiState.value.caption }
                )
            }
        }

        lastObservedDossierId = McpState.holoDossier.value?.id
        dossierSyncJob?.cancel()
        dossierSyncJob = sessionScope.launch {
            McpState.holoDossier.collectLatest { dossier ->
                if (dossier == null || dossier.id == lastObservedDossierId) return@collectLatest
                if (dossier.brief?.presentable == false) {
                    uiState.value = uiState.value.copy(
                        isResearching = true,
                        researchProgressLabel = dossier.brief.stage.ifBlank { "ওয়েবসাইট ও ছবি খোঁজা হচ্ছে…" }
                    )
                    return@collectLatest
                }
                lastObservedDossierId = dossier.id
                val hydrated = SkydiveWebResearchEngine.fromHoloDossier(dossier)
                uiState.value = uiState.value.copy(
                    isResearching = false,
                    researchProgressLabel = "",
                    researchResult = hydrated
                )
            }
        }
    }

    private fun toggleMicrophoneInSession() {
        val micGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val aiConsent = AgentPrefs.isAiConsentAccepted(context)
        uiState.value = uiState.value.copy(micGranted = micGranted, aiConsentAccepted = aiConsent)
        if (!micGranted || !aiConsent) {
            openMainActivityExplicitly()
            return
        }
        runCatching {
            val (_, engine) = VoiceAssistantEngine.getShared(context)
            if (uiState.value.isListening) {
                engine.stopListening()
                startedMicInSession = false
            } else {
                engine.startListeningFromOverlay()
                startedMicInSession = true
            }
        }
    }

    private fun submitQuery(rawQuery: String) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return

        if (SkydiveWebResearchEngine.isWebResearchQuery(query) || BriefingRequest.parse(query) != null) {
            runWebResearchInSession(query)
        } else {
            runDeviceOrAssistantCommand(query)
        }
    }

    private fun runWebResearchInSession(query: String) {
        researchJob?.cancel()
        commandJob?.cancel()
        runCatching { VoiceAssistantEngine.getShared(context).second.bargeIn() }

        researchJob = sessionScope.launch {
            uiState.value = uiState.value.copy(
                isResearching = true,
                researchProgressLabel = "ওয়েবসাইট ও ছবি খোঁজা হচ্ছে…",
                caption = query
            )
            val result = SkydiveWebResearchEngine.researchForSkydive(
                context = context,
                rawQuery = query,
                onProgress = { label ->
                    uiState.value = uiState.value.copy(researchProgressLabel = label)
                }
            )
            if (result.isSuccess) {
                val dossier = result.toHoloDossier()
                lastObservedDossierId = dossier.id
                McpState.setHoloDossier(dossier)
            }
            uiState.value = uiState.value.copy(
                isResearching = false,
                researchProgressLabel = "",
                researchResult = result,
                caption = result.headlineSummary.ifBlank { result.errorMessage ?: query }
            )
        }
    }

    private fun runDeviceOrAssistantCommand(query: String) {
        commandJob?.cancel()
        researchJob?.cancel()
        commandJob = sessionScope.launch(Dispatchers.IO) {
            val (backend, engine) = VoiceAssistantEngine.getShared(context)
            JarvisCommandRouter.handle(
                context = context,
                backend = backend,
                rawText = query,
                source = "assistant",
                callbacks = object : JarvisCommandRouter.Callbacks {
                    override val speakReply: Boolean = true
                    override fun onBargeIn() = engine.bargeIn()
                    override fun onSpeak(text: String, fastLocal: Boolean) = engine.speak(text, fastLocal = fastLocal)
                    override fun onEnqueueSpeak(text: String, fastLocal: Boolean) = engine.enqueueSpeak(text, fastLocal = fastLocal)
                }
            )
        }
    }

    private fun speakSummaryInSession(text: String) {
        runCatching {
            VoiceAssistantEngine.getShared(context).second.speak(text, fastLocal = false)
        }
    }

    private fun stopSpeechInSession() {
        runCatching {
            VoiceAssistantEngine.getShared(context).second.bargeIn()
        }
    }

    private fun clearResearchResult() {
        researchJob?.cancel()
        uiState.value = uiState.value.copy(
            isResearching = false,
            researchProgressLabel = "",
            researchResult = null
        )
    }

    private fun openMainActivityExplicitly() {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_ASSIST
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        VoiceLaunch.authorize(intent)
        runCatching { context.startActivity(intent) }
        dismissSession()
    }

    internal fun dismissSession() {
        cleanupActiveSessionWork()
        uiState.value = uiState.value.copy(visible = false)
        runCatching { hide() }
        runCatching { finish() }
    }

    private fun cleanupActiveSessionWork() {
        researchJob?.cancel()
        researchJob = null
        commandJob?.cancel()
        commandJob = null
        stateSyncJob?.cancel()
        stateSyncJob = null
        dossierSyncJob?.cancel()
        dossierSyncJob = null
        McpState.setAssistantSheetVisible(false)
        if (startedMicInSession && !McpState.isInLiveCall.value) {
            startedMicInSession = false
            runCatching { VoiceAssistantEngine.getShared(context).second.stopListening() }
        }
    }
}
