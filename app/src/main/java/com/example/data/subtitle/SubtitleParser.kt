package com.example.data.subtitle

/**
 * Pure Kotlin SRT & WebVTT subtitle parser supporting UTF-8 BOM, Sinhala/Tamil/Hindi/Japanese
 * Unicode glyphs, timestamp validation, delay synchronization, and dual-subtitle cue lookup.
 */
data class SubtitleCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

data class SubtitleParseResult(
    val format: String,
    val cues: List<SubtitleCue>,
    val warnings: List<String> = emptyList(),
)

object SubtitleParser {
    private val SRT_TIME_REGEX = Regex(
        """(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})""",
    )
    private val VTT_SHORT_TIME_REGEX = Regex(
        """(\d{2}):(\d{2})\.(\d{1,3})\s*-->\s*(\d{2}):(\d{2})\.(\d{1,3})""",
    )
    private val TAG_STRIP_REGEX = Regex("""<[^>]+>""")

    fun parse(rawContent: String): SubtitleParseResult {
        val cleaned = rawContent
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()

        if (cleaned.isEmpty()) {
            return SubtitleParseResult("UNKNOWN", emptyList(), listOf("Subtitle file is empty."))
        }

        val isVtt = cleaned.startsWith("WEBVTT", ignoreCase = true)
        val format = if (isVtt) "VTT" else "SRT"
        val body = if (isVtt) {
            cleaned.substringAfter("\n", missingDelimiterValue = "").trim()
        } else {
            cleaned
        }

        val blocks = body.split(Regex("""\n{2,}"""))
        val cues = mutableListOf<SubtitleCue>()
        val warnings = mutableListOf<String>()

        blocks.forEachIndexed { idx, block ->
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) return@forEachIndexed
            if (isVtt && (lines.first().startsWith("NOTE") || lines.first().startsWith("STYLE"))) {
                return@forEachIndexed
            }

            val timeLineIdx = lines.indexOfFirst { it.contains("-->") }
            if (timeLineIdx == -1) return@forEachIndexed

            val timeLine = lines[timeLineIdx]
            val parsedTimes = parseTimestampRange(timeLine)
            if (parsedTimes == null) {
                warnings.add("Skipped invalid timestamp on block ${idx + 1}.")
                return@forEachIndexed
            }
            val (startMs, endMs) = parsedTimes
            if (endMs <= startMs) {
                warnings.add("Skipped reversed cue duration on block ${idx + 1}.")
                return@forEachIndexed
            }

            val textLines = lines.drop(timeLineIdx + 1)
                .map { line -> line.replace(TAG_STRIP_REGEX, "").trim() }
                .filter { it.isNotEmpty() }

            if (textLines.isNotEmpty()) {
                cues.add(
                    SubtitleCue(
                        index = cues.size + 1,
                        startMs = startMs,
                        endMs = endMs,
                        text = textLines.joinToString("\n"),
                    ),
                )
            }
        }

        cues.sortBy { it.startMs }
        return SubtitleParseResult(format = format, cues = cues, warnings = warnings)
    }

    /**
     * Finds the active cue for [playbackPositionMs] with optional [delayOffsetMs].
     * Positive delay shows subtitles later; negative delay shows them earlier.
     */
    fun findActiveCue(
        cues: List<SubtitleCue>,
        playbackPositionMs: Long,
        delayOffsetMs: Long = 0L,
    ): SubtitleCue? {
        if (cues.isEmpty()) return null
        val adjusted = playbackPositionMs - delayOffsetMs
        if (adjusted < 0L) return null
        return cues.firstOrNull { adjusted in it.startMs..it.endMs }
    }

    private fun parseTimestampRange(line: String): Pair<Long, Long>? {
        val fullMatch = SRT_TIME_REGEX.find(line)
        if (fullMatch != null) {
            val g = fullMatch.groupValues
            val start = toMs(g[1].toLong(), g[2].toLong(), g[3].toLong(), normalizeMs(g[4]))
            val end = toMs(g[5].toLong(), g[6].toLong(), g[7].toLong(), normalizeMs(g[8]))
            return start to end
        }
        val shortMatch = VTT_SHORT_TIME_REGEX.find(line)
        if (shortMatch != null) {
            val g = shortMatch.groupValues
            val start = toMs(0L, g[1].toLong(), g[2].toLong(), normalizeMs(g[3]))
            val end = toMs(0L, g[4].toLong(), g[5].toLong(), normalizeMs(g[6]))
            return start to end
        }
        return null
    }

    private fun normalizeMs(raw: String): Long = raw.padEnd(3, '0').take(3).toLongOrNull() ?: 0L

    private fun toMs(hours: Long, minutes: Long, seconds: Long, millis: Long): Long =
        (((hours * 60L) + minutes) * 60L + seconds) * 1000L + millis

    fun formatTimestamp(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val millis = safe % 1000L
        val seconds = totalSeconds % 60L
        val minutes = (totalSeconds / 60L) % 60L
        val hours = totalSeconds / 3600L
        return String.format(java.util.Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, seconds, millis)
    }

    /**
     * Built-in preview sample cues used STRICTLY inside the Caption Appearance live preview editor
     * (never presented as licensed episode subtitle files).
     */
    val previewSinhalaSample = "ඔබට සුබ දවසක්! මෙය සිංහල උපසිරැසි පෙරදසුනයි."
    val previewEnglishSample = "Have a great day! This is your live caption preview."
    val previewJapaneseSample = "今日もいい一日を！これは字幕のプレビューです。"
    val previewTamilSample = "இனிய நாள் வாழ்த்துக்கள்! இது வசன முன்னோட்டம்."
    val previewHindiSample = "आपका दिन शुभ हो! यह सबटाइटल पूर्वावलोकन है।"
}
