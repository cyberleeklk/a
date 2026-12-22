package com.example

import com.example.ai.AIModelRouter
import com.example.ai.AIProvider
import com.example.ai.AiStreamEvent
import com.example.ai.AnimeRecommendationRepository
import com.example.ai.SubtitleCue
import com.example.ai.SubtitleParser
import com.example.data.model.AnimeTitle
import com.example.data.model.OnboardingQuestionnaireState
import com.example.data.model.PostReactionType
import com.google.firebase.ai.type.Schema
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V16V17CoreTest {

    private val unusedProvider = object : AIProvider {
        override fun streamText(
            systemPrompt: String,
            history: List<Pair<String, String>>,
            userMessage: String,
        ): Flow<AiStreamEvent> = emptyFlow()

        override suspend fun generateStructuredJson(
            systemPrompt: String,
            prompt: String,
            schema: Schema,
            maxTokens: Int,
        ): Pair<String, String> = "{}" to "test-double"
    }

    @Test
    fun subtitleParser_srtRoundtrip_preservesTimestamps() {
        val raw = """
            1
            00:00:01,250 --> 00:00:03,750
            Hello world

            2
            00:00:04,000 --> 00:00:06,500
            Welcome back
        """.trimIndent()

        val parsed = SubtitleParser.parse(raw)
        assertEquals(2, parsed.size)
        assertEquals(1250L, parsed[0].startMs)
        assertEquals(3750L, parsed[0].endMs)
        assertEquals("Hello world", parsed[0].text)

        val translated = SubtitleParser.applyTranslations(
            parsed,
            mapOf(1 to "ආයුබෝවන්", 2 to "නැවත සාදරයෙන් පිළිගනිමු"),
        )
        assertEquals(1250L, translated[0].startMs)
        assertEquals(3750L, translated[0].endMs)
        assertEquals(4000L, translated[1].startMs)
        assertEquals(6500L, translated[1].endMs)

        val exported = SubtitleParser.exportSrt(translated, useTranslated = true)
        assertTrue(exported.contains("00:00:01,250 --> 00:00:03,750"))
        assertTrue(exported.contains("ආයුබෝවන්"))
        assertTrue(exported.contains("00:00:04,000 --> 00:00:06,500"))
    }

    @Test
    fun subtitleParser_vttRoundtrip_preservesHeaderAndTimes() {
        val raw = """
            WEBVTT

            00:01:02.100 --> 00:01:05.200
            First line
        """.trimIndent()

        val parsed = SubtitleParser.parse(raw)
        assertEquals(1, parsed.size)
        assertEquals(62_100L, parsed[0].startMs)
        assertEquals(65_200L, parsed[0].endMs)

        val exported = SubtitleParser.exportVtt(parsed, useTranslated = false)
        assertTrue(exported.startsWith("WEBVTT\n\n"))
        assertTrue(exported.contains("00:01:02.100 --> 00:01:05.200"))
    }

    @Test
    fun subtitleParser_detectIssues_flagsAllConditions() {
        val cues = listOf(
            SubtitleCue(index = 1, startMs = 2000L, endMs = 1500L, text = "Reversed"),
            SubtitleCue(index = 2, startMs = 1000L, endMs = 1500L, text = "This is a very long subtitle line read far too quickly"),
            SubtitleCue(index = 3, startMs = 3000L, endMs = 4000L, text = ""),
        )
        val issues = SubtitleParser.detectIssues(cues)
        val codes = issues.map { it.kind }.toSet()
        assertTrue("Expected INVALID_TIME", "INVALID_TIME" in codes)
        assertTrue("Expected OVERLAP", "OVERLAP" in codes)
        assertTrue("Expected TOO_FAST", "TOO_FAST" in codes)
        assertTrue("Expected EMPTY", "EMPTY" in codes)
    }

    @Test
    fun recommendationScoring_excludesWatchlistDislikedHidden_andRanksGenreMatch() {
        val repo = AnimeRecommendationRepository(AIModelRouter(unusedProvider))
        val candidates = listOf(
            AnimeTitle(id = 1, title = "In Watchlist", genres = listOf("Fantasy"), score = 95),
            AnimeTitle(id = 2, title = "Disliked", genres = listOf("Fantasy"), score = 95),
            AnimeTitle(id = 3, title = "Hidden", genres = listOf("Fantasy"), score = 95),
            AnimeTitle(id = 4, title = "Genre Match", genres = listOf("Fantasy", "Adventure"), score = 80),
            AnimeTitle(id = 5, title = "Short Drama", genres = listOf("Drama"), episodes = 12, score = 70),
        )
        val ranked = repo.scoreCandidates(
            candidates = candidates,
            preferredGenres = setOf("Fantasy", "Adventure"),
            watchlistIds = setOf(1),
            dislikedIds = setOf(2),
            hiddenIds = setOf(3),
        )
        assertEquals(2, ranked.size)
        assertEquals(4, ranked[0].first.id)
        assertTrue(ranked[0].second.contains("Fantasy"))
        assertEquals(5, ranked[1].first.id)
        assertTrue(ranked[1].second.contains("12 episodes"))
    }

    @Test
    fun postReactionType_lookupAndOnboardingDefaults() {
        assertEquals(PostReactionType.LOVE, PostReactionType.fromKey("love"))
        assertEquals(PostReactionType.SUPPORT, PostReactionType.fromKey("SUPPORT"))
        assertNotNull(PostReactionType.fromKey("HAHA"))
        assertNull(PostReactionType.fromKey("UNKNOWN_TYPE"))

        val defaults = OnboardingQuestionnaireState()
        assertTrue(defaults.hideSpoilersByDefault)
        assertEquals(setOf("Japanese", "English"), defaults.watchingLanguages)
    }
}
