package ai.skydive.agent.assistant

import ai.skydive.agent.brain.BriefSource
import ai.skydive.agent.brain.RichExplanationHub
import ai.skydive.agent.core.MousumiGfMood
import ai.skydive.agent.core.MousumiGfPersonaEngine
import ai.skydive.agent.holo.SkydivePhotoItem
import ai.skydive.agent.holo.SkydiveWebResearchEngine
import ai.skydive.agent.holo.SkydiveWebResearchResult
import ai.skydive.agent.service.McpState
import ai.skydive.agent.service.VoiceOrbState
import ai.skydive.agent.ui.AuraNeonTokens
import ai.skydive.agent.ui.FeatheredBorderLight
import ai.skydive.agent.ui.LiquidGlassWaveformPill
import ai.skydive.agent.ui.MayaGlassOrbHero
import ai.skydive.agent.ui.NeonBorderPalette
import ai.skydive.agent.ui.WingedVisorTokens
import ai.skydive.agent.ui.auraNeonCardHalo
import ai.skydive.agent.ui.theme.SkydiveTheme
import ai.skydive.agent.ui.theme.SpaceMonoLabelFamily
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.URI
import kotlin.math.roundToInt

/**
 * Immutable UI state rendered by the standalone Skydive Default Digital Assistant sheet
 * directly over the user's Home screen or foreground app.
 */
data class SkydiveAssistantSheetState(
    val visible: Boolean = true,
    val orbState: VoiceOrbState = VoiceOrbState.IDLE,
    val caption: String = "",
    val micRms: Float = 0f,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val micGranted: Boolean = false,
    val aiConsentAccepted: Boolean = false,
    val isResearching: Boolean = false,
    val researchProgressLabel: String = "",
    val researchResult: SkydiveWebResearchResult? = null
)

