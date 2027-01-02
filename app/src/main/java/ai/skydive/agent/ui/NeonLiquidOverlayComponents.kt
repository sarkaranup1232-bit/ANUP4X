package ai.skydive.agent.ui

import ai.skydive.agent.R
import ai.skydive.agent.service.VoiceOrbState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

object NeonBorderPalette {
    val Cyan = Color(0xFF06B6D4)
    val Violet = Color(0xFFA855F7)
    val Magenta = Color(0xFFEC4899)
    val WarmGold = Color(0xFFFBBF24)
    val Emerald = Color(0xFF34D399)
    val GlassBase = Color(0x9E0D152B)
    val GlassRimHighlight = Color(0xB8E0F2FE)
}

/**
 * Reusable Jetpack Compose Feathered Neon Border Light running smoothly around all 4 edges:
 * Cyan (#06B6D4) -> Violet (#A855F7) -> Magenta (#EC4899) -> Warm Gold (#FBBF24),
 * with subtle twinkling edge starlight motes.
 */
@Composable
fun FeatheredBorderLight(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    orbState: VoiceOrbState = VoiceOrbState.IDLE,
    speakAmplitude: Float = 0f,
    screenShareActive: Boolean = false
) {
    if (!enabled) return

    val infinite = rememberInfiniteTransition(label = "feathered_neon_border")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "border_phase"
    )

    val speed = when {
        orbState == VoiceOrbState.SPEAKING -> 1.8f
        orbState == VoiceOrbState.LISTENING || screenShareActive -> 2.15f
        else -> 1f
    }
    val wave = ((sin(phase * speed * 2.0 * PI) + 1.0) * 0.5).toFloat()
    val energy = when {
        orbState == VoiceOrbState.SPEAKING -> (0.60f + 0.24f * wave + 0.36f * speakAmplitude).coerceIn(0.58f, 1f)
        orbState == VoiceOrbState.LISTENING || screenShareActive -> 0.68f + 0.26f * wave
        else -> 0.48f + 0.16f * wave
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val brush = Brush.sweepGradient(
            colors = listOf(
                NeonBorderPalette.Cyan,
                NeonBorderPalette.Violet,
                NeonBorderPalette.Magenta,
                NeonBorderPalette.WarmGold,
                NeonBorderPalette.Cyan
            ),
            center = Offset(size.width / 2f, size.height / 2f)
        )
        val cornerPx = 30.dp.toPx()
        rotate(degrees = phase * 360f * speed, pivot = Offset(size.width / 2f, size.height / 2f)) {
            val rings = listOf(22.dp.toPx() to 0.18f, 11.dp.toPx() to 0.36f, 4.5.dp.toPx() to 0.65f)
            rings.forEach { (strokePx, baseAlpha) ->
                val adjustedStroke = strokePx * (0.86f + 0.26f * energy)
                val inset = adjustedStroke * 0.30f
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(inset, inset),
                    size = Size(
                        width = (size.width - inset * 2f).coerceAtLeast(0f),
                        height = (size.height - inset * 2f).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    alpha = (baseAlpha * energy).coerceIn(0f, 0.92f),
                    style = Stroke(width = adjustedStroke)
                )
            }
            val rim = 2.4.dp.toPx()
            drawRoundRect(
                brush = brush,
                topLeft = Offset(rim * 0.5f, rim * 0.5f),
                size = Size(
                    width = (size.width - rim).coerceAtLeast(0f),
                    height = (size.height - rim).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                alpha = (0.76f + 0.24f * energy).coerceIn(0f, 1f),
                style = Stroke(width = rim)
            )
        }

        // Delicate twinkling edge starlight motes hugging the inner neon perimeter
        val starSpots = listOf(
            0.03f to 0.18f, 0.97f to 0.22f, 0.04f to 0.48f, 0.96f to 0.44f,
            0.03f to 0.72f, 0.97f to 0.68f, 0.05f to 0.88f, 0.95f to 0.84f,
            0.22f to 0.015f, 0.76f to 0.018f, 0.18f to 0.985f, 0.80f to 0.982f
        )
        starSpots.forEachIndexed { idx, (fx, fy) ->
            val twinkle = ((sin((phase * 2.0 * PI * 2.0) + idx * 1.1) + 1.0) * 0.5).toFloat()
            val color = when (idx % 3) {
                0 -> NeonBorderPalette.Cyan
                1 -> NeonBorderPalette.WarmGold
                else -> Color.White
            }
            drawCircle(
                color = color.copy(alpha = (0.35f + 0.60f * twinkle) * energy),
                radius = (1.3f + 1.3f * twinkle).dp.toPx(),
                center = Offset(size.width * fx, size.height * fy)
            )
        }
    }
}

