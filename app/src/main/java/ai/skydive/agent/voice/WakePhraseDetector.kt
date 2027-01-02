package ai.skydive.agent.voice

/**
 * Local wake-phrase gate for the hands-free voice loop.
 *
 * This is **on-device transcript phrase detection**: it runs on the text returned by the
 * on-device / system speech recognizer (or the app's existing transcription path). It is NOT a
 * low-power DSP hotword model and never records or buffers audio on its own — the existing
 * foreground microphone session owns all audio.
 *
 * The gate is opt-in ([ai.skydive.agent.core.AgentPrefs.isWakePhraseEnabled], default off) so
 * normal push-to-talk behaviour is unchanged. When enabled, a hands-free utterance is only
 * dispatched to the command router when it is addressed to the assistant with a wake name
 * (Jarvis / DeepX, in English, Bangla, Hindi or common transliterations).
 */
object WakePhraseDetector {

    /** Result of evaluating one recognized utterance. */
    sealed interface Gate {
        /** Wake phrase present and a real command follows. [command] is wake-stripped. */
        data class Accept(val command: String) : Gate

        /** The utterance was only the wake name ("Hey Jarvis") — open the mic, no command yet. */
        data object WakeOnly : Gate

        /** No wake phrase — in wake-gated mode the utterance must be ignored. */
        data object Ignore : Gate
    }

    /**
     * Wake names across the languages used by this app's users. Matching is Unicode-aware and
     * also tolerates common spoken transliterations. Keep entries lowercase.
     */
    private val NAMES: List<String> = listOf(
        // English / Latin
        "mousumi", "mousumee", "mousmi", "mausumi",
        "jarvis", "jarviss",
        "deepxjarvis", "deepx", "deep x", "deep-x", "deep x jarvis",
        // Hindi (Devanagari)
        "मौसुमी", "मौसमी", "जार्विस", "जर्विस", "डीपएक्स", "दीपएक्स",
        // Bangla (Bengali)
        "মৌসুমি", "মৌসুমী", "মৌসমী", "জার্ভিস", "জারভিস", "ডিপএক্স", "দীপএক্স"
    )

    private val FILLERS: List<String> = listOf(
        "hey", "hi", "hello", "yo", "ok", "okay", "okey", "oi", "oye", "sun", "suno", "amar",
        "हे", "हाय", "नमस्ते", "ओके", "ओए", "सुनो",
        "ওহে", "ওই", "হাই", "হ্যালো", "ওকে", "আচ্ছা", "আমার", "শোনো", "এই"
    )

    // A leading address word (filler) directly before the name is consumed too.
    private val FILLER_ALTERNATION = FILLERS
        .sortedByDescending { it.length }
        .joinToString("|") { Regex.escape(it) }

    private val NAME_ALTERNATION = NAMES
        .map { it.trim(',', ' ') }
        .filter { it.isNotBlank() }
        .distinct()
        .sortedByDescending { it.length }
        .joinToString("|") { Regex.escape(it) }

    // Unicode letter/number boundaries prevent matching inside a larger spoken word, while
    // still working for Devanagari/Bengali where ASCII \b is unreliable.
    private val WAKE_REGEX = Regex(
        pattern = "(?<![\\p{L}\\p{N}])(?:(?:$FILLER_ALTERNATION)[\\s,]+)?(?:$NAME_ALTERNATION)(?![\\p{L}\\p{N}])",
        option = RegexOption.IGNORE_CASE
    )

    /** True if [raw] addresses the assistant with a supported wake name. */
    fun containsWakePhrase(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        return WAKE_REGEX.containsMatchIn(raw)
    }

    /**
     * Removes the first/every wake address (and a directly preceding filler like "hey"/"ok")
     * from [raw], then cleans leftover punctuation/whitespace. Returns an empty string if the
     * whole utterance was just the wake address.
     */
    fun stripWakePhrase(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val removed = WAKE_REGEX.replace(raw, " ")
        return removed
            .replace(Regex("^[\\s,.:;!?'\"\\-–—]+"), "")
            .replace(Regex("[\\s,.:;!?'\"\\-–—]+$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Stateless per-utterance gate. Control phrases (stop/exit/silence) are handled by the engine
     * before this gate, so here we only distinguish addressed commands from ambient speech.
     */
    fun gate(raw: String?): Gate {
        if (!containsWakePhrase(raw)) return Gate.Ignore
        val command = stripWakePhrase(raw)
        return if (command.isBlank()) Gate.WakeOnly else Gate.Accept(command)
    }
}
