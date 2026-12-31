package ai.skydive.agent.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ai.skydive.agent.R
import ai.skydive.agent.service.VoiceOrbState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object AuraNeonTokens {
    val DeepCosmicVoid = Color(0xFF04060F)
    val DeepNavyTop = Color(0xFF071A2F)
    val DeepTealMist = Color(0xFF0B3042)
    val SunsetCoralGlow = Color(0xFFB54A3E)
    val NeonElectricBlue = Color(0xFF2563EB)
    val NeonCyan = Color(0xFF38BDF8)
    val NeonViolet = Color(0xFF8B5CF6)
    val NeonMagenta = Color(0xFFF472B6)
    val NeonWarmGold = Color(0xFFFBBF24)
    val GlassCardFill = Color(0xFF070E27)
    val GlassBorderBlue = Color(0xFF2E5BFF)
}

/**
 * Clean outer neon halo + sharp luminous border matching Image 2 cards & dock.
 */
fun Modifier.auraNeonCardHalo(
    cornerRadius: Dp = 18.dp,
    glowColor: Color = AuraNeonTokens.GlassBorderBlue,
    active: Boolean = false
): Modifier = this.drawBehind {
    val rPx = cornerRadius.toPx()
    val corner = CornerRadius(rPx, rPx)
    drawRoundRect(
        color = glowColor.copy(alpha = if (active) 0.28f else 0.16f),
        topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
        size = Size(size.width + 4.dp.toPx(), size.height + 4.dp.toPx()),
        cornerRadius = corner,
        style = Stroke(width = if (active) 5.dp.toPx() else 3.5.dp.toPx())
    )
}

/**
 * Full-screen atmospheric backdrop matching the live aura voice mode:
 * deep navy/teal sky at top fading into warm coral-amber nebula at bottom-left,
 * dotted with gently drifting stars.
 */
@Composable
fun AuraVoiceStageBackdrop(
    audioAmplitude: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "aura_voice_bg")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "star_drift"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "nebula_pulse"
    )
    val stars = remember {
        listOf(
            Triple(0.14f, 0.12f, 1.5f), Triple(0.28f, 0.08f, 1.2f), Triple(0.62f, 0.09f, 1.8f),
            Triple(0.82f, 0.18f, 1.4f), Triple(0.10f, 0.31f, 1.3f), Triple(0.90f, 0.36f, 1.6f),
            Triple(0.18f, 0.56f, 1.2f), Triple(0.84f, 0.61f, 1.7f), Triple(0.38f, 0.77f, 1.4f),
            Triple(0.68f, 0.82f, 1.3f), Triple(0.12f, 0.86f, 1.6f), Triple(0.51f, 0.16f, 1.1f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AuraNeonTokens.DeepCosmicVoid)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val amp = audioAmplitude.coerceIn(0f, 1f)

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AuraNeonTokens.DeepNavyTop,
                        Color(0xFF061121),
                        Color(0xFF090D19)
                    )
                )
            )

            // Top-right cyan-teal aura cloud
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuraNeonTokens.DeepTealMist.copy(alpha = 0.65f + amp * 0.15f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.82f, h * 0.18f),
                    radius = w * 0.85f * pulse
                ),
                center = Offset(w * 0.82f, h * 0.18f),
                radius = w * 0.85f * pulse
            )

            // Bottom-left warm sunset coral aura cloud (signature look from screenshot)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuraNeonTokens.SunsetCoralGlow.copy(alpha = 0.62f + amp * 0.22f),
                        Color(0xFF6B2427).copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.16f, h * 0.88f),
                    radius = w * 0.95f * (0.94f + amp * 0.14f)
                ),
                center = Offset(w * 0.16f, h * 0.88f),
                radius = w * 0.95f * (0.94f + amp * 0.14f)
            )

            // Subtle central violet halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuraNeonTokens.NeonViolet.copy(alpha = 0.16f + amp * 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.38f),
                    radius = w * 0.65f
                ),
                center = Offset(w * 0.5f, h * 0.38f),
                radius = w * 0.65f
            )

            // Twinkling stars
            stars.forEachIndexed { idx, (sx, sy, sr) ->
                val phase = (drift * 2f * PI.toFloat() + idx * 0.9f)
                val alpha = 0.25f + 0.55f * ((sin(phase) + 1f) * 0.5f)
                val yOff = sin(phase * 0.5f) * 4.dp.toPx()
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = sr.dp.toPx(),
                    center = Offset(w * sx, h * sy + yOff)
                )
            }
        }
        content()
    }
}

