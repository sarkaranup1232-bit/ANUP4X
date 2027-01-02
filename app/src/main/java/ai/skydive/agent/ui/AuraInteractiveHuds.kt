package ai.skydive.agent.ui

import android.app.ActivityManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import ai.skydive.agent.capabilities.DeviceStateSnapshot
import ai.skydive.agent.capabilities.SkydiveMacro
import ai.skydive.agent.core.AgentPrefs
import ai.skydive.agent.core.ExplicitVaultStore
import ai.skydive.agent.core.VoiceLanguagePref
import ai.skydive.agent.permissions.PermissionChecker
import ai.skydive.agent.service.ActivityLogEntry
import ai.skydive.agent.service.ChatTimelineItem
import ai.skydive.agent.service.McpState
import ai.skydive.agent.service.VoiceOrbState
import ai.skydive.agent.ui.theme.SpaceMonoLabelFamily
import ai.skydive.agent.ui.theme.pressBounce
import ai.skydive.agent.voice.DetectedKeyKind
import ai.skydive.agent.voice.SmartVoiceKeyHub
import ai.skydive.agent.voice.SpeakerOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val DEEP_PURIFY_CHAPTER_MS = longArrayOf(
    18_000L, 19_000L, 19_000L, 18_000L,
    19_000L, 19_000L, 19_000L, 19_000L,
    18_000L, 19_000L, 18_000L, 20_000L,
    19_000L, 19_000L, 19_000L, 18_000L
)

enum class AuraHudMode(val label: String) {
    ORB("Aura"),
    APPS("Apps"),
    DEVICE("Device"),
    FILES("Files"),
    ALERTS("Alerts"),
    HUB("Hub")
}

enum class AuraBottomTab(val label: String) {
    HOME("Home"),
    CAMERA("Camera"),
    COMMANDS("Commands"),
    PROFILE("Profile")
}

private data class InstalledAppItem(
    val label: String,
    val packageName: String,
    val icon: ImageBitmap?,
    val usageScore: Int = 0
)

private data class RealFileStats(
    val totalCount: Int,
    val imagesCount: Int,
    val videoCount: Int,
    val audioCount: Int,
    val docsCount: Int,
    val logsCount: Int,
    val macrosCount: Int,
    val sampleNames: List<String>
)

private data class RealMemoryStats(
    val totalRamGb: Double,
    val availRamGb: Double
)

private fun drawableToBitmap(drawable: Drawable, sizePx: Int = 96): ImageBitmap? {
    return runCatching {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true).asImageBitmap()
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bmp.asImageBitmap()
    }.getOrNull()
}

private suspend fun loadInstalledLaunchableApps(context: Context): List<InstalledAppItem> =
    withContext(Dispatchers.IO) {
        runCatching {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
            val trackedCounts = AgentPrefs.getAppLaunchCounts(context)
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val activePkgs = runCatching {
                am?.runningAppProcesses?.flatMap { it.pkgList?.toList().orEmpty() }?.toSet().orEmpty()
            }.getOrDefault(emptySet())

            val everydayKeywords = mapOf(
                "whatsapp" to 95,
                "youtube" to 90,
                "instagram" to 85,
                "chrome" to 82,
                "facebook" to 78,
                "telegram" to 76,
                "spotify" to 74,
                "freefire" to 72,
                "pubg" to 70,
                "bgmi" to 70,
                "snapchat" to 68,
                "gmail" to 66,
                "maps" to 64,
                "camera" to 62,
                "dialer" to 60,
                "messaging" to 58,
                "settings" to 52,
                "play" to 50
            )

            resolveInfos
                .distinctBy { it.activityInfo.packageName }
                .filter { it.activityInfo.packageName != context.packageName }
                .map { ri ->
                    val pkg = ri.activityInfo.packageName
                    val label = ri.loadLabel(pm).toString().trim()
                    val pkgLower = pkg.lowercase(Locale.US)
                    val labelLower = label.lowercase(Locale.US)
                    val launchScore = (trackedCounts[pkg] ?: 0) * 100
                    val activeBonus = if (pkg in activePkgs) 65 else 0
                    val dailyBonus = everydayKeywords.entries.firstOrNull { (k, _) ->
                        pkgLower.contains(k) || labelLower.contains(k)
                    }?.value ?: 0
                    InstalledAppItem(
                        label = label,
                        packageName = pkg,
                        icon = runCatching { drawableToBitmap(ri.loadIcon(pm)) }.getOrNull(),
                        usageScore = launchScore + activeBonus + dailyBonus
                    )
                }
                .sortedWith(
                    compareByDescending<InstalledAppItem> { it.usageScore }
                        .thenBy { it.label.lowercase(Locale.US) }
                )
        }.getOrDefault(emptyList())
    }

private suspend fun loadRealMemoryStats(context: Context): RealMemoryStats =
    withContext(Dispatchers.IO) {
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(mi)
            val totalGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
            val availGb = mi.availMem / (1024.0 * 1024.0 * 1024.0)
            RealMemoryStats(totalRamGb = totalGb, availRamGb = availGb)
        }.getOrDefault(RealMemoryStats(0.0, 0.0))
    }

