package ai.skydive.agent.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.skydive.agent.capabilities.DeviceStateSnapshot
import ai.skydive.agent.service.ActivityLogEntry
import ai.skydive.agent.service.ChatTimelineItem
import ai.skydive.agent.service.McpState
import ai.skydive.agent.service.VoiceOrbState
import ai.skydive.agent.ui.theme.pressBounce
import kotlinx.coroutines.delay

/**
 * Full-screen live Aura voice & interactive HUD experience matching the video & Image 1:
 * - Atmospheric deep navy-to-sunset-coral aurora backdrop with drifting stars
 * - Multi-ring neon orbital companion orb with flowing hair shimmer
 * - Interactive live HUD modes (Aura Orb, Apps Grid/Orbit/Spotlight, Device Telemetry, Files, Alerts, Hub)
 * - Audio-reactive glowing multi-strand bottom waveform ribbon + Mute / Barge-In / End dock
 */
@Composable
fun LiveVoiceCallOverlay(
    orbState: VoiceOrbState,
    caption: String,
    activeVoiceLabel: String,
    callStartedAtMs: Long,
    isMuted: Boolean,
    characterId: String = "aero",
    deviceState: DeviceStateSnapshot? = null,
    activity: List<ActivityLogEntry> = emptyList(),
    chatMessages: List<ChatTimelineItem> = emptyList(),
    macrosCount: Int = 0,
    pendingConfirmation: ai.skydive.agent.core.PendingConfirmation? = null,
    onConfirmSensitiveAction: (ai.skydive.agent.core.PendingConfirmation) -> Unit = {},
    onCancelSensitiveAction: () -> Unit = {},
    onQuickVoiceChip: (String) -> Unit = {},
    onInterrupt: () -> Unit,
    onToggleMute: () -> Unit,
    onFloatCall: () -> Unit,
    onEndCall: () -> Unit
) {
    androidx.activity.compose.BackHandler { onFloatCall() }
    val haptic = LocalHapticFeedback.current
    var showCaptions by remember { mutableStateOf(true) }
    var showReportDialog by remember { mutableStateOf(false) }
    var hudMode by rememberSaveable { mutableStateOf(AuraHudMode.ORB) }

    if (showReportDialog) {
        ReportAiResponseDialog(onDismiss = { showReportDialog = false })
    }

    val level = when {
        isMuted -> null
        orbState == VoiceOrbState.LISTENING -> McpState.micRmsDb.collectAsState()
        orbState == VoiceOrbState.SPEAKING -> McpState.speakAmplitude.collectAsState()
        else -> null
    }
    val audioAmplitude = if (isMuted) 0f else (level?.value ?: 0f).coerceIn(0f, 1f)

    val gfModeActive by McpState.gfModeActive.collectAsState()
    val gfMoodState by McpState.gfMoodState.collectAsState()

    val primaryColor by animateColorAsState(
        targetValue = when {
            isMuted -> Color(0xFFF59E0B)
            gfModeActive && (gfMoodState.mood == ai.skydive.agent.core.MousumiGfMood.ANGRY ||
                gfMoodState.mood == ai.skydive.agent.core.MousumiGfMood.PUNISHING) -> Color(0xFFFF3366)
            gfModeActive -> Color(0xFFFF4DA6)
            orbState == VoiceOrbState.SPEAKING -> AuraNeonTokens.NeonCyan
            orbState == VoiceOrbState.LISTENING -> Color(0xFF34D399)
            orbState == VoiceOrbState.THINKING -> AuraNeonTokens.NeonMagenta
            else -> AuraNeonTokens.NeonCyan
        },
        animationSpec = tween(420),
        label = "live_call_primary"
    )

    val statusText = when {
        isMuted -> "Mic muted"
        orbState == VoiceOrbState.SPEAKING -> "Tap orb to interrupt"
        orbState == VoiceOrbState.THINKING -> rememberThinkingStageCaption(active = true)
        orbState == VoiceOrbState.LISTENING -> "Listening…"
        else -> "Live"
    }

    val displayCaption = remember(caption, statusText, isMuted) {
        if (isMuted || caption.trim().trimEnd('.', '…').equals(statusText.trimEnd('.', '…'), ignoreCase = true)) ""
        else {
            val words = caption.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.size > 16) "…" + words.takeLast(16).joinToString(" ") else words.joinToString(" ")
        }
    }

    AuraVoiceStageBackdrop(
        audioAmplitude = audioAmplitude,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top bar: unobtrusive left status + CC/Report, and clean frosted X Close on top-right (Video 00:00 & Image 1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(999.dp),
                        shadowElevation = 4.dp,
                        darkMode = true,
                        tintColor = Color(0xFF091224).copy(alpha = 0.50f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isMuted -> Color(0xFFF59E0B)
                                            gfModeActive -> Color(0xFFFF4DA6)
                                            else -> Color(0xFF34D399)
                                        }
                                    )
                            )
                            Text(
                                text = if (gfModeActive) "Mousumi ♥ GF" else "Mousumi",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.94f)
                            )
                            LiveTimer(callStartedAtMs)
                        }
                    }

                    LiquidGlassSurface(
                        shape = RoundedCornerShape(999.dp),
                        shadowElevation = 2.dp,
                        darkMode = true,
                        tintColor = if (showCaptions) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                        modifier = Modifier.pressBounce { showCaptions = !showCaptions }
                    ) {
                        Text(
                            text = "CC",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (showCaptions) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.50f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .size(48.dp)
                            .pressBounce { showReportDialog = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = "Report AI response",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Top-right frosted X button matching Image 1 & Video start
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("aura_voice_close_btn")
                        .pressBounce { onFloatCall() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Minimize voice mode",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. Centerpiece: Visual Lesson / Briefing / Interactive Aura Orb + Video HUD Stage
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val currentDossier by McpState.holoDossier.collectAsState()
                val activeLesson by ai.skydive.agent.education.VisualLessonState.lesson.collectAsState()
                val brief = currentDossier?.brief?.takeIf { it.presentable }

                if (activeLesson != null) {
                    VisualLessonPanel(
                        lesson = activeLesson!!,
                        darkMode = true,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        onSpeakCard = null,
                        onRequestFlowMedia = { lesson, card ->
                            if (McpState.isAgentActivelyListening()) {
                                val prompt = ai.skydive.agent.education.VisualLessonEngine.buildTransparentFlowPrompt(
                                    topic = lesson.title, cardBadge = card.badge, cardTitle = card.title
                                )
                                val payload = kotlinx.serialization.json.buildJsonObject {
                                    put("lesson_id", kotlinx.serialization.json.JsonPrimitive(lesson.id))
                                    put("topic", kotlinx.serialization.json.JsonPrimitive(lesson.title))
                                    put("card_badge", kotlinx.serialization.json.JsonPrimitive(card.badge))
                                    put("card_title", kotlinx.serialization.json.JsonPrimitive(card.title))
                                    put("media_type", kotlinx.serialization.json.JsonPrimitive("image"))
                                    put("transparent", kotlinx.serialization.json.JsonPrimitive(true))
                                    put("flow_prompt", kotlinx.serialization.json.JsonPrimitive(prompt))
                                    put("callback_tool", kotlinx.serialization.json.JsonPrimitive("attach_visual_lesson_media"))
                                }
                                McpState.enqueueUserMessage("[VISUAL_MEDIA_TASK] $payload", source = "visual_flow_mcp")
                                ai.skydive.agent.education.VisualLessonState.markCardPending(card.badge, "image")
                            } else {
                                ai.skydive.agent.education.VisualLessonState.setMediaStatus("Pair AntiGem + Google Flow for HD transparent renders")
                            }
                        },
                        onClose = { ai.skydive.agent.education.VisualLessonState.dismiss() }
                    )
                } else if (brief != null) {
                    ai.skydive.agent.overlay.BriefingPanel(brief, true, Modifier.fillMaxWidth().weight(1f))
                } else {
                    if (gfModeActive) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(999.dp),
                            shadowElevation = 6.dp,
                            darkMode = true,
                            tintColor = primaryColor.copy(alpha = 0.18f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Anup Sona ♥ ${gfMoodState.mood.labelBn}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                if (gfMoodState.activePunishment.isNotBlank()) {
                                    Text(
                                        text = "· শাস্তি: ${gfMoodState.activePunishment} (${gfMoodState.punishmentRemaining})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFFB4C8),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    TaskProgress()

                    AuraInteractiveHudStage(
                        hudMode = hudMode,
                        onSelectHudMode = { hudMode = it },
                        orbState = orbState,
                        audioAmplitude = audioAmplitude,
                        isMuted = isMuted,
                        deviceState = deviceState,
                        activity = activity,
                        chatMessages = chatMessages,
                        macrosCount = macrosCount,
                        onInterruptOrb = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onInterrupt()
                        },
                        onQuickVoiceChip = onQuickVoiceChip,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    AnimatedContent(
                        targetState = statusText,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                        label = "live_status_text"
                    ) { lbl ->
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelLarge,
                            color = primaryColor,
                            letterSpacing = 0.4.sp
                        )
                    }

                    if (showCaptions && displayCaption.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = displayCaption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                        )
                    }
                }
            }

            if (pendingConfirmation != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    HumanApprovalBottomSheetContent(
                        model = HumanApprovalUiModel(
                            toolName = "",
                            title = pendingConfirmation.title,
                            recipientOrTarget = pendingConfirmation.confirmLabel,
                            payloadPreview = pendingConfirmation.detail,
                            confirmLabel = pendingConfirmation.confirmLabel,
                            isDestructive = pendingConfirmation.isDestructive
                        ),
                        onApprove = { onConfirmSensitiveAction(pendingConfirmation) },
                        onCancel = onCancelSensitiveAction
                    )
                }
            }

            // 3. Bottom Live Waveform Ribbon + Slim HUD Switcher + Compact Neon Call Dock
            AuraBottomWaveformRibbon(
                orbState = orbState,
                audioAmplitude = audioAmplitude,
                isMuted = isMuted
            )

            AuraHudModeDockBar(
                hudMode = hudMode,
                onSelectHudMode = { hudMode = it },
                modifier = Modifier.padding(bottom = 6.dp)
            )

            LiquidGlassSurface(
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 14.dp,
                darkMode = true,
                tintColor = Color(0xFF0A1224).copy(alpha = 0.72f),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isMuted) Color.White else Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .size(52.dp)
                            .pressBounce {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleMute()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = if (isMuted) "Unmute" else "Mute",
                                tint = if (isMuted) Color(0xFF0F172A) else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = AuraNeonTokens.NeonCyan.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .size(52.dp)
                            .pressBounce {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onInterrupt()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Barge-In",
                                tint = AuraNeonTokens.NeonCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFEF4444),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .size(54.dp)
                            .pressBounce {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEndCall()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = "End Call",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTimer(callStartedAtMs: Long) {
    var elapsedSec by remember(callStartedAtMs) { mutableLongStateOf(0L) }
    LaunchedEffect(callStartedAtMs) {
        if (callStartedAtMs <= 0L) return@LaunchedEffect
        while (true) {
            val elapsedMs = (System.currentTimeMillis() - callStartedAtMs).coerceAtLeast(0L)
            elapsedSec = elapsedMs / 1000L
            delay(1000L - elapsedMs % 1000L)
        }
    }
    Text(
        text = String.format(java.util.Locale.US, "%02d:%02d", elapsedSec / 60L, elapsedSec % 60L),
        fontFamily = ai.skydive.agent.ui.theme.SpaceMonoLabelFamily,
        fontSize = 11.sp,
        color = Color.White.copy(alpha = 0.72f)
    )
}
