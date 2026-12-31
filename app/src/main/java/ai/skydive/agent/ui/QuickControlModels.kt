package ai.skydive.agent.ui

/**
 * DeepX Jarvis Ultimate — Quick Control Center state model.
 *
 * This file is intentionally pure Kotlin (no Android / Compose types) so the status
 * aggregation logic can be unit-tested on the JVM. The Compose layer
 * ([QuickControlPanel]) only renders [QuickControlState] and forwards action ids.
 */

/** Visual severity for a single control tile. */
enum class QuickStatusTone {
    /** Feature is granted, connected and actively working. */
    ACTIVE,

    /** Feature is granted / ready (not necessarily active right now). */
    GOOD,

    /** Feature works in a reduced capacity or needs attention. */
    WARN,

    /** Feature is off / missing permission / unavailable. */
    OFF,

    /** Informational only (no action required). */
    INFO
}

/** Stable ids for every tile. The UI maps each id to a real callback. */
object QuickControlId {
    const val VOICE = "voice"
    const val MICROPHONE = "microphone"
    const val SCREEN_CONTROL = "screen_control"
    const val OVERLAY = "overlay"
    const val ASSISTANT = "assistant"
    const val AI_ENGINE = "ai_engine"
    const val INTERNET = "internet"
    const val SKYDIVE_ENGINE = "skydive_engine"
    const val NOTIFICATIONS = "notifications"
}

/**
 * @param actionId when non-null the tile is tappable and [QuickControlActions] receives it.
 */
data class QuickControlItem(
    val id: String,
    val title: String,
    val status: String,
    val tone: QuickStatusTone,
    val actionId: String? = null
) {
    val actionable: Boolean get() = actionId != null
}

/**
 * Snapshot of every real signal the Quick Control Center displays.
 *
 * All values must come from real system / app state — never hard-coded "ready".
 */
data class QuickControlInput(
    /** Sideload full-control build includes Accessibility + Overlay. */
    val screenControlBuild: Boolean,
    val micGranted: Boolean,
    /** A voice call / continuous session is currently active. */
    val voiceActive: Boolean,
    /** One of: IDLE, LISTENING, THINKING, SPEAKING (VoiceOrbState names). */
    val voiceOrbState: String,
    val accessibilityEnabled: Boolean,
    val accessibilityConnected: Boolean,
    val overlayPermission: Boolean,
    val overlayRunning: Boolean,
    val notificationsGranted: Boolean,
    val assistantDefault: Boolean,
    /** Whether this device/OS can offer the Default Assistant role at all. */
    val assistantSupported: Boolean,
    val networkConnected: Boolean,
    /** Local loopback MCP / voice foreground service running. */
    val serviceRunning: Boolean,
    /** Advanced (cloud/AntiGem) brain connected. */
    val brainLive: Boolean,
    /** Opt-in hands-free wake-phrase gate. */
    val wakePhraseEnabled: Boolean
)

data class QuickControlState(
    val items: List<QuickControlItem>,
    val readyCount: Int,
    val totalCount: Int,
    val readinessPercent: Int,
    /** True only when the flavor's mandatory permissions are all granted. */
    val coreReady: Boolean,
    val voiceHeadline: String,
    val voiceTone: QuickStatusTone,
    val voiceActive: Boolean
)

/**
 * Aggregates raw device/app signals into the exact tiles shown on the first screen.
 *
 * The ordering here is the display order. Tiles that do not apply to a flavor
 * (Screen Control / Overlay on voiceLite & playStore) are omitted entirely rather
 * than shown as fake-disabled.
 */
object QuickControlAggregator {

    const val ORB_IDLE = "IDLE"
    const val ORB_LISTENING = "LISTENING"
    const val ORB_THINKING = "THINKING"
    const val ORB_SPEAKING = "SPEAKING"

    fun voiceHeadline(voiceActive: Boolean, orbState: String, micGranted: Boolean): Pair<String, QuickStatusTone> {
        if (!micGranted) return "Microphone needed" to QuickStatusTone.OFF
        if (!voiceActive) return "Voice assistant off" to QuickStatusTone.INFO
        return when (orbState) {
            ORB_LISTENING -> "Listening…" to QuickStatusTone.ACTIVE
            ORB_THINKING -> "Thinking…" to QuickStatusTone.ACTIVE
            ORB_SPEAKING -> "Speaking…" to QuickStatusTone.ACTIVE
            else -> "Voice session active" to QuickStatusTone.ACTIVE
        }
    }

