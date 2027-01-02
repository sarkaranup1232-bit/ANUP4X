package ai.skydive.agent.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.skydive.agent.R
import ai.skydive.agent.core.MousumiGfMood
import ai.skydive.agent.core.MousumiGfMoodState
import ai.skydive.agent.service.VoiceOrbState
import ai.skydive.agent.ui.theme.SpaceMonoLabelFamily
import ai.skydive.agent.ui.theme.pressBounce
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Premium 3D Neon Aurora GF Mode Home Stage for Mousumi (Developer: Anup H4X, User: Anup Sona).
 * Replaces the standard home surface whenever GF Mode is active while preserving bottom navigation.
 */
@Composable
fun MousumiGfAuroraHomeContent(
    moodState: MousumiGfMoodState,
    orbState: VoiceOrbState,
    caption: String,
    brainLive: Boolean,
    draftText: String,
    onDraftChange: (String) -> Unit,
    onSendAsk: (String) -> Unit,
    onLaunchVoiceOrb: () -> Unit,
    onOpenSettings: () -> Unit,
    onReplayIntro: () -> Unit,
    onExitGfMode: () -> Unit
) {
    val primaryAurora by animateColorAsState(
        targetValue = when (moodState.mood) {
            MousumiGfMood.ANGRY, MousumiGfMood.PUNISHING -> Color(0xFFFF2E63)
            MousumiGfMood.JEALOUS -> Color(0xFFFF5E3A)
            MousumiGfMood.EMOTIONAL -> Color(0xFFC084FC)
            MousumiGfMood.PROUD -> Color(0xFFF43F5E)
            MousumiGfMood.TEASING -> Color(0xFFE879F9)
            MousumiGfMood.LOVING -> Color(0xFFFF4DA6)
        },
        animationSpec = tween(550),
        label = "gf_primary_aurora"
    )
    val secondaryAurora by animateColorAsState(
        targetValue = when (moodState.mood) {
            MousumiGfMood.ANGRY, MousumiGfMood.PUNISHING -> Color(0xFF9D174D)
            MousumiGfMood.JEALOUS -> Color(0xFFB91C1C)
            MousumiGfMood.EMOTIONAL -> Color(0xFF38BDF8)
            MousumiGfMood.PROUD -> Color(0xFFA855F7)
            MousumiGfMood.TEASING -> Color(0xFF22D3EE)
            MousumiGfMood.LOVING -> Color(0xFF8B5CF6)
        },
        animationSpec = tween(550),
        label = "gf_secondary_aurora"
    )

    val infinite = rememberInfiniteTransition(label = "gf_3d_aurora")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Restart),
        label = "gf_phase"
    )
    val ringSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Restart),
        label = "gf_ring_spin"
    )
    val haloBreath by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "gf_halo_breath"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("mousumi_gf_aurora_root")
    ) {
        // Volumetric 3D Neon Aurora Canvas Layer
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF060414),
                        Color(0xFF140726),
                        Color(0xFF0A081A)
                    )
                )
            )

            // Aurora curtain 1 (sweeping diagonal ribbon)
            val p1 = Path().apply {
                moveTo(0f, h * 0.24f)
                cubicTo(
                    w * 0.30f, h * (0.10f + 0.05f * sin(phase)),
                    w * 0.70f, h * (0.36f + 0.05f * cos(phase)),
                    w, h * 0.18f
                )
                lineTo(w, h * 0.44f)
                cubicTo(
                    w * 0.65f, h * (0.56f + 0.04f * sin(phase + 1f)),
                    w * 0.32f, h * (0.28f + 0.04f * cos(phase + 1f)),
                    0f, h * 0.46f
                )
                close()
            }
            drawPath(
                path = p1,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        secondaryAurora.copy(alpha = 0.26f),
                        primaryAurora.copy(alpha = 0.34f),
                        Color(0xFF22D3EE).copy(alpha = 0.16f)
                    )
                ),
                blendMode = BlendMode.Screen
            )

            // Aurora curtain 2 (deep volumetric under-glow)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryAurora.copy(alpha = 0.36f),
                        secondaryAurora.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.5f + 0.08f * sin(phase * 0.7f)), h * 0.42f),
                    radius = w * 0.78f
                ),
                blendMode = BlendMode.Screen
            )

            // Parallax neon stardust particles
            for (i in 0 until 24) {
                val frac = i / 24f
                val sx = ((frac * 1.37f + sin(phase * 0.4f + i) * 0.03f) % 1f) * w
                val sy = (((frac * 0.79f + cos(phase * 0.3f + i * 1.7f) * 0.04f) + 1f) % 1f) * h
                val alpha = 0.22f + 0.42f * (0.5f + 0.5f * sin(phase + i))
                drawCircle(
                    color = if (i % 3 == 0) primaryAurora.copy(alpha = alpha) else Color.White.copy(alpha = alpha * 0.8f),
                    radius = if (i % 4 == 0) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    center = Offset(sx, sy)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Header: Anup Sona ♥ Mousumi | Developer badge + Exit Normal + Intro + Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Mousumi GF Mode",
                            tint = primaryAurora,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Anup Sona ♥ Mousumi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Dev: Anup H4X · ${moodState.mood.labelBn}",
                        fontFamily = SpaceMonoLabelFamily,
                        fontSize = 11.sp,
                        color = primaryAurora.copy(alpha = 0.95f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, primaryAurora.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("gf_exit_normal_btn")
                            .pressBounce(onClick = onExitGfMode)
                    ) {
                        Text(
                            text = "Normal",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.60f)),
                        modifier = Modifier
                            .size(48.dp)
                            .pressBounce(onClick = onReplayIntro)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Replay Mousumi showcase",
                                tint = AuraNeonTokens.NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, primaryAurora.copy(alpha = 0.60f)),
                        modifier = Modifier
                            .size(48.dp)
                            .pressBounce(onClick = onOpenSettings)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 2. Emotional Telemetry Trio: Anger (রাগ), Ego (ইগো), Love (ভালোবাসা)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GfMeterCard(
                    label = "রাগ (Anger)",
                    value = moodState.anger,
                    accent = Color(0xFFFF3366),
                    modifier = Modifier.weight(1f)
                )
                GfMeterCard(
                    label = "ইগো (Ego)",
                    value = moodState.ego,
                    accent = Color(0xFFC084FC),
                    modifier = Modifier.weight(1f)
                )
                GfMeterCard(
                    label = "ভালোবাসা",
                    value = moodState.affection,
                    accent = Color(0xFF34D399),
                    modifier = Modifier.weight(1f)
                )
            }

            // 3. 3D Holographic Orbital Hero Centerpiece
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(240.dp)
                        .graphicsLayer {
                            scaleX = haloBreath
                            scaleY = haloBreath
                        }
                ) {
                    val r = size.minDimension * 0.46f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    rotate(ringSpin, pivot = center) {
                        drawOval(
                            brush = Brush.sweepGradient(
                                listOf(
                                    primaryAurora,
                                    Color.Transparent,
                                    secondaryAurora,
                                    Color.White.copy(alpha = 0.7f),
                                    primaryAurora
                                )
                            ),
                            topLeft = Offset(center.x - r, center.y - r * 0.66f),
                            size = Size(r * 2f, r * 1.32f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    rotate(-ringSpin * 0.75f + 42f, pivot = center) {
                        drawOval(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color(0xFF22D3EE),
                                    Color.Transparent,
                                    primaryAurora,
                                    Color.Transparent
                                )
                            ),
                            topLeft = Offset(center.x - r * 0.92f, center.y - r * 0.56f),
                            size = Size(r * 1.84f, r * 1.12f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(164.dp)
                        .clip(CircleShape)
                        .border(2.2.dp, primaryAurora.copy(alpha = 0.9f), CircleShape)
                        .clickable(onClick = onLaunchVoiceOrb)
                        .testTag("gf_hero_voice_orb")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.aura_home_hero),
                        contentDescription = "Mousumi GF 3D Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color.Transparent, primaryAurora.copy(alpha = 0.24f))
                                )
                            )
                    )
                }

                // Live Mood / Voice status badge tucked beneath the 3D portrait
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF100720).copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, primaryAurora.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (orbState == VoiceOrbState.SPEAKING) Icons.Rounded.GraphicEq else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = primaryAurora,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = caption.ifBlank {
                                if (brainLive) "বলো Anup Sona, তোমার মৌসুমি শুনছে…" else "মৌসুমি GF রেডি — কথা বলো Anup Sona!"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 4. Active Punishment Card (only visible when Mousumi gave Anup Sona a punishment)
            if (moodState.activePunishment.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF28081C).copy(alpha = 0.88f),
                    border = BorderStroke(1.2.dp, Color(0xFFFF3366).copy(alpha = 0.82f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("gf_punishment_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Active Punishment",
                            tint = Color(0xFFFF5C8A),
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "শাস্তি চলছে (${moodState.punishmentRemaining} বার বাকি)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFB4C8)
                            )
                            Text(
                                text = moodState.activePunishment,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFFF3366),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .pressBounce { onSendAsk("সরি সোনা, আই লাভ ইউ মৌসুমি") }
                        ) {
                            Text(
                                text = "সরি সোনা",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // 5. Interactive Quick GF Mood Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "আই লাভ ইউ মৌসুমি",
                    "রাগ করলে নাকি?",
                    "সরি সোনা",
                    "আমাকে শাস্তি দাও",
                    "Normal mode on"
                ).forEach { chipText ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, primaryAurora.copy(alpha = 0.50f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .pressBounce { onSendAsk(chipText) }
                    ) {
                        Text(
                            text = chipText,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.94f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // 6. Ask Mousumi GF Pill Input Bar
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF140928).copy(alpha = 0.92f),
                border = BorderStroke(1.4.dp, primaryAurora.copy(alpha = 0.78f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onLaunchVoiceOrb,
                        modifier = Modifier.testTag("gf_ask_mic_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice talk with Mousumi",
                            tint = primaryAurora,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (draftText.isEmpty()) {
                            Text(
                                text = "মৌসুমি কে বলো, Anup Sona…",
                                color = Color.White.copy(alpha = 0.68f),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = draftText,
                            onValueChange = onDraftChange,
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                            cursorBrush = SolidColor(primaryAurora),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (draftText.isNotBlank()) onSendAsk(draftText)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gf_ask_input")
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = primaryAurora,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("gf_ask_send_btn")
                            .pressBounce {
                                if (draftText.isNotBlank()) onSendAsk(draftText)
                                else onLaunchVoiceOrb()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send to Mousumi",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GfMeterCard(
    label: String,
    value: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val animProgress by animateFloatAsState(
        targetValue = (value.coerceIn(0, 100) / 100f),
        animationSpec = tween(420),
        label = "gf_meter_$label"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF120A24).copy(alpha = 0.84f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$value%",
                    fontFamily = SpaceMonoLabelFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            LinearProgressIndicator(
                progress = { animProgress },
                color = accent,
                trackColor = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
            )
        }
    }
}
