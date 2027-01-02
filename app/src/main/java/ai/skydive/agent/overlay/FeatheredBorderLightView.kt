package ai.skydive.agent.overlay

import ai.skydive.agent.service.VoiceOrbState
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.sin

/**
 * Full-screen, 100% touch-passthrough Feathered Neon Border Light rendered on `WindowManager`
 * with `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCHABLE | FLAG_LAYOUT_IN_SCREEN | FLAG_LAYOUT_NO_LIMITS`.
 *
 * Colors sweep smoothly across all four edges:
 * Cyan (#06B6D4) -> Violet (#A855F7) -> Magenta (#EC4899) -> Warm Gold (#FBBF24) -> Cyan.
 *
 * Reactive modes:
 * - IDLE: calm breathing neon glow
 * - LISTENING: fast energetic pulse
 * - SPEAKING: rhythmic wave synced to [speakAmplitude]
 */
class FeatheredBorderLightView(context: Context) : View(context) {

    enum class PulseMode { IDLE, LISTENING, SPEAKING }

    companion object {
        private val NEON_COLORS = intArrayOf(
            Color.parseColor("#06B6D4"), // Cyan
            Color.parseColor("#A855F7"), // Violet
            Color.parseColor("#EC4899"), // Magenta
            Color.parseColor("#FBBF24"), // Warm Gold
            Color.parseColor("#06B6D4")  // Wrap cleanly
        )

        fun resolvePulseMode(orbState: VoiceOrbState, screenShareActive: Boolean): PulseMode = when {
            orbState == VoiceOrbState.SPEAKING -> PulseMode.SPEAKING
            orbState == VoiceOrbState.LISTENING || screenShareActive -> PulseMode.LISTENING
            else -> PulseMode.IDLE
        }
    }

    private val density = resources.displayMetrics.density
    private val rect = RectF()
    private val gradientMatrix = Matrix()
    private var sweepShader: SweepGradient? = null

    private var pulseMode: PulseMode = PulseMode.IDLE
    private var phase = 0f
    private var speakAmplitude = 0f
    private var animator: ValueAnimator? = null
    private var active = false

    private val featherPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }

    fun updateState(orbState: VoiceOrbState, speakAmp: Float, screenShareActive: Boolean) {
        pulseMode = resolvePulseMode(orbState, screenShareActive)
        speakAmplitude = speakAmp.coerceIn(0f, 1f)
        if (active) invalidate()
    }

    fun setAnimationActive(enable: Boolean) {
        if (active == enable) return
        active = enable
        if (enable) {
            startAnimator()
        } else {
            stopAnimator()
        }
    }

    private fun startAnimator() {
        if (animator?.isRunning == true) return
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 5200L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                phase = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun stopAnimator() {
        animator?.cancel()
        animator = null
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            sweepShader = SweepGradient(w / 2f, h / 2f, NEON_COLORS, null)
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val shader = sweepShader ?: return
        if (w <= 0f || h <= 0f) return

        val speedMultiplier = when (pulseMode) {
            PulseMode.IDLE -> 1f
            PulseMode.LISTENING -> 2.1f
            PulseMode.SPEAKING -> 1.7f
        }
        val wave = (sin((phase * speedMultiplier * 2.0 * PI)).toFloat() + 1f) * 0.5f
        val energy = when (pulseMode) {
            PulseMode.IDLE -> 0.42f + 0.16f * wave
            PulseMode.LISTENING -> 0.65f + 0.30f * wave
            PulseMode.SPEAKING -> (0.58f + 0.25f * wave + 0.38f * speakAmplitude).coerceIn(0.55f, 1f)
        }

        gradientMatrix.setRotate(phase * 360f * speedMultiplier, w / 2f, h / 2f)
        shader.setLocalMatrix(gradientMatrix)
        featherPaint.shader = shader
        corePaint.shader = shader

        val cornerR = 30f * density
        // Softly feathered 3-ring halo along all four screen edges (zero center obstruction)
        val rings = floatArrayOf(18f, 9f, 4.5f)
        val alphas = floatArrayOf(0.18f, 0.34f, 0.62f)
        for (i in rings.indices) {
            val stroke = rings[i] * density * (0.85f + 0.30f * energy)
            val inset = stroke * 0.35f
            rect.set(inset, inset, w - inset, h - inset)
            featherPaint.strokeWidth = stroke
            featherPaint.alpha = (255f * alphas[i] * energy).toInt().coerceIn(0, 220)
            canvas.drawRoundRect(rect, cornerR, cornerR, featherPaint)
        }

        // Crisp luminous inner rim
        val rimStroke = 2.2f * density
        val rimInset = rimStroke * 0.5f
        rect.set(rimInset, rimInset, w - rimInset, h - rimInset)
        corePaint.strokeWidth = rimStroke
        corePaint.alpha = (255f * (0.72f + 0.28f * energy)).toInt().coerceIn(0, 255)
        canvas.drawRoundRect(rect, cornerR, cornerR, corePaint)

        // Delicate twinkling edge starlight motes (matching the luminous neon aesthetic)
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val spots = arrayOf(
            floatArrayOf(0.03f, 0.18f), floatArrayOf(0.97f, 0.22f),
            floatArrayOf(0.04f, 0.50f), floatArrayOf(0.96f, 0.45f),
            floatArrayOf(0.03f, 0.74f), floatArrayOf(0.97f, 0.70f),
            floatArrayOf(0.22f, 0.015f), floatArrayOf(0.76f, 0.018f),
            floatArrayOf(0.20f, 0.985f), floatArrayOf(0.80f, 0.982f)
        )
        for (i in spots.indices) {
            val twinkle = (sin(phase * 4.0 * PI + i * 1.1).toFloat() + 1f) * 0.5f
            starPaint.color = when (i % 3) {
                0 -> Color.parseColor("#06B6D4")
                1 -> Color.parseColor("#FBBF24")
                else -> Color.WHITE
            }
            starPaint.alpha = (255f * (0.35f + 0.60f * twinkle) * energy).toInt().coerceIn(0, 255)
            canvas.drawCircle(w * spots[i][0], h * spots[i][1], (1.2f + 1.2f * twinkle) * density, starPaint)
        }
    }

    override fun onDetachedFromWindow() {
        stopAnimator()
        super.onDetachedFromWindow()
    }
}
