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
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Region
import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.speech.RecognitionService
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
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
        // Keep onReady lightweight and crash-free: never call startForegroundService(microphone|specialUse)
        // from a cold background VoiceInteractionService bind on Android 12-16, or the OS may kill the
        // process and drop corner-swipe assistant activation.
        McpState.appendLog("Default assistant service ready")
    }

    override fun onLaunchVoiceAssistFromKeyguard() {
        runCatching {
            showSession(
                Bundle(),
                VoiceInteractionSession.SHOW_WITH_ASSIST or
                    VoiceInteractionSession.SHOW_WITH_SCREENSHOT
            )
        }.onFailure { err ->
            McpState.appendLog("Keyguard assistant launch failed: ${err.javaClass.simpleName}")
        }
    }

    override fun onGetSupportedVoiceActions(voiceActions: Set<String>): Set<String> {
        return voiceActions.toSet()
    }

    override fun onShutdown() {
        McpState.setAssistantSheetVisible(false)
        super.onShutdown()
    }
}

/**
 * Required Speech RecognitionService bound alongside [JarvisVoiceInteractionService] so Android 12–16
 * validates Mousumi in Digital Assistant settings without reverting to "None".
 */
class DeepxRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        val cb = listener ?: return
        val hasMic = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            runCatching { cb.error(android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) }
            return
        }
        runCatching {
            cb.readyForSpeech(Bundle())
            cb.beginningOfSpeech()
            VoiceAssistantEngine.getShared(applicationContext).second.startListeningFromOverlay()
            val results = Bundle().apply {
                putStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf(""))
            }
            cb.results(results)
        }.onFailure {
            runCatching { cb.error(android.speech.SpeechRecognizer.ERROR_CLIENT) }
        }
    }

    override fun onCancel(listener: Callback?) = Unit

    override fun onStopListening(listener: Callback?) {
        runCatching {
            VoiceAssistantEngine.getShared(applicationContext).second.stopListening()
        }
        runCatching { listener?.endOfSpeech() }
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
private class SessionViewTreeOwner(
    private val fallbackBackHandler: () -> Unit
) : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner, OnBackPressedDispatcherOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val viewModelStore: ViewModelStore = ViewModelStore()
    override val onBackPressedDispatcher: OnBackPressedDispatcher = OnBackPressedDispatcher {
        fallbackBackHandler()
    }

    private var created = false

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    fun attachTo(view: View) {
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
        view.setViewTreeViewModelStoreOwner(this)
        view.setViewTreeOnBackPressedDispatcherOwner(this)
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

        internal fun sanitizeTouchableRegions(rects: List<Rect>): List<Rect> =
            rects.filter { !it.isEmpty && it.width() > 0 && it.height() > 0 }.map { Rect(it) }

        internal fun isPointInTouchableRegions(rects: List<Rect>, x: Int, y: Int): Boolean =
            rects.any { it.contains(x, y) }
    }

    private val appCtx: Context = context.applicationContext ?: context
    private val viewTreeOwner = SessionViewTreeOwner(fallbackBackHandler = ::handleSessionBackFallback)
    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val uiState = MutableStateFlow(SkydiveAssistantSheetState())

    private var rootContainer: FrameLayout? = null
    private var sheetBounds: Rect? = null
    private var touchableRegions: List<Rect> = emptyList()
    private var researchJob: Job? = null
    private var commandJob: Job? = null
    private var stateSyncJob: Job? = null
    private var dossierSyncJob: Job? = null
    private var startedMicInSession = false
    private var lastObservedDossierId: String? = null

    override fun onCreate() {
        super.onCreate()
        setUiEnabled(true)
        setDisabledShowContext(0)
        viewTreeOwner.moveToCreated()
    }

    override fun onCreateContentView(): View {
        viewTreeOwner.moveToCreated()
        runCatching { window?.window?.decorView?.let { viewTreeOwner.attachTo(it) } }
        // Use the visual SoftInputWindow context on Android 12-16 instead of raw Service context
        // so Compose/WindowMetrics/Density resolve cleanly without non-visual context errors.
        val uiContext = runCatching { window?.context }.getOrNull() ?: context
        val container = FrameLayout(uiContext).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.TRANSPARENT)
        }
        viewTreeOwner.attachTo(container)

        val composeView = ComposeView(uiContext).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.FILL
            )
            viewTreeOwner.attachTo(this)
            setContent {
                val state by uiState.collectAsState()
                val paletteId by McpState.colorPalette.collectAsState()
                val fontPresetId by McpState.fontPreset.collectAsState()

                CompositionLocalProvider(LocalOnBackPressedDispatcherOwner provides viewTreeOwner) {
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
                        onSheetBoundsPx = ::updateSheetBounds,
                        onTouchableRegionsPx = ::updateTouchableRegions
                    )
                }
            }
        }
        container.addView(composeView)
        rootContainer = container
        return container
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val root = rootContainer
        val decor = runCatching { window?.window?.decorView }.getOrNull()
        val measuredW = root?.width?.takeIf { it > 0 } ?: decor?.width ?: 0
        val measuredH = root?.height?.takeIf { it > 0 } ?: decor?.height ?: 0
        val rect = computeTouchableInsetsRect(
            sheetBounds = sheetBounds,
            rootWidth = measuredW,
            rootHeight = measuredH
        )
        outInsets.contentInsets.set(0, 0, 0, 0)
        val extraRegions = sanitizeTouchableRegions(touchableRegions)
        if (extraRegions.isNotEmpty()) {
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
            outInsets.touchableRegion.set(extraRegions.first())
            for (i in 1 until extraRegions.size) {
                outInsets.touchableRegion.op(extraRegions[i], Region.Op.UNION)
            }
        } else if (!rect.isEmpty) {
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
            outInsets.touchableRegion.set(rect)
        } else {
            outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_CONTENT
        }
    }

    override fun onPrepareShow(args: Bundle?, showFlags: Int) {
        super.onPrepareShow(args, showFlags)
        setUiEnabled(true)
        configureSessionWindow()
    }

    private fun configureSessionWindow() {
        runCatching {
            window?.window?.apply {
                setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
                )
                setGravity(Gravity.FILL)
                setDimAmount(0f)
                setBackgroundDrawableResource(android.R.color.transparent)
                setFormat(PixelFormat.TRANSLUCENT)
                @Suppress("DEPRECATION")
                setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                val lp = attributes
                lp.width = WindowManager.LayoutParams.MATCH_PARENT
                lp.height = WindowManager.LayoutParams.MATCH_PARENT
                lp.gravity = Gravity.FILL
                lp.format = PixelFormat.TRANSLUCENT
                lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                attributes = lp
                addFlags(
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                )
                clearFlags(
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND or
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                )
                WindowCompat.setDecorFitsSystemWindows(this, false)
                viewTreeOwner.attachTo(decorView)
            }
        }.onFailure { err ->
            McpState.appendLog("Assistant window setup fallback: ${err.javaClass.simpleName}")
        }
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        setUiEnabled(true)
        JarvisPolicy.wake(appCtx)
        McpState.setAssistantSheetVisible(true)
        McpState.appendLog("Default assistant gesture triggered (flags=$showFlags)")
        viewTreeOwner.moveToResumed()
        configureSessionWindow()

        val micGranted = ContextCompat.checkSelfPermission(
            appCtx, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val aiConsent = AgentPrefs.isAiConsentAccepted(appCtx)

        sheetBounds = null
        touchableRegions = emptyList()
        startedMicInSession = false
        uiState.value = uiState.value.copy(
            visible = true,
            micGranted = micGranted,
            aiConsentAccepted = aiConsent,
            isResearching = false,
            researchProgressLabel = "",
            caption = if (micGranted && aiConsent) "শুনছি… কিছু বলুন বা ওয়েবসাইট রিসার্চ লিখুন" else McpState.caption.value
        )

        rootContainer?.let { root ->
            root.visibility = View.VISIBLE
            root.post {
                root.requestLayout()
                runCatching { window?.window?.decorView?.requestLayout() }
            }
        }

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
                        val (_, engine) = VoiceAssistantEngine.getShared(appCtx)
                        engine.startListeningFromOverlay()
                        startedMicInSession = true
                    }.onFailure { err ->
                        McpState.appendLog("Assistant mic auto-start deferred: ${err.javaClass.simpleName}")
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
        if (viewTreeOwner.onBackPressedDispatcher.hasEnabledCallbacks()) {
            viewTreeOwner.onBackPressedDispatcher.onBackPressed()
            return
        }
        handleSessionBackFallback()
    }

    private fun handleSessionBackFallback() {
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
        rootContainer?.let { root ->
            root.post {
                root.requestLayout()
                runCatching { window?.window?.decorView?.requestLayout() }
            }
        }
    }

    internal fun updateTouchableRegions(rects: List<Rect>) {
        val clean = sanitizeTouchableRegions(rects)
        if (clean == touchableRegions) return
        touchableRegions = clean
        rootContainer?.let { root ->
            root.post {
                root.requestLayout()
                runCatching { window?.window?.decorView?.requestLayout() }
            }
        }
    }

    internal fun currentTouchableRegions(): List<Rect> = touchableRegions.map { Rect(it) }

    internal fun currentTouchableRect(): Rect {
        val decor = runCatching { window?.window?.decorView }.getOrNull()
        return computeTouchableInsetsRect(
            sheetBounds = sheetBounds,
            rootWidth = rootContainer?.width?.takeIf { it > 0 } ?: decor?.width ?: 0,
            rootHeight = rootContainer?.height?.takeIf { it > 0 } ?: decor?.height ?: 0
        )
    }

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
            appCtx, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val aiConsent = AgentPrefs.isAiConsentAccepted(appCtx)
        uiState.value = uiState.value.copy(micGranted = micGranted, aiConsentAccepted = aiConsent)
        if (!micGranted || !aiConsent) {
            openMainActivityExplicitly()
            return
        }
        runCatching {
            val (_, engine) = VoiceAssistantEngine.getShared(appCtx)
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

        val lower = query.lowercase()
        val explicitScreenCue = lower.contains("স্ক্রিন") || lower.contains("এখানে কী") ||
            lower.contains("এই ফর্ম") || lower.contains("এই বাটন") || lower.contains("রিপ্লাই") ||
            lower.contains("on my screen") || lower.contains("this screen") || lower.contains("fill this form")

        if (ai.skydive.agent.vision.ScreenShareManager.isSharing() && explicitScreenCue) {
            commandJob?.cancel()
            commandJob = sessionScope.launch {
                val (_, engine) = VoiceAssistantEngine.getShared(appCtx)
                uiState.value = uiState.value.copy(caption = "স্ক্রিন বিশ্লেষণ করছি…")
                val decision = ai.skydive.agent.vision.ScreenShareManager.analyzeAndAct(
                    context = appCtx,
                    userPrompt = query,
                    executeAction = true,
                    onSpeakBrief = { msg ->
                        uiState.value = uiState.value.copy(caption = msg)
                        engine.speak(msg, fastLocal = false)
                    }
                )
                if (decision == null) {
                    runDeviceOrAssistantCommand(query)
                }
            }
            return
        }

        if (SkydiveWebResearchEngine.isWebResearchQuery(query) || BriefingRequest.parse(query) != null) {
            runWebResearchInSession(query)
        } else {
            runDeviceOrAssistantCommand(query)
        }
    }

    private fun runWebResearchInSession(query: String) {
        researchJob?.cancel()
        commandJob?.cancel()
        runCatching { VoiceAssistantEngine.getShared(appCtx).second.bargeIn() }

        researchJob = sessionScope.launch {
            uiState.value = uiState.value.copy(
                isResearching = true,
                researchProgressLabel = "ওয়েবসাইট ও ছবি খোঁজা হচ্ছে…",
                caption = query
            )
            val result = SkydiveWebResearchEngine.researchForSkydive(
                context = appCtx,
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
            val (backend, engine) = VoiceAssistantEngine.getShared(appCtx)
            JarvisCommandRouter.handle(
                context = appCtx,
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
            VoiceAssistantEngine.getShared(appCtx).second.speak(text, fastLocal = false)
        }
    }

    private fun stopSpeechInSession() {
        runCatching {
            VoiceAssistantEngine.getShared(appCtx).second.bargeIn()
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
        val intent = Intent(appCtx, MainActivity::class.java).apply {
            action = Intent.ACTION_ASSIST
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        VoiceLaunch.authorize(intent)
        runCatching { appCtx.startActivity(intent) }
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
        val shouldStopMic = startedMicInSession && !McpState.isInLiveCall.value
        startedMicInSession = false
        if (shouldStopMic) {
            runCatching { VoiceAssistantEngine.getShared(appCtx).second.stopListening() }
        }
    }
}