/**
 * Radiant floating Glass Orb Mascot framed by counter-rotating cyan/violet/magenta/gold
 * concentric orbital rings and specular glass reflection.
 */
@Composable
fun MayaGlassOrbHero(
    orbState: VoiceOrbState,
    speakAmplitude: Float,
    screenShareActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 186.dp
) {
    val infinite = rememberInfiniteTransition(label = "maya_orb_rings")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_spin"
    )
    val breathe by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breathe"
    )
    val activeScale = when (orbState) {
        VoiceOrbState.SPEAKING -> (1f + 0.08f * speakAmplitude.coerceIn(0f, 1f)).coerceIn(1f, 1.10f)
        VoiceOrbState.LISTENING -> breathe * 1.02f
        else -> breathe
    }
    val containerSize = orbSize + 58.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(containerSize)
            .clickable(onClick = onClick)
            .testTag("maya_glass_orb_hero")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val baseR = orbSize.toPx() * 0.5f

            // Soft ethereal ambient bloom behind the glass orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonBorderPalette.Violet.copy(alpha = 0.42f),
                        NeonBorderPalette.Cyan.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = baseR * 1.65f
                ),
                radius = baseR * 1.65f,
                center = c
            )

            // 3 delicate counter-rotating concentric neon orbital rings
            val ringSpecs = listOf(
                Triple(baseR + 10.dp.toPx(), 1.8.dp.toPx(), spin),
                Triple(baseR + 18.dp.toPx(), 1.3.dp.toPx(), -spin * 1.3f),
                Triple(baseR + 25.dp.toPx(), 1.1.dp.toPx(), spin * 0.7f)
            )
            ringSpecs.forEachIndexed { idx, (radiusPx, strokePx, deg) ->
                val ringBrush = Brush.sweepGradient(
                    colors = if (screenShareActive) {
                        listOf(
                            NeonBorderPalette.Magenta,
                            NeonBorderPalette.WarmGold,
                            NeonBorderPalette.Cyan,
                            NeonBorderPalette.Magenta
                        )
                    } else {
                        listOf(
                            NeonBorderPalette.Cyan,
                            NeonBorderPalette.Violet,
                            NeonBorderPalette.Magenta,
                            NeonBorderPalette.WarmGold,
                            NeonBorderPalette.Cyan
                        )
                    },
                    center = c
                )
                rotate(degrees = deg, pivot = c) {
                    drawCircle(
                        brush = ringBrush,
                        radius = radiusPx,
                        center = c,
                        alpha = if (idx == 0) 0.90f else if (idx == 1) 0.65f else 0.48f,
                        style = Stroke(width = strokePx)
                    )
                }
            }
        }

        // Luminous glass sphere containing the cropped ethereal silhouette
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(orbSize)
                .scale(activeScale)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.85f),
                            NeonBorderPalette.Cyan.copy(alpha = 0.80f),
                            NeonBorderPalette.Violet.copy(alpha = 0.75f),
                            NeonBorderPalette.WarmGold.copy(alpha = 0.65f)
                        )
                    ),
                    shape = CircleShape
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.maya_orb_art),
                contentDescription = "Maya glowing voice orb",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Specular curved glass highlight sheen
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.36f), Color.Transparent)
                    ),
                    startAngle = 205f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.08f, size.height * 0.06f),
                    size = Size(size.width * 0.84f, size.height * 0.78f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

/**
 * Multi-strand animated neon sine waveform drawn inside the Liquid Glass Pill,
 * responding smoothly to idle breathing, listening pulses, and speaking amplitude.
 */
@Composable
fun NeonVoiceWaveform(
    isListening: Boolean,
    isSpeaking: Boolean,
    amplitude: Float,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "liquid_glass_wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening || isSpeaking) 1150 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val energy = when {
        isSpeaking -> (0.55f + 0.45f * amplitude.coerceIn(0f, 1f)).coerceIn(0.45f, 1f)
        isListening -> 0.80f
        else -> 0.36f
    }

    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val w = size.width
        val maxAmp = (size.height * 0.40f) * energy
        val strands = listOf(
            Triple(NeonBorderPalette.Cyan, 1.0f, 0f),
            Triple(NeonBorderPalette.Violet, 0.78f, 1.4f),
            Triple(NeonBorderPalette.Magenta, 0.60f, 2.7f)
        )
        strands.forEachIndexed { idx, (color, scale, shift) ->
            val path = Path()
            val steps = 48
            for (i in 0..steps) {
                val u = i.toFloat() / steps
                val env = sin(u * PI).toFloat()
                val y = midY + sin(u * 3.0 * PI * 2.0 + phase + shift).toFloat() * maxAmp * scale * env
                val x = u * w
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = color.copy(alpha = if (idx == 0) 0.40f else 0.28f),
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = path,
                color = if (idx == 0) Color(0xFFE0F2FE) else color.copy(alpha = 0.92f),
                style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Iconic bottom Liquid Glass Pill matching the reference design:
 * Left mini glowing Maya orb + Center live neon waveform + Right sparkling Mic button.
 * Every touch control preserves a >= 48dp target.
 */
@Composable
fun LiquidGlassWaveformPill(
    isListening: Boolean,
    isSpeaking: Boolean,
    amplitude: Float,
    screenShareActive: Boolean,
    onToggleScreenShare: () -> Unit,
    onToggleMic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rimBrush = Brush.horizontalGradient(
        colors = if (screenShareActive) {
            listOf(NeonBorderPalette.Magenta, NeonBorderPalette.WarmGold, NeonBorderPalette.Cyan)
        } else {
            listOf(
                NeonBorderPalette.GlassRimHighlight.copy(alpha = 0.72f),
                NeonBorderPalette.Cyan.copy(alpha = 0.55f),
                NeonBorderPalette.Violet.copy(alpha = 0.65f),
                NeonBorderPalette.Magenta.copy(alpha = 0.55f)
            )
        }
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = NeonBorderPalette.GlassBase,
        border = BorderStroke(1.3.dp, rimBrush),
        shadowElevation = 18.dp,
        modifier = modifier
            .height(64.dp)
            .testTag("liquid_glass_waveform_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                            NeonBorderPalette.Cyan.copy(alpha = 0.08f)
                        )
                    )
                )
                .padding(horizontal = 8.dp)
        ) {
            // Left mini glowing Maya orb (toggles Live Screen Share / Vision)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (screenShareActive) 2.dp else 1.2.dp,
                        color = if (screenShareActive) NeonBorderPalette.WarmGold else NeonBorderPalette.Cyan,
                        shape = CircleShape
                    )
                    .clickable(onClick = onToggleScreenShare)
                    .testTag("liquid_pill_mini_orb")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.maya_orb_art),
                    contentDescription = if (screenShareActive) "Stop screen share" else "Start Live Vision screen share",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Center live neon sine waveform
            NeonVoiceWaveform(
                isListening = isListening,
                isSpeaking = isSpeaking,
                amplitude = amplitude,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            )

            // Right sparkling microphone button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isListening) NeonBorderPalette.Emerald.copy(alpha = 0.22f)
                        else Color.White.copy(alpha = 0.10f)
                    )
                    .clickable(onClick = onToggleMic)
                    .testTag("liquid_pill_mic_sparkle")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "Listening" else "Speak command",
                    tint = if (isListening) NeonBorderPalette.Emerald else Color(0xFFF0F9FF),
                    modifier = Modifier.size(23.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = NeonBorderPalette.WarmGold,
                    modifier = Modifier
                        .size(11.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = (-7).dp, y = 7.dp)
                )
            }
        }
    }
}

