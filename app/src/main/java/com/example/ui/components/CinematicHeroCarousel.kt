package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.data.model.AnimeTitle
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/**
 * High-priority Cinematic Sliding Hero Carousel:
 * - Infinite looping when multiple slides exist
 * - Automatic advance paused while dragging or when screen is backgrounded
 * - Subtle parallax artwork offset and scale transition
 * - Liquid Glass overlay controls: Play (ONLY when authorizedStreamUrl exists), Details, Watchlist
 * - Animated pill pagination indicators + prev/next controls
 */
@Composable
fun CinematicHeroCarousel(
    slides: List<AnimeTitle>,
    watchlistIds: Set<Int>,
    onWatchNow: (AnimeTitle) -> Unit,
    onViewDetails: (AnimeTitle) -> Unit,
    onToggleWatchlist: (AnimeTitle, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (slides.isEmpty()) {
        SkeletonBox(
            modifier = modifier
                .fillMaxWidth()
                .height(440.dp)
                .padding(horizontal = 16.dp),
            cornerRadius = 28.dp,
        )
        return
    }

    val reducedMotion = LocalReducedMotion.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val realCount = slides.size
    val virtualCount = if (realCount > 1) realCount * 400 else 1
    val initialPage = if (realCount > 1) virtualCount / 2 - ((virtualCount / 2) % realCount) else 0

    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { virtualCount })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()

    // Auto-slide every 6.5s when visible, idle, and reduced motion is off
    LaunchedEffect(realCount, isDragged, reducedMotion) {
        if (realCount <= 1 || isDragged || reducedMotion) return@LaunchedEffect
        while (true) {
            delay(6500L)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && !pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage(
                    page = pagerState.currentPage + 1,
                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                )
            }
        }
    }

    val activeRealIndex = pagerState.currentPage % realCount

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 420.dp, max = 520.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .height(490.dp)
                .testTag("hero_carousel_pager"),
        ) { page ->
            val anime = slides[page % realCount]
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
            val saved = anime.id in watchlistIds

            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = anime.bannerUrl.ifBlank { anime.coverUrl },
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (!reducedMotion) {
                                // Subtle horizontal parallax on backdrop
                                translationX = pageOffset * 90f
                                val scale = lerp(1.0f, 1.06f, 1f - pageOffset.absoluteValue.coerceIn(0f, 1f))
                                scaleX = scale
                                scaleY = scale
                            }
                        },
                )

                // Deep cinematic scrims preserving artwork while ensuring crisp readability
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xA6050507),
                                    Color(0x1A050507),
                                    Color(0x99050507),
                                    ObsidianVoid,
                                ),
                            ),
                        ),
                )

                // Bottom Liquid Glass Hero Info & Control Panel
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 26.dp),
                ) {
                    // Metadata eyebrow badges
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GlassSurface(
                            shape = RoundedCornerShape(10.dp),
                            tone = GlassTone.ACCENT,
                        ) {
                            Text(
                                text = (anime.featuredLabel ?: "FEATURED").uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        if (anime.score > 0) {
                            GlassSurface(
                                shape = RoundedCornerShape(10.dp),
                                tone = GlassTone.FROSTED,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = EmberOrange,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = anime.formattedScore,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                    )
                                }
                            }
                        }
                        if (anime.seasonYear > 0) {
                            Text(
                                text = "${anime.seasonYear}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = anime.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (anime.nativeTitle.isNotBlank()) {
                        Text(
                            text = anime.nativeTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (anime.genres.isNotEmpty()) {
                        Text(
                            text = anime.genres.take(3).joinToString("  •  "),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberOrange,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (anime.synopsis.isNotBlank()) {
                        Text(
                            text = anime.synopsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Liquid Glass Action Deck
                    GlassFloatingPanel(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (anime.hasAuthorizedStream) {
                                GlassButton(
                                    text = "Watch Now",
                                    leadingIcon = Icons.Rounded.PlayArrow,
                                    onClick = { onWatchNow(anime) },
                                    modifier = Modifier.weight(1.2f),
                                    testTag = "hero_watch_now_button",
                                )
                            } else {
                                GlassButton(
                                    text = "View Details",
                                    leadingIcon = Icons.Rounded.Info,
                                    onClick = { onViewDetails(anime) },
                                    modifier = Modifier.weight(1.2f),
                                    testTag = "hero_details_button",
                                )
                            }
                            if (anime.hasAuthorizedStream) {
                                GlassButton(
                                    text = "Details",
                                    onClick = { onViewDetails(anime) },
                                    style = GlassButtonStyle.SECONDARY,
                                    modifier = Modifier.weight(0.9f),
                                )
                            }
                            LiquidIconButton(
                                icon = if (saved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                contentDescription = if (saved) "Remove from Watchlist" else "Add to Watchlist",
                                onClick = { onToggleWatchlist(anime, saved) },
                                tint = if (saved) EmberOrange else TextPrimary,
                                accentGlow = EmberOrange,
                                containerFill = if (saved) {
                                    listOf(EmberOrange.copy(alpha = 0.28f), EmberOrange.copy(alpha = 0.14f))
                                } else {
                                    listOf(Color(0x36FFFFFF), Color(0x18FFFFFF))
                                },
                                borderColor = if (saved) EmberOrange.copy(alpha = 0.7f) else GlassBorderLight,
                                iconSize = 22.dp,
                                testTag = "hero_watchlist_button",
                            )
                        }
                    }
                }
            }
        }

        // Prev / Next glass edge buttons + animated pagination dots
        if (realCount > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                slides.indices.forEach { idx ->
                    val active = idx == activeRealIndex
                    val width by animateDpAsState(targetValue = if (active) 24.dp else 6.dp, label = "dotW")
                    val color by animateColorAsState(
                        targetValue = if (active) EmberOrange else Color.White.copy(alpha = 0.35f),
                        label = "dotColor",
                    )
                    Box(
                        modifier = Modifier
                            .size(width = width, height = 6.dp)
                            .clip(CircleShape)
                            .background(color),
                    )
                }
            }

            // Subtle prev / next controls on upper-right edge
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 96.dp, end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LiquidIconButton(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = "Previous slide",
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
                    },
                    iconSize = 20.dp,
                    testTag = "hero_prev_button",
                )
                LiquidIconButton(
                    icon = Icons.Rounded.ChevronRight,
                    contentDescription = "Next slide",
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    iconSize = 20.dp,
                    testTag = "hero_next_button",
                )
            }
        }
    }
}

@Composable
fun AnimePosterCard(
    anime: AnimeTitle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
) {
    Column(
        modifier = modifier
            .width(136.dp),
    ) {
        GlassCard(
            onClick = onClick,
            shape = RoundedCornerShape(18.dp),
            tone = GlassTone.SUBTLE,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = anime.coverUrl.ifBlank { anime.bannerUrl },
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC050507))),
                        ),
                )
                if (anime.score > 0) {
                    GlassSurface(
                        shape = RoundedCornerShape(8.dp),
                        tone = GlassTone.DARK,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = EmberOrange,
                                modifier = Modifier.size(11.dp),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = anime.formattedScore,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                            )
                        }
                    }
                }
                if (!badge.isNullOrBlank()) {
                    GlassSurface(
                        shape = RoundedCornerShape(8.dp),
                        tone = GlassTone.ACCENT,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = anime.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = listOfNotNull(
                anime.format.takeIf { it.isNotBlank() },
                anime.seasonYear.takeIf { it > 0 }?.toString(),
            ).joinToString(" • ").ifBlank { anime.sourceProvider },
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary,
            maxLines = 1,
        )
    }
}
