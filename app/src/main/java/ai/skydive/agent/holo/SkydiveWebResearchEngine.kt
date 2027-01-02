package ai.skydive.agent.holo

import ai.skydive.agent.brain.BriefMetric
import ai.skydive.agent.brain.BriefSource
import ai.skydive.agent.brain.BriefingRequest
import ai.skydive.agent.brain.FastRoute
import ai.skydive.agent.brain.ParallelKnowledgeMatrix
import ai.skydive.agent.brain.RichExplanationHub
import ai.skydive.agent.brain.RichMediaImage
import ai.skydive.agent.brain.SourceIllustration
import ai.skydive.agent.brain.VisualBrief
import ai.skydive.agent.brain.VisualKnowledge
import ai.skydive.agent.core.AgentPrefs
import ai.skydive.agent.overlay.HoloBeat
import ai.skydive.agent.overlay.HoloDossier
import ai.skydive.agent.overlay.HoloStat
import ai.skydive.agent.overlay.HoloTone
import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.util.Locale
import java.util.UUID

data class SkydivePhotoItem(
    val url: String,
    val caption: String,
    val bitmap: Bitmap? = null
)

data class SkydiveWebResearchResult(
    val id: String = UUID.randomUUID().toString(),
    val query: String,
    val topic: String,
    val codeTag: String = "SKYDIVE // WEB RESEARCH",
    val subtitle: String = "",
    val headlineSummary: String = "",
    val bullets: List<String> = emptyList(),
    val heroMetric: String = "",
    val heroUnit: String = "",
    val metrics: List<BriefMetric> = emptyList(),
    val photos: List<SkydivePhotoItem> = emptyList(),
    val sources: List<BriefSource> = emptyList(),
    val providerLabel: String = "",
    val isBengali: Boolean = false,
    val errorMessage: String? = null
) {
    val isSuccess: Boolean
        get() = errorMessage == null && (headlineSummary.isNotBlank() || bullets.isNotEmpty())

    fun spokenSummary(): String = buildString {
        if (headlineSummary.isNotBlank()) append(headlineSummary)
        if (bullets.isNotEmpty() && length < 220) {
            if (isNotBlank()) append(" ")
            append(bullets.first())
        }
    }.trim()

    fun toHoloDossier(): HoloDossier {
        val allLines = buildList<String> {
            if (headlineSummary.isNotBlank()) add(headlineSummary)
            bullets.forEach { if (it.isNotBlank() && !contains(it)) add(it) }
        }
        val statsList = buildList {
            if (heroMetric.isNotBlank()) {
                add(HoloStat(heroUnit.ifBlank { "METRIC" }.uppercase(Locale.US).take(16), heroMetric.take(26), HoloTone.CYAN))
            }
            metrics.take(3).forEach { m ->
                val v = if (m.value % 1.0 == 0.0) m.value.toInt().toString() else String.format(Locale.US, "%.1f", m.value)
                add(HoloStat(m.label.uppercase(Locale.US).take(16), "$v ${m.unit}".trim().take(26), HoloTone.ICE))
            }
        }
        val brief = VisualBrief(
            id = id,
            title = topic,
            shape = "illustration",
            tone = "natural",
            depth = "deep",
            language = if (isBengali) "bn" else "en",
            lines = allLines.take(4),
            subtitle = subtitle,
            image = photos.firstOrNull()?.url.orEmpty(),
            sources = sources,
            provider = providerLabel.ifBlank { "Skydive Web Research" },
            more = allLines.drop(4),
            pending = false,
            progress = 100,
            stage = "Ready",
            heroMetric = heroMetric,
            series = metrics
        )
        return HoloDossier(
            id = id,
            code = codeTag.take(24).ifBlank { "SKYDIVE // WEB" },
            title = topic.take(64),
            subtitle = subtitle,
            summary = headlineSummary,
            stats = statsList,
            photos = photos.map { RichMediaImage(it.url, it.caption) },
            beats = allLines.take(6).map { HoloBeat(it) },
            sourceUrl = sources.firstOrNull()?.url.orEmpty(),
            isScreenAnalysis = false,
            brief = brief
        )
    }
}

/**
 * Unified Website Research + Photo Verification Engine for Skydive Assistant & HUD.
 * Races Grounded Google Search + Multi-Source Knowledge Matrix + Website OG Image / Wikimedia
 * photo extraction on background IO threads without ever blocking UI interaction.
 */
object SkydiveWebResearchEngine {

