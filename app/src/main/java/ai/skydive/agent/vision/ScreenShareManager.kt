package ai.skydive.agent.vision

import ai.skydive.agent.R
import ai.skydive.agent.accessibility.SkydiveAccessibilityService
import ai.skydive.agent.accessibility.UiNodeSnapshot
import ai.skydive.agent.brain.GeminiModelDiscovery
import ai.skydive.agent.core.AgentPrefs
import ai.skydive.agent.service.McpState
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Structured action returned by Gemini Vision after combining a live screen JPEG snapshot
 * with the privacy-masked Accessibility UI node tree.
 */
data class ScreenVisionDecision(
    val reply: String,
    val actionType: String = "answer",
    val nodeId: String? = null,
    val xNorm: Float? = null,
    val yNorm: Float? = null,
    val textToType: String? = null,
    val direction: String? = null,
    val statusChip: String = ""
)

/**
 * Privacy-first, throttled MediaProjection + ImageReader Screen Share manager & Gemini Vision
 * "See & Act" operator pipeline.
 *
 * Guardrails:
 * 1. Never captures silently: always publishes `"Sharing Screen • Tap to Stop"` to [McpState].
 * 2. Registers [MediaProjection.Callback] BEFORE `createVirtualDisplay()` (required on API 34–36).
 * 3. Masks password fields (`password == true`) before serializing any UI node tree for the LLM.
 */
object ScreenShareManager {

    private const val DEFAULT_THROTTLE_MS = 650L
    private const val MAX_NODES_FOR_VISION = 85
    private const val JPEG_QUALITY = 76
    private const val MASKED_PLACEHOLDER = "••••••••"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sharing = AtomicBoolean(false)

    @Volatile private var projection: MediaProjection? = null
    @Volatile private var projectionCallback: MediaProjection.Callback? = null
    @Volatile private var virtualDisplay: VirtualDisplay? = null
    @Volatile private var imageReader: ImageReader? = null
    @Volatile private var captureJob: Job? = null
    @Volatile private var lastFrameSha1: String = ""
    @Volatile private var latestFrameJpeg: ByteArray? = null

    fun isSharing(): Boolean = sharing.get()

    fun latestFrame(): ByteArray? = latestFrameJpeg