    fun aggregate(input: QuickControlInput): QuickControlState {
        val items = buildList {
            // 1. Microphone
            add(
                if (input.micGranted) {
                    QuickControlItem(
                        QuickControlId.MICROPHONE, "Microphone", "Allowed · voice input ready",
                        QuickStatusTone.GOOD, QuickControlId.MICROPHONE
                    )
                } else {
                    QuickControlItem(
                        QuickControlId.MICROPHONE, "Microphone", "Off · tap to allow",
                        QuickStatusTone.OFF, QuickControlId.MICROPHONE
                    )
                }
            )

            // 2. Screen Control (Accessibility) — full-control builds only
            if (input.screenControlBuild) {
                val a11yOn = input.accessibilityEnabled || input.accessibilityConnected
                add(
                    when {
                        input.accessibilityConnected -> QuickControlItem(
                            QuickControlId.SCREEN_CONTROL, "Screen Control", "Connected · can read & control screen",
                            QuickStatusTone.ACTIVE, QuickControlId.SCREEN_CONTROL
                        )
                        a11yOn -> QuickControlItem(
                            QuickControlId.SCREEN_CONTROL, "Screen Control", "Enabled · reconnecting…",
                            QuickStatusTone.WARN, QuickControlId.SCREEN_CONTROL
                        )
                        else -> QuickControlItem(
                            QuickControlId.SCREEN_CONTROL, "Screen Control", "Off · tap to enable in Accessibility",
                            QuickStatusTone.OFF, QuickControlId.SCREEN_CONTROL
                        )
                    }
                )

                // 3. Floating Overlay
                add(
                    when {
                        input.overlayRunning -> QuickControlItem(
                            QuickControlId.OVERLAY, "Floating Overlay", "Active · companion visible",
                            QuickStatusTone.ACTIVE, QuickControlId.OVERLAY
                        )
                        input.overlayPermission -> QuickControlItem(
                            QuickControlId.OVERLAY, "Floating Overlay", "Allowed · starts with voice",
                            QuickStatusTone.GOOD, QuickControlId.OVERLAY
                        )
                        else -> QuickControlItem(
                            QuickControlId.OVERLAY, "Floating Overlay", "No “Display over apps” permission",
                            QuickStatusTone.OFF, QuickControlId.OVERLAY
                        )
                    }
                )
            }

            // 4. Default Assistant
            add(
                when {
                    input.assistantDefault -> QuickControlItem(
                        QuickControlId.ASSISTANT, "Default Assistant", "DeepX is the system assistant",
                        QuickStatusTone.GOOD, QuickControlId.ASSISTANT
                    )
                    input.assistantSupported -> QuickControlItem(
                        QuickControlId.ASSISTANT, "Default Assistant", "Not set · tap to choose DeepX",
                        QuickStatusTone.WARN, QuickControlId.ASSISTANT
                    )
                    else -> QuickControlItem(
                        QuickControlId.ASSISTANT, "Default Assistant", "Unavailable on this device",
                        QuickStatusTone.OFF, QuickControlId.ASSISTANT
                    )
                }
            )

            // 5. AI Engine
            add(
                if (input.brainLive) {
                    QuickControlItem(
                        QuickControlId.AI_ENGINE, "AI Engine", "Advanced brain connected",
                        QuickStatusTone.ACTIVE, QuickControlId.AI_ENGINE
                    )
                } else {
                    QuickControlItem(
                        QuickControlId.AI_ENGINE, "AI Engine", "On-device / basic routing ready",
                        QuickStatusTone.INFO, QuickControlId.AI_ENGINE
                    )
                }
            )

            // 6. Internet / connection
            add(
                if (input.networkConnected) {
                    QuickControlItem(
                        QuickControlId.INTERNET, "Internet", "Online",
                        QuickStatusTone.GOOD, null
                    )
                } else {
                    QuickControlItem(
                        QuickControlId.INTERNET, "Internet", "Offline · local features still work",
                        QuickStatusTone.OFF, null
                    )
                }
            )

            // 7. Skydive Engine
            val skydiveFull = input.screenControlBuild &&
                (input.accessibilityEnabled || input.accessibilityConnected)
            add(
                when {
                    skydiveFull && input.serviceRunning -> QuickControlItem(
                        QuickControlId.SKYDIVE_ENGINE, "Skydive Engine", "Full control · planner + tools armed",
                        QuickStatusTone.ACTIVE, QuickControlId.SKYDIVE_ENGINE
                    )
                    skydiveFull -> QuickControlItem(
                        QuickControlId.SKYDIVE_ENGINE, "Skydive Engine", "Screen control ready · voice service idle",
                        QuickStatusTone.GOOD, QuickControlId.SKYDIVE_ENGINE
                    )
                    input.screenControlBuild -> QuickControlItem(
                        QuickControlId.SKYDIVE_ENGINE, "Skydive Engine", "Voice mode · enable Screen Control for taps",
                        QuickStatusTone.WARN, QuickControlId.SKYDIVE_ENGINE
                    )
                    else -> QuickControlItem(
                        QuickControlId.SKYDIVE_ENGINE, "Skydive Engine", "Voice & chat engine ready",
                        QuickStatusTone.GOOD, QuickControlId.SKYDIVE_ENGINE
                    )
                }
            )

            // 8. Notifications (needed for background voice controls)
            add(
                if (input.notificationsGranted) {
                    QuickControlItem(
                        QuickControlId.NOTIFICATIONS, "Notifications", "Allowed · call controls in shade",
                        QuickStatusTone.GOOD, QuickControlId.NOTIFICATIONS
                    )
                } else {
                    QuickControlItem(
                        QuickControlId.NOTIFICATIONS, "Notifications", "Off · background controls hidden",
                        QuickStatusTone.WARN, QuickControlId.NOTIFICATIONS
                    )
                }
            )
        }

        val (headline, voiceTone) = voiceHeadline(input.voiceActive, input.voiceOrbState, input.micGranted)

        val readyCount = items.count { it.tone == QuickStatusTone.GOOD || it.tone == QuickStatusTone.ACTIVE }
        val totalCount = items.size
        val percent = if (totalCount == 0) 0 else (readyCount * 100 / totalCount)

        val coreReady = if (input.screenControlBuild) {
            input.micGranted &&
                (input.accessibilityEnabled || input.accessibilityConnected) &&
                input.overlayPermission
        } else {
            input.micGranted
        }

        return QuickControlState(
            items = items,
            readyCount = readyCount,
            totalCount = totalCount,
            readinessPercent = percent,
            coreReady = coreReady,
            voiceHeadline = headline,
            voiceTone = voiceTone,
            voiceActive = input.voiceActive
        )
    }
}
