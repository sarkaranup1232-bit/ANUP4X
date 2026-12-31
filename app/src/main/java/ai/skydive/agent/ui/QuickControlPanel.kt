package ai.skydive.agent.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assistant
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ai.skydive.agent.ui.theme.pressBounce

/* ------------------------------------------------------------------ */
/* Live internet connectivity (real ConnectivityManager observation)  */
/* ------------------------------------------------------------------ */

private fun isNetworkOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

/** Observes the default network and recomposes when connectivity changes. */
@Composable
fun rememberNetworkConnected(): State<Boolean> {
    val context = androidx.compose.ui.platform.LocalContext.current
    val state = remember { mutableStateOf(isNetworkOnline(context)) }
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { state.value = true }
            override fun onLost(network: Network) { state.value = isNetworkOnline(context) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                state.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
        }
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm?.registerNetworkCallback(request, callback)
        }
        state.value = isNetworkOnline(context)
        onDispose { runCatching { cm?.unregisterNetworkCallback(callback) } }
    }
    return state
}

/* ----------------------------- visuals ---------------------------- */

internal fun toneColor(tone: QuickStatusTone): Color = when (tone) {
    QuickStatusTone.ACTIVE -> Color(0xFF22D3EE)
    QuickStatusTone.GOOD -> Color(0xFF10B981)
    QuickStatusTone.WARN -> Color(0xFFF59E0B)
    QuickStatusTone.OFF -> Color(0xFFF87171)
    QuickStatusTone.INFO -> Color(0xFF818CF8)
}

private fun quickIcon(id: String): ImageVector = when (id) {
    QuickControlId.MICROPHONE -> Icons.Rounded.Mic
    QuickControlId.SCREEN_CONTROL -> Icons.Rounded.TouchApp
    QuickControlId.OVERLAY -> Icons.Rounded.Layers
    QuickControlId.ASSISTANT -> Icons.Rounded.Assistant
    QuickControlId.AI_ENGINE -> Icons.Rounded.Psychology
    QuickControlId.INTERNET -> Icons.Rounded.Wifi
    QuickControlId.SKYDIVE_ENGINE -> Icons.Rounded.Bolt
    QuickControlId.NOTIFICATIONS -> Icons.Rounded.NotificationsActive
    else -> Icons.Rounded.Tune
}

/* -------------------------- compact rail -------------------------- */

/**
 * Always-visible first-screen status strip. Every chip reflects real state and the status chips
 * jump straight to their real permission / setting. The trailing button opens the full panel.
 */