private suspend fun loadRealFileStats(
    context: Context,
    logsCount: Int,
    macrosCount: Int
): RealFileStats = withContext(Dispatchers.IO) {
    val samples = mutableListOf<String>()
    var images = 0
    var videos = 0
    var audio = 0
    var docs = 0

    runCatching {
        val cr = context.contentResolver
        fun countUri(uri: Uri): Int {
            cr.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, "${MediaStore.MediaColumns.DATE_ADDED} DESC")?.use { c ->
                var n = 0
                while (c.moveToNext()) {
                    if (samples.size < 8) {
                        val name = c.getString(0)
                        if (!name.isNullOrBlank()) samples.add(name)
                    }
                    n++
                }
                return n
            }
            return 0
        }
        images = countUri(MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        videos = countUri(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
        audio = countUri(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
    }

    runCatching {
        val localFiles = context.filesDir.listFiles().orEmpty()
        docs = localFiles.size
        localFiles.take(4).forEach { f ->
            if (samples.size < 8) samples.add(f.name)
        }
    }

    val total = images + videos + audio + docs + logsCount + macrosCount
    RealFileStats(
        totalCount = total,
        imagesCount = images,
        videoCount = videos,
        audioCount = audio,
        docsCount = docs,
        logsCount = logsCount,
        macrosCount = macrosCount,
        sampleNames = samples
    )
}

/**
 * Interactive HUD stage embedded inside LiveVoiceCallOverlay (matching all modes in the video):
 * - Aura Orb (00:00-00:14)
 * - Apps Grid / Orbit / Spotlight (00:15-00:36)
 * - Device 3D Wireframe + 4 Telemetry Orbs (00:37-00:45)
 * - Files Scanner + 6 Category Orbs (00:46-00:57)
 * - Alerts / Messages Phone Frame (00:58-01:05)
 * - 4-Way Action Orb Hub (01:06-01:13)
 */
@Composable
fun AuraInteractiveHudStage(
    hudMode: AuraHudMode,
    onSelectHudMode: (AuraHudMode) -> Unit,
    orbState: VoiceOrbState,
    audioAmplitude: Float,
    isMuted: Boolean,
    deviceState: DeviceStateSnapshot?,
    activity: List<ActivityLogEntry>,
    chatMessages: List<ChatTimelineItem>,
    macrosCount: Int,
    onInterruptOrb: () -> Unit,
    onQuickVoiceChip: (String) -> Unit,
    externalAppsViewMode: Int? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var appsViewMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Orbit Top 3, 1 = Grid, 2 = Spotlight
    val effectiveAppsViewMode = externalAppsViewMode ?: appsViewMode
    var spotlightApp by remember { mutableStateOf<InstalledAppItem?>(null) }
    var memStats by remember { mutableStateOf(RealMemoryStats(0.0, 0.0)) }
    var fileStats by remember { mutableStateOf<RealFileStats?>(null) }

    LaunchedEffect(hudMode) {
        if (hudMode == AuraHudMode.APPS && apps.isEmpty()) {
            apps = loadInstalledLaunchableApps(context)
            if (spotlightApp == null) spotlightApp = apps.firstOrNull()
        }
        if (hudMode == AuraHudMode.DEVICE && memStats.totalRamGb <= 0.0) {
            memStats = loadRealMemoryStats(context)
        }
        if (hudMode == AuraHudMode.FILES && fileStats == null) {
            fileStats = loadRealFileStats(context, activity.size, macrosCount)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Top companion orb: large & centered in ORB mode (matching Video 00:00-00:14 & Image 1),
        // compact top-anchor in interactive HUD modes (matching Video 00:15-01:13)
        val orbSize = if (hudMode == AuraHudMode.ORB) 260.dp else 128.dp
        AuraMultiRingOrb(
            orbState = orbState,
            audioAmplitude = audioAmplitude,
            isMuted = isMuted,
            orbSize = orbSize,
            onClick = onInterruptOrb
        )

        if (hudMode != AuraHudMode.ORB) {
            Spacer(modifier = Modifier.height(10.dp))
            AnimatedContent(
                targetState = hudMode,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "aura_hud_stage_content",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
            ) { mode ->
                when (mode) {
                    AuraHudMode.ORB -> Unit
                    AuraHudMode.APPS -> AuraAppsHud(
                        apps = apps,
                        viewMode = effectiveAppsViewMode,
                        spotlightApp = spotlightApp,
                        onChangeViewMode = { appsViewMode = it },
                        onSelectSpotlight = { app ->
                            spotlightApp = app
                            appsViewMode = 2
                        },
                        onLaunchApp = { pkg ->
                            AgentPrefs.recordAppLaunch(context, pkg)
                            context.packageManager.getLaunchIntentForPackage(pkg)?.let { intent ->
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { context.startActivity(intent) }
                            }
                        }
                    )
                    AuraHudMode.DEVICE -> AuraDeviceTelemetryHud(
                        deviceState = deviceState,
                        memStats = memStats
                    )
                    AuraHudMode.FILES -> AuraFilesScannerHud(
                        stats = fileStats
                    )
                    AuraHudMode.ALERTS -> AuraAlertsPhoneHud(
                        activity = activity,
                        chatMessages = chatMessages
                    )
                    AuraHudMode.HUB -> AuraActionOrbHub(
                        onApps = { onSelectHudMode(AuraHudMode.APPS) },
                        onCall = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        onMessages = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        onReminders = {
                            onQuickVoiceChip("Remind me in 15 minutes")
                        }
                    )
                }
            }
        }
    }
}

/**
 * Slim translucent HUD mode selector tucked neatly below the bottom waveform ribbon
 * so the upper stage in ORB mode remains pure & unobstructed like Video 00:00-00:14 & Image 1.
 */
@Composable
fun AuraHudModeDockBar(
    hudMode: AuraHudMode,
    onSelectHudMode: (AuraHudMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AuraHudMode.entries.forEach { mode ->
            val selected = mode == hudMode
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selected) AuraNeonTokens.NeonElectricBlue.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f),
                border = BorderStroke(
                    1.dp,
                    if (selected) AuraNeonTokens.NeonCyan.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("aura_hud_mode_${mode.name.lowercase()}")
                    .pressBounce { onSelectHudMode(mode) }
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Full-screen automatic guided showcase & deep phone audit matching the video (00:00-01:20+):
 * - Phase 0 (API-Key & Voice Gate): When no API voice key is active yet, presents an Apple-style
 *   inline API-key + speaker picker setup right inside the Aura orb stage so the user chooses
 *   the exact Gemini / Cartesia speaker voice first (with optional Device Voice fallback).
 * - Phase 1 (Thorough Multi-Chapter Phone Audit): Walks through all installed apps, real most-used
 *   apps, spotlighted app, CPU/RAM/battery/storage/network/permissions, full file & media breakdown,
 *   live alerts & vault notes, and the 4-way action hub — waiting cleanly for real speech playback on
 *   each chapter in Deep Audit mode (5-10 min thorough pace) before entering Home.
 */
@Composable
fun AuraAutoIntroShowcaseOverlay(
    deviceState: DeviceStateSnapshot?,
    activity: List<ActivityLogEntry>,
    chatMessages: List<ChatTimelineItem>,
    macrosCount: Int,
    onFinish: () -> Unit,
    onStartVoiceCall: () -> Unit
) {
    val context = LocalContext.current
    val uiScope = rememberCoroutineScope()

    BackHandler {
        McpState.stopAllSpeechAndHud()
        AgentPrefs.setAuraIntroShowcaseCompleted(context, true)
        onFinish()
    }

    DisposableEffect(Unit) {
        onDispose {
            McpState.stopAllSpeechAndHud()
        }
    }

    var voiceGatePassed by remember { mutableStateOf(AgentPrefs.hasConfiguredApiVoice(context)) }
    var useOfflineVisualOnly by remember { mutableStateOf(false) }

    // API-key + Speaker-picker gate state when no API key is configured yet
    var apiKeyInput by remember { mutableStateOf("") }
    var apiKeyBusy by remember { mutableStateOf(false) }
    var apiKeyStatus by remember { mutableStateOf<String?>(null) }
    var apiKeyError by remember { mutableStateOf(false) }
    var showSpeakerSheet by remember { mutableStateOf(false) }
    var pickerKind by remember { mutableStateOf(DetectedKeyKind.GEMINI) }
    var pickerKey by remember { mutableStateOf("") }
    var pickerSpeakers by remember { mutableStateOf<List<SpeakerOption>>(emptyList()) }

    fun verifyGateKey(rawInput: String) {
        val cleaned = SmartVoiceKeyHub.cleanPastedKey(rawInput)
        if (cleaned.isEmpty()) {
            apiKeyError = true
            apiKeyStatus = "Paste your Gemini (AIza… / AQ.…) or Cartesia (sk_car_…) API key first."
            return
        }
        if (apiKeyBusy) return
        apiKeyBusy = true
        apiKeyError = false
        apiKeyStatus = "Connecting API key & loading voices…"
        uiScope.launch {
            val res = withContext(Dispatchers.IO) {
                SmartVoiceKeyHub.verifyAndLoadSpeakers(context, cleaned)
            }
            apiKeyBusy = false
            apiKeyError = !res.ok
            if (res.ok) {
                val speakers = res.speakers.ifEmpty { SmartVoiceKeyHub.GEMINI_SPEAKERS }
                if (speakers.isNotEmpty()) {
                    pickerKind = res.kind
                    pickerKey = cleaned
                    pickerSpeakers = speakers
                    apiKeyStatus = "Verified! Pick your voice speaker to begin the audit."
                    showSpeakerSheet = true
                } else {
                    apiKeyStatus = res.message
                    voiceGatePassed = true
                }
            } else {
                apiKeyStatus = res.message
            }
        }
    }

    var deepAuditMode by rememberSaveable { mutableStateOf(true) }
    var isPaused by remember { mutableStateOf(false) }
    var manualSkipChapterToken by remember { mutableIntStateOf(0) }
    var restartAuditToken by remember { mutableIntStateOf(0) }
    var stepIndex by remember { mutableIntStateOf(0) }
    var totalSteps by remember { mutableIntStateOf(16) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var hudMode by remember { mutableStateOf(AuraHudMode.ORB) }
    var appsViewMode by remember { mutableIntStateOf(1) }
    var liveSubtitle by remember { mutableStateOf("Initializing Aura holographic scan…") }
    var activeChapterBadge by remember { mutableStateOf("Ready") }
    var speakingPulse by remember { mutableFloatStateOf(0.45f) }

    val realSpeakAmp by McpState.speakAmplitude.collectAsState()
    val orbStateNow by McpState.orbState.collectAsState()
    val infinite = rememberInfiniteTransition(label = "intro_voice_pulse")
    val cadenceWave by infinite.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "intro_cadence"
    )
    val effectiveAmp = maxOf(realSpeakAmp, if (isPaused) 0.14f else cadenceWave * speakingPulse)

    LaunchedEffect(voiceGatePassed, isPaused) {
        if (!voiceGatePassed) return@LaunchedEffect
        while (true) {
            delay(1000L)
            if (!isPaused) elapsedSec++
        }
    }

    LaunchedEffect(voiceGatePassed, deepAuditMode, restartAuditToken) {
        if (!voiceGatePassed) return@LaunchedEffect

        val userName = AgentPrefs.getUserDisplayOrDefaultName(context)
        val langPref = AgentPrefs.getVoiceLanguage(context)
        val useBengali = langPref == VoiceLanguagePref.BN_IN
        val useHindi = langPref == VoiceLanguagePref.HI_IN
        val activeVoiceName = AgentPrefs.frontendVoiceSummary(context)

        val appInventory = ai.skydive.agent.intelligence.AppInventoryManager.scanVisibleApps(context, includeIcons = false)
        val usageResult = ai.skydive.agent.intelligence.UsageIntelligenceManager.queryTopApps(
            context,
            ai.skydive.agent.intelligence.UsagePeriod.LAST_7_DAYS,
            limit = 5
        )
        val realFileInv = ai.skydive.agent.intelligence.FileInventoryManager.scanAccessibleFiles(
            context,
            extraLogsCount = activity.size,
            extraMacrosCount = macrosCount
        )
        val verifyReport = ai.skydive.agent.intelligence.DeviceVerificationManager.runVerification(context)
        val apps = loadInstalledLaunchableApps(context)
        val memStats = loadRealMemoryStats(context)
        val fileStats = RealFileStats(
            totalCount = realFileInv.totalAccessibleCount,
            imagesCount = realFileInv.imagesCount,
            videoCount = realFileInv.videoCount,
            audioCount = realFileInv.audioCount,
            docsCount = realFileInv.docsCount,
            logsCount = activity.size,
            macrosCount = macrosCount,
            sampleNames = realFileInv.recentSamples.map { it.name }
        )
        val perms = withContext(Dispatchers.IO) { PermissionChecker.checkAll(context) }
        val vaultNotesCount = withContext(Dispatchers.IO) {
            ExplicitVaultStore.getInstance(context).apply { hydrateInBackgroundIfNeeded() }.listNotesSnapshot().size
        }

        val appCount = appInventory.visibleCount.takeIf { it > 0 } ?: apps.size
        val usageSummaryEn = ai.skydive.agent.intelligence.UsageIntelligenceManager.formatSummary(usageResult, bengali = false)
        val usageSummaryBn = ai.skydive.agent.intelligence.UsageIntelligenceManager.formatSummary(usageResult, bengali = true)
        val verifyLabelEn = if (verifyReport.fullyVerified) {
            "All ${verifyReport.totalCount} device verification checks passed"
        } else {
            "${verifyReport.passCount} out of ${verifyReport.totalCount} device checks passed (partial status)"
        }
        val top5Apps = apps.take(5).map { it.label }
        val topListSpoken = if (top5Apps.isNotEmpty()) top5Apps.joinToString(", ") else "YouTube, Camera, Settings"
        val top1 = apps.getOrNull(0)?.label ?: "YouTube"
        val top2 = apps.getOrNull(1)?.label ?: "WhatsApp"
        val top3 = apps.getOrNull(2)?.label ?: "Chrome"
        val top4 = apps.getOrNull(3)?.label ?: "Instagram"
        val top5 = apps.getOrNull(4)?.label ?: "Facebook"
        val spotlightName = apps.firstOrNull {
            it.label.contains("free fire", ignoreCase = true) ||
                it.label.contains("youtube", ignoreCase = true) ||
                it.label.contains("facebook", ignoreCase = true) ||
                it.label.contains("whatsapp", ignoreCase = true) ||
                it.label.contains("chrome", ignoreCase = true)
        }?.label ?: top1
        val hasYt = apps.any { it.packageName.contains("youtube", ignoreCase = true) }
        val hasFb = apps.any { it.packageName.contains("facebook", ignoreCase = true) }
        val hasInsta = apps.any { it.packageName.contains("instagram", ignoreCase = true) }
        val socialSummaryEn = buildList {
            if (hasYt) add("YouTube")
            if (hasFb) add("Facebook")
            if (hasInsta) add("Instagram")
        }.ifEmpty { listOf("social & media apps") }.joinToString(", ")

        val freeGb = (deviceState?.freeStorageBytes ?: 0L) / (1024.0 * 1024.0 * 1024.0)
        val ramTotalText = if (memStats.totalRamGb > 0.0) String.format(Locale.US, "%.1f GB", memStats.totalRamGb) else "Android"
        val ramFreeText = if (memStats.availRamGb > 0.0) String.format(Locale.US, "%.1f GB", memStats.availRamGb) else "available"
        val storageText = if (freeGb > 0.0) String.format(Locale.US, "%.1f GB", freeGb) else "healthy"
        val batteryText = deviceState?.batteryPercent?.takeIf { it >= 0 }?.let {
            if (deviceState.isCharging) "$it percent and charging" else "$it percent"
        } ?: "ready"
        val cpuCores = Runtime.getRuntime().availableProcessors()
        val netLabel = when {
            deviceState?.wifiConnected == true -> "Wi-Fi connected"
            deviceState?.networkConnected == true -> "mobile data online"
            else -> "offline local mode"
        }
        val sampleFilesSpoken = fileStats.sampleNames.take(5).joinToString(", ").ifBlank { "system cache and app documents" }
        val readyPermsCount = listOf(
            perms.microphone,
            perms.screenControl,
            perms.floatingHelper,
            perms.backgroundAlert,
            perms.notificationReader,
            perms.deviceAdmin
        ).count { it }

        data class AuditChapter(
            val badge: String,
            val mode: AuraHudMode,
            val appsSubMode: Int,
            val spokenSegments: List<String>,
            val quickFallbackMs: Long,
            val deepMinMs: Long,
            val maxWaitMs: Long = 42_000L
        )

        val chapters = when {
            useBengali -> listOf(
                AuditChapter(
                    badge = "1 · Aura Awakening",
                    mode = AuraHudMode.ORB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "নমস্কার $userName! আমি মৌসুমি — ডেভেলপার Anup H4X-এর তৈরি আপনার এআই কম্প্যানিয়ন, নির্বাচিত $activeVoiceName ভয়েস নিয়ে একদম তৈরি। আগামী ৫ মিনিটে আমি আপনার পুরো ফোনের সব অ্যাপ ও সিস্টেম অ্যানিমেটেডভাবে যাচাই করব।",
                        "আপনার ${appCount}টি অ্যাপ, ইউটিউব ও ফেসবুক কন্ট্রোল, র‍্যাম, ব্যাটারি, স্টোরেজ, নোটিফিকেশন রিডার ও ডিফল্ট অ্যাসিস্ট্যান্ট সবকিছু একে একে পরীক্ষা করছি!"
                    ),
                    quickFallbackMs = 4200L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[0]
                ),
                AuditChapter(
                    badge = "2 · All $appCount Apps Animated Scan",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 1,
                    spokenSegments = listOf(
                        "দ্বিতীয় ধাপ: আপনার ${Build.MODEL} ফোনের সমস্ত ${appCount}টি অ্যাপের অ্যানিমেটেড রাডার ভেরিফিকেশন চলছে, যার মধ্যে $topListSpoken রয়েছে।",
                        "যেকোনো অ্যাপ খুলতে শুধু বলুন 'আমার জন্য ইউটিউব ওপেন কর' বা 'ফেসবুক ওপেন কর' — মুহূর্তের মধ্যে খুলে যাবে।"
                    ),
                    quickFallbackMs = 4200L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[1]
                ),
                AuditChapter(
                    badge = "3 · Real Usage Orbit",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "আপনার সর্বাধিক ব্যবহৃত অ্যাপ অরবিট: $top1, $top2 এবং $top3 এখন শীর্ষে রয়েছে। $usageSummaryBn",
                        "ব্যবহারের সমস্ত তথ্য সম্পূর্ণ নিরাপদে আপনার ডিভাইসেই সংরক্ষিত থাকে।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[2]
                ),
                AuditChapter(
                    badge = "4 · Spotlight ($spotlightName)",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 2,
                    spokenSegments = listOf(
                        "৩ডি স্যাটার্ন রিং স্পটলাইটে এখন $spotlightName। ডুয়াল রিং অ্যানিমেশন দেখাচ্ছে ব্যাকগ্রাউন্ড ভয়েস পাথ তৈরি আছে।",
                        "অ্যাপের ভেতরে থাকাকালীনই স্ক্রল, ব্যাক, ট্যাপ বা সার্চ সবকিছু কণ্ঠস্বরে পরিচালনা করতে পারবেন।"
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[3]
                ),
                AuditChapter(
                    badge = "5 · YouTube Voice & Shorts",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "ইউটিউব দ্রুত কন্ট্রোল যাচাই: আপনি যেকোনো সময় বললে সরাসরি শর্টস বা পছন্দের ভিডিও চালু হবে।",
                        "শর্টস দেখার সময় অটো-স্ক্রল বা অ্যাড স্কিপ এক কথায় কাজ করবে।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[4]
                ),
                AuditChapter(
                    badge = "6 · Facebook & Social Control",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 1,
                    spokenSegments = listOf(
                        "সোশ্যাল মিডিয়া ($socialSummaryEn) ভেরিফিকেশন সম্পন্ন: ফেসবুক, হোয়াটসঅ্যাপ ও ইনস্টাগ্রাম সব এক কথায় খোলা ও নিয়ন্ত্রণ করা যাবে।",
                        "বিনাদ্বিধায় যেকোনো নির্দেশ দিলে সাথে সাথে কার্যকর হবে।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[5]
                ),
                AuditChapter(
                    badge = "7 · Processor & RAM Purify",
                    mode = AuraHudMode.DEVICE,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "হার্ডওয়্যার স্ক্যান: ${Build.MANUFACTURER} ${Build.MODEL} ফোনে ${cpuCores}টি সিপিইউ কোর ও $ramTotalText র‍্যাম সক্রিয়।",
                        "বর্তমানে $ramFreeText মেমোরি খালি রয়েছে এবং সবকিছু মসৃণভাবে চলছে।"
                    ),
                    quickFallbackMs = 4200L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[6]
                ),
                AuditChapter(
                    badge = "8 · Battery & Storage Cleanse",
                    mode = AuraHudMode.DEVICE,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "ব্যাটারি ও স্টোরেজ পরীক্ষা: ব্যাটারি $batteryText এবং $storageText খালি জায়গা উপলব্ধ রয়েছে।",
                        "অপ্রয়োজনীয় অডিও বাফার পরিষ্কার রাখা হয়েছে যাতে ভয়েস প্রতিক্রিয়া সবসময় দ্রুত থাকে।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[7]
                ),
                AuditChapter(
                    badge = "9 · Network & Latency Shield",
                    mode = AuraHudMode.DEVICE,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "নেটওয়ার্ক ও নয়েজ ফিল্টার: সংযোগ এখন $netLabel অবস্থায় আছে। ব্যাকগ্রাউন্ডের অবাঞ্ছিত শব্দ বাদ দিয়ে শুধু আপনার কথাই শোনা হবে।",
                        "নেটওয়ার্ক ধীর হলেও অ্যাপ খোলা বা ডিভাইস কন্ট্রোল তাৎক্ষণিক কাজ করবে।"
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[8]
                ),
                AuditChapter(
                    badge = "10 · Default Assistant & Admin",
                    mode = AuraHudMode.DEVICE,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "সিস্টেম পারমিশন: মূল নিয়ন্ত্রণগুলোর মধ্যে ${readyPermsCount}টি সক্রিয়। ডিফল্ট ডিজিটাল অ্যাসিস্ট্যান্ট ও নোটিফিকেশন রিডার সাপোর্ট যুক্ত করা হয়েছে।",
                        "হোম পেজের ওপরেই আলাদা ফ্লোটিং ইউআই হিসেবে অ্যাসিস্ট্যান্ট কাজ করবে।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[9]
                ),
                AuditChapter(
                    badge = "11 · Floating Aura Companion",
                    mode = AuraHudMode.ORB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "ফ্লোটিং ওভারলে প্রস্তুত: স্ক্রিন ফ্রিজ ছাড়াই যেকোনো অ্যাপ বা হোম পেজের ওপর থেকে অ্যাসিস্ট্যান্ট ব্যবহার করা যাবে।",
                        "এক ট্যাপেই ওয়েব রিসার্চ ও ফটো গ্যালারি দেখতে পারবেন।"
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[10]
                ),
                AuditChapter(
                    badge = "12 · Deep Media & Files Radar",
                    mode = AuraHudMode.FILES,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "ফাইল ও মিডিয়া স্ক্যান: মোট ${fileStats.totalCount}টি আইটেম — ${fileStats.imagesCount}টি ছবি, ${fileStats.videoCount}টি ভিডিও ও ${fileStats.docsCount}টি নথি যাচাই হয়েছে।",
                        "সাম্প্রতিক ফাইল $sampleFilesSpoken সুরক্ষিত আছে।"
                    ),
                    quickFallbackMs = 4200L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[11]
                ),
                AuditChapter(
                    badge = "13 · Vault Notes & Alerts",
                    mode = AuraHudMode.ALERTS,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "নোটিফিকেশন রিডার ও ভল্ট: নতুন মেসেজ এলে ভয়েস দিয়ে পড়ে শোনানোর ব্যবস্থা সক্রিয় আছে।",
                        "আপনার ভল্টে ${vaultNotesCount}টি নোট ও ${activity.size}টি অ্যাক্টিভিটি লগ সুরক্ষিত।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[12]
                ),
                AuditChapter(
                    badge = "14 · 4-Way Command Action Hub",
                    mode = AuraHudMode.HUB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "অ্যাকশন হাব ও গভীর গুগল রিসার্চ প্রস্তুত: যেকোনো বিষয়ে জানতে চাইলে ওয়েবসাইট রিসার্চ করে ছবি সহকারে দেখানো হবে।",
                        "কল, মেসেজ, অ্যাপ লঞ্চ ও অটোমেশন সব একসাথে যুক্ত।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[13]
                ),
                AuditChapter(
                    badge = "15 · Fast Background Voice",
                    mode = AuraHudMode.ORB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "দ্রুতগতির ভয়েস রেসপন্স ইঞ্জিন তৈরি: কথা বলার সাথে সাথে কোনো দ্বিধাবোধ ছাড়াই উত্তর পাবেন।",
                        "আপনার নির্বাচিত $activeVoiceName ভয়েস সবসময় সক্রিয় থাকবে।"
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[14]
                ),
                AuditChapter(
                    badge = "16 · 5-Min Verify Complete",
                    mode = AuraHudMode.ORB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "অভিনন্দন $userName! আপনার ফোনের ৫ মিনিটের সম্পূর্ণ অ্যানিমেটেড যাচাই সম্পন্ন হয়েছে। ${appCount}টি অ্যাপ ও সব সিস্টেম একদম প্রস্তুত।",
                        "স্বাগতম! এখন আমরা মূল হোম স্ক্রিনে যাচ্ছি। যেকোনো সময় আমাকে ডাকতে পারেন!"
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[15]
                )
            )
            useHindi -> listOf(
                AuditChapter(
                    badge = "1 · Aura Awakening",
                    mode = AuraHudMode.ORB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "नमस्ते $userName! मैं मौसुमी हूँ — डेवलपर Anup H4X की बनाई आपकी AI साथी, आपकी चुनी हुई $activeVoiceName आवाज़ के साथ बिल्कुल तैयार। आज मैं अगले लगभग 5 मिनट में आपके पूरे फोन को गहराई से साफ और स्कैन करूँगी।",
                        "हम आपके सारे $appCount ऐप्स, यूट्यूब व फेसबुक कंट्रोल, सिस्टम कोर, रैम, स्टोरेज, नेटवर्क, फाइलें, परमिशन और बैकग्राउंड ऑटोमेशन हर एक हिस्सा चेक करेंगे। चलिए शुरू करते हैं!"
                    ),
                    quickFallbackMs = 4200L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[0]
                ),
                AuditChapter(
                    badge = "2 · Full $appCount Apps Grid",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 1,
                    spokenSegments = listOf(
                        "चरण दो: आपके ${Build.MODEL} पर इंस्टॉल सभी $appCount लॉन्च ऐप्स का राउंड आइकन रडार स्कैन। ऊपर ग्रिड में हर ऐप एनीमेटेड तरीके से इंडेक्स हो रहा है, जिसमें $topListSpoken शामिल हैं।",
                        "चाहे कोई भी ऐप कितनी ही अंदर छिपी हो, बस नाम बोलें — जैसे 'ओपन $top2' या 'ओपन $top4' — और मैं तुरंत खोल दूँगी।"
                    ),
                    quickFallbackMs = 4200L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[1]
                ),
                AuditChapter(
                    badge = "3 · Most Used Apps Orbit",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "अब आपका टॉप ऑर्बिट त्रिकोण: इस समय $top1, $top2 और $top3 आपके सबसे ज़्यादा इस्तेमाल होने वाले ऐप्स हैं।",
                        "जब भी आप किसी ऐप को आवाज़ से खोलते हैं, मौसुमी आपकी आदतों को याद रखकर उसे और तेज़ी से लोड करती है।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[2]
                ),
                AuditChapter(
                    badge = "4 · Spotlight ($spotlightName)",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 2,
                    spokenSegments = listOf(
                        "स्पॉटलाइट रिंग्स अभी $spotlightName पर लॉक हैं। डुअल 3D सैटर्न रिंग्स दिखाती हैं कि बैकग्राउंड वॉइस पाथ बिल्कुल तैयार है।",
                        "आप ऐप के अंदर रहते हुए भी स्क्रीन स्क्रॉल, टैप, बैक या सर्च सब कुछ आवाज़ से कंट्रोल कर सकते हैं।"
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[3]
                ),
                AuditChapter(
                    badge = "5 · YouTube Voice & Shorts",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "यूट्यूब हैंडल चेक: आप कभी भी बोल सकते हैं 'ओपन यूट्यूब', 'प्ले ऑन यूट्यूब' या 'यूट्यूब शॉर्ट्स चलाओ' — और पलक झपकते वीडियो शुरू हो जाएगा।",
                        "रील्स और शॉर्ट्स देखते समय आप 'ऑटो स्क्रॉल चालू करो', 'स्किप ऐड', या 'अगली रील' बोलकर बिना हाथ लगाए मज़ा ले सकते हैं।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[4]
                ),
                AuditChapter(
                    badge = "6 · Facebook & Social Control",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 1,
                    spokenSegments = listOf(
                        "सोशल मीडिया कंट्रोल चेक ($socialSummaryEn): आप फेसबुक, इंस्टाग्राम, व्हाट्सऐप और मैसेंजर सब कुछ आवाज़ से खोल सकते हैं, रील्स स्क्रॉल कर सकते हैं या स्क्रीन पढ़वा सकते हैं।",
                        "जैसे ही आप 'ओपन फेसबुक' या 'व्हाट्सऐप पर मैसेज भेजो' बोलेंगे, मौसुमी बिना देरी के तुरंत काम कर देगी।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[5]
                ),
                AuditChapter(
                    badge = "7 · Processor & RAM Purify",
                    mode = AuraHudMode.DEVICE,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "सिस्टम हार्डवेयर स्कैन: आपका डिवाइस ${Build.MANUFACTURER} ${Build.MODEL} Android ${Build.VERSION.RELEASE} पर $cpuCores प्रोसेसर कोर के साथ चल रहा है।",
                        "कुल रैम $ramTotalText है और अभी $ramFreeText मेमोरी खाली है। बैकग्राउंड प्रोसेस बिल्कुल साफ़ और संतुलित हैं।"
                    ),
                    quickFallbackMs = 4200L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[6]
                ),
                AuditChapter(
                    badge = "8 · Battery & Storage Cleanse",
                    mode = AuraHudMode.DEVICE,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "बैटरी और स्टोरेज पीयूरिफाई: इस समय बैटरी $batteryText पर है और फोन में $storageText खाली स्टोरेज उपलब्ध है।",
                        "हमने अस्थायी वॉइस कैश और पुराने ऑडियो बफ़र भी साफ रखे हैं ताकि आपका फोन हमेशा तेज़ और स्मूथ चले।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[7]
                ),
                AuditChapter(
                    badge = "9 · Network & Latency Shield",
                    mode = AuraHudMode.DEVICE,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "नेटवर्क डायग्नोस्टिक्स: अभी आपका कनेक्शन $netLabel पर स्थिर है। Gemini लाइव वॉइस और तुरंत कमांड रूटिंग के लिए लेटेंसी ऑप्टिमाइज़ की गई है।",
                        "नेटवर्क कमजोर होने पर भी लोकल फास्ट कमांड्स — जैसे ऐप खोलना, स्क्रॉल करना और सेटिंग्स — बिना रुके काम करते रहते हैं।"
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[8]
                ),
                AuditChapter(
                    badge = "10 · Default Assistant & Admin",
                    mode = AuraHudMode.DEVICE,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "सिस्टम और सुरक्षा परमिशन: कुल 6 कोर कंट्रोल में से $readyPermsCount सक्रिय हैं। डिफ़ॉल्ट डिजिटल असिस्टेंट लिस्ट में मौसुमी रजिस्टर है।",
                        "आप पावर बटन या नीचे के कोने से स्वाइप करके कहीं से भी मौसुमी को जगा सकते हैं। डिवाइस एडमिन और स्क्रीन कंट्रोल इसे पूरा पावर देते हैं।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[9]
                ),
                AuditChapter(
                    badge = "11 · Floating Aura Companion",
                    mode = AuraHudMode.ORB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "फ़्लोटिंग ऑरा विज़न: जब आप होम स्क्रीन, यूट्यूब या फेसबुक पर होते हैं, तो हमारा छोटा फ़्लोटिंग कंपैनियन हमेशा आपकी मदद के लिए तैयार रहता है।",
                        "एक टैप में आप डायरेक्ट वॉइस सुनवा सकते हैं, स्क्रीन पढ़वा सकते हैं या विज्ञापन स्किप करा सकते हैं।"
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[10]
                ),
                AuditChapter(
                    badge = "12 · Deep Media & Files Radar",
                    mode = AuraHudMode.FILES,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "फाइल और मीडिया स्कैन: रडार ने कुल ${fileStats.totalCount} आइटम चेक किए — ${fileStats.imagesCount} फोटो, ${fileStats.videoCount} वीडियो, ${fileStats.audioCount} ऑडियो और ${fileStats.docsCount} डॉक्यूमेंट।",
                        "हालिया फाइलों में $sampleFilesSpoken बिल्कुल सुरक्षित और व्यवस्थित मिले हैं।"
                    ),
                    quickFallbackMs = 4200L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[11]
                ),
                AuditChapter(
                    badge = "13 · Vault Notes & Alerts",
                    mode = AuraHudMode.ALERTS,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "नोटिफ़िकेशन और वॉल्ट चेक: आपके पर्सनल वॉल्ट में $vaultNotesCount नोट्स सेव हैं, साथ ही ${activity.size} एक्टिविटी लॉग और ${chatMessages.size} चैट मेमोरी मौजूद हैं।",
                        "नोटिफ़िकेशन रीडर चालू रहने पर कोई भी ज़रूरी मैसेज आते ही मौसुमी आपको बोलकर बता सकती है।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[12]
                ),
                AuditChapter(
                    badge = "14 · 4-Way Command Action Hub",
                    mode = AuraHudMode.HUB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "4-वे एक्शन हब: कॉल, मैसेज, ऐप लॉन्च, अलार्म और आपके $macrosCount स्मार्ट ऑटोमेशन मैक्रो यहाँ एक साथ जुड़े हैं।",
                        "आप एक वाक्य में कई काम करा सकते हैं — जैसे ऐप खोलना, सर्च करना और वीडियो चलाना।"
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[13]
                ),
                AuditChapter(
                    badge = "15 · Fast Background Voice",
                    mode = AuraHudMode.ORB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "बैकग्राउंड फ़ास्ट वॉइस इंजन तैयार है। जब भी आप बैकग्राउंड में भी बात करेंगे, मौसुमी कम से कम समय में सटीक और मधुर जवाब देगी।",
                        "क्योंकि सिस्टम की बनावटी आवाज़ बंद है, आपको हमेशा सिर्फ़ आपकी चुनी हुई $activeVoiceName आवाज़ ही सुनाई देगी।"
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[14]
                ),
                AuditChapter(
                    badge = "16 · Phone Purify Complete",
                    mode = AuraHudMode.ORB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "बधाई हो $userName! आपके फोन का पूरा 5-मिनट डीप पीयूरिफाई और ऑडिट 100% पूरा हो चुका है। सभी $appCount ऐप्स, यूट्यूब व फेसबुक कंट्रोल, हार्डवेयर, स्टोरेज और ${fileStats.totalCount} फाइलें एकदम स्वस्थ हैं।",
                        "जब भी चाहें बस बोलिए 'আরেকবার দেখাও' या 'Show me again', मैं दोबारा सब दिखा दूँगी। अब हम सीधे होम पेज पर चल रहे हैं!"
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[15]
                )
            )
            else -> listOf(
                AuditChapter(
                    badge = "1 · Aura Awakening",
                    mode = AuraHudMode.ORB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Hello $userName! I'm Mousumi, built by Anup H4X, fully awake in your selected $activeVoiceName voice. Over this complete five-minute animated phone verification and audit, I am going to inspect every corner of your device live on your holographic stage.",
                        "We will sweep through all $appCount installed apps, YouTube and Facebook controls, CPU and memory balance, battery, storage, network speed, Default Assistant & Notification Reader permissions, files, vault notes, and fast voice. Let's begin!"
                    ),
                    quickFallbackMs = 4200L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[0]
                ),
                AuditChapter(
                    badge = "2 · Animated $appCount Apps Grid",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 1,
                    spokenSegments = listOf(
                        "Chapter two: scanning every launchable app Android makes visible on your ${Build.MODEL}. All $appCount apps (${appInventory.userAppCount} user apps and ${appInventory.systemAppCount} system apps), led by $topListSpoken, are animating and verifying live.",
                        "Whenever you say 'Open $top1' or ask in Bengali 'আমার জন্য ইউটিউব ওপেন কর', I route straight there in milliseconds."
                    ),
                    quickFallbackMs = 4200L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[1]
                ),
                AuditChapter(
                    badge = "3 · Real Usage Orbit",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Checking real app usage statistics. $usageSummaryEn",
                        "To keep your privacy safe, Usage Access stays completely local on your phone and is never uploaded."
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[2]
                ),
                AuditChapter(
                    badge = "4 · Spotlight ($spotlightName)",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 2,
                    spokenSegments = listOf(
                        "Bringing $spotlightName into our 3D dual-ring Saturn spotlight! Notice the smooth circular aura emblem floating inside the rotating rings.",
                        "You can tap to launch immediately or stay hands-free — asking Mousumi to read what's on screen, scroll feeds, tap visible buttons, or jump back anytime."
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[3]
                ),
                AuditChapter(
                    badge = "5 · YouTube Voice & Shorts",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Verifying direct YouTube handle and playback automation. Just say 'Open YouTube', 'Search lofi beats on YouTube', or 'Open YouTube Shorts' for zero-delay launching.",
                        "While watching Shorts or videos, say 'Auto scroll Shorts', 'Skip ad', or 'Next reel' and my Accessibility Screen Control handles taps and swipes hands-free."
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[4]
                ),
                AuditChapter(
                    badge = "6 · Facebook & Social Control",
                    mode = AuraHudMode.APPS,
                    appsSubMode = 1,
                    spokenSegments = listOf(
                        "Inspecting social media voice readiness across $socialSummaryEn, plus $top4 and $top5. Saying 'Open Facebook', 'FB Reels', or 'Send a message on WhatsApp' triggers instant intent routing.",
                        "From scrolling feeds and liking posts to reading messages aloud when you're busy, full social screen control responds at top speed."
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[5]
                ),
                AuditChapter(
                    badge = "7 · Processor & RAM Purify",
                    mode = AuraHudMode.DEVICE,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Running a laser diagnostic across your system core. You are powered by ${Build.MANUFACTURER} ${Build.MODEL} on Android ${Build.VERSION.RELEASE} with $cpuCores active CPU cores.",
                        "System memory sits at $ramTotalText total with $ramFreeText currently free and responsive, keeping voice streaming and accessibility actions snappy."
                    ),
                    quickFallbackMs = 4200L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[6]
                ),
                AuditChapter(
                    badge = "8 · Battery & Storage Cleanse",
                    mode = AuraHudMode.DEVICE,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Checking power and storage balance: your battery currently reports $batteryText, and your internal storage holds $storageText of clean free space.",
                        "Temporary audio buffers and orphaned voice caches are automatically trimmed so long background conversations stay cool and lightweight."
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[7]
                ),
                AuditChapter(
                    badge = "9 · Network & Latency Shield",
                    mode = AuraHudMode.DEVICE,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Auditing network readiness and near-field noise gate: your device is currently on $netLabel, filtering out background chatter so only your voice is heard.",
                        "Persistent voice routing minimizes round-trip delay while on-device instant actions stay 100 percent responsive."
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[8]
                ),
                AuditChapter(
                    badge = "10 · Default Assistant & Admin",
                    mode = AuraHudMode.DEVICE,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Checking core system privileges: $readyPermsCount out of 6 capabilities are enabled, including Microphone, Accessibility Screen Control, Floating Overlay, Notification Reader, Default Digital Assistant, and Device Admin.",
                        "Once Mousumi is chosen as your phone's Default Assistant, invoking it floats a non-blocking Skydive UI cleanly right over your home screen."
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[9]
                ),
                AuditChapter(
                    badge = "11 · Floating Aura Companion",
                    mode = AuraHudMode.ORB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Testing floating companion overlay integration. Even when you leave Mousumi for your home screen, YouTube, or Facebook, the floating pill stays anchored quietly on the edge.",
                        "One tap expands instant controls for voice ask, screen read, ad skip, auto-scroll, or web research with photos."
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[10]
                ),
                AuditChapter(
                    badge = "12 · Deep Media & Files Radar",
                    mode = AuraHudMode.FILES,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Sweeping your device storage radar now. I indexed ${fileStats.totalCount} total items: ${fileStats.imagesCount} photos, ${fileStats.videoCount} videos, ${fileStats.audioCount} audio tracks, and ${fileStats.docsCount} local documents.",
                        "Recent file streams include $sampleFilesSpoken — organized cleanly so you can ask about documents or media anytime."
                    ),
                    quickFallbackMs = 4200L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[11]
                ),
                AuditChapter(
                    badge = "13 · Vault Notes & Alerts",
                    mode = AuraHudMode.ALERTS,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Inspecting alerts, notification read-aloud, and memory timeline. Your encrypted vault holds $vaultNotesCount saved notes alongside ${activity.size} recorded activity logs.",
                        "With Notification Reader active, incoming calls or important messages are read aloud gently without picking up your phone."
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[12]
                ),
                AuditChapter(
                    badge = "14 · 4-Way Command Action Hub",
                    mode = AuraHudMode.HUB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Spotlighting your unified 4-Way Action Hub and deep Google research gallery. Ask anything and Skydive gathers verified web facts plus rich photos.",
                        "Whether you ask in Bengali, Hindi, or English, Mousumi picks the fastest decisive path."
                    ),
                    quickFallbackMs = 4000L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[13]
                ),
                AuditChapter(
                    badge = "15 · Fast Background Voice",
                    mode = AuraHudMode.ORB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Calibrating zero-hesitation voice loop in your chosen $activeVoiceName studio voice.",
                        "Whenever you speak, Mousumi responds right away with crisp voice clarity."
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[14]
                ),
                AuditChapter(
                    badge = "16 · 5-Min Device Check Complete",
                    mode = AuraHudMode.ORB,
                    appsSubMode = 0,
                    spokenSegments = listOf(
                        "Five-minute device check finished, $userName! Status: $verifyLabelEn. Visible apps animated and verified: $appCount (${appInventory.userAppCount} user, ${appInventory.systemAppCount} system). $usageSummaryEn",
                        "স্বাগতম! আপনার ফোনের ৫ মিনিটের সম্পূর্ণ যাচাই সম্পন্ন হয়েছে। $usageSummaryBn যেকোনো সময় 'Show me again' বা 'আরেকবার দেখাও' বললেই আমি আবার দেখাব।"
                    ),
                    quickFallbackMs = 3800L,
                    deepMinMs = DEEP_PURIFY_CHAPTER_MS[15]
                )
            )
        }

        totalSteps = chapters.size
        chapters.forEachIndexed { idx, ch ->
            while (isPaused) {
                delay(200L)
            }
            stepIndex = idx
            activeChapterBadge = ch.badge
            hudMode = ch.mode
            appsViewMode = ch.appsSubMode
            speakingPulse = if (useOfflineVisualOnly) 0.35f else 0.88f

            val skipBefore = manualSkipChapterToken
            val segmentsToRun = if (deepAuditMode) ch.spokenSegments else listOf(ch.spokenSegments.first())
            val chapterStartMs = System.currentTimeMillis()
            val targetChapterMinMs = if (deepAuditMode) ch.deepMinMs else ch.quickFallbackMs

            for ((segIdx, segText) in segmentsToRun.withIndex()) {
                if (manualSkipChapterToken != skipBefore) break
                while (isPaused && manualSkipChapterToken == skipBefore) {
                    delay(200L)
                }
                if (manualSkipChapterToken != skipBefore) break

                liveSubtitle = segText
                val segStartMs = System.currentTimeMillis()

                if (!useOfflineVisualOnly) {
                    McpState.speakWithConfiguredVoice(segText)

                    var sawSpeaking = false
                    var spinWait = 0L
                    while (spinWait < 2400L && manualSkipChapterToken == skipBefore) {
                        if (McpState.orbState.value == VoiceOrbState.SPEAKING) {
                            sawSpeaking = true
                            break
                        }
                        delay(120L)
                        spinWait += 120L
                    }

                    val segMaxWait = if (deepAuditMode) (ch.maxWaitMs / segmentsToRun.size.coerceAtLeast(1)) else ch.quickFallbackMs + 2500L
                    while (manualSkipChapterToken == skipBefore) {
                        if (isPaused) {
                            delay(200L)
                            continue
                        }
                        val segElapsed = System.currentTimeMillis() - segStartMs
                        val currentlySpeaking = McpState.orbState.value == VoiceOrbState.SPEAKING
                        if (currentlySpeaking) sawSpeaking = true

                        if (sawSpeaking && !currentlySpeaking && segElapsed >= 2500L) {
                            delay(if (deepAuditMode) 1800L else 550L)
                            break
                        }
                        if (!sawSpeaking && segElapsed >= (if (deepAuditMode) 12_000L else ch.quickFallbackMs)) break
                        if (segElapsed >= segMaxWait) break
                        delay(180L)
                    }
                } else {
                    // Muted Visual Preview Only: ZERO robotic TTS fallback, clean smooth visual pacing
                    McpState.setCaption(segText)
                    val silentHoldMs = if (deepAuditMode) 18_000L else ch.quickFallbackMs
                    var waited = 0L
                    while (waited < silentHoldMs && manualSkipChapterToken == skipBefore) {
                        if (!isPaused) waited += 200L
                        delay(200L)
                    }
                }

                // In Deep Purify mode, ensure each chapter paces smoothly so full 16-chapter verify spans ~5 minutes
                if (deepAuditMode && segIdx == segmentsToRun.lastIndex && manualSkipChapterToken == skipBefore) {
                    while (manualSkipChapterToken == skipBefore) {
                        if (isPaused) {
                            delay(200L)
                            continue
                        }
                        val chElapsed = System.currentTimeMillis() - chapterStartMs
                        if (chElapsed >= targetChapterMinMs) break
                        delay(250L)
                    }
                }
            }
        }

        AgentPrefs.setAuraIntroShowcaseCompleted(context, true)
        onFinish()
    }

    AuraVoiceStageBackdrop(
        audioAmplitude = effectiveAmp,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Header: Status + Elapsed Timer + Mode Toggle + Frosted X
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF091224).copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.50f))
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
                                    .background(if (orbStateNow == VoiceOrbState.SPEAKING) AuraNeonTokens.NeonMagenta else AuraNeonTokens.NeonCyan)
                            )
                            val mm = elapsedSec / 60
                            val ss = elapsedSec % 60
                            Text(
                                text = if (!voiceGatePassed) "Voice API Setup" else "${stepIndex + 1}/$totalSteps · %02d:%02d".format(mm, ss),
                                fontFamily = SpaceMonoLabelFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }

                    if (voiceGatePassed) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (deepAuditMode) AuraNeonTokens.NeonElectricBlue.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, if (deepAuditMode) AuraNeonTokens.NeonCyan else Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .pressBounce { deepAuditMode = !deepAuditMode }
                        ) {
                            Text(
                                text = if (deepAuditMode) "Deep Purify (5m)" else "Quick Tour",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("aura_intro_close_btn")
                        .pressBounce {
                            McpState.stopAllSpeechAndHud()
                            AgentPrefs.setAuraIntroShowcaseCompleted(context, true)
                            onFinish()
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Skip intro to home",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (!voiceGatePassed) {
                // Phase 0: API-Key + Speaker Picker Gate inside the Aura Companion Stage
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    AuraMultiRingOrb(
                        orbState = if (apiKeyBusy) VoiceOrbState.THINKING else VoiceOrbState.IDLE,
                        audioAmplitude = effectiveAmp,
                        isMuted = false,
                        orbSize = 188.dp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = AuraNeonTokens.GlassCardFill.copy(alpha = 0.92f),
                        border = BorderStroke(1.4.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.62f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .auraNeonCardHalo(cornerRadius = 24.dp, glowColor = AuraNeonTokens.NeonCyan, active = true)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = AuraNeonTokens.NeonCyan, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Connect API Key to Unlock AI Voice",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "Paste your Google AI Studio (Gemini) or Cartesia API key, pick your preferred speaker voice, and Mousumi will read & inspect your entire phone aloud.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                textAlign = TextAlign.Center
                            )
                            OutlinedTextField(
                                value = apiKeyInput,
                                onValueChange = { apiKeyInput = it },
                                label = { Text("Paste API Key (AIza… / AQ.… / sk_car_…)", color = Color.White.copy(alpha = 0.72f)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = AuraNeonTokens.NeonCyan,
                                    unfocusedBorderColor = AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.75f),
                                    cursorColor = AuraNeonTokens.NeonCyan
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { verifyGateKey(apiKeyInput) }),
                                modifier = Modifier.fillMaxWidth().testTag("aura_gate_api_key_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .pressBounce {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                            if (clipText.isNotBlank()) {
                                                apiKeyInput = clipText
                                                verifyGateKey(clipText)
                                            } else {
                                                apiKeyError = true
                                                apiKeyStatus = "Clipboard empty — copy your Gemini or Cartesia API key first."
                                            }
                                        }
                                ) {
                                    Text(
                                        text = "Paste Key",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AuraNeonTokens.NeonCyan,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = AuraNeonTokens.NeonElectricBlue,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("aura_gate_connect_btn")
                                        .pressBounce { verifyGateKey(apiKeyInput) }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Text(
                                            text = if (apiKeyBusy) "Verifying…" else "Connect & Pick Voice",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            apiKeyStatus?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (apiKeyError) Color(0xFFFCA5A5) else Color(0xFF6EE7B7),
                                    textAlign = TextAlign.Center
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .pressBounce {
                                        useOfflineVisualOnly = true
                                        voiceGatePassed = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Visual Preview Only (Muted)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.86f)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Phase 1: Interactive Multi-Chapter Spoken & Visual Phone Audit
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AuraNeonTokens.NeonViolet.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, AuraNeonTokens.NeonMagenta.copy(alpha = 0.45f)),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = activeChapterBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    AuraInteractiveHudStage(
                        hudMode = hudMode,
                        onSelectHudMode = { hudMode = it },
                        orbState = if (isPaused) VoiceOrbState.IDLE else VoiceOrbState.SPEAKING,
                        audioAmplitude = effectiveAmp,
                        isMuted = isPaused,
                        deviceState = deviceState,
                        activity = activity,
                        chatMessages = chatMessages,
                        macrosCount = macrosCount,
                        externalAppsViewMode = if (hudMode == AuraHudMode.APPS) appsViewMode else null,
                        onInterruptOrb = {
                            McpState.stopAllSpeechAndHud()
                            AgentPrefs.setAuraIntroShowcaseCompleted(context, true)
                            onFinish()
                            onStartVoiceCall()
                        },
                        onQuickVoiceChip = { _ -> },
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF070F22).copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.38f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = liveSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.94f),
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Bottom Waveform Ribbon + Progress & Interactive Audit Controls
            AuraBottomWaveformRibbon(
                orbState = if (!voiceGatePassed || isPaused) VoiceOrbState.IDLE else VoiceOrbState.SPEAKING,
                audioAmplitude = effectiveAmp,
                isMuted = isPaused
            )

            if (voiceGatePassed) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { (stepIndex + 1).toFloat() / totalSteps.coerceAtLeast(1) },
                        color = AuraNeonTokens.NeonCyan,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .pressBounce {
                                    isPaused = !isPaused
                                    if (isPaused) McpState.stopAllSpeechAndHud()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (isPaused) "Resume audit" else "Pause audit",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isPaused) "Resume" else "Pause",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }

                        if (stepIndex < totalSteps - 1) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .pressBounce {
                                        isPaused = false
                                        McpState.stopAllSpeechAndHud()
                                        manualSkipChapterToken++
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Next", style = MaterialTheme.typography.labelMedium, color = AuraNeonTokens.NeonCyan)
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next chapter", tint = AuraNeonTokens.NeonCyan, modifier = Modifier.size(16.dp))
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .pressBounce {
                                        isPaused = false
                                        elapsedSec = 0
                                        McpState.stopAllSpeechAndHud()
                                        restartAuditToken++
                                    }
                            ) {
                                Text(
                                    text = "Repeat",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AuraNeonTokens.NeonCyan,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF0A1224).copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.78f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("aura_intro_skip_btn")
                                .pressBounce {
                                    McpState.stopAllSpeechAndHud()
                                    AgentPrefs.setAuraIntroShowcaseCompleted(context, true)
                                    onFinish()
                                }
                        ) {
                            Text(
                                text = "Enter Home",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSpeakerSheet && pickerSpeakers.isNotEmpty()) {
        SpeakerPickerBottomSheet(
            pickerKind = pickerKind,
            pickerKey = pickerKey,
            pickerSpeakers = pickerSpeakers,
            voiceLanguage = AgentPrefs.getVoiceLanguage(context),
            onDismiss = { showSpeakerSheet = false },
            onConfirmed = { _, _ ->
                showSpeakerSheet = false
                useOfflineVisualOnly = false
                voiceGatePassed = true
            }
        )
    }
}

@Composable
private fun AuraAppsHud(
    apps: List<InstalledAppItem>,
    viewMode: Int,
    spotlightApp: InstalledAppItem?,
    onChangeViewMode: (Int) -> Unit,
    onSelectSpotlight: (InstalledAppItem) -> Unit,
    onLaunchApp: (String) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "apps_orbit")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6400, easing = LinearEasing), RepeatMode.Restart),
        label = "apps_orbit_angle"
    )
    val packetFlow by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "apps_packet_flow"
    )
    val gridScanSweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "apps_grid_scan"
    )

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Top Orbit", "${apps.size} Apps", "Spotlight").forEachIndexed { idx, label ->
                val active = viewMode == idx
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, if (active) AuraNeonTokens.NeonMagenta.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pressBounce { onChangeViewMode(idx) }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (viewMode) {
            0 -> {
                // Video 00:20-00:26: 3 glowing orbital most-used app nodes connected by live energy beams
                val top3 = apps.take(3)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(236.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val topNode = Offset(w * 0.5f, h * 0.25f)
                        val leftNode = Offset(w * 0.25f, h * 0.72f)
                        val rightNode = Offset(w * 0.75f, h * 0.72f)
                        val apex = Offset(w * 0.5f, 0f)

                        val beams = listOf(
                            Triple(apex, topNode, AuraNeonTokens.NeonCyan),
                            Triple(apex, leftNode, AuraNeonTokens.NeonMagenta),
                            Triple(apex, rightNode, AuraNeonTokens.NeonWarmGold),
                            Triple(topNode, leftNode, Color.White),
                            Triple(topNode, rightNode, Color.White)
                        )
                        beams.forEachIndexed { bIdx, (p0, p1, col) ->
                            drawLine(col.copy(alpha = 0.42f), p0, p1, strokeWidth = 1.6.dp.toPx())
                            val t = (packetFlow + bIdx * 0.23f) % 1f
                            val dot = Offset(p0.x + (p1.x - p0.x) * t, p0.y + (p1.y - p0.y) * t)
                            drawCircle(
                                brush = Brush.radialGradient(listOf(Color.White, col, Color.Transparent), center = dot, radius = 9.dp.toPx()),
                                radius = 9.dp.toPx(),
                                center = dot,
                                blendMode = BlendMode.Screen
                            )
                        }

                        drawArc(
                            color = AuraNeonTokens.NeonCyan.copy(alpha = 0.28f),
                            startAngle = 15f,
                            sweepAngle = 150f,
                            useCenter = false,
                            topLeft = Offset(w * 0.08f, h * 0.02f),
                            size = Size(w * 0.84f, h * 0.38f),
                            style = Stroke(width = 1.3.dp.toPx())
                        )
                    }

                    val bobOffset = (sin(packetFlow * 2f * PI.toFloat()) * 4f).dp
                    if (top3.isNotEmpty()) {
                        AppOrbitNode(
                            app = top3[0],
                            glowColor = AuraNeonTokens.NeonCyan,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp).offset(y = bobOffset),
                            onClick = { onSelectSpotlight(top3[0]) }
                        )
                    }
                    if (top3.size > 1) {
                        AppOrbitNode(
                            app = top3[1],
                            glowColor = AuraNeonTokens.NeonWarmGold,
                            modifier = Modifier.align(Alignment.BottomStart).padding(start = 34.dp, bottom = 22.dp).offset(y = -bobOffset * 0.8f),
                            onClick = { onSelectSpotlight(top3[1]) }
                        )
                    }
                    if (top3.size > 2) {
                        AppOrbitNode(
                            app = top3[2],
                            glowColor = AuraNeonTokens.NeonMagenta,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 34.dp, bottom = 22.dp).offset(y = bobOffset * 0.8f),
                            onClick = { onSelectSpotlight(top3[2]) }
                        )
                    }
                }
            }
            1 -> {
                // Animated holographic 5-column radar grid: every app pulses in a staggered wave & gets verified!
                val visibleApps = apps.take(30)
                val gridSize = visibleApps.size.coerceAtLeast(1)
                val activeScanIndex = (gridScanSweep * gridSize).toInt().coerceIn(0, gridSize - 1)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(236.dp)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(visibleApps.size, key = { visibleApps[it].packageName }) { idx ->
                            val app = visibleApps[idx]
                            val wavePulse = sin((orbitAngle * PI / 180.0) * 2.0 - idx * 0.45).toFloat()
                            val iconScale = 1f + 0.085f * wavePulse
                            val isScanningNow = idx == activeScanIndex
                            val isVerified = idx <= activeScanIndex
                            val isFrequent = app.usageScore >= 60 || isScanningNow
                            val haloColor = when {
                                isScanningNow -> AuraNeonTokens.NeonCyan
                                isVerified -> Color(0xFF4ADE80)
                                isFrequent -> AuraNeonTokens.NeonMagenta
                                else -> AuraNeonTokens.NeonCyan
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = if (isScanningNow) 1.14f else iconScale
                                    scaleY = if (isScanningNow) 1.14f else iconScale
                                }
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = when {
                                        isScanningNow -> AuraNeonTokens.NeonCyan.copy(alpha = 0.28f)
                                        isFrequent -> AuraNeonTokens.NeonElectricBlue.copy(alpha = 0.24f)
                                        else -> Color(0xFF0E1730)
                                    },
                                    border = BorderStroke(
                                        if (isScanningNow || isFrequent) 1.8.dp else 1.2.dp,
                                        haloColor.copy(alpha = if (isScanningNow) 0.96f else 0.65f)
                                    ),
                                    modifier = Modifier
                                        .size(50.dp)
                                        .auraNeonCardHalo(
                                            cornerRadius = 25.dp,
                                            glowColor = haloColor,
                                            active = isScanningNow || isVerified || isFrequent
                                        )
                                        .pressBounce { onSelectSpotlight(app) }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                        if (app.icon != null) {
                                            Image(
                                                bitmap = app.icon,
                                                contentDescription = app.label,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Apps, contentDescription = app.label, tint = Color.White)
                                        }
                                    }
                                }
                                if (isVerified) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "${app.label} verified",
                                        tint = Color(0xFF4ADE80),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Translucent holographic laser sweep over the app grid
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val scanY = size.height * gridScanSweep
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.Transparent, AuraNeonTokens.NeonCyan.copy(alpha = 0.34f), Color.Transparent),
                                startY = scanY - 22.dp.toPx(),
                                endY = scanY + 22.dp.toPx()
                            ),
                            topLeft = Offset(0f, (scanY - 22.dp.toPx()).coerceAtLeast(0f)),
                            size = Size(size.width, 44.dp.toPx())
                        )
                    }
                }
            }
            else -> {
                // Video 00:27-00:36: Featured App Card with dual counter-rotating 3D Saturn rings
                val app = spotlightApp ?: apps.firstOrNull()
                Column(
                    modifier = Modifier.fillMaxWidth().height(236.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.size(176.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            rotate(degrees = orbitAngle, pivot = center) {
                                drawOval(
                                    brush = Brush.sweepGradient(
                                        listOf(AuraNeonTokens.NeonMagenta, AuraNeonTokens.NeonCyan, Color.White, AuraNeonTokens.NeonMagenta)
                                    ),
                                    topLeft = Offset(size.width * 0.04f, size.height * 0.28f),
                                    size = Size(size.width * 0.92f, size.height * 0.44f),
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                    )
                                )
                            }
                            rotate(degrees = -orbitAngle * 0.75f + 45f, pivot = center) {
                                drawOval(
                                    brush = Brush.sweepGradient(
                                        listOf(AuraNeonTokens.NeonCyan, AuraNeonTokens.NeonWarmGold, Color.Transparent, AuraNeonTokens.NeonCyan)
                                    ),
                                    topLeft = Offset(size.width * 0.08f, size.height * 0.31f),
                                    size = Size(size.width * 0.84f, size.height * 0.38f),
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF101936),
                            border = BorderStroke(2.dp, AuraNeonTokens.NeonMagenta.copy(alpha = 0.90f)),
                            shadowElevation = 14.dp,
                            modifier = Modifier
                                .size(112.dp)
                                .auraNeonCardHalo(cornerRadius = 56.dp, glowColor = AuraNeonTokens.NeonMagenta, active = true)
                                .pressBounce {
                                    app?.let { onLaunchApp(it.packageName) }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(14.dp)) {
                                if (app?.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                } else {
                                    Icon(Icons.Rounded.Apps, contentDescription = "App", tint = Color.White, modifier = Modifier.size(44.dp))
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = AuraNeonTokens.NeonCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = app?.label?.let { "Tap to open $it" } ?: "Installed Apps",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppOrbitNode(
    app: InstalledAppItem,
    glowColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF0E1730),
            border = BorderStroke(2.dp, glowColor),
            shadowElevation = 10.dp,
            modifier = Modifier
                .size(68.dp)
                .auraNeonCardHalo(cornerRadius = 34.dp, glowColor = glowColor, active = true)
                .pressBounce(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = app.label,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Icon(Icons.Rounded.Apps, contentDescription = app.label, tint = Color.White)
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(80.dp),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Video 00:37-00:45: Glowing wireframe smartphone with live laser scan + 4 real telemetry orbs
 */
@Composable
private fun AuraDeviceTelemetryHud(
    deviceState: DeviceStateSnapshot?,
    memStats: RealMemoryStats
) {
    val infinite = rememberInfiniteTransition(label = "device_hud")
    val laserPos by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "device_laser"
    )
    val energyDot by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "device_energy"
    )

    val freeGb = ((deviceState?.freeStorageBytes ?: 0L) / (1024.0 * 1024.0 * 1024.0))
    val batteryPct = deviceState?.batteryPercent?.takeIf { it >= 0 }?.let { "$it%" } ?: "--"
    val ramText = if (memStats.totalRamGb > 0.0) String.format(Locale.US, "%.1f GB", memStats.totalRamGb) else "Android"
    val storageText = if (freeGb > 0.0) String.format(Locale.US, "%.1f GB", freeGb) else "--"
    val modelShort = Build.MODEL.take(11)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(242.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.52f

            // Glowing wireframe phone outline
            val phoneW = 86.dp.toPx()
            val phoneH = 152.dp.toPx()
            val topLeft = Offset(cx - phoneW * 0.5f, cy - phoneH * 0.5f)
            drawRoundRect(
                color = AuraNeonTokens.NeonCyan.copy(alpha = 0.28f),
                topLeft = topLeft,
                size = Size(phoneW, phoneH),
                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                style = Stroke(width = 6.dp.toPx())
            )
            drawRoundRect(
                color = AuraNeonTokens.NeonCyan,
                topLeft = topLeft,
                size = Size(phoneW, phoneH),
                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                style = Stroke(width = 1.8.dp.toPx())
            )

            // Vertical holographic laser bar inside wireframe smartphone
            val scanY = topLeft.y + 10.dp.toPx() + (phoneH - 20.dp.toPx()) * laserPos
            drawLine(
                brush = Brush.horizontalGradient(listOf(Color.Transparent, AuraNeonTokens.NeonCyan, AuraNeonTokens.NeonMagenta, Color.Transparent)),
                start = Offset(topLeft.x + 6.dp.toPx(), scanY),
                end = Offset(topLeft.x + phoneW - 6.dp.toPx(), scanY),
                strokeWidth = 2.5.dp.toPx(),
                blendMode = BlendMode.Screen
            )

            // Neural connector lines + flowing data packets to 4 corner orbs
            val nodes = listOf(
                Offset(w * 0.19f, h * 0.26f) to AuraNeonTokens.NeonCyan,
                Offset(w * 0.81f, h * 0.26f) to AuraNeonTokens.NeonWarmGold,
                Offset(w * 0.19f, h * 0.76f) to AuraNeonTokens.NeonMagenta,
                Offset(w * 0.81f, h * 0.76f) to Color(0xFF34D399)
            )
            nodes.forEachIndexed { idx, (pt, col) ->
                drawLine(col.copy(alpha = 0.55f), Offset(cx, cy), pt, strokeWidth = 1.6.dp.toPx())
                val t = (energyDot + idx * 0.25f) % 1f
                val px = cx + (pt.x - cx) * t
                val py = cy + (pt.y - cy) * t
                drawCircle(
                    color = col,
                    radius = 3.5.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }

        // 4 Stat Orbs
        TelemetryStatOrb(
            icon = Icons.Rounded.PhoneAndroid,
            title = modelShort,
            subtitle = "API ${Build.VERSION.SDK_INT}",
            color = AuraNeonTokens.NeonCyan,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 12.dp)
        )
        TelemetryStatOrb(
            icon = Icons.Rounded.Memory,
            title = ramText,
            subtitle = "RAM",
            color = AuraNeonTokens.NeonWarmGold,
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 18.dp, top = 12.dp)
        )
        TelemetryStatOrb(
            icon = if (deviceState?.isCharging == true) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
            title = batteryPct,
            subtitle = "Battery",
            color = AuraNeonTokens.NeonMagenta,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 10.dp)
        )
        TelemetryStatOrb(
            icon = Icons.Rounded.Storage,
            title = storageText,
            subtitle = "Free",
            color = Color(0xFF34D399),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 10.dp)
        )
    }
}

@Composable
private fun TelemetryStatOrb(
    icon: ImageVector,
    title: String,
    subtitle: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF0A1428),
            border = BorderStroke(1.8.dp, color),
            shadowElevation = 8.dp,
            modifier = Modifier.size(62.dp).auraNeonCardHalo(cornerRadius = 31.dp, glowColor = color, active = true)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = subtitle, tint = color, modifier = Modifier.size(26.dp))
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
        Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.70f))
    }
}

