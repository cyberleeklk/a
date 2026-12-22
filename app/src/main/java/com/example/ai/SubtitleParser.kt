package com.example.ai

import kotlin.math.max

/**
 * Pure SRT & WebVTT parser, validator, and timestamp-preserving exporter.
 */
object SubtitleParser {

    private val TIME_LINE_REGEX = Regex(
        """(\d{1,2}:\d{2}:\d{2}[.,]\d{3}|\d{2}:\d{2}[.,]\d{3})\s*-->\s*(\d{1,2}:\d{2}:\d{2}[.,]\d{3}|\d{2}:\d{2}[.,]\d{3})""",
    )

    fun parse(raw: String): List<SubtitleCue> {
        val cleaned = raw.replace("\r\n", "\n").replace("\r", "\n").removePrefix("\uFEFF")
        val blocks = cleaned.split(Regex("\n{2,}"))
        val cues = mutableListOf<SubtitleCue>()
        var fallbackIndex = 1

        for (block in blocks) {
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue
            if (lines.first().startsWith("WEBVTT", ignoreCase = true) || lines.first().startsWith("NOTE")) continue

            val timeIdx = lines.indexOfFirst { TIME_LINE_REGEX.containsMatchIn(it) }
            if (timeIdx == -1) continue

            val match = TIME_LINE_REGEX.find(lines[timeIdx]) ?: continue
            val startMs = parseTimestampMs(match.groupValues[1])
            val endMs = parseTimestampMs(match.groupValues[2])
            val parsedIdx = if (timeIdx > 0) lines[timeIdx - 1].trim().toIntOrNull() else null
            val text = lines.drop(timeIdx + 1).joinToString("\n").trim()

            cues += SubtitleCue(
                index = parsedIdx ?: fallbackIndex,
                startMs = startMs,
                endMs = endMs,
                text = text,
            )
            fallbackIndex++
        }
        return cues
    }

    fun detectIssues(cues: List<SubtitleCue>): List<SubtitleIssue> {
        val issues = mutableListOf<SubtitleIssue>()
        var prevEnd = -1L
        for (cue in cues) {
            if (cue.text.isBlank()) {
                issues += SubtitleIssue(cue.index, "EMPTY", "Cue #${cue.index} has no text.")
            }
            if (cue.endMs <= cue.startMs) {
                issues += SubtitleIssue(cue.index, "INVALID_TIME", "Cue #${cue.index} ends before it starts.")
            } else {
                val durationSec = max(0.05, (cue.endMs - cue.startMs) / 1000.0)
                val activeText = cue.translatedText.ifBlank { cue.text }
                val cps = activeText.replace("\n", " ").length / durationSec
                if (cps > 25.0) {
                    issues += SubtitleIssue(cue.index, "TOO_FAST", "Cue #${cue.index} is fast to read (${cps.toInt()} chars/s).")
                }
            }
            if (prevEnd > cue.startMs) {
                issues += SubtitleIssue(cue.index, "OVERLAP", "Cue #${cue.index} overlaps the previous cue.")
            }
            prevEnd = max(prevEnd, cue.endMs)
        }
        return issues
    }

    fun applyTranslations(cues: List<SubtitleCue>, translatedByIndex: Map<Int, String>): List<SubtitleCue> =
        cues.map { cue ->
            val t = translatedByIndex[cue.index]
            if (t != null) cue.copy(translatedText = t.trim()) else cue
        }

    fun exportSrt(cues: List<SubtitleCue>, useTranslated: Boolean = true): String = buildString {
        cues.forEachIndexed { i, cue ->
            val text = if (useTranslated) cue.translatedText.ifBlank { cue.text } else cue.text
            append(cue.index.takeIf { it > 0 } ?: (i + 1))
            append('\n')
            append(formatTimestamp(cue.startMs, comma = true))
            append(" --> ")
            append(formatTimestamp(cue.endMs, comma = true))
            append('\n')
            append(text)
            append("\n\n")
        }
    }.trimEnd() + "\n"

    fun exportVtt(cues: List<SubtitleCue>, useTranslated: Boolean = true): String = buildString {
        append("WEBVTT\n\n")
        cues.forEach { cue ->
            val text = if (useTranslated) cue.translatedText.ifBlank { cue.text } else cue.text
            append(formatTimestamp(cue.startMs, comma = false))
            append(" --> ")
            append(formatTimestamp(cue.endMs, comma = false))
            append('\n')
            append(text)
            append("\n\n")
        }
    }.trimEnd() + "\n"

    fun parseTimestampMs(raw: String): Long {
        val norm = raw.trim().replace(',', '.')
        val parts = norm.split(':')
        return when (parts.size) {
            3 -> {
                val h = parts[0].toLongOrNull() ?: 0L
                val m = parts[1].toLongOrNull() ?: 0L
                val sm = parts[2].split('.')
                val s = sm[0].toLongOrNull() ?: 0L
                val ms = sm.getOrNull(1)?.padEnd(3, '0')?.take(3)?.toLongOrNull() ?: 0L
                ((h * 3600 + m * 60 + s) * 1000L) + ms
            }
            2 -> {
                val m = parts[0].toLongOrNull() ?: 0L
                val sm = parts[1].split('.')
                val s = sm[0].toLongOrNull() ?: 0L
                val ms = sm.getOrNull(1)?.padEnd(3, '0')?.take(3)?.toLongOrNull() ?: 0L
                ((m * 60 + s) * 1000L) + ms
            }
            else -> 0L
        }
    }

    fun formatTimestamp(ms: Long, comma: Boolean): String {
        val safe = max(0L, ms)
        val hours = safe / 3_600_000L
        val mins = (safe % 3_600_000L) / 60_000L
        val secs = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        val sep = if (comma) ',' else '.'
        return "%02d:%02d:%02d%c%03d".format(hours, mins, secs, sep, millis)
    }
}