@Composable
fun QuickStatusRail(
    state: QuickControlState,
    onExpand: () -> Unit,
    onItemClick: (QuickControlItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Voice state chip (opens the panel with the big Start/Stop control).
            VoiceRailChip(state = state, onClick = onExpand)

            state.items.forEach { item ->
                val tone = toneColor(item.tone)
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .then(
                            if (item.actionable) Modifier.pressBounce { onItemClick(item) }
                            else Modifier
                        )
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(tone)
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            modifier = Modifier
                .size(42.dp)
                .pressBounce(onClick = onExpand)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.SpaceDashboard,
                    contentDescription = "Open Quick Control panel",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun VoiceRailChip(state: QuickControlState, onClick: () -> Unit) {
    val tone = toneColor(state.voiceTone)
    val transition = rememberInfiniteTransition(label = "voice_rail_dot")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "voice_dot_pulse"
    )
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(tone.copy(alpha = 0.16f))
            .pressBounce(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(tone.copy(alpha = if (state.voiceActive) pulse else 1f))
        )
        Text(
            text = if (state.voiceActive) state.voiceHeadline else "Voice",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tone,
            maxLines = 1,
            softWrap = false
        )
    }
}

/* -------------------------- full sheet ---------------------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickControlSheet(
    state: QuickControlState,
    wakePhraseEnabled: Boolean,
    onWakePhraseChange: (Boolean) -> Unit,
    onToggleVoice: () -> Unit,
    onDismiss: () -> Unit,
    onAction: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.SpaceDashboard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "Quick Control",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "${state.readyCount}/${state.totalCount} systems ready · ${state.readinessPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(36.dp)
                        .pressBounce(onClick = onDismiss)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Voice hero card with the signature border light.
            VoiceHeroCard(state = state, onToggleVoice = onToggleVoice)

            // Readiness bar
            val progress by animateFloatAsStateCompat(state.readinessPercent / 100f)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(
                                BrushHorizontal(
                                    listOf(
                                        Color(0xFF8B5CF6),
                                        Color(0xFF22D3EE),
                                        Color(0xFF3B82F6)
                                    )
                                )
                            )
                    )
                }
                Text(
                    text = if (state.coreReady)
                        "Core control ready — all essential permissions granted."
                    else
                        "Finish the highlighted permissions to unlock full control.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Status tile grid (2 columns)
            val rows = state.items.chunked(2)
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        ControlTileCard(
                            item = item,
                            modifier = Modifier.weight(1f),
                            onClick = { onAction(item.actionId ?: item.id) }
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // Wake phrase gate (real opt-in engine policy)
            WakePhraseRow(
                enabled = wakePhraseEnabled,
                onChange = onWakePhraseChange
            )

            // Direct shortcuts
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SheetActionButton(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Shield,
                    label = "Permission Manager",
                    primary = false,
                    onClick = { onAction("permissions") }
                )
                SheetActionButton(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Settings,
                    label = "All Settings",
                    primary = true,
                    onClick = { onAction("settings") }
                )
            }

            Text(
                "DeepX only uses permissions you explicitly grant. Screen actions are " +
                    "performed through Android Accessibility with on-device verification; " +
                    "the microphone runs only while a voice session is active.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun animateFloatAsStateCompat(target: Float) =
    animateFloatAsState(
        targetValue = target,
        animationSpec = tween(650),
        label = "readiness"
    )

private fun BrushHorizontal(colors: List<Color>) =
    androidx.compose.ui.graphics.Brush.horizontalGradient(colors)

@Composable
private fun VoiceHeroCard(state: QuickControlState, onToggleVoice: () -> Unit) {
    val tone = toneColor(state.voiceTone)
    val container = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(container)
            .premiumBorderGlow(
                active = state.voiceActive,
                cornerRadius = 22.dp,
                strokeWidth = 1.5.dp
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(tone.copy(alpha = 0.18f))
                .pressBounce(onClick = onToggleVoice),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (state.voiceActive) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = if (state.voiceActive) "Stop voice" else "Start voice",
                tint = tone,
                modifier = Modifier.size(26.dp)
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = "Voice Assistant",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = state.voiceHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = tone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (state.voiceActive) Color(0xFFEF4444) else MaterialTheme.colorScheme.primary,
            modifier = Modifier.pressBounce(onClick = onToggleVoice)
        ) {
            Text(
                text = if (state.voiceActive) "Stop" else "Start",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun ControlTileCard(
    item: QuickControlItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tone = toneColor(item.tone)
    val border by animateColorAsState(
        targetValue = tone.copy(alpha = if (item.tone == QuickStatusTone.OFF) 0.45f else 0.22f),
        animationSpec = tween(450),
        label = "tile_border"
    )
    Column(
        modifier = modifier
            .heightIn(min = 112.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .then(if (item.actionable) Modifier.pressBounce(onClick = onClick) else Modifier)
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tone.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = quickIcon(item.id),
                    contentDescription = null,
                    tint = tone,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(tone)
            )
        }
        Text(
            text = item.title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = item.status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WakePhraseRow(enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
        ) {
            Text(
                "Wake-phrase gate",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Require “Hey Jarvis / DeepX” before hands-free commands. Off by default.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = enabled, onCheckedChange = onChange)
    }
}

@Composable
private fun SheetActionButton(
    icon: ImageVector,
    label: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (primary) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (primary) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(bg)
            .pressBounce(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1
        )
    }
}