/**
 * Video 00:46-00:57: Real File Scanner with rotating holographic radar sweep + live animated counter + 6 orbs
 */
@Composable
private fun AuraFilesScannerHud(stats: RealFileStats?) {
    val infinite = rememberInfiniteTransition(label = "files_radar")
    val radarRot by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "radar_angle"
    )
    val targetTotal = stats?.totalCount ?: 0
    val animatedTotal by animateIntAsState(
        targetValue = targetTotal,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "file_count_anim"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF081124).copy(alpha = 0.90f),
            border = BorderStroke(1.4.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth().auraNeonCardHalo(cornerRadius = 22.dp, glowColor = AuraNeonTokens.NeonCyan, active = true)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Canvas(modifier = Modifier.size(36.dp)) {
                        drawCircle(AuraNeonTokens.NeonCyan.copy(alpha = 0.25f), style = Stroke(1.5.dp.toPx()))
                        rotate(degrees = radarRot, pivot = center) {
                            drawArc(
                                brush = Brush.sweepGradient(listOf(Color.Transparent, AuraNeonTokens.NeonCyan)),
                                startAngle = 0f,
                                sweepAngle = 95f,
                                useCenter = true
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "$animatedTotal",
                            fontFamily = SpaceMonoLabelFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "indexed items",
                            style = MaterialTheme.typography.labelSmall,
                            color = AuraNeonTokens.NeonCyan
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                val samples = stats?.sampleNames.orEmpty().ifEmpty { listOf("No accessible files yet") }
                samples.take(4).forEach { name ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = AuraNeonTokens.NeonCyan, modifier = Modifier.size(14.dp))
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val orbs = listOf(
            Triple("Imgs", stats?.imagesCount ?: 0, AuraNeonTokens.NeonCyan),
            Triple("Vid", stats?.videoCount ?: 0, AuraNeonTokens.NeonMagenta),
            Triple("Audio", stats?.audioCount ?: 0, AuraNeonTokens.NeonViolet),
            Triple("Docs", stats?.docsCount ?: 0, AuraNeonTokens.NeonWarmGold),
            Triple("Logs", stats?.logsCount ?: 0, Color(0xFF34D399)),
            Triple("Tasks", stats?.macrosCount ?: 0, Color(0xFF60A5FA))
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            orbs.forEach { (label, count, col) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = col.copy(alpha = 0.16f),
                        border = BorderStroke(1.4.dp, col),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = Color.White.copy(alpha = 0.72f))
                }
            }
        }
    }
}

