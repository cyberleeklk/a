package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AnimeTitle
import com.example.data.model.ExploreFilters
import com.example.data.repository.AnimeRepository
import com.example.ui.components.DeathAnimeLogoMark
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSearchBar
import com.example.ui.components.GlassTone
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.liquid.LiquidButton
import com.example.ui.liquid.LiquidButtonVariant
import com.example.ui.liquid.LiquidFilterCapsule
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.liquid.LiquidMotionTokens
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NotoSansSinhalaFamily
import com.example.ui.theme.TextOnAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.delay

private val ONBOARDING_GENRES = listOf(
    "Action", "Adventure", "Comedy", "Drama", "Fantasy", "Mystery",
    "Romance", "Sci-Fi", "Slice of Life", "Sports", "Supernatural", "Thriller",
)

private val ONBOARDING_LANGUAGES = listOf(
    "Sinhala", "English", "Japanese", "Tamil", "Hindi",
)

private val ONBOARDING_SUB_CODES = listOf(
    "si" to "Sinhala",
    "en" to "English",
    "ja" to "Japanese",
    "ta" to "Tamil",
    "hi" to "Hindi",
)

/**
 * Clean pre-registration onboarding flow:
 * 0: Welcome (logo + brand only — zero marketing text or feature lists)
 * 1: Pick favorite anime (real metadata catalog, search, genre filter, multi-select)
 * 2: Pick favorite genres
 * 3: Preferred languages
 * 4: Subtitle preferences
 */