/**
 * Draggable Liquid Glass Floating Pill combining Voice trigger, one-tap Screen Share / Live Vision
 * toggle, and Neon Border Light toggle.
 */
@Composable
fun LiquidGlassPill(
    isListening: Boolean,
    screenShareActive: Boolean,
    borderLightEnabled: Boolean,
    onToggleMic: () -> Unit,
    onToggleScreenShare: () -> Unit,
    onToggleBorderLight: () -> Unit,
    modifier: Modifier = Modifier,
    draggable: Boolean = false
) {
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    val rimBrush = Brush.linearGradient(
        colors = if (screenShareActive) {
            listOf(NeonBorderPalette.Magenta, NeonBorderPalette.WarmGold, NeonBorderPalette.Cyan)
        } else {
            listOf(
                NeonBorderPalette.Cyan.copy(alpha = 0.85f),
                NeonBorderPalette.Violet.copy(alpha = 0.65f),
                NeonBorderPalette.Magenta.copy(alpha = 0.55f)
            )
        }
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = NeonBorderPalette.GlassBase,
        border = BorderStroke(1.3.dp, rimBrush),
        shadowElevation = 14.dp,
        modifier = modifier
            .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
            .then(
                if (draggable) {
                    Modifier.pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            dragX += dragAmount.x
                            dragY += dragAmount.y
                        }
                    }
                } else Modifier
            )
            .testTag("liquid_glass_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isListening) NeonBorderPalette.Emerald.copy(alpha = 0.22f)
                        else NeonBorderPalette.Cyan.copy(alpha = 0.16f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isListening) NeonBorderPalette.Emerald else NeonBorderPalette.Cyan.copy(alpha = 0.65f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onToggleMic)
                    .testTag("liquid_pill_mic")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "Listening" else "Speak command",
                    tint = if (isListening) NeonBorderPalette.Emerald else NeonBorderPalette.Cyan,
                    modifier = Modifier.size(22.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (screenShareActive) NeonBorderPalette.Magenta.copy(alpha = 0.24f) else Color.Transparent,
                border = BorderStroke(
                    1.dp,
                    if (screenShareActive) NeonBorderPalette.Magenta else NeonBorderPalette.Cyan.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggleScreenShare)
                    .testTag("liquid_pill_screen_share")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = if (screenShareActive) Icons.Rounded.StopScreenShare else Icons.Rounded.ScreenShare,
                        contentDescription = if (screenShareActive) "Stop screen sharing" else "Start screen share",
                        tint = if (screenShareActive) NeonBorderPalette.WarmGold else NeonBorderPalette.Cyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (screenShareActive) "Sharing • Stop" else "Live Vision",
                        color = if (screenShareActive) NeonBorderPalette.WarmGold else Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (borderLightEnabled) NeonBorderPalette.Violet.copy(alpha = 0.22f)
                        else Color.Transparent
                    )
                    .clickable(onClick = onToggleBorderLight)
                    .testTag("liquid_pill_border_light")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = if (borderLightEnabled) "Turn off border light" else "Turn on border light",
                    tint = if (borderLightEnabled) NeonBorderPalette.Violet else Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** Crisp Granted / Missing / Optional status badge for the Permission Matrix Dashboard. */
@Composable
fun PermissionStatusBadge(
    granted: Boolean,
    optional: Boolean = false
) {
    val label = when {
        granted -> "Granted"
        optional -> "Optional"
        else -> "Missing"
    }
    val tint = when {
        granted -> NeonBorderPalette.Emerald
        optional -> NeonBorderPalette.WarmGold
        else -> NeonBorderPalette.Magenta
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.16f),
        border = BorderStroke(0.9.dp, tint.copy(alpha = 0.65f))
    ) {
        Text(
            text = label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