/**
 * Multi-ring glowing orbital aura companion orb matching the video (00:00-00:14) & Image 1:
 * - Centered glowing girl portrait inside a smooth vignette circle
 * - Counter-rotating multi-color neon rings (magenta, gold, cyan, violet)
 * - Animated wind-swept hair shimmer streaks + audio-reactive breathing
 */
@Composable
fun AuraMultiRingOrb(
    orbState: VoiceOrbState,
    audioAmplitude: Float,
    isMuted: Boolean,
    orbSize: Dp = 248.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "aura_multi_orb")
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "ring_rot"
    )
    val counterRotation by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(13000, easing = LinearEasing), RepeatMode.Restart),
        label = "ring_counter_rot"
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "hair_wave"
    )

    val smoothAmp by animateFloatAsState(
        targetValue = if (isMuted) 0.04f else when (orbState) {
            VoiceOrbState.SPEAKING -> (0.25f + audioAmplitude * 0.75f).coerceIn(0f, 1f)
            VoiceOrbState.LISTENING -> (0.18f + audioAmplitude * 0.65f).coerceIn(0f, 1f)
            VoiceOrbState.THINKING -> 0.42f
            VoiceOrbState.IDLE -> 0.10f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "smooth_orb_amp"
    )

    val clickableModifier = if (onClick != null) {
        modifier
            .size(orbSize)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    } else {
        modifier.size(orbSize)
    }

    Box(
        modifier = clickableModifier,
        contentAlignment = Alignment.Center
    ) {
        val innerSize = orbSize * 0.76f

        // Outer ambient bloom (reacts smoothly to voice without moving portrait frame)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.5f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuraNeonTokens.NeonElectricBlue.copy(alpha = 0.34f + smoothAmp * 0.25f),
                        AuraNeonTokens.NeonViolet.copy(alpha = 0.18f + smoothAmp * 0.15f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r * (0.98f + smoothAmp * 0.12f)
                ),
                center = center,
                radius = r * (0.98f + smoothAmp * 0.12f)
            )
        }

        // Locked steady glowing portrait inside circular clip (zero frame/head wobble)
        Box(
            modifier = Modifier
                .size(innerSize)
                .clip(CircleShape)
                .background(Color(0xFF070D28)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.aura_orb_portrait),
                contentDescription = "Aura glowing companion",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Fixed crop scale so only interior portrait displays cleanly with zero shake
                        scaleX = 1.12f
                        scaleY = 1.12f
                    }
            )

            // Animated flowing luminous hair-shimmer ribbons inside the portrait (left + right locks, figure stays 100% locked)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Left cascading wind-swept hair strands
                for (i in 0..5) {
                    val t = i / 5f
                    val offsetY = h * (0.36f + t * 0.34f)
                    val p = Path().apply {
                        moveTo(w * (0.34f + t * 0.06f), h * (0.28f + t * 0.08f))
                        cubicTo(
                            w * (0.22f + t * 0.03f),
                            offsetY + sin(wavePhase * 1.15f + i * 0.7f) * 9.dp.toPx(),
                            w * (0.12f + t * 0.04f),
                            offsetY + 18.dp.toPx() + cos(wavePhase + i * 0.8f) * 11.dp.toPx(),
                            0f,
                            offsetY + 28.dp.toPx() + sin(wavePhase * 1.3f + i) * 8.dp.toPx()
                        )
                    }
                    drawPath(
                        path = p,
                        color = when (i % 3) {
                            0 -> AuraNeonTokens.NeonCyan.copy(alpha = 0.24f + smoothAmp * 0.26f)
                            1 -> AuraNeonTokens.NeonMagenta.copy(alpha = 0.26f + smoothAmp * 0.28f)
                            else -> Color.White.copy(alpha = 0.20f + smoothAmp * 0.20f)
                        },
                        style = Stroke(width = (1.8f + smoothAmp * 1.3f).dp.toPx(), cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen
                    )
                }

                // Right cheek/shoulder loose hair wisps swaying gently
                for (r in 0..1) {
                    val rp = Path().apply {
                        moveTo(w * (0.68f + r * 0.03f), h * (0.30f + r * 0.06f))
                        cubicTo(
                            w * 0.76f + sin(wavePhase + r) * 5.dp.toPx(),
                            h * 0.44f,
                            w * 0.72f + cos(wavePhase + r) * 6.dp.toPx(),
                            h * 0.56f,
                            w * 0.82f,
                            h * (0.68f + r * 0.05f)
                        )
                    }
                    drawPath(
                        path = rp,
                        color = AuraNeonTokens.NeonCyan.copy(alpha = 0.20f + smoothAmp * 0.22f),
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen
                    )
                }

                // Soft inner edge vignette
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0xFF0A1438).copy(alpha = 0.45f)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = w * 0.52f
                    ),
                    radius = w * 0.52f
                )
            }
        }

        // 4 Counter-rotating elliptical neon orbital aura rings (magenta, gold, cyan, violet)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.5f)
            val baseD = innerSize.toPx()
            val expand = 1f + smoothAmp * 0.08f

            val ringConfigs = listOf(
                Triple(
                    ringRotation,
                    Pair(baseD * 1.07f * expand, baseD * 1.01f * expand),
                    listOf(AuraNeonTokens.NeonMagenta, AuraNeonTokens.NeonWarmGold, AuraNeonTokens.NeonCyan, AuraNeonTokens.NeonMagenta)
                ),
                Triple(
                    counterRotation + 38f,
                    Pair(baseD * 1.13f * expand, baseD * 1.04f * expand),
                    listOf(AuraNeonTokens.NeonCyan, Color.White, AuraNeonTokens.NeonViolet, AuraNeonTokens.NeonCyan)
                ),
                Triple(
                    ringRotation * 1.35f + 115f,
                    Pair(baseD * 1.03f * expand, baseD * 1.14f * expand),
                    listOf(AuraNeonTokens.NeonWarmGold.copy(alpha = 0.85f), AuraNeonTokens.NeonMagenta, AuraNeonTokens.NeonElectricBlue, AuraNeonTokens.NeonWarmGold.copy(alpha = 0.85f))
                ),
                Triple(
                    counterRotation * 0.8f + 210f,
                    Pair(baseD * 1.17f * expand, baseD * 1.09f * expand),
                    listOf(AuraNeonTokens.NeonViolet.copy(alpha = 0.7f), AuraNeonTokens.NeonCyan.copy(alpha = 0.8f), Color.Transparent, AuraNeonTokens.NeonViolet.copy(alpha = 0.7f))
                )
            )

            ringConfigs.forEachIndexed { idx, (angle, dims, colors) ->
                val (rw, rh) = dims
                rotate(degrees = angle, pivot = center) {
                    val topLeft = Offset(center.x - rw * 0.5f, center.y - rh * 0.5f)
                    val rectSize = Size(rw, rh)
                    val sweep = Brush.sweepGradient(colors = colors, center = center)
                    // Glow stroke
                    drawOval(
                        brush = sweep,
                        topLeft = topLeft,
                        size = rectSize,
                        alpha = 0.34f + smoothAmp * 0.28f,
                        style = Stroke(width = (4.6f - idx * 0.55f).dp.toPx())
                    )
                    // Crisp core filament
                    drawOval(
                        brush = sweep,
                        topLeft = topLeft,
                        size = rectSize,
                        alpha = 0.88f,
                        style = Stroke(width = (1.65f - idx * 0.15f).dp.toPx())
                    )

                    // Orbiting luminous comet particle riding along the elliptical ring path
                    val tRad = ((wavePhase * (1.2f + idx * 0.28f)) + idx * 1.6f)
                    val px = center.x + (rw * 0.5f) * cos(tRad)
                    val py = center.y + (rh * 0.5f) * sin(tRad)
                    val cometColor = colors.first().copy(alpha = 0.95f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, cometColor, Color.Transparent),
                            center = Offset(px, py),
                            radius = (7.5f + smoothAmp * 3.5f).dp.toPx()
                        ),
                        radius = (7.5f + smoothAmp * 3.5f).dp.toPx(),
                        center = Offset(px, py),
                        blendMode = BlendMode.Screen
                    )
                }
            }
        }
    }
}