    /** Opens the translucent system MediaProjection consent flow right over the active app. */
    fun requestConsentFromOverlay(context: Context) {
        val intent = Intent(context.applicationContext, ScreenShareConsentActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { context.applicationContext.startActivity(intent) }
    }

    /** Stops live screen capture cleanly and clears the active sharing badge immediately. */
    fun stopSharing(context: Context? = null) {
        sharing.set(false)
        captureJob?.cancel()
        captureJob = null
        lastFrameSha1 = ""
        latestFrameJpeg = null

        val proj = projection
        val cb = projectionCallback
        projection = null
        projectionCallback = null

        if (proj != null && cb != null) {
            runCatching { proj.unregisterCallback(cb) }
        }
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { proj?.stop() }

        McpState.setScreenShareActive(false)
        McpState.setPointerStatusChip("")
        McpState.appendLog("Live screen sharing stopped")
        context?.applicationContext?.let { ctx ->
            runCatching { ctx.stopService(Intent(ctx, ScreenShareForegroundService::class.java)) }
        }
    }

    internal fun beginProjection(
        appContext: Context,
        mediaProjection: MediaProjection,
        widthPx: Int,
        heightPx: Int,
        densityDpi: Int,
        throttleMs: Long = DEFAULT_THROTTLE_MS
    ): Boolean {
        stopSharing()
        val safeW = widthPx.coerceIn(360, 1080)
        val safeH = heightPx.coerceIn(640, 2400)
        val safeDpi = densityDpi.coerceIn(120, 480)

        val cb = object : MediaProjection.Callback() {
            override fun onStop() {
                stopSharing(appContext)
            }
        }
        projection = mediaProjection
        projectionCallback = cb

        // Android 14+ (API 34–36) strictly mandates registerCallback before createVirtualDisplay.
        runCatching {
            mediaProjection.registerCallback(cb, Handler(Looper.getMainLooper()))
        }.onFailure {
            stopSharing(appContext)
            return false
        }

        val reader = ImageReader.newInstance(safeW, safeH, PixelFormat.RGBA_8888, 2)
        imageReader = reader
        val display = runCatching {
            mediaProjection.createVirtualDisplay(
                "MousumiLiveVision",
                safeW,
                safeH,
                safeDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                null
            )
        }.getOrNull()

        if (display == null) {
            stopSharing(appContext)
            return false
        }

        virtualDisplay = display
        sharing.set(true)
        McpState.setScreenShareActive(true, "Sharing Screen • Tap to Stop")
        McpState.appendLog("Live screen sharing active (${safeW}x$safeH, throttled ${throttleMs}ms)")

        captureJob = scope.launch {
            while (isActive && sharing.get()) {
                val frame = grabThrottledJpeg()
                if (frame != null && frame.isNotEmpty()) {
                    val digest = sha1(frame)
                    if (digest != lastFrameSha1) {
                        lastFrameSha1 = digest
                        latestFrameJpeg = frame
                    }
                }
                delay(throttleMs.coerceAtLeast(350L))
            }
        }
        return true
    }

    /**
     * Captures the freshest frame from ImageReader, crops row-stride padding artifacts, compresses
     * to JPEG, and immediately recycles bitmaps to keep memory flat.
     */
    fun grabThrottledJpeg(): ByteArray? {
        val reader = imageReader ?: return null
        val image = runCatching { reader.acquireLatestImage() }.getOrNull() ?: return null
        return try {
            val plane = image.planes.firstOrNull() ?: return null
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val imgW = image.width
            val imgH = image.height
            if (imgW <= 0 || imgH <= 0 || pixelStride <= 0) return null

            val rowPaddingPx = (rowStride - pixelStride * imgW) / pixelStride
            val rawBmp = Bitmap.createBitmap(imgW + rowPaddingPx.coerceAtLeast(0), imgH, Bitmap.Config.ARGB_8888)
            rawBmp.copyPixelsFromBuffer(buffer)
            val cropped = if (rowPaddingPx > 0) {
                Bitmap.createBitmap(rawBmp, 0, 0, imgW, imgH).also { rawBmp.recycle() }
            } else {
                rawBmp
            }
            try {
                ByteArrayOutputStream(32 * 1024).use { out ->
                    cropped.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    out.toByteArray()
                }
            } finally {
                cropped.recycle()
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { image.close() }
        }
    }

    /**
     * Privacy Guardrail: replaces all text/labels/hints on password nodes before building any
     * prompt payload for the multimodal LLM.
     */
    fun redactSensitiveNodes(nodes: List<UiNodeSnapshot>): List<UiNodeSnapshot> =
        nodes.map { node ->
            if (node.password) {
                node.copy(
                    label = MASKED_PLACEHOLDER,
                    hint = if (node.hint.isNotBlank()) "password field" else ""
                )
            } else {
                node
            }
        }

    /** Parses a strict JSON object returned by Gemini Vision into a [ScreenVisionDecision]. */
    fun parseDecision(rawText: String): ScreenVisionDecision? {
        val start = rawText.indexOf('{')
        val end = rawText.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        val obj: JsonObject = runCatching {
            json.parseToJsonElement(rawText.substring(start, end + 1)).jsonObject
        }.getOrNull() ?: return null

        val action = obj["action"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase().orEmpty()
            .ifBlank { "answer" }
        val reply = obj["reply"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            .ifBlank { "Done." }
        val nodeId = obj["nodeId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        val xNorm = obj["x"]?.jsonPrimitive?.floatOrNull?.coerceIn(0f, 1f)
        val yNorm = obj["y"]?.jsonPrimitive?.floatOrNull?.coerceIn(0f, 1f)
        val text = obj["text"]?.jsonPrimitive?.contentOrNull
        val direction = obj["direction"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase()
        val chip = obj["chip"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank {
            when (action) {
                "click", "tap" -> "Clicking…"
                "type" -> "Typing…"
                "scroll" -> "Scrolling…"
                else -> ""
            }
        }
        return ScreenVisionDecision(
            reply = reply,
            actionType = action,
            nodeId = nodeId,
            xNorm = xNorm,
            yNorm = yNorm,
            textToType = text,
            direction = direction,
            statusChip = chip
        )
    }

    /**
     * Combines the latest live screen frame (MediaProjection or Accessibility fallback), the
     * masked Accessibility UI node tree, and the user's command, sends it to Gemini Vision, and
     * optionally dispatches the resulting action with the glowing Cute Pointer Arrow.
     */
    suspend fun analyzeAndAct(
        context: Context,
        userPrompt: String,
        executeAction: Boolean = true,
        onSpeakBrief: (String) -> Unit = {}
    ): ScreenVisionDecision? = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val apiKey = AgentPrefs.getEffectiveGeminiApiKey(app)
        if (apiKey.isBlank()) {
            val fallback = ScreenVisionDecision(
                reply = "স্ক্রিন বিশ্লেষণ করতে সেটিংসে Gemini API Key দিন।",
                actionType = "answer"
            )
            onSpeakBrief(fallback.reply)
            return@withContext fallback
        }

        val a11y = SkydiveAccessibilityService.instance
        val tree = a11y?.captureUiTree(maxNodes = MAX_NODES_FOR_VISION, updateActionCache = true)
        val safeNodes = tree?.nodes?.let(::redactSensitiveNodes).orEmpty()
        val frameBytes = grabThrottledJpeg() ?: latestFrameJpeg ?: if (a11y != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                a11y.captureScreenJpeg(maxWidth = 900, quality = JPEG_QUALITY, reuseIfFreshMs = 400L, waitForSlot = false)?.first?.readBytes()
            }.getOrNull()
        } else null

        val uiJson = buildJsonArray {
            safeNodes.take(MAX_NODES_FOR_VISION).forEach { n ->
                add(buildJsonObject {
                    put("id", n.id)
                    put("label", n.label.take(64))
                    put("hint", n.hint.take(32))
                    put("x", n.normCenterX)
                    put("y", n.normCenterY)
                    put("clickable", n.clickable)
                    put("editable", n.editable)
                    put("scrollable", n.scrollable)
                    put("password", n.password)
                })
            }
        }.toString()

        val systemInstruction = """
            You are Mousumi, a fast, helpful Android Live Screen Vision assistant.
            Given the screen image (if attached), the privacy-masked UI node tree, and the user's command
            (Bengali, Hindi, or English), output ONLY strict JSON with keys:
            {"reply":"short natural reply in user's language","action":"answer|click|type|scroll","nodeId":"optional","x":0.0..1.0,"y":0.0..1.0,"text":"optional text for type","direction":"up|down|left|right","chip":"Clicking...|Typing...|Scrolling..."}
            Never enter or read password fields (password=true).
        """.trimIndent()

        val partsJson = buildJsonArray {
            add(buildJsonObject {
                put("text", "User command: $userPrompt\nForeground app: ${tree?.foregroundPackage.orEmpty()}\nUI nodes: $uiJson")
            })
            if (frameBytes != null && frameBytes.isNotEmpty()) {
                add(buildJsonObject {
                    put("inlineData", buildJsonObject {
                        put("mimeType", "image/jpeg")
                        put("data", Base64.encodeToString(frameBytes, Base64.NO_WRAP))
                    })
                })
            }
        }

        val payload = buildJsonObject {
            put("systemInstruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", systemInstruction) })
                })
            })
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("parts", partsJson)
                })
            })
            put("generationConfig", buildJsonObject {
                put("temperature", 0.2)
                put("maxOutputTokens", 280)
                put("responseMimeType", "application/json")
            })
        }.toString()

        var decision: ScreenVisionDecision? = null
        val models = runCatching { GeminiModelDiscovery.searchModels(apiKey) }.getOrDefault(listOf("gemini-2.5-flash"))
        for (model in models.take(3)) {
            val raw = runCatching {
                val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 3_500
                    readTimeout = 10_000
                    setRequestProperty("x-goog-api-key", apiKey)
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                try {
                    conn.outputStream.use { it.write(payload.toByteArray(StandardCharsets.UTF_8)) }
                    if (conn.responseCode !in 200..299) return@runCatching null
                    val body = conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                    json.parseToJsonElement(body).jsonObject["candidates"]?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            if (!raw.isNullOrBlank()) {
                decision = parseDecision(raw)
                if (decision != null) break
            }
        }

        val resolved = decision ?: return@withContext null
        if (executeAction && a11y != null && tree != null) {
            val (screenW, screenH) = SkydiveAccessibilityService.screenSize(app)
            val targetX = resolved.xNorm?.let { it * screenW }
            val targetY = resolved.yNorm?.let { it * screenH }
            val chipLabel = resolved.statusChip.ifBlank { "Working…" }

            when (resolved.actionType) {
                "click", "tap" -> {
                    McpState.setPointerStatusChip(chipLabel)
                    if (targetX != null && targetY != null) {
                        McpState.notifyCursorPoint(targetX, targetY, press = true, travelMs = 175L, label = chipLabel)
                    }
                    a11y.tapNodeOrPoint(resolved.nodeId, targetX, targetY, tree.epochId)
                }
                "type" -> {
                    val text = resolved.textToType.orEmpty()
                    if (text.isNotBlank()) {
                        McpState.setPointerStatusChip(chipLabel)
                        if (targetX != null && targetY != null) {
                            McpState.notifyCursorPoint(targetX, targetY, press = false, travelMs = 160L, label = chipLabel)
                        }
                        a11y.typeText(resolved.nodeId, text, submit = false, expectedEpoch = tree.epochId)
                    }
                }
                "scroll" -> {
                    McpState.setPointerStatusChip(chipLabel)
                    McpState.notifyCursorPoint(screenW * 0.5f, screenH * 0.52f, press = false, travelMs = 150L, label = chipLabel)
                    a11y.scroll(resolved.direction ?: "down", expectedEpoch = tree.epochId)
                }
            }
        }
        if (resolved.reply.isNotBlank()) {
            onSpeakBrief(resolved.reply)
        }
        resolved
    }

    private fun sha1(bytes: ByteArray): String = runCatching {
        val md = MessageDigest.getInstance("SHA-1")
        md.digest(bytes).joinToString("") { "%02x".format(it) }
    }.getOrDefault("")
}