@Composable
fun OnboardingFlowScreen(
    animeRepository: AnimeRepository,
    onFinishToRegister: (
        favoriteAnimeIds: Set<Int>,
        favoriteGenres: Set<String>,
        preferredLanguages: Set<String>,
        subtitleLangCode: String,
        subtitlesEnabled: Boolean,
        useSinhalaFont: Boolean,
    ) -> Unit,
    onSkipToLogin: () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    var step by rememberSaveable { mutableIntStateOf(0) }

    var selectedAnimeIds by remember { mutableStateOf(emptySet<Int>()) }
    var selectedGenres by remember { mutableStateOf(emptySet<String>()) }
    var selectedLanguages by remember { mutableStateOf(setOf("Japanese", "English")) }
    var subtitleLangCode by rememberSaveable { mutableStateOf("en") }
    var subtitlesEnabled by rememberSaveable { mutableStateOf(true) }
    var useSinhalaFont by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = step > 0) { step -= 1 }

    LiquidGlassBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(80)) togetherWith fadeOut(tween(60))
                    } else {
                        val forward = targetState > initialState
                        (slideInHorizontally(
                            animationSpec = tween(LiquidMotionTokens.NORMAL_MS, easing = LiquidMotionTokens.AppleFluidEase),
                        ) { width -> if (forward) width / 4 else -width / 4 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(180, easing = LiquidMotionTokens.AppleExitEase),
                            ) { width -> if (forward) -width / 5 else width / 5 } + fadeOut(tween(150)))
                    }
                },
                label = "onboardingStep",
            ) { currentStep ->
                when (currentStep) {
                    0 -> WelcomeStep(
                        onGetStarted = { step = 1 },
                        onSignIn = onSkipToLogin,
                    )

                    1 -> AnimeSelectionStep(
                        animeRepository = animeRepository,
                        selectedIds = selectedAnimeIds,
                        onToggleId = { id ->
                            selectedAnimeIds = if (id in selectedAnimeIds) selectedAnimeIds - id else selectedAnimeIds + id
                        },
                        onClear = { selectedAnimeIds = emptySet() },
                        onBack = { step = 0 },
                        onSkip = { step = 2 },
                        onContinue = { step = 2 },
                    )

                    2 -> GenreSelectionStep(
                        selectedGenres = selectedGenres,
                        onToggleGenre = { g ->
                            selectedGenres = if (g in selectedGenres) selectedGenres - g else selectedGenres + g
                        },
                        onBack = { step = 1 },
                        onSkip = { step = 3 },
                        onContinue = { step = 3 },
                    )

                    3 -> LanguageSelectionStep(
                        selectedLanguages = selectedLanguages,
                        onToggleLanguage = { lang ->
                            selectedLanguages = if (lang in selectedLanguages) selectedLanguages - lang else selectedLanguages + lang
                            if (lang == "Sinhala" && lang in selectedLanguages) {
                                useSinhalaFont = true
                                subtitleLangCode = "si"
                            }
                        },
                        onBack = { step = 2 },
                        onSkip = { step = 4 },
                        onContinue = { step = 4 },
                    )

                    4 -> SubtitleSelectionStep(
                        subtitleLangCode = subtitleLangCode,
                        subtitlesEnabled = subtitlesEnabled,
                        useSinhalaFont = useSinhalaFont,
                        onSelectLangCode = {
                            subtitleLangCode = it
                            if (it == "si") useSinhalaFont = true
                        },
                        onToggleSubtitles = { subtitlesEnabled = it },
                        onToggleSinhalaFont = { useSinhalaFont = it },
                        onBack = { step = 3 },
                        onContinue = {
                            onFinishToRegister(
                                selectedAnimeIds,
                                selectedGenres,
                                selectedLanguages,
                                subtitleLangCode,
                                subtitlesEnabled,
                                useSinhalaFont,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    onGetStarted: () -> Unit,
    onSignIn: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 32.dp)
            .testTag("welcome_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DeathAnimeLogoMark(size = 86.dp)
            Spacer(modifier = Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.brand_death),
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.brand_anime),
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Medium),
                    color = EmberOrange,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.brand_org),
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary,
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LiquidButton(
                text = stringResource(R.string.action_get_started),
                onClick = onGetStarted,
                modifier = Modifier.fillMaxWidth(),
                testTag = "welcome_get_started_button",
            )
            TextButton(
                onClick = onSignIn,
                modifier = Modifier.testTag("welcome_sign_in_button"),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_have_account),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun AnimeSelectionStep(
    animeRepository: AnimeRepository,
    selectedIds: Set<Int>,
    onToggleId: (Int) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onContinue: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var genreFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var items by remember { mutableStateOf<List<AnimeTitle>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(query, genreFilter) {
        if (query.isNotBlank()) delay(300L)
        isLoading = true
        errorMsg = null
        val result = if (query.isBlank() && genreFilter == null) {
            animeRepository.loadHomeFeeds().map { (it.popular + it.trending).distinctBy { a -> a.id } }
        } else {
            animeRepository.searchAnime(query, ExploreFilters(genre = genreFilter, sort = "POPULARITY_DESC"))
        }
        result
            .onSuccess { list -> items = list }
            .onFailure { errorMsg = "Couldn't load anime right now." }
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_anime_step"),
    ) {
        OnboardingHeader(
            stepNumber = 1,
            totalSteps = 4,
            title = stringResource(R.string.onboarding_anime_title),
            subtitle = stringResource(R.string.onboarding_anime_subtitle),
            onBack = onBack,
            onSkip = onSkip,
        )

        GlassSearchBar(
            query = query,
            onQueryChange = { query = it },
            placeholder = stringResource(R.string.onboarding_anime_search_hint),
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                LiquidFilterCapsule(
                    label = "All",
                    selected = genreFilter == null,
                    onClick = { genreFilter = null },
                )
            }
            items(ONBOARDING_GENRES) { genre ->
                LiquidFilterCapsule(
                    label = genre,
                    selected = genreFilter == genre,
                    onClick = { genreFilter = if (genreFilter == genre) null else genre },
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = EmberOrange)
                    }
                }
                errorMsg != null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(errorMsg.orEmpty(), color = TextSecondary, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(12.dp))
                        LiquidButton(
                            text = stringResource(R.string.action_skip),
                            variant = LiquidButtonVariant.SECONDARY,
                            onClick = onSkip,
                        )
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 104.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(items, key = { it.id }) { anime ->
                            val selected = anime.id in selectedIds
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onToggleId(anime.id) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.70f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(CharcoalCard)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) EmberOrange else GlassBorderSubtle,
                                            shape = RoundedCornerShape(14.dp),
                                        ),
                                ) {
                                    AsyncImage(
                                        model = anime.coverUrl.ifBlank { anime.bannerUrl },
                                        contentDescription = anime.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(EmberOrange.copy(alpha = 0.22f)),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(EmberOrange),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = TextOnAccent,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = anime.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) EmberOrangeBright else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6050507))))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (selectedIds.isNotEmpty()) {
                LiquidButton(
                    text = "${stringResource(R.string.action_clear)} (${selectedIds.size})",
                    variant = LiquidButtonVariant.GHOST,
                    onClick = onClear,
                )
            }
            LiquidButton(
                text = if (selectedIds.isEmpty()) stringResource(R.string.action_continue)
                else "${stringResource(R.string.action_continue)} (${selectedIds.size})",
                onClick = onContinue,
                modifier = Modifier.weight(1f),
                testTag = "onboarding_anime_continue",
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenreSelectionStep(
    selectedGenres: Set<String>,
    onToggleGenre: (String) -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onContinue: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().testTag("onboarding_genre_step")) {
        OnboardingHeader(
            stepNumber = 2,
            totalSteps = 4,
            title = stringResource(R.string.onboarding_genres_title),
            subtitle = stringResource(R.string.onboarding_genres_subtitle),
            onBack = onBack,
            onSkip = onSkip,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ONBOARDING_GENRES.forEach { genre ->
                    LiquidFilterCapsule(
                        label = genre,
                        selected = genre in selectedGenres,
                        onClick = { onToggleGenre(genre) },
                    )
                }
            }
        }

        Box(modifier = Modifier.padding(16.dp)) {
            LiquidButton(
                text = stringResource(R.string.action_continue),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
                testTag = "onboarding_genre_continue",
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanguageSelectionStep(
    selectedLanguages: Set<String>,
    onToggleLanguage: (String) -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onContinue: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().testTag("onboarding_language_step")) {
        OnboardingHeader(
            stepNumber = 3,
            totalSteps = 4,
            title = stringResource(R.string.onboarding_languages_title),
            subtitle = stringResource(R.string.onboarding_languages_note),
            onBack = onBack,
            onSkip = onSkip,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ONBOARDING_LANGUAGES.forEach { lang ->
                    LiquidFilterCapsule(
                        label = lang,
                        selected = lang in selectedLanguages,
                        onClick = { onToggleLanguage(lang) },
                    )
                }
            }
        }

        Box(modifier = Modifier.padding(16.dp)) {
            LiquidButton(
                text = stringResource(R.string.action_continue),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
                testTag = "onboarding_language_continue",
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtitleSelectionStep(
    subtitleLangCode: String,
    subtitlesEnabled: Boolean,
    useSinhalaFont: Boolean,
    onSelectLangCode: (String) -> Unit,
    onToggleSubtitles: (Boolean) -> Unit,
    onToggleSinhalaFont: (Boolean) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().testTag("onboarding_subtitle_step")) {
        OnboardingHeader(
            stepNumber = 4,
            totalSteps = 4,
            title = stringResource(R.string.onboarding_subtitles_title),
            subtitle = stringResource(R.string.onboarding_subtitles_subtitle),
            onBack = onBack,
            onSkip = onContinue,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            GlassCard(tone = GlassTone.DARK) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_subtitles_toggle),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Switch(
                        checked = subtitlesEnabled,
                        onCheckedChange = onToggleSubtitles,
                        colors = SwitchDefaults.colors(checkedTrackColor = EmberOrange),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_subtitles_sinhala_font),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Switch(
                        checked = useSinhalaFont,
                        onCheckedChange = onToggleSinhalaFont,
                        colors = SwitchDefaults.colors(checkedTrackColor = EmberOrange),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ONBOARDING_SUB_CODES.forEach { (code, label) ->
                    LiquidFilterCapsule(
                        label = label,
                        selected = subtitleLangCode == code,
                        onClick = { onSelectLangCode(code) },
                    )
                }
            }

            if (subtitlesEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xD90A0A0E))
                        .border(1.dp, GlassBorderSubtle, RoundedCornerShape(18.dp))
                        .padding(18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (subtitleLangCode == "si" || useSinhalaFont) {
                            Text(
                                text = stringResource(R.string.onboarding_preview_si),
                                fontFamily = NotoSansSinhalaFamily,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Text(
                            text = stringResource(R.string.onboarding_preview_en),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (subtitleLangCode == "si" || useSinhalaFont) Color(0xFFFFD27D) else Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.padding(16.dp)) {
            LiquidButton(
                text = stringResource(R.string.auth_tab_create_account),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
                testTag = "onboarding_finish_to_register",
            )
        }
    }
}

@Composable
private fun OnboardingHeader(
    stepNumber: Int,
    totalSteps: Int,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onSkip: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            LiquidIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
                containerFill = listOf(Color(0x22FFFFFF), Color(0x10FFFFFF)),
                borderColor = GlassBorderSubtle,
                iconSize = 20.dp,
            )
            Text(
                text = "$stepNumber / $totalSteps",
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary,
            )
            TextButton(onClick = onSkip) {
                Text(
                    text = stringResource(R.string.action_skip),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
    }
}