/**
 * Full-bleed Home Hero portrait where the girl stands 100% locked/steady in her frame,
 * while ONLY her flowing hair-waves glide smoothly in the breeze alongside pulsing
 * flower-clip glow and drifting starlight motes (matching Image 2 & Video 01:17-01:20).
 */
@Composable
fun AuraFlowingHairHero(
    orbState: VoiceOrbState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "aura_home_hero")
    val windPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
        label = "wind_phase"
    )
    val shimmerSlide by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "hair_shimmer_slide"
    )
    val flowerPulse by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flower_glow"
    )

    val activeBoost = when (orbState) {
        VoiceOrbState.SPEAKING -> 1.35f
        VoiceOrbState.LISTENING -> 1.2f
        VoiceOrbState.THINKING -> 1.25f
        VoiceOrbState.IDLE -> 1f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Locked 100% static companion portrait — ZERO frame/head/body movement
        Image(
            painter = painterResource(id = R.drawable.aura_home_hero),
            contentDescription = "Aura companion portrait",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Flowing wind-swept hair-only wave ribbons + travelling shimmer + flower pulse + vignette
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft top and bottom cosmic black fade so the hero blends cleanly into cards
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to AuraNeonTokens.DeepCosmicVoid,
                    0.13f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1.0f to AuraNeonTokens.DeepCosmicVoid
                )
            )
            // Left & right vignette
            drawRect(
                brush = Brush.horizontalGradient(
                    0.0f to AuraNeonTokens.DeepCosmicVoid.copy(alpha = 0.90f),
                    0.12f to Color.Transparent,
                    0.88f to Color.Transparent,
                    1.0f to AuraNeonTokens.DeepCosmicVoid.copy(alpha = 0.90f)
                )
            )

            // Flower hair-clip pulsing aura (steady over the left-top flower clip)
            val flowerCenter = Offset(w * 0.268f, h * 0.258f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuraNeonTokens.NeonMagenta.copy(alpha = 0.45f * flowerPulse),
                        AuraNeonTokens.NeonViolet.copy(alpha = 0.16f * flowerPulse),
                        Color.Transparent
                    ),
                    center = flowerCenter,
                    radius = w * 0.15f
                ),
                center = flowerCenter,
                radius = w * 0.15f,
                blendMode = BlendMode.Screen
            )

            // Animated flowing hair-wave ribbons strictly along her hair locks (12 multi-tier wind waves)
            val strands = 12
            for (i in 0 until strands) {
                val t = i / (strands - 1f)
                val startX = w * (0.28f + t * 0.15f)
                val startY = h * (0.23f + t * 0.12f)
                val endX = w * (0.02f + t * 0.25f)
                val endY = h * (0.45f + t * 0.39f)
                val phase = windPhase * activeBoost + i * 0.62f

                val path = Path().apply {
                    moveTo(startX, startY)
                    cubicTo(
                        w * (0.20f + t * 0.06f) + sin(phase) * 10.dp.toPx(),
                        h * (0.35f + t * 0.10f) + cos(phase * 0.88f) * 8.dp.toPx(),
                        w * (0.09f + t * 0.12f) + cos(phase * 1.12f) * 14.dp.toPx(),
                        h * (0.45f + t * 0.15f) + sin(phase * 1.22f) * 10.dp.toPx(),
                        endX + sin(phase * 0.95f) * 8.dp.toPx(),
                        endY + cos(phase * 1.05f) * 7.dp.toPx()
                    )
                }

                // Travelling luminous wind highlight sliding down the hair strand
                val waveT = ((shimmerSlide + t * 0.42f) % 1f)
                val highlightBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        (waveT - 0.24f).coerceIn(0f, 1f) to Color.Transparent,
                        waveT.coerceIn(0.05f, 0.95f) to when (i % 4) {
                            0 -> AuraNeonTokens.NeonMagenta.copy(alpha = 0.62f)
                            1 -> AuraNeonTokens.NeonCyan.copy(alpha = 0.58f)
                            2 -> AuraNeonTokens.NeonViolet.copy(alpha = 0.54f)
                            else -> Color.White.copy(alpha = 0.56f)
                        },
                        (waveT + 0.24f).coerceIn(0f, 1f) to Color.Transparent
                    ),
                    start = Offset(startX, startY),
                    end = Offset(endX, endY)
                )

                drawPath(
                    path = path,
                    brush = highlightBrush,
                    style = Stroke(width = (3.6f - t * 1.2f).dp.toPx(), cap = StrokeCap.Round),
                    blendMode = BlendMode.Screen
                )
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.20f + 0.12f * sin(phase).coerceAtLeast(0f)),
                    style = Stroke(width = 1.05.dp.toPx(), cap = StrokeCap.Round),
                    blendMode = BlendMode.Screen
                )
            }

            // Lower shoulder & flowing cape silk aura ripples (hair tips & drape highlight only)
            for (sIdx in 0..3) {
                val sPhase = windPhase * activeBoost + sIdx * 0.95f + 0.4f
                val silkWave = Path().apply {
                    moveTo(w * (0.34f + sIdx * 0.10f), h * (0.62f + sIdx * 0.04f))
                    cubicTo(
                        w * (0.49f + sIdx * 0.05f),
                        h * (0.57f + sIdx * 0.03f) + sin(sPhase) * 7.dp.toPx(),
                        w * (0.65f + sIdx * 0.04f),
                        h * (0.65f + sIdx * 0.03f) + cos(sPhase) * 8.dp.toPx(),
                        w * (0.88f - sIdx * 0.04f),
                        h * (0.75f + sIdx * 0.05f)
                    )
                }
                val silkColor = if (sIdx % 2 == 0) AuraNeonTokens.NeonCyan else AuraNeonTokens.NeonMagenta
                drawPath(
                    path = silkWave,
                    color = silkColor.copy(alpha = 0.24f + 0.12f * sin(sPhase).coerceAtLeast(0f)),
                    style = Stroke(width = (2.3f - sIdx * 0.35f).dp.toPx(), cap = StrokeCap.Round),
                    blendMode = BlendMode.Screen
                )
            }

            // Right-side cascading loose hair lock waves
            for (rIdx in 0..3) {
                val rPhase = windPhase * activeBoost + rIdx * 0.95f
                val rightWave = Path().apply {
                    moveTo(w * (0.69f + rIdx * 0.02f), h * (0.18f + rIdx * 0.05f))
                    cubicTo(
                        w * (0.80f + rIdx * 0.02f) + sin(rPhase) * 7.dp.toPx(),
                        h * (0.33f + rIdx * 0.02f),
                        w * (0.72f + rIdx * 0.02f) + cos(rPhase * 1.1f) * 8.dp.toPx(),
                        h * (0.48f + rIdx * 0.02f),
                        w * (0.83f + rIdx * 0.01f) + sin(rPhase * 0.9f) * 6.dp.toPx(),
                        h * (0.62f + rIdx * 0.04f)
                    )
                }
                drawPath(
                    path = rightWave,
                    color = (if (rIdx % 2 == 0) AuraNeonTokens.NeonMagenta else AuraNeonTokens.NeonCyan)
                        .copy(alpha = 0.32f - rIdx * 0.05f),
                    style = Stroke(width = (2.5f - rIdx * 0.45f).dp.toPx(), cap = StrokeCap.Round),
                    blendMode = BlendMode.Screen
                )
            }

            // Gentle twinkling starlight motes drifting softly around her hair backdrop
            for (s in 0..9) {
                val sx = ((s * 0.13f + 0.08f + sin(windPhase * 0.35f + s) * 0.015f) % 0.92f).coerceIn(0.05f, 0.95f)
                val sy = ((s * 0.11f + 0.12f + cos(windPhase * 0.28f + s * 1.4f) * 0.018f) % 0.85f).coerceIn(0.08f, 0.88f)
                val a = 0.32f + 0.55f * ((sin(windPhase + s * 1.2f) + 1f) * 0.5f)
                drawCircle(
                    color = if (s % 2 == 0) Color.White.copy(alpha = a) else AuraNeonTokens.NeonCyan.copy(alpha = a),
                    radius = (1.1f + (s % 3) * 0.5f).dp.toPx(),
                    center = Offset(w * sx, h * sy)
                )
            }
        }
    }
}