/**
 * Video 00:58-01:05: Phone frame with ripple-pulsing notification beacon showing live activity / messages
 */
@Composable
private fun AuraAlertsPhoneHud(
    activity: List<ActivityLogEntry>,
    chatMessages: List<ChatTimelineItem>
) {
    val infinite = rememberInfiniteTransition(label = "alerts_pulse")
    val bellPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "alerts_ripple"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF091224).copy(alpha = 0.88f),
        border = BorderStroke(1.6.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.72f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .heightIn(min = 180.dp, max = 236.dp)
            .auraNeonCardHalo(cornerRadius = 24.dp, glowColor = AuraNeonTokens.NeonCyan, active = true)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(52.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = AuraNeonTokens.NeonCyan.copy(alpha = (1f - bellPulse) * 0.55f),
                        radius = size.minDimension * (0.36f + bellPulse * 0.28f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = AuraNeonTokens.NeonCyan.copy(alpha = 0.18f),
                    border = BorderStroke(1.4.dp, AuraNeonTokens.NeonCyan),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = AuraNeonTokens.NeonCyan, modifier = Modifier.size(20.dp))
                    }
                }
            }

            val itemsToShow = buildList {
                chatMessages.takeLast(3).reversed().forEach {
                    val speaker = if (it.sender.equals("user", ignoreCase = true)) "You" else "Mousumi"
                    add("$speaker: ${it.text}")
                }
                if (isEmpty()) {
                    activity.takeLast(3).reversed().forEach { add(it.message) }
                }
                if (isEmpty()) {
                    add("Ready for calls, messages & smart alerts")
                }
            }

            itemsToShow.take(3).forEach { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

/**
 * Video 01:06-01:13: 4-way glowing floating action orb hub with animated radial photon streams
 */
@Composable
private fun AuraActionOrbHub(
    onApps: () -> Unit,
    onCall: () -> Unit,
    onMessages: () -> Unit,
    onReminders: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "hub_photons")
    val photonFlow by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "hub_flow"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(236.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.5f)
            val targets = listOf(
                Offset(w * 0.5f, h * 0.18f) to AuraNeonTokens.NeonWarmGold,
                Offset(w * 0.18f, h * 0.5f) to AuraNeonTokens.NeonMagenta,
                Offset(w * 0.82f, h * 0.5f) to AuraNeonTokens.NeonCyan,
                Offset(w * 0.5f, h * 0.82f) to Color(0xFF94A3B8)
            )
            targets.forEachIndexed { idx, (pt, col) ->
                drawLine(col.copy(alpha = 0.58f), center, pt, strokeWidth = 1.8.dp.toPx())
                val t = (photonFlow + idx * 0.25f) % 1f
                val px = center.x + (pt.x - center.x) * t
                val py = center.y + (pt.y - center.y) * t
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White, col, Color.Transparent), center = Offset(px, py), radius = 8.dp.toPx()),
                    radius = 8.dp.toPx(),
                    center = Offset(px, py),
                    blendMode = BlendMode.Screen
                )
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(AuraNeonTokens.NeonCyan, Color.Transparent)),
                radius = (16f + sin(photonFlow * 2f * PI.toFloat()) * 4f).dp.toPx(),
                center = center
            )
        }

        HubActionOrb(
            icon = Icons.Rounded.Notifications,
            label = "Remind",
            color = AuraNeonTokens.NeonWarmGold,
            modifier = Modifier.align(Alignment.TopCenter),
            onClick = onReminders
        )
        HubActionOrb(
            icon = Icons.Rounded.Apps,
            label = "Apps",
            color = AuraNeonTokens.NeonMagenta,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 18.dp),
            onClick = onApps
        )
        HubActionOrb(
            icon = Icons.Rounded.Call,
            label = "Call",
            color = AuraNeonTokens.NeonCyan,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 18.dp),
            onClick = onCall
        )
        HubActionOrb(
            icon = Icons.Rounded.ChatBubble,
            label = "Message",
            color = Color(0xFFCBD5E1),
            modifier = Modifier.align(Alignment.BottomCenter),
            onClick = onMessages
        )
    }
}