/**
 * Dedicated foreground service with `foregroundServiceType="mediaProjection"`, started ONLY after
 * the user approves Android's MediaProjection dialog in [ScreenShareConsentActivity].
 */
class ScreenShareForegroundService : Service() {

    companion object {
        const val ACTION_START = "ai.skydive.agent.vision.ACTION_START_SCREEN_SHARE"
        const val ACTION_STOP = "ai.skydive.agent.vision.ACTION_STOP_SCREEN_SHARE"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        private const val CHANNEL_ID = "mousumi_screen_share_v1"
        private const val NOTIFICATION_ID = 4208

        fun startWithProjection(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context.applicationContext, ScreenShareForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.applicationContext.startForegroundService(intent)
            } else {
                context.applicationContext.startService(intent)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            ScreenShareManager.stopSharing(applicationContext)
            stopSelf()
            return START_NOT_STICKY
        }
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, android.app.Activity.RESULT_CANCELED)
            ?: android.app.Activity.RESULT_CANCELED
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        if (resultCode != android.app.Activity.RESULT_OK || resultData == null) {
            ScreenShareManager.stopSharing(applicationContext)
            stopSelf()
            return START_NOT_STICKY
        }

        val promoted = runCatching {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                } else 0
            )
            true
        }.getOrDefault(false)

        if (!promoted) {
            ScreenShareManager.stopSharing(applicationContext)
            stopSelf()
            return START_NOT_STICKY
        }

        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        val projection = runCatching { mpm?.getMediaProjection(resultCode, resultData) }.getOrNull()
        if (projection == null) {
            ScreenShareManager.stopSharing(applicationContext)
            stopSelf()
            return START_NOT_STICKY
        }

        val dm = resources.displayMetrics
        val targetW = (dm.widthPixels * 0.65f).toInt().coerceIn(480, 960)
        val targetH = (dm.heightPixels * 0.65f).toInt().coerceIn(800, 1920)
        val ok = ScreenShareManager.beginProjection(
            appContext = applicationContext,
            mediaProjection = projection,
            widthPx = targetW,
            heightPx = targetH,
            densityDpi = dm.densityDpi
        )
        if (!ok) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        ScreenShareManager.stopSharing()
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Live Screen Share & Vision",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active indicator while Mousumi sees your screen on demand."
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, ScreenShareForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            901,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_skydive_notif)
            .setContentTitle("Sharing Screen • Tap to Stop")
            .setContentText("Mousumi Live Vision is active. Password fields stay masked.")
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, "Stop", stopPi)
            .setContentIntent(stopPi)
            .build()
    }
}