/**
 * Full-width glowing multi-strand audio waveform ribbon at the bottom of the live voice stage
 * (matches Image 1 & Video 00:00-01:20).
 */
@Composable
fun AuraBottomWaveformRibbon(
    orbState: VoiceOrbState,
    audioAmplitude: Float,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "aura_wave_ribbon")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase"
    )
    val smoothAmp by animateFloatAsState(
        targetValue = if (isMuted) 0.03f else when (orbState) {
            VoiceOrbState.SPEAKING -> (0.28f + audioAmplitude * 0.72f).coerceIn(0f, 1f)
            VoiceOrbState.LISTENING -> (0.20f + audioAmplitude * 0.68f).coerceIn(0f, 1f)
            VoiceOrbState.THINKING -> 0.42f
            VoiceOrbState.IDLE -> 0.12f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "wave_amp"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        val w = size.width
        val h = size.height
        val midY = h * 0.56f
        val maxAmpPx = h * (0.14f + smoothAmp * 0.34f)

        val strands = listOf(
            Triple(1.0f, 1.0f, AuraNeonTokens.NeonCyan),
            Triple(1.35f, 0.75f, Color.White),
            Triple(0.85f, 0.90f, Color(0xFFFF8C6B))
        )

        val steps = 72
        strands.forEachIndexed { idx, (freqScale, ampScale, color) ->
            val path = Path()
            val strandPhase = phase * (1f + idx * 0.25f) + idx * 1.4f
            for (step in 0..steps) {
                val u = step / steps.toFloat()
                val x = w * u
                // Smooth envelope tapers near screen edges and peaks cleanly in center-right/center
                val env = sin(u * PI.toFloat())
                val yOff = sin(u * 3.2f * PI.toFloat() * freqScale + strandPhase) * maxAmpPx * ampScale * env
                val y = midY + yOff
                if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            // Soft glow aura
            drawPath(
                path = path,
                color = color.copy(alpha = 0.28f + smoothAmp * 0.22f),
                style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round),
                blendMode = BlendMode.Screen
            )
            // Crisp filament
            drawPath(
                path = path,
                color = color.copy(alpha = 0.92f),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                blendMode = BlendMode.Screen
            )
        }

        // Signature 4-point star sparkle on the right side of the ribbon
        val starX = w * 0.835f
        val starY = midY
        val starR = (8.dp.toPx()) * (0.85f + smoothAmp * 0.35f)
        val starPath = Path().apply {
            moveTo(starX, starY - starR)
            quadraticTo(starX, starY, starX + starR, starY)
            quadraticTo(starX, starY, starX, starY + starR)
            quadraticTo(starX, starY, starX - starR, starY)
            quadraticTo(starX, starY, starX, starY - starR)
            close()
        }
        drawPath(
            path = starPath,
            color = AuraNeonTokens.NeonCyan.copy(alpha = 0.45f),
            blendMode = BlendMode.Screen
        )
    }
}