@Composable
fun SkydiveAssistantOverlayRoot(
    state: SkydiveAssistantSheetState,
    paletteId: String,
    fontPresetId: String,
    onDismiss: () -> Unit,
    onOpenFullApp: () -> Unit,
    onSetupPermissions: () -> Unit,
    onToggleMic: () -> Unit,
    onSubmitQuery: (String) -> Unit,
    onSpeakSummary: (String) -> Unit,
    onStopSpeech: () -> Unit,
    onClearResearch: () -> Unit,
    onSheetBoundsPx: (android.graphics.Rect) -> Unit,
    onTouchableRegionsPx: (List<android.graphics.Rect>) -> Unit = {}
) {
    SkydiveTheme(
        themePreference = "dark",
        paletteId = paletteId,
        fontPresetId = fontPresetId,
        darkTheme = true
    ) {
        val context = LocalContext.current
        val gfModeActive by McpState.gfModeActive.collectAsState()
        val gfMoodState by McpState.gfMoodState.collectAsState()
        val screenShareActive by McpState.screenShareActive.collectAsState()
        val borderLightEnabled by McpState.borderLightEnabled.collectAsState()
        val speakAmplitude by McpState.speakAmplitude.collectAsState()
        val gfAccent = when (gfMoodState.mood) {
            MousumiGfMood.ANGRY, MousumiGfMood.PUNISHING -> Color(0xFFFF2E63)
            MousumiGfMood.JEALOUS -> Color(0xFFFF5E3A)
            else -> Color(0xFFFF4DA6)
        }
        val sheetGlowColor = if (gfModeActive) gfAccent else AuraNeonTokens.NeonCyan
        var queryDraft by remember { mutableStateOf("") }
        var drawerExpanded by remember { mutableStateOf(false) }
        var selectedPhotoIdx by remember(state.researchResult?.id) { mutableIntStateOf(0) }
        var zoomedPhoto by remember(state.researchResult?.id) { mutableStateOf<SkydivePhotoItem?>(null) }

        val showExpandedSheet = drawerExpanded ||
            state.isResearching ||
            state.researchResult != null ||
            !state.micGranted ||
            !state.aiConsentAccepted ||
            queryDraft.isNotBlank()

        var closeRect by remember { mutableStateOf<android.graphics.Rect?>(null) }
        var orbRect by remember { mutableStateOf<android.graphics.Rect?>(null) }
        var dockRect by remember { mutableStateOf<android.graphics.Rect?>(null) }
        val publishRegions: () -> Unit = {
            if (!showExpandedSheet) {
                onTouchableRegionsPx(listOfNotNull(closeRect, orbRect, dockRect))
            }
        }
        LaunchedEffect(state.visible, showExpandedSheet) {
            if (state.visible && !showExpandedSheet) {
                publishRegions()
            }
        }

        if (LocalOnBackPressedDispatcherOwner.current != null) {
            BackHandler(enabled = zoomedPhoto != null || drawerExpanded) {
                when {
                    zoomedPhoto != null -> zoomedPhoto = null
                    drawerExpanded -> drawerExpanded = false
                }
            }
        }

        val submitCurrent: () -> Unit = {
            val cleaned = queryDraft.trim()
            if (cleaned.isNotEmpty()) {
                onSubmitQuery(cleaned)
                queryDraft = ""
            }
        }

        val toggleScreenShare: () -> Unit = {
            if (ai.skydive.agent.vision.ScreenShareManager.isSharing()) {
                ai.skydive.agent.vision.ScreenShareManager.stopSharing(context)
            } else {
                ai.skydive.agent.vision.ScreenShareManager.requestConsentFromOverlay(context)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (state.visible && borderLightEnabled) {
                FeatheredBorderLight(
                    enabled = true,
                    orbState = state.orbState,
                    speakAmplitude = speakAmplitude,
                    screenShareActive = screenShareActive
                )
            }

            // Iconic transparent floating Maya / Mousumi Default Assistant experience (matches reference!)
            if (state.visible && !showExpandedSheet) {
                // Top-right frosted glass circular close button (48dp touch target)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 14.dp, end = 16.dp)
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInWindow()
                            closeRect = android.graphics.Rect(
                                b.left.roundToInt(), b.top.roundToInt(),
                                b.right.roundToInt(), b.bottom.roundToInt()
                            )
                            publishRegions()
                        }
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NeonBorderPalette.GlassBase.copy(alpha = 0.72f))
                        .border(1.2.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onDismiss)
                        .testTag("assistant_floating_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close assistant",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Centered luminous Glass Orb Mascot with counter-rotating cyan/violet/gold orbital rings
                MayaGlassOrbHero(
                    orbState = state.orbState,
                    speakAmplitude = speakAmplitude,
                    screenShareActive = screenShareActive,
                    onClick = onToggleMic,
                    orbSize = 186.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 52.dp)
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInWindow()
                            orbRect = android.graphics.Rect(
                                b.left.roundToInt(), b.top.roundToInt(),
                                b.right.roundToInt(), b.bottom.roundToInt()
                            )
                            publishRegions()
                        }
                )

                // Bottom Liquid Glass Waveform Pill + compact caption / action row
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInWindow()
                            val r = android.graphics.Rect(
                                b.left.roundToInt(), b.top.roundToInt(),
                                b.right.roundToInt(), b.bottom.roundToInt()
                            )
                            dockRect = r
                            onSheetBoundsPx(r)
                            publishRegions()
                        }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (screenShareActive) NeonBorderPalette.Magenta.copy(alpha = 0.28f) else NeonBorderPalette.GlassBase,
                            border = BorderStroke(
                                1.dp,
                                if (screenShareActive) NeonBorderPalette.Magenta else NeonBorderPalette.Cyan.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = toggleScreenShare)
                                .testTag("assistant_floating_share_chip")
                        ) {
                            Text(
                                text = if (screenShareActive) "Sharing Screen • Tap to Stop" else "Live Vision",
                                color = if (screenShareActive) NeonBorderPalette.WarmGold else Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = NeonBorderPalette.GlassBase,
                            border = BorderStroke(1.dp, NeonBorderPalette.Violet.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { drawerExpanded = true }
                                .testTag("assistant_floating_type_chip")
                        ) {
                            Text(
                                text = "Type / Web",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    LiquidGlassWaveformPill(
                        isListening = state.isListening,
                        isSpeaking = state.isSpeaking,
                        amplitude = if (state.isSpeaking) speakAmplitude else (state.micRms / 12f).coerceIn(0f, 1f),
                        screenShareActive = screenShareActive,
                        onToggleScreenShare = toggleScreenShare,
                        onToggleMic = onToggleMic,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            val sheetMaxHeight = (maxHeight * 0.80f).coerceAtLeast(280.dp)
            AnimatedVisibility(
                visible = state.visible && showExpandedSheet,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(180)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(140))
            ) {
                var accumulatedDragPx by remember { mutableIntStateOf(0) }

                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 1.3.dp,
                        brush = Brush.verticalGradient(
                            colors = if (gfModeActive) {
                                listOf(
                                    gfAccent.copy(alpha = 0.82f),
                                    Color(0xFF8B5CF6).copy(alpha = 0.55f),
                                    Color(0xFF22D3EE).copy(alpha = 0.42f)
                                )
                            } else {
                                listOf(
                                    WingedVisorTokens.SpecularIceRim.copy(alpha = 0.55f),
                                    AuraNeonTokens.NeonCyan.copy(alpha = 0.35f),
                                    AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.45f)
                                )
                            }
                        )
                    ),
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .heightIn(max = sheetMaxHeight)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .navigationBarsPadding()
                        .imePadding()
                        .auraNeonCardHalo(
                            cornerRadius = 26.dp,
                            glowColor = sheetGlowColor,
                            active = gfModeActive || state.isListening || state.isResearching
                        )
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInWindow()
                            val r = android.graphics.Rect(
                                b.left.roundToInt(),
                                b.top.roundToInt(),
                                b.right.roundToInt(),
                                b.bottom.roundToInt()
                            )
                            onSheetBoundsPx(r)
                            onTouchableRegionsPx(listOf(r))
                        }
                        .testTag("assistant_sheet_root")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = if (gfModeActive) {
                                        listOf(
                                            Color(0xFF1D092B).copy(alpha = 0.96f),
                                            Color(0xFF120722).copy(alpha = 0.97f),
                                            Color(0xFF090514).copy(alpha = 0.98f)
                                        )
                                    } else {
                                        listOf(
                                            WingedVisorTokens.MidnightSapphire.copy(alpha = 0.96f),
                                            WingedVisorTokens.DeepCockpit.copy(alpha = 0.97f),
                                            WingedVisorTokens.ObsidianVisor.copy(alpha = 0.98f)
                                        )
                                    }
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top drag handle + Skydive visor header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = { accumulatedDragPx = 0 },
                                        onDragEnd = {
                                            if (accumulatedDragPx > 85) onDismiss()
                                            accumulatedDragPx = 0
                                        },
                                        onDragCancel = { accumulatedDragPx = 0 }
                                    ) { _, dragAmount ->
                                        if (dragAmount > 0f) {
                                            accumulatedDragPx += dragAmount.roundToInt()
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(WingedVisorTokens.SpecularIceRim.copy(alpha = 0.55f))
                            )
                        }

                        AssistantHeaderRow(
                            state = state,
                            gfModeActive = gfModeActive,
                            gfAccent = gfAccent,
                            gfMoodLabel = gfMoodState.mood.labelBn,
                            onToggleMic = onToggleMic,
                            onOpenFullApp = onOpenFullApp,
                            onDismiss = onDismiss
                        )

                        // Non-blocking Permission / Consent Gate ONLY when needed
                        if (!state.micGranted || !state.aiConsentAccepted) {
                            SetupBannerCard(
                                micGranted = state.micGranted,
                                aiConsentAccepted = state.aiConsentAccepted,
                                onSetup = onSetupPermissions
                            )
                        }

                        // Scrollable Research + Photos Body
                        val bodyScroll = rememberScrollState()
                        val hasResultArea = state.isResearching || state.researchResult != null
                        if (hasResultArea) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .verticalScroll(bodyScroll),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (state.isResearching) {
                                    ResearchLoadingCard(
                                        label = state.researchProgressLabel.ifBlank {
                                            "ওয়েবসাইট ও ছবি রিসার্চ চলছে…"
                                        }
                                    )
                                }

                                state.researchResult?.let { res ->
                                    SkydiveResearchResultCard(
                                        result = res,
                                        selectedPhotoIndex = selectedPhotoIdx,
                                        isSpeaking = state.isSpeaking,
                                        onSelectPhoto = { selectedPhotoIdx = it },
                                        onZoomPhoto = { zoomedPhoto = it },
                                        onSpeak = {
                                            val spoken = res.spokenSummary()
                                            if (spoken.isNotBlank()) onSpeakSummary(spoken)
                                        },
                                        onStopSpeak = onStopSpeech,
                                        onRetry = { onSubmitQuery(res.query) },
                                        onClear = onClearResearch,
                                        onOpenSource = { source ->
                                            SkydiveWebResearchEngine.sanitizeHttpsUrl(source.url)?.let { safe ->
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(safe))
                                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        // Quick Skydive Action Chips (48dp touch targets)
                        AssistantQuickChipsRow(
                            isSpeaking = state.isSpeaking,
                            hasResult = state.researchResult?.isSuccess == true,
                            screenShareActive = screenShareActive,
                            onToggleScreenShare = {
                                if (ai.skydive.agent.vision.ScreenShareManager.isSharing()) {
                                    ai.skydive.agent.vision.ScreenShareManager.stopSharing(context)
                                } else {
                                    ai.skydive.agent.vision.ScreenShareManager.requestConsentFromOverlay(context)
                                }
                            },
                            onWebResearchShortcut = {
                                if (queryDraft.isBlank()) {
                                    queryDraft = "রিসার্চ "
                                } else {
                                    onSubmitQuery("ওয়েবসাইটে রিসার্চ করে ছবি সহ দেখাও: ${queryDraft.trim()}")
                                    queryDraft = ""
                                }
                            },
                            onTrendingResearch = {
                                onSubmitQuery("আজকের প্রধান প্রযুক্তি ও এআই খবর ওয়েবসাইটে রিসার্চ করে ছবি সহ স্কাইড ড্রাইভ স্টাইলে দেখাও")
                            },
                            onStopSpeech = onStopSpeech
                        )

                        // Bottom Input + Mic + Send Bar
                        AssistantInputRow(
                            queryDraft = queryDraft,
                            isListening = state.isListening,
                            onQueryChange = { queryDraft = it },
                            onSubmit = submitCurrent,
                            onToggleMic = onToggleMic
                        )
                    }
                }
            }

            // Enlarged in-sheet Photo Lightbox (zero extra window freeze!)
            zoomedPhoto?.bitmap?.let { bmp ->
                Surface(
                    color = WingedVisorTokens.ObsidianVisor.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.2.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 540.dp)
                        .padding(16.dp)
                        .navigationBarsPadding()
                        .align(Alignment.Center)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = zoomedPhoto?.caption.orEmpty().ifBlank { "Verified Photo" },
                                color = WingedVisorTokens.DarkPrimaryInk,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(start = 6.dp)
                            )
                            IconButton(
                                onClick = { zoomedPhoto = null },
                                modifier = Modifier.testTag("assistant_zoom_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close photo preview",
                                    tint = AuraNeonTokens.NeonCyan
                                )
                            }
                        }
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = zoomedPhoto?.caption ?: "Researched photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 360.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantHeaderRow(
    state: SkydiveAssistantSheetState,
    gfModeActive: Boolean,
    gfAccent: Color,
    gfMoodLabel: String,
    onToggleMic: () -> Unit,
    onOpenFullApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "skydive_orb_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val statusColor = when {
        gfModeActive -> gfAccent
        state.isResearching -> AuraNeonTokens.NeonCyan
        state.isListening || state.orbState == VoiceOrbState.LISTENING -> WingedVisorTokens.ListeningEmerald
        state.isSpeaking || state.orbState == VoiceOrbState.SPEAKING -> WingedVisorTokens.SpeakingSkyCyan
        state.orbState == VoiceOrbState.THINKING -> WingedVisorTokens.ThinkingIris
        else -> AuraNeonTokens.NeonCyan
    }
    val statusTitle = when {
        gfModeActive && state.isResearching -> "MOUSUMI ♥ GF · RESEARCH"
        gfModeActive -> "MOUSUMI ♥ GF · $gfMoodLabel"
        state.isResearching -> "MOUSUMI // WEB RESEARCH"
        state.isListening -> "MOUSUMI // LISTENING"
        state.isSpeaking -> "MOUSUMI // SPEAKING"
        else -> "MOUSUMI // ASSISTANT"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(CircleShape)
                .background(statusColor.copy(alpha = 0.16f))
                .border(1.3.dp, statusColor.copy(alpha = 0.78f), CircleShape)
                .clickable(onClick = onToggleMic)
                .testTag("assistant_header_orb")
        ) {
            Icon(
                imageVector = if (state.isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                contentDescription = if (state.isListening) "Listening" else "Start listening",
                tint = statusColor,
                modifier = Modifier.size(if (state.isListening) (22 * pulseScale).dp else 22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = statusTitle,
                color = statusColor,
                fontFamily = SpaceMonoLabelFamily,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = state.caption.ifBlank {
                    if (gfModeActive) "Anup Sona, তোমার মৌসুমি এখানেই আছে (Dev: Anup H4X)"
                    else "হোম স্ক্রিনের ওপর মৌসুমি অ্যাসিস্ট্যান্ট প্রস্তুত"
                },
                color = WingedVisorTokens.DarkPrimaryInk,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onOpenFullApp,
            modifier = Modifier.testTag("assistant_open_app_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Launch,
                contentDescription = "Open full Mousumi app",
                tint = WingedVisorTokens.DarkSecondaryInk
            )
        }

        IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("assistant_close_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close assistant",
                tint = WingedVisorTokens.DarkPrimaryInk
            )
        }
    }
}

