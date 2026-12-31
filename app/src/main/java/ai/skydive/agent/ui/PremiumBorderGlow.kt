package ai.skydive.agent.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * DeepX Ultimate signature border light — soft purple / cyan / blue / pink.
 *
 * The light travels smoothly around the border using a rotating linear gradient (the same
 * cheap technique as the existing BorderBeamPill). It is draw-phase-only: it never triggers
 * recomposition, allocates no bitmaps and uses no RenderEffect blur, so it stays light on CPU
 * and battery. A wide, very-low-alpha stroke supplies the "glow" without expensive blur.
 */
val PremiumGlowColors = listOf(
    Color(0xFF8B5CF6), // soft purple
    Color(0xFF22D3EE), // cyan
    Color(0xFF3B82F6), // blue
    Color(0xFFEC4899), // pink
    Color(0xFF8B5CF6)  // loop back to purple
)

/**
 * Draws an animated premium light border around the modified element.
 *
 * @param active when false the border is drawn statically (no infinite animation).
 * @param cornerRadius corner radius matching the element's shape.
 * @param strokeWidth crisp core line width.
 * @param glow when true adds a soft wide halo stroke.
 * @param durationMillis one full travel loop; slower = calmer / more premium.
 */
fun Modifier.premiumBorderGlow(
    active: Boolean = true,
    cornerRadius: Dp = 24.dp,
    strokeWidth: Dp = 1.4.dp,
    glow: Boolean = true,
    durationMillis: Int = 6200,
    colors: List<Color> = PremiumGlowColors
): Modifier = composed {
    val density = LocalDensity.current
    val cornerPx = with(density) { cornerRadius.toPx() }
    val strokePx = with(density) { strokeWidth.toPx() }

    val angle = if (active) {
        val transition = rememberInfiniteTransition(label = "premium_border_light")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMillis, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "premium_border_angle"
        ).value
    } else {
        0f
    }

    this.drawWithContent {
        drawContent()
        if (size.width <= 1f || size.height <= 1f) return@drawWithContent

        val w = size.width
        val h = size.height
        val half = strokePx / 2f
        val inset = half
        val rectSize = Size(w - strokePx, h - strokePx)
        val topLeft = Offset(inset, inset)
        val radius = CornerRadius(cornerPx.coerceAtMost(minOf(w, h) / 2f))

        // Quiet static rim so the edge is always defined even between beam passes.
        drawRoundRect(
            color = Color.White.copy(alpha = 0.07f),
            topLeft = topLeft,
            size = rectSize,
            cornerRadius = radius,
            style = Stroke(width = strokePx)
        )

        val rad = Math.toRadians(angle.toDouble()).toFloat()
        val cx = w / 2f
        val cy = h / 2f
        // Elliptical travel keeps the beam speed visually even on tall / wide rectangles.
        val dx = cos(rad) * w * 0.72f
        val dy = sin(rad) * h * 0.92f
        val beam = Brush.linearGradient(
            colors = colors,
            start = Offset(cx - dx, cy - dy),
            end = Offset(cx + dx, cy + dy)
        )

        if (glow) {
            drawRoundRect(
                brush = beam,
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = radius,
                alpha = 0.10f,
                style = Stroke(width = strokePx * 5f)
            )
            drawRoundRect(
                brush = beam,
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = radius,
                alpha = 0.16f,
                style = Stroke(width = strokePx * 2.4f)
            )
        }

        drawRoundRect(
            brush = beam,
            topLeft = topLeft,
            size = rectSize,
            cornerRadius = radius,
            style = Stroke(width = strokePx)
        )
    }
}

/**
 * Full-screen, non-interactive ambient border-light frame for the home screen.
 * Place as the last child of a Box so it draws over content edges but never intercepts touch.
 */
@Composable
fun PremiumAmbientBorder(
    modifier: Modifier = Modifier,
    active: Boolean = true
) {
    Box(
        modifier = modifier
            .premiumBorderGlow(
                active = active,
                cornerRadius = 30.dp,
                strokeWidth = 1.3.dp,
                glow = true
            )
    )
}