    private val DEVICE_CONTROL_PREFIX = Regex(
        """(?i)^(?:open|launch|close|call|dial|message|msg|text|whatsapp|scroll|tap|click|turn\s+(?:on|off)|enable|disable|set\s+(?:alarm|timer|volume|brightness)|কল|মেসেজ|খোলো|চালু\s+করো|বন্ধ\s+করো)\b"""
    )

    private val WEB_RESEARCH_INTENT = Regex(
        """(?i)\b(?:research|search\s+(?:the\s+)?web|website|with\s+photos?|with\s+images?|with\s+pictures?|skydive\s+style|skydive)\b|ওয়েবসাইট|রিসার্চ|ছবি\s*সহ|ফটো\s*সহ|স্কাইড\s*ড্রাইভ|স্কাইড্রাইভ"""
    )

    private val BENGALI_NOISE = Regex(
        """(?:ওয়েবসাইট(?:ে)?|ইন্টারনেটে|নেটে|অনলাইনে|রিসার্চ\s*(?:করে|করো|করুন)?|গবেষণা\s*(?:করে|করো)?|তার\s+ছবি\s*সহকারে|ছবি\s*সহকারে|ছবি\s*সহ|ছবিসহ|ফটো\s*সহ|স্কাইড\s*ড্রাইভ(?:\s*এর\s*স্টাইলে)?|স্কাইড্রাইভ(?:\s*স্টাইলে)?|সবকিছু|সব\s+কিছু|আমাকে|দেখাও|দেখান|দাও|বলো|জানাও|সম্পর্কে|সম্বন্ধে|নিয়ে|বিষয়ে)"""
    )

    private val ENGLISH_NOISE = Regex(
        """(?i)\b(?:in\s+skydive\s+style|skydive\s+style|on\s+(?:the\s+)?websites?|from\s+(?:the\s+)?websites?|search\s+the\s+web\s+(?:for|about)?|research\s+(?:on|about)?|with\s+(?:real\s+|verified\s+)?(?:photos?|images?|pictures?)|show\s+me\s+(?:everything\s+)?(?:about)?|tell\s+me\s+about|explain)\b"""
    )