@Composable
private fun SetupBannerCard(
    micGranted: Boolean,
    aiConsentAccepted: Boolean,
    onSetup: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WingedVisorTokens.HumanGateAmber.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, WingedVisorTokens.HumanGateAmber.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = when {
                    !micGranted && !aiConsentAccepted -> "ভয়েস ও এআই চালু করতে সেটআপ সম্পন্ন করুন।"
                    !micGranted -> "ভয়েসের জন্য মাইক্রোফোন পারমিশন প্রয়োজন। নিচে লিখেও ওয়েব রিসার্চ করতে পারেন।"
                    else -> "এআই অ্যাসিস্ট্যান্ট চালু করতে কনসেন্ট দিন।"
                },
                color = WingedVisorTokens.DarkPrimaryInk,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onSetup,
                border = BorderStroke(1.dp, WingedVisorTokens.HumanGateAmber),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WingedVisorTokens.HumanGateAmber),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("assistant_setup_button")
            ) {
                Text("চালু করুন", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ResearchLoadingCard(label: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AuraNeonTokens.GlassCardFill.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TravelExplore,
                    contentDescription = null,
                    tint = AuraNeonTokens.NeonCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    color = WingedVisorTokens.DarkPrimaryInk,
                    style = MaterialTheme.typography.titleSmall
                )
            }
            LinearProgressIndicator(
                color = AuraNeonTokens.NeonCyan,
                trackColor = WingedVisorTokens.DarkElevatedChip,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun SkydiveResearchResultCard(
    result: SkydiveWebResearchResult,
    selectedPhotoIndex: Int,
    isSpeaking: Boolean,
    onSelectPhoto: (Int) -> Unit,
    onZoomPhoto: (SkydivePhotoItem) -> Unit,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
    onRetry: () -> Unit,
    onClear: () -> Unit,
    onOpenSource: (BriefSource) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = AuraNeonTokens.GlassCardFill.copy(alpha = 0.94f),
        border = BorderStroke(1.1.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("assistant_research_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card top telemetry row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AuraNeonTokens.NeonCyan.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = result.codeTag,
                            color = AuraNeonTokens.NeonCyan,
                            fontFamily = SpaceMonoLabelFamily,
                            fontSize = 10.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (result.providerLabel.isNotBlank()) {
                        Text(
                            text = result.providerLabel,
                            color = WingedVisorTokens.DarkSecondaryInk,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear research card",
                        tint = WingedVisorTokens.DarkSecondaryInk
                    )
                }
            }

            if (result.errorMessage != null) {
                Text(
                    text = result.errorMessage,
                    color = WingedVisorTokens.HumanGateAmber,
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuraNeonTokens.NeonCyan,
                        contentColor = WingedVisorTokens.ObsidianVisor
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (result.isBengali) "আবার চেষ্টা করুন" else "Retry")
                }
                return@Column
            }

            // Title & Hero Metric
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.topic,
                        color = WingedVisorTokens.DarkPrimaryInk,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (result.subtitle.isNotBlank()) {
                        Text(
                            text = result.subtitle,
                            color = AuraNeonTokens.NeonCyan.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (result.heroMetric.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WingedVisorTokens.MidnightSapphire,
                        border = BorderStroke(1.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.7f))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = result.heroMetric,
                                color = AuraNeonTokens.NeonCyan,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (result.heroUnit.isNotBlank()) {
                                Text(
                                    text = result.heroUnit,
                                    color = WingedVisorTokens.DarkSecondaryInk,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Verified Photos Gallery (Skydive Glass Frame)
            val readyPhotos = remember(result.id, result.photos) {
                result.photos.filter { it.bitmap != null }
            }
            if (readyPhotos.isNotEmpty()) {
                val safeIdx = selectedPhotoIndex.coerceIn(0, readyPhotos.lastIndex)
                val activePhoto = readyPhotos[safeIdx]
                val activeBmp = activePhoto.bitmap
                if (activeBmp != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.1.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                            .clickable { onZoomPhoto(activePhoto) }
                            .testTag("assistant_photo_hero")
                    ) {
                        Image(
                            bitmap = activeBmp.asImageBitmap(),
                            contentDescription = activePhoto.caption.ifBlank { result.topic },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, WingedVisorTokens.ObsidianVisor.copy(alpha = 0.88f))
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = activePhoto.caption.ifBlank { result.topic },
                                    color = WingedVisorTokens.DarkPrimaryInk,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ZoomIn,
                                    contentDescription = "Zoom photo",
                                    tint = AuraNeonTokens.NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (readyPhotos.size > 1) {
                            IconButton(
                                onClick = {
                                    val prev = if (safeIdx > 0) safeIdx - 1 else readyPhotos.lastIndex
                                    onSelectPhoto(prev)
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(4.dp)
                                    .background(WingedVisorTokens.ObsidianVisor.copy(alpha = 0.68f), CircleShape)
                                    .testTag("assistant_photo_prev_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous photo",
                                    tint = WingedVisorTokens.DarkPrimaryInk
                                )
                            }
                            IconButton(
                                onClick = {
                                    val next = if (safeIdx < readyPhotos.lastIndex) safeIdx + 1 else 0
                                    onSelectPhoto(next)
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(4.dp)
                                    .background(WingedVisorTokens.ObsidianVisor.copy(alpha = 0.68f), CircleShape)
                                    .testTag("assistant_photo_next_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next photo",
                                    tint = WingedVisorTokens.DarkPrimaryInk
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = WingedVisorTokens.ObsidianVisor.copy(alpha = 0.78f),
                                border = BorderStroke(0.8.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "${safeIdx + 1} / ${readyPhotos.size}",
                                    color = WingedVisorTokens.DarkPrimaryInk,
                                    fontFamily = SpaceMonoLabelFamily,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // Multi-photo selector strip
                    if (readyPhotos.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            readyPhotos.forEachIndexed { idx, photo ->
                                val thumb = photo.bitmap ?: return@forEachIndexed
                                val selected = idx == safeIdx
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(width = 76.dp, height = 52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) AuraNeonTokens.NeonCyan else WingedVisorTokens.DarkSubtleBorder,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onSelectPhoto(idx) }
                                        .testTag("assistant_photo_thumb_$idx")
                                ) {
                                    Image(
                                        bitmap = thumb.asImageBitmap(),
                                        contentDescription = photo.caption,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Metrics Strip
            if (result.metrics.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    result.metrics.forEach { m ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = WingedVisorTokens.DarkElevatedChip,
                            border = BorderStroke(0.8.dp, AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = m.label,
                                    color = WingedVisorTokens.DarkSecondaryInk,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${m.value} ${m.unit}".trim(),
                                    color = AuraNeonTokens.NeonCyan,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            // Main summary + crisp insight bullets
            if (result.headlineSummary.isNotBlank()) {
                Text(
                    text = result.headlineSummary,
                    color = WingedVisorTokens.DarkPrimaryInk,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            result.bullets.forEach { bullet ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "•",
                        color = AuraNeonTokens.NeonCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = bullet,
                        color = WingedVisorTokens.DarkPrimaryInk.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Speak / Read Aloud + Verified Website Sources
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { if (isSpeaking) onStopSpeak() else onSpeak() },
                    border = BorderStroke(1.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AuraNeonTokens.NeonCyan),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("assistant_read_aloud_button")
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isSpeaking) "থামান" else if (result.isBengali) "পড়ে শোনাও" else "Read Aloud",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (result.sources.isNotEmpty()) {
                    Text(
                        text = "${result.sources.size}টি ওয়েবসাইট সোর্স",
                        color = WingedVisorTokens.DarkSecondaryInk,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (result.sources.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    result.sources.forEach { src ->
                        val domain = remember(src.url) {
                            runCatching { URI(src.url).host.orEmpty().removePrefix("www.") }.getOrDefault(src.url)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WingedVisorTokens.DarkElevatedChip,
                            border = BorderStroke(0.9.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onOpenSource(src) }
                                .testTag("assistant_source_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = AuraNeonTokens.NeonCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = src.title.take(28).ifBlank { domain },
                                    color = WingedVisorTokens.DarkPrimaryInk,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Open website $domain",
                                    tint = WingedVisorTokens.DarkSecondaryInk,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantQuickChipsRow(
    isSpeaking: Boolean,
    hasResult: Boolean,
    screenShareActive: Boolean,
    onToggleScreenShare: () -> Unit,
    onWebResearchShortcut: () -> Unit,
    onTrendingResearch: () -> Unit,
    onStopSpeech: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (screenShareActive) NeonBorderPalette.Magenta.copy(alpha = 0.24f) else NeonBorderPalette.Violet.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, if (screenShareActive) NeonBorderPalette.Magenta else NeonBorderPalette.Violet.copy(alpha = 0.72f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onToggleScreenShare)
                .testTag("assistant_screen_share_chip")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = if (screenShareActive) NeonBorderPalette.WarmGold else NeonBorderPalette.Violet,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (screenShareActive) "Sharing Screen • Stop" else "Screen Share / Vision",
                    color = if (screenShareActive) NeonBorderPalette.WarmGold else Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = AuraNeonTokens.NeonCyan.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.65f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onWebResearchShortcut)
                .testTag("assistant_research_chip")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TravelExplore,
                    contentDescription = null,
                    tint = AuraNeonTokens.NeonCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "ওয়েব রিসার্চ + ছবি",
                    color = AuraNeonTokens.NeonCyan,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = WingedVisorTokens.DarkElevatedChip,
            border = BorderStroke(1.dp, AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.5f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onTrendingResearch)
                .testTag("assistant_trending_chip")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = WingedVisorTokens.DarkPrimaryInk,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "প্রযুক্তি ও এআই রিসার্চ",
                    color = WingedVisorTokens.DarkPrimaryInk,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        if (isSpeaking && hasResult) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = WingedVisorTokens.AlertCoral.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, WingedVisorTokens.AlertCoral.copy(alpha = 0.6f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onStopSpeech)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = null,
                        tint = WingedVisorTokens.AlertCoral,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "ভয়েস থামান",
                        color = WingedVisorTokens.AlertCoral,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantInputRow(
    queryDraft: String,
    isListening: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onToggleMic: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = queryDraft,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = "ওয়েবসাইট রিসার্চ বা কমান্ড লিখুন…",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = WingedVisorTokens.DarkSecondaryInk
                )
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = WingedVisorTokens.DarkPrimaryInk,
                unfocusedTextColor = WingedVisorTokens.DarkPrimaryInk,
                focusedBorderColor = AuraNeonTokens.NeonCyan,
                unfocusedBorderColor = WingedVisorTokens.DarkSubtleBorder,
                focusedContainerColor = WingedVisorTokens.DarkCard,
                unfocusedContainerColor = WingedVisorTokens.DarkCard,
                cursorColor = AuraNeonTokens.NeonCyan
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("assistant_query_input")
        )

        if (queryDraft.isNotBlank()) {
            Surface(
                shape = CircleShape,
                color = AuraNeonTokens.NeonCyan,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clickable(onClick = onSubmit)
                    .testTag("assistant_send_button")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send query",
                        tint = WingedVisorTokens.ObsidianVisor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = if (isListening) WingedVisorTokens.ListeningEmerald else AuraNeonTokens.NeonCyan,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clickable(onClick = onToggleMic)
                    .testTag("assistant_mic_button")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isListening) "Stop listening" else "Start listening",
                        tint = WingedVisorTokens.ObsidianVisor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