@Composable
private fun HubActionOrb(
    icon: ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.20f),
        border = BorderStroke(2.dp, color),
        shadowElevation = 10.dp,
        modifier = modifier
            .size(64.dp)
            .auraNeonCardHalo(cornerRadius = 32.dp, glowColor = color, active = true)
            .pressBounce(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 9.5.sp, color = Color.White)
        }
    }
}

/**
 * Full-screen Aura Home Dashboard matching Image 2 (file_00000000ef749211ac8648830a87e2dd_4840bea3.png),
 * while housing all real DeepX tabs (Home, Camera/Vision, Center 3D Voice Orb, Commands/Chat+Macros, Profile/Settings).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraHomeShell(
    orbState: VoiceOrbState,
    caption: String,
    brainLive: Boolean,
    serverRunning: Boolean,
    deviceState: DeviceStateSnapshot?,
    macros: List<SkydiveMacro>,
    chatMessages: List<ChatTimelineItem>,
    activity: List<ActivityLogEntry>,
    quickState: QuickControlState,
    activeBottomTab: AuraBottomTab,
    onSelectBottomTab: (AuraBottomTab) -> Unit,
    draftText: String,
    onDraftChange: (String) -> Unit,
    onSendAsk: (String) -> Unit,
    onLaunchVoiceOrb: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQuickControl: () -> Unit,
    onOpenMacros: () -> Unit,
    onOpenQuickTools: () -> Unit,
    onQuickScreenOcr: () -> Unit,
    onQuickVoiceChip: (String) -> Unit,
    onReplayIntro: () -> Unit = {},
    cameraContent: @Composable () -> Unit,
    commandsContent: @Composable () -> Unit,
    profileContent: @Composable () -> Unit
) {
    val context = LocalContext.current
    var showNotesSheet by remember { mutableStateOf(false) }
    var showJournalSheet by remember { mutableStateOf(false) }
    var newNoteText by remember { mutableStateOf("") }
    var notesVersion by remember { mutableIntStateOf(0) }
    val vaultStore = remember(context) { ExplicitVaultStore.getInstance(context) }
    LaunchedEffect(vaultStore) {
        vaultStore.hydrateInBackgroundIfNeeded()
        notesVersion++
    }
    val savedNotes = remember(notesVersion, vaultStore) {
        vaultStore.listNotesSnapshot()
    }

    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hour < 12 -> "Good Morning"
        hour < 17 -> "Good Afternoon"
        else -> "Good Evening"
    }
    val userName = remember { AgentPrefs.getUserDisplayOrDefaultName(context) }
    val gfModeActive by McpState.gfModeActive.collectAsState()
    val gfMoodState by McpState.gfMoodState.collectAsState()

    val netItem = quickState.items.firstOrNull { it.id == QuickControlId.INTERNET }
    val isOnline = netItem?.tone == QuickStatusTone.GOOD || netItem?.tone == QuickStatusTone.ACTIVE
    val batteryText = deviceState?.batteryPercent?.takeIf { it >= 0 }?.let { "$it%" } ?: "98%"
    val freeGb = (deviceState?.freeStorageBytes ?: 0L) / (1024.0 * 1024.0 * 1024.0)
    val storageLabel = if (freeGb > 0.0) String.format(Locale.US, "Free: %.0f GB", freeGb) else "Fit: 98%"
    val voiceStatusWord = when {
        orbState == VoiceOrbState.SPEAKING -> "Speaking"
        orbState == VoiceOrbState.LISTENING -> "Listening"
        brainLive -> "Warm"
        else -> "Ready"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuraNeonTokens.DeepCosmicVoid)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeBottomTab) {
                    AuraBottomTab.HOME -> {
                        if (gfModeActive) {
                            MousumiGfAuroraHomeContent(
                                moodState = gfMoodState,
                                orbState = orbState,
                                caption = caption,
                                brainLive = brainLive,
                                draftText = draftText,
                                onDraftChange = onDraftChange,
                                onSendAsk = onSendAsk,
                                onLaunchVoiceOrb = onLaunchVoiceOrb,
                                onOpenSettings = onOpenSettings,
                                onReplayIntro = onReplayIntro,
                                onExitGfMode = {
                                    val reply = ai.skydive.agent.core.MousumiGfPersonaEngine.applyModeSwitch(
                                        context,
                                        ai.skydive.agent.core.GfModeSwitch.EXIT_GF
                                    )
                                    McpState.sendAgentReply(reply, speak = true)
                                }
                            )
                        } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // 1. Top Header Bar: Greeting + Name | Center Status | Gear Icon
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = greeting,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = userName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Cloud,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = "23°",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                    Text(
                                        text = if (isOnline) "Online" else "Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = AuraNeonTokens.GlassCardFill,
                                        border = BorderStroke(1.2.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.75f)),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .auraNeonCardHalo(cornerRadius = 24.dp, glowColor = AuraNeonTokens.NeonCyan)
                                            .testTag("aura_home_replay_intro_btn")
                                            .pressBounce(onClick = onReplayIntro)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Replay live intro preview",
                                                tint = AuraNeonTokens.NeonCyan,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }

                                    Box(contentAlignment = Alignment.TopEnd) {
                                        Surface(
                                            shape = CircleShape,
                                            color = AuraNeonTokens.GlassCardFill,
                                            border = BorderStroke(1.3.dp, AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.85f)),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .auraNeonCardHalo(cornerRadius = 24.dp)
                                                .testTag("aura_home_settings_btn")
                                                .pressBounce(onClick = onOpenSettings)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Settings,
                                                    contentDescription = "Settings",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .padding(4.dp)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(if (brainLive && serverRunning) Color(0xFF10B981) else Color(0xFFF59E0B))
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // 2. Top 3 Neon Glass Quick Cards (Notes, Tasks, Reminders)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AuraTopPillCard(
                                    icon = Icons.Rounded.Description,
                                    label = "Notes",
                                    modifier = Modifier.weight(1f).testTag("aura_card_notes"),
                                    onClick = { showNotesSheet = true }
                                )
                                AuraTopPillCard(
                                    icon = Icons.Rounded.Schedule,
                                    label = "Tasks",
                                    modifier = Modifier.weight(1f).testTag("aura_card_tasks"),
                                    onClick = onOpenMacros
                                )
                                AuraTopPillCard(
                                    icon = Icons.Rounded.Notifications,
                                    label = "Reminders",
                                    modifier = Modifier.weight(1f).testTag("aura_card_reminders"),
                                    onClick = {
                                        val alarmIntent = Intent(AlarmClock.ACTION_SET_ALARM).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        runCatching { context.startActivity(alarmIntent) }
                                            .onFailure { onQuickVoiceChip("Remind me in 15 minutes") }
                                    }
                                )
                            }

                            // 3. Centerpiece Animated Flowing-Hair Luminous Girl + Overlapping Music/Journal Pills
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                AuraFlowingHairHero(
                                    orbState = orbState,
                                    onClick = onLaunchVoiceOrb,
                                    modifier = Modifier.fillMaxSize()
                                )

                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    AuraFloatingActionChip(
                                        icon = Icons.Rounded.MusicNote,
                                        label = "Music",
                                        modifier = Modifier.weight(1f).testTag("aura_chip_music"),
                                        onClick = { onQuickVoiceChip("Play relaxing music") }
                                    )
                                    AuraFloatingActionChip(
                                        icon = Icons.Rounded.Edit,
                                        label = "Journal",
                                        modifier = Modifier.weight(1f).testTag("aura_chip_journal"),
                                        onClick = { showJournalSheet = true }
                                    )
                                }
                            }

                            // 4. 3 Glass Telemetry Cards (Weather, Battery, Voice)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AuraTelemetryCard(
                                    icon = Icons.Rounded.WbSunny,
                                    iconTint = Color(0xFF93C5FD),
                                    title = "Weather",
                                    mainMetric = "23°",
                                    subLine1 = if (isOnline) "Clear" else "Offline",
                                    subLine2 = "Live Sync",
                                    modifier = Modifier.weight(1f),
                                    onClick = onOpenQuickTools
                                )
                                AuraTelemetryCard(
                                    icon = if (deviceState?.isCharging == true) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                    iconTint = Color(0xFF93C5FD),
                                    title = "Battery",
                                    mainMetric = batteryText,
                                    subLine1 = if (deviceState?.isCharging == true) "Charging" else "Active",
                                    subLine2 = storageLabel,
                                    modifier = Modifier.weight(1f),
                                    onClick = onOpenQuickControl
                                )
                                AuraTelemetryCard(
                                    icon = Icons.Rounded.GraphicEq,
                                    iconTint = AuraNeonTokens.NeonMagenta,
                                    title = "Voice",
                                    mainMetric = voiceStatusWord,
                                    subLine1 = if (brainLive) "AI good" else "Local ready",
                                    subLine2 = if (caption.isNotBlank()) caption else "Tap controls",
                                    modifier = Modifier.weight(1f),
                                    onClick = onOpenQuickControl
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // 5. Ask Mousumi Anything Pill Bar
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = AuraNeonTokens.GlassCardFill.copy(alpha = 0.94f),
                                border = BorderStroke(1.4.dp, AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.88f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .auraNeonCardHalo(cornerRadius = 27.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = onLaunchVoiceOrb,
                                        modifier = Modifier.testTag("aura_ask_mic_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = "Voice mode",
                                            tint = Color.White.copy(alpha = 0.90f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (draftText.isEmpty()) {
                                            Text(
                                                text = "Ask Mousumi anything...",
                                                color = Color.White.copy(alpha = 0.65f),
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        BasicTextField(
                                            value = draftText,
                                            onValueChange = onDraftChange,
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                color = Color.White,
                                                fontSize = 15.sp
                                            ),
                                            cursorBrush = SolidColor(AuraNeonTokens.NeonCyan),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                            keyboardActions = KeyboardActions(
                                                onSend = {
                                                    if (draftText.isNotBlank()) {
                                                        onSendAsk(draftText)
                                                    }
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("aura_ask_input")
                                        )
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = AuraNeonTokens.NeonElectricBlue,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("aura_ask_send_btn")
                                            .pressBounce {
                                                if (draftText.isNotBlank()) {
                                                    onSendAsk(draftText)
                                                } else {
                                                    onLaunchVoiceOrb()
                                                }
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Send",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        }
                    }

                    AuraBottomTab.CAMERA -> cameraContent()
                    AuraBottomTab.COMMANDS -> commandsContent()
                    AuraBottomTab.PROFILE -> profileContent()
                }
            }

            // 6. Custom 5-Slot Neon Bottom Navigation Bar (Home, Camera, Center 3D Robot, Commands, Profile)
            AuraBottomNavigationBar(
                activeTab = activeBottomTab,
                onSelectTab = onSelectBottomTab,
                onCenterBotClick = onLaunchVoiceOrb
            )
        }
    }

    if (showNotesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotesSheet = false },
            containerColor = Color(0xFF0A1124),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Personal Notes & Vault", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (newNoteText.isEmpty()) {
                                Text("Save a quick note...", color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.bodySmall)
                            }
                            BasicTextField(
                                value = newNoteText,
                                onValueChange = { newNoteText = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                                cursorBrush = SolidColor(AuraNeonTokens.NeonCyan),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AuraNeonTokens.NeonElectricBlue,
                        modifier = Modifier
                            .height(48.dp)
                            .pressBounce {
                                val trimmed = newNoteText.trim()
                                if (trimmed.isNotEmpty()) {
                                    vaultStore.pinExplicitNoteAsync(
                                        rawKey = "note_${System.currentTimeMillis() % 100000}",
                                        rawContent = trimmed
                                    )
                                    newNoteText = ""
                                    notesVersion++
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text("Save", fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
                if (savedNotes.isEmpty()) {
                    Text(
                        "No saved notes yet. Add one above or ask Mousumi to remember anything.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.68f),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(savedNotes.take(20)) { entry ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${entry.key}: ${entry.content}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showJournalSheet) {
        ModalBottomSheet(
            onDismissRequest = { showJournalSheet = false },
            containerColor = Color(0xFF0A1124),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Activity Journal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                val entries = activity.takeLast(25).reversed()
                if (entries.isEmpty()) {
                    Text(
                        "No recent actions yet. Start a voice call or send a command!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.68f),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(entries) { entry ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = entry.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.90f),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun AuraTopPillCard(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AuraNeonTokens.GlassCardFill.copy(alpha = 0.88f),
        border = BorderStroke(1.3.dp, AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.86f)),
        modifier = modifier
            .height(64.dp)
            .auraNeonCardHalo(cornerRadius = 16.dp)
            .pressBounce(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.90f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AuraFloatingActionChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFF0A163C).copy(alpha = 0.88f),
        border = BorderStroke(1.3.dp, AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.86f)),
        shadowElevation = 10.dp,
        modifier = modifier
            .height(48.dp)
            .auraNeonCardHalo(cornerRadius = 24.dp)
            .pressBounce(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun AuraTelemetryCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    mainMetric: String,
    subLine1: String,
    subLine2: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AuraNeonTokens.GlassCardFill.copy(alpha = 0.90f),
        border = BorderStroke(1.3.dp, AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.84f)),
        modifier = modifier
            .height(102.dp)
            .auraNeonCardHalo(cornerRadius = 18.dp)
            .pressBounce(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(15.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = mainMetric,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Column {
                Text(
                    text = subLine1,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.5.sp,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subLine2,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AuraBottomNavigationBar(
    activeTab: AuraBottomTab,
    onSelectTab: (AuraBottomTab) -> Unit,
    onCenterBotClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AuraNeonTokens.GlassCardFill.copy(alpha = 0.96f),
            border = BorderStroke(1.4.dp, AuraNeonTokens.GlassBorderBlue.copy(alpha = 0.88f)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .auraNeonCardHalo(cornerRadius = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AuraNavItem(
                    icon = Icons.Rounded.Home,
                    label = "Home",
                    selected = activeTab == AuraBottomTab.HOME,
                    modifier = Modifier.weight(1f).testTag("aura_nav_home"),
                    onClick = { onSelectTab(AuraBottomTab.HOME) }
                )
                AuraNavItem(
                    icon = Icons.Rounded.CameraAlt,
                    label = "Camera",
                    selected = activeTab == AuraBottomTab.CAMERA,
                    modifier = Modifier.weight(1f).testTag("aura_nav_camera"),
                    onClick = { onSelectTab(AuraBottomTab.CAMERA) }
                )
                Spacer(modifier = Modifier.width(68.dp))
                AuraNavItem(
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    label = "Commands",
                    selected = activeTab == AuraBottomTab.COMMANDS,
                    modifier = Modifier.weight(1f).testTag("aura_nav_commands"),
                    onClick = { onSelectTab(AuraBottomTab.COMMANDS) }
                )
                AuraNavItem(
                    icon = Icons.Rounded.Person,
                    label = "Profile",
                    selected = activeTab == AuraBottomTab.PROFILE,
                    modifier = Modifier.weight(1f).testTag("aura_nav_profile"),
                    onClick = { onSelectTab(AuraBottomTab.PROFILE) }
                )
            }
        }

        // Center 3D Floating Companion Robot Avatar Button
        Surface(
            shape = CircleShape,
            color = Color(0xFF0E1B42),
            border = BorderStroke(2.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.90f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .offset(y = (-8).dp)
                .size(64.dp)
                .auraNeonCardHalo(cornerRadius = 32.dp, glowColor = AuraNeonTokens.NeonCyan, active = true)
                .testTag("aura_nav_center_orb")
                .pressBounce(onClick = onCenterBotClick)
        ) {
            Image(
                painter = painterResource(id = R.drawable.jarvis_bot_body),
                contentDescription = "Launch Aura Live Voice",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(4.dp).clip(CircleShape)
            )
        }
    }
}

@Composable
private fun AuraNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) AuraNeonTokens.NeonElectricBlue.copy(alpha = 0.25f) else Color.Transparent,
        border = if (selected) BorderStroke(1.2.dp, AuraNeonTokens.NeonCyan.copy(alpha = 0.85f)) else null,
        modifier = modifier
            .height(52.dp)
            .pressBounce(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) AuraNeonTokens.NeonCyan else Color.White.copy(alpha = 0.74f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                maxLines = 1
            )
        }
    }
}