    fun isWebResearchQuery(rawQuery: String): Boolean {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) return false
        if (DEVICE_CONTROL_PREFIX.containsMatchIn(trimmed) && !WEB_RESEARCH_INTENT.containsMatchIn(trimmed)) {
            return false
        }
        return WEB_RESEARCH_INTENT.containsMatchIn(trimmed) ||
            RichExplanationHub.isDeepKnowledgeQuestion(trimmed) ||
            BriefingRequest.parse(trimmed)?.let { it.explicitVisual || it.headlines || it.needsSearch } == true
    }

    fun extractResearchTopic(rawQuery: String, fallbackTopic: String = ""): String {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return ""
        var cleaned = ParallelKnowledgeMatrix.cleanVoiceSubject(trimmed)
        cleaned = cleaned
            .replace(ENGLISH_NOISE, " ")
            .replace(BENGALI_NOISE, " ")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', ',', '.', '?', '!', '।', ':', ';', '-', '–', '"', '\'')
        cleaned = ParallelKnowledgeMatrix.cleanVoiceSubject(cleaned)
            .replace(BENGALI_NOISE, " ")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', ',', '.', '?', '!', '।', ':', ';', '-', '–', '"', '\'')
        return when {
            cleaned.length >= 2 -> cleaned
            fallbackTopic.isNotBlank() -> fallbackTopic.trim()
            else -> ""
        }
    }

    fun sanitizeHttpsUrl(raw: String): String? = SourceIllustration.publicUrl(raw.trim())

    suspend fun loadSafeBitmaps(
        photos: List<RichMediaImage>,
        maxPhotos: Int = 10,
        maxDimPx: Int = 840
    ): List<SkydivePhotoItem> = withContext(Dispatchers.IO) {
        val candidates = photos
            .filter { item ->
                item.url.startsWith("data:image/", ignoreCase = true) || sanitizeHttpsUrl(item.url) != null
            }
            .distinctBy { it.url }
            .take(maxPhotos)
        coroutineScope {
            candidates.map { item ->
                async {
                    val bmp = runCatching { RichExplanationHub.loadBitmap(item.url, maxDimPx) }.getOrNull()
                    SkydivePhotoItem(url = item.url, caption = item.caption, bitmap = bmp)
                }
            }.awaitAll()
        }.filter { it.bitmap != null || it.url.startsWith("https://") }
    }

    suspend fun fromHoloDossier(dossier: HoloDossier): SkydiveWebResearchResult {
        val brief = dossier.brief
        val rawPhotos = buildList {
            addAll(dossier.photos)
            brief?.image?.takeIf { it.isNotBlank() }?.let { img ->
                if (none { it.url == img }) add(RichMediaImage(img, dossier.title))
            }
        }.toMutableList()
        if (rawPhotos.size < 8 && dossier.title.isNotBlank()) {
            val lang = when {
                brief?.sources?.any { it.url.contains("bn.wikipedia.org") } == true ||
                    RichExplanationHub.containsBengali(dossier.title) -> "bn"
                else -> "en"
            }
            val extra = withContext(Dispatchers.IO) {
                runCatching {
                    RichExplanationHub.fetchExtraPhotos(
                        displayTitle = dossier.title,
                        lang = lang,
                        existingUrls = rawPhotos.map { it.url }.toSet()
                    )
                }.getOrDefault(emptyList())
            }
            rawPhotos.addAll(extra)
        }
        val hydratedPhotos = loadSafeBitmaps(rawPhotos)
        val lines = buildList<String> {
            if (dossier.summary.isNotBlank()) add(dossier.summary)
            brief?.lines?.forEach { line -> if (line.isNotBlank() && !contains(line)) add(line) }
            brief?.more?.forEach { line -> if (line.isNotBlank() && !contains(line)) add(line) }
            dossier.beats.forEach { beat -> if (beat.say.isNotBlank() && !contains(beat.say)) add(beat.say) }
        }
        val summary = lines.firstOrNull().orEmpty()
        val bullets = lines.drop(1).take(5)
        val sources = (brief?.sources.orEmpty() + listOfNotNull(
            dossier.sourceUrl.takeIf { it.isNotBlank() }?.let { url ->
                val host = runCatching { URI(url).host.orEmpty() }.getOrDefault(url)
                BriefSource(host.ifBlank { "Source" }, url)
            }
        )).distinctBy { it.url }.filter { sanitizeHttpsUrl(it.url) != null }

        return SkydiveWebResearchResult(
            id = dossier.id,
            query = dossier.title,
            topic = dossier.title,
            codeTag = dossier.code.ifBlank { "SKYDIVE // WEB" },
            subtitle = dossier.subtitle.ifBlank { brief?.subtitle.orEmpty() },
            headlineSummary = summary,
            bullets = bullets,
            heroMetric = brief?.heroMetric.orEmpty(),
            heroUnit = brief?.subtitle.orEmpty(),
            metrics = brief?.series.orEmpty(),
            photos = hydratedPhotos,
            sources = sources,
            providerLabel = brief?.provider.orEmpty().ifBlank { "Skydive Matrix" },
            isBengali = RichExplanationHub.containsBengali(dossier.title + summary),
            errorMessage = if (brief?.failed == true && summary.isBlank()) {
                brief.stage.ifBlank { "Could not reach online sources." }
            } else null
        )
    }

    suspend fun researchForSkydive(
        context: Context,
        rawQuery: String,
        onProgress: (String) -> Unit = {}
    ): SkydiveWebResearchResult = withContext(Dispatchers.IO) {
        val isBn = RichExplanationHub.containsBengali(rawQuery)
        val topic = extractResearchTopic(rawQuery, fallbackTopic = RichExplanationHub.lastTopicTitle)
        if (topic.isBlank()) {
            return@withContext SkydiveWebResearchResult(
                query = rawQuery,
                topic = if (isBn) "ওয়েব রিসার্চ" else "Web Research",
                isBengali = isBn,
                errorMessage = if (isBn) {
                    "কোন বিষয় নিয়ে রিসার্চ করতে চান তা লিখুন বা বলুন (যেমন: সুন্দরবন, জেমস ওয়েব টেলিস্কোপ, AI)।"
                } else {
                    "Please enter or say a topic to research with photos."
                }
            )
        }
        if (!FastRoute.online(context)) {
            return@withContext SkydiveWebResearchResult(
                query = rawQuery,
                topic = topic,
                isBengali = isBn,
                errorMessage = if (isBn) {
                    "ইন্টারনেট সংযোগ নেই। ওয়েবসাইট রিসার্চ ও ছবি দেখার জন্য Wi-Fi বা মোবাইল ডেটা চালু করুন।"
                } else {
                    "You are offline. Connect to the internet for live website research and photos."
                }
            )
        }

        withContext(Dispatchers.Main.immediate) {
            onProgress(
                if (isBn) "ওয়েবসাইট ও ছবি খোঁজা হচ্ছে…"
                else "Researching websites & verified photos…"
            )
        }

        val apiKey = AgentPrefs.getEffectiveGeminiApiKey(context).trim()
        val briefReq = BriefingRequest.parse(rawQuery, topicHint = topic) ?: BriefingRequest(
            subject = topic,
            question = rawQuery,
            depth = "deep",
            tone = "natural",
            shape = "discover",
            language = if (isBn) "bn" else "en",
            current = true,
            needsSearch = true
        )
        val baseBrief = VisualBrief(
            id = UUID.randomUUID().toString(),
            title = topic,
            shape = "illustration",
            tone = briefReq.tone,
            depth = briefReq.depth,
            language = briefReq.language,
            pending = true
        )

        var groundedJson: JsonObject? = null
        var matrixBrief: VisualBrief? = null

        coroutineScope {
            val geminiDeferred = if (apiKey.isNotBlank()) {
                async {
                    runCatching {
                        withTimeoutOrNull(9_500L) {
                            JarvisDeepResearchEngine { apiKey }.conductVisualResearch(
                                topicQuery = if (isBn) "$rawQuery (Topic: $topic)" else rawQuery,
                                preferredChartType = "BAR",
                                subject = topic,
                                includeImage = true
                            ).takeIf { (it["status"] as? JsonPrimitive)?.contentOrNull == "ok" }
                        }
                    }.getOrNull()
                }
            } else null

            val matrixDeferred = async {
                runCatching {
                    ParallelKnowledgeMatrix.configureFromContext(context)
                    ParallelKnowledgeMatrix.queryAllParallel(
                        request = briefReq,
                        base = baseBrief,
                        totalTimeoutMs = 6_200L,
                        tailWindowMs = 1_300L
                    )
                }.getOrNull()
            }

            groundedJson = geminiDeferred?.await()
            matrixBrief = matrixDeferred.await()
        }

        ensureActive()

        fun jStr(obj: JsonObject?, key: String): String =
            (obj?.get(key) as? JsonPrimitive)?.contentOrNull.orEmpty().trim()

        val groundedSources = (groundedJson?.get("sources") as? JsonArray).orEmpty()
            .filterIsInstance<JsonObject>()
            .mapNotNull { row ->
                val url = sanitizeHttpsUrl(jStr(row, "url")) ?: return@mapNotNull null
                val title = jStr(row, "title").ifBlank { URI(url).host.orEmpty() }
                BriefSource(title, url)
            }

        val matrixSources = matrixBrief?.sources.orEmpty()
            .mapNotNull { s ->
                val clean = sanitizeHttpsUrl(s.url) ?: return@mapNotNull null
                BriefSource(s.title.ifBlank { URI(clean).host.orEmpty() }, clean)
            }

        val mergedSources = (groundedSources + matrixSources)
            .distinctBy { it.url }
            .take(10)

        val groundedSummary = jStr(groundedJson, "spokenSummary")
        val groundedBullets = (groundedJson?.get("bullets") as? JsonArray).orEmpty()
            .filterIsInstance<JsonPrimitive>()
            .mapNotNull { it.contentOrNull?.trim()?.takeIf { s -> s.isNotEmpty() } }

        val matrixLines = matrixBrief?.let { it.lines + it.more }.orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val headlineSummary = groundedSummary.ifBlank { matrixLines.firstOrNull().orEmpty() }
        val bullets = (groundedBullets + matrixLines.drop(if (groundedSummary.isBlank()) 1 else 0))
            .distinct()
            .filterNot { it == headlineSummary }
            .take(5)

        if (headlineSummary.isBlank() && bullets.isEmpty()) {
            return@withContext SkydiveWebResearchResult(
                query = rawQuery,
                topic = topic,
                isBengali = isBn,
                errorMessage = if (isBn) {
                    "এই বিষয়ে যাচাইকৃত ওয়েব তথ্য পাওয়া যায়নি। অন্য একটি স্পষ্ট বিষয় লিখে চেষ্টা করুন।"
                } else {
                    "Could not find verified website results for that query. Try a clearer topic."
                }
            )
        }

        withContext(Dispatchers.Main.immediate) {
            onProgress(if (isBn) "ওয়েবসাইটের ছবি যাচাই করা হচ্ছে…" else "Loading verified photos…")
        }

        // Gather up to 10 real verified photos in parallel (Website OG/IMG images + Matrix + Wiki media-list + Commons)
        val rawPhotoCandidates = mutableListOf<RichMediaImage>()
        val groundedImages = (groundedJson?.get("images") as? JsonArray).orEmpty()
            .filterIsInstance<JsonPrimitive>()
            .mapNotNull { it.contentOrNull?.trim()?.takeIf { url -> url.isNotBlank() } }
        if (groundedImages.isNotEmpty()) {
            groundedImages.forEachIndexed { idx, img ->
                rawPhotoCandidates += RichMediaImage(img, if (idx == 0) topic else "$topic · Photo ${idx + 1}")
            }
        } else {
            val groundedImage = jStr(groundedJson, "image")
            if (groundedImage.isNotBlank()) {
                rawPhotoCandidates += RichMediaImage(groundedImage, topic)
            }
        }
        val matrixImage = matrixBrief?.image.orEmpty()
        if (matrixImage.isNotBlank() && rawPhotoCandidates.none { it.url == matrixImage }) {
            rawPhotoCandidates += RichMediaImage(matrixImage, matrixBrief?.title?.ifBlank { topic } ?: topic)
        }

        val wikiTitle = matrixBrief?.title?.takeIf { it.isNotBlank() } ?: topic
        val wikiLang = if (matrixSources.any { it.url.contains("bn.wikipedia.org") }) "bn" else "en"

        val extraAttributionSources = mutableListOf<BriefSource>()
        coroutineScope {
            val ogExtra = if (groundedImages.size < 4 && mergedSources.isNotEmpty()) {
                async {
                    runCatching {
                        SourceIllustration.fetchOgImagesFromUrls(mergedSources.map { it.url }, maxCount = 8)
                    }.getOrDefault(emptyList())
                }
            } else null
            val wikiMedia = async {
                runCatching {
                    RichExplanationHub.fetchExtraPhotos(
                        displayTitle = wikiTitle,
                        lang = wikiLang,
                        existingUrls = rawPhotoCandidates.map { it.url }.toSet()
                    )
                }.getOrDefault(emptyList())
            }
            val commonsExtra = async {
                runCatching { SourceIllustration.commonsMultiple(topic, maxCount = 6) }.getOrDefault(emptyList())
            }

            ogExtra?.await()?.forEachIndexed { idx, imgData ->
                if (rawPhotoCandidates.none { it.url == imgData }) {
                    rawPhotoCandidates += RichMediaImage(imgData, "$topic · Web ${idx + 1}")
                }
            }
            wikiMedia.await().forEach { media ->
                if (rawPhotoCandidates.none { it.url == media.url }) {
                    rawPhotoCandidates += media
                }
            }
            commonsExtra.await().forEachIndexed { idx, (imgData, creditUrl) ->
                if (rawPhotoCandidates.none { it.url == imgData }) {
                    rawPhotoCandidates += RichMediaImage(imgData, "$topic · Commons ${idx + 1}")
                }
                sanitizeHttpsUrl(creditUrl)?.let { cleanCredit ->
                    if (mergedSources.none { it.url == cleanCredit } && extraAttributionSources.none { it.url == cleanCredit }) {
                        extraAttributionSources += BriefSource("Wikimedia Commons · $topic", cleanCredit)
                    }
                }
            }
        }

        val verifiedPhotos = loadSafeBitmaps(rawPhotoCandidates, maxPhotos = 10)
        val finalSources = (mergedSources + extraAttributionSources).distinctBy { it.url }.take(12)
        val parsedMetrics = (groundedJson?.get("series") as? JsonArray).orEmpty()
            .filterIsInstance<JsonObject>()
            .mapNotNull { row ->
                val v = (row["value"] as? JsonPrimitive)?.doubleOrNull?.takeIf(Double::isFinite) ?: return@mapNotNull null
                val l = jStr(row, "label").take(24)
                if (l.isBlank()) null else BriefMetric(l, v, jStr(row, "unit").take(14))
            }.take(4)

        val providerText = buildList {
            if (groundedJson != null) add("Google Search")
            matrixBrief?.provider?.takeIf { it.isNotBlank() }?.let { add(it) }
        }.joinToString(" · ").ifBlank { "Skydive Web Matrix" }

        val result = SkydiveWebResearchResult(
            id = UUID.randomUUID().toString(),
            query = rawQuery,
            topic = jStr(groundedJson, "title").ifBlank { matrixBrief?.title.orEmpty() }.ifBlank { topic },
            codeTag = jStr(groundedJson, "codeTag").ifBlank { "SKYDIVE // WEB RESEARCH" },
            subtitle = jStr(groundedJson, "heroUnit").ifBlank { matrixBrief?.subtitle.orEmpty() },
            headlineSummary = headlineSummary,
            bullets = bullets,
            heroMetric = jStr(groundedJson, "heroMetric"),
            heroUnit = jStr(groundedJson, "heroUnit"),
            metrics = parsedMetrics,
            photos = verifiedPhotos,
            sources = finalSources,
            providerLabel = providerText,
            isBengali = isBn
        )
        result
    }
}
