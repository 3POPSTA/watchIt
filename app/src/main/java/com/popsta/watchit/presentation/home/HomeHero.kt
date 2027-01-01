package com.popsta.watchit.presentation.home

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import com.popsta.watchit.R
import com.popsta.watchit.data.images.TmdbImages
import com.popsta.watchit.data.remote.model.AnimeDto
import com.popsta.watchit.data.repository.TitleArt
import com.popsta.watchit.domain.model.Profile
import com.popsta.watchit.domain.model.WatchProgress
import com.popsta.watchit.presentation.components.ArtworkTheme
import com.popsta.watchit.presentation.components.ExpressiveMotion
import com.popsta.watchit.presentation.components.TitleLogo
import com.popsta.watchit.presentation.components.TitlePreview
import com.popsta.watchit.presentation.components.TitlePreviews
import com.popsta.watchit.presentation.components.buttonShapes
import com.popsta.watchit.presentation.components.floating
import com.popsta.watchit.presentation.components.rememberTilt
import com.popsta.watchit.presentation.components.sharedArtwork
import com.popsta.watchit.presentation.profiles.ProfileSwitchButton
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.delay

internal val AnimeDto.kind: String get() = if (isMovie) "movie" else "tv"
internal val AnimeDto.titleKey: String get() = "$kind:$id"

/** How tall the feature card is: most of a phone's screen, about half of a wide window. */
internal val featureHeight: Dp
    @Composable get() {
        val window = LocalConfiguration.current
        return if (window.screenWidthDp >= 600) (window.screenHeightDp.dp * 0.62f).coerceIn(340.dp, 520.dp)
        else (window.screenHeightDp.dp * 0.74f).coerceIn(480.dp, 680.dp)
    }

/** The card fills the top of the page from edge to edge, so only its foot is rounded. */
internal val FeatureShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

/**
 * The feature cards' pager. It has far more pages than titles, so the cards go round in both
 * directions; a screen reader, which counts pages out loud, gets one page for each title.
 */
@Composable
internal fun rememberHeroPager(titles: Int): PagerState {
    val context = LocalContext.current
    val rounds = remember {
        val reader = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        if (reader?.isTouchExplorationEnabled == true) 1 else HERO_ROUNDS
    }
    val count by rememberUpdatedState(titles)
    return rememberPagerState(initialPage = if (titles > 1) titles * (rounds / 2) else 0) { if (count > 1) count * rounds else count }
}

/**
 * The top of Home: a few titles worth starting, as cards as wide as the screen to swipe through. Each
 * has its picture, reaching up behind the [topBar], with the title's own lettering, what kind of thing
 * it is, and the two ways in. They move on by themselves while [moving] and nobody touches them.
 */
@Composable
internal fun HomeHero(
    items: List<AnimeDto>,
    art: Map<String, TitleArt>,
    pager: PagerState,
    progress: List<WatchProgress>,
    moving: Boolean,
    onOpen: (AnimeDto) -> Unit,
    onPlay: (AnimeDto, WatchProgress?) -> Unit,
    topBar: @Composable () -> Unit
) {
    MoveOn(pager, enabled = moving && pager.pageCount > items.size)
    Column(Modifier.fillMaxWidth()) {
        Box {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth()) { page ->
                val item = items[page % items.size]
                // Words sit on the picture, so the card is dark in a light theme too.
                ArtworkTheme(item.posterPath, dark = true) {
                    FeatureCard(
                        item = item,
                        art = art[item.titleKey],
                        resume = progress.firstOrNull { it.mediaType == item.kind && it.tmdbId == item.id },
                        onOpen = {
                            TitlePreviews.remember(item.kind, item.id, TitlePreview(item.name, item.posterPath, item.backdropPath, "$HERO_ORIGIN${item.titleKey}"))
                            onOpen(item)
                        },
                        onPlay = { onPlay(item, it) }
                    )
                }
            }
            CompositionLocalProvider(LocalContentColor provides Color.White, content = topBar)
        }
        if (items.size > 1) PageMarks(pager, items.size, Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp))
    }
}

/** Turns to the next card every few seconds, starting over after a swipe. Not for those who asked for less motion. */
@Composable
private fun MoveOn(pager: PagerState, enabled: Boolean) {
    val held by pager.interactionSource.collectIsDraggedAsState()
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val go = enabled && !held && lifecycle.isAtLeast(Lifecycle.State.RESUMED) && !ExpressiveMotion.reducedMotion()
    LaunchedEffect(go, pager.settledPage) {
        if (!go) return@LaunchedEffect
        delay(HERO_STAY_MS)
        if (pager.currentPage < pager.pageCount - 1) {
            pager.animateScrollToPage(pager.currentPage + 1, animationSpec = tween(HERO_TURN_MS, easing = FastOutSlowInEasing))
        }
    }
}

/** How long a card stays before the next one comes, and how long the change takes. */
private const val HERO_STAY_MS = 6_000L
private const val HERO_TURN_MS = 700

/** Even, so the middle is the first title; nobody swipes this far. */
private const val HERO_ROUNDS = 1_000

/** Marks artwork that sets off from here: a wide picture, not a poster. */
internal const val HERO_ORIGIN = "hero/"

@Composable
private fun FeatureCard(item: AnimeDto, art: TitleArt?, resume: WatchProgress?, onOpen: () -> Unit, onPlay: (WatchProgress?) -> Unit) {
    val card = MaterialTheme.colorScheme.surfaceContainerHigh
    val scrim = MaterialTheme.colorScheme.scrim
    val tilt = rememberTilt()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = featureHeight)
            .clip(FeatureShape)
            .background(card)
            .clickable(onClickLabel = stringResource(R.string.misc_open_title, item.name), onClick = onOpen)
    ) {
        AsyncImage(
            model = TmdbImages.url("w1280", item.backdropPath ?: item.posterPath),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = if (item.backdropPath != null) Alignment.Center else Alignment.TopCenter,
            modifier = Modifier
                .matchParentSize()
                .sharedArtwork("$HERO_ORIGIN${item.titleKey}", FeatureShape)
                .floating(tilt)
        )
        // Dark at the top for the clock and the app's name, and the card's own colour under the words.
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to scrim.copy(alpha = 0.6f),
                    0.13f to scrim.copy(alpha = 0.45f),
                    0.28f to Color.Transparent,
                    0.42f to Color.Transparent,
                    0.7f to card.copy(alpha = 0.86f),
                    1f to card
                )
            )
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .widthIn(max = 560.dp)
                // Room for the bar above when large text makes the words taller than the card.
                .padding(start = 16.dp, end = 16.dp, top = 112.dp, bottom = 20.dp)
        ) {
            TitleLogo(
                name = item.name,
                art = art,
                centered = false,
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                maxWidth = 260.dp,
                maxHeight = 104.dp,
                area = 15_000f,
                modifier = Modifier.padding(bottom = 14.dp)
            )
            FeatureWords(item, resume, onOpen, onPlay, overviewLines = 2, Modifier)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FeatureWords(
    item: AnimeDto,
    resume: WatchProgress?,
    onOpen: () -> Unit,
    onPlay: (WatchProgress?) -> Unit,
    overviewLines: Int,
    modifier: Modifier
) {
    Column(modifier) {
        HeroFacts(item)
        Text(
            text = item.overview.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            // Every card is as tall as the next, whatever there is to say about it.
            minLines = overviewLines,
            maxLines = overviewLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 14.dp)
        ) {
            if (item.isOut()) {
                Button(onClick = { onPlay(resume) }, shapes = buttonShapes(), modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(if (resume != null) R.string.hero_keep_watching else R.string.details_play),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            FilledTonalButton(
                onClick = onOpen,
                shapes = buttonShapes(),
                // Alone, it is the way in, and as wide as Play would have been.
                modifier = (if (item.isOut()) Modifier else Modifier.weight(1f)).heightIn(min = 52.dp)
            ) {
                Text(stringResource(R.string.hero_about), style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
        }
    }
}

/** "Movie · Comedy · 2026", in words a person would use. */
@Composable
private fun HeroFacts(item: AnimeDto, modifier: Modifier = Modifier) {
    val kind = stringResource(if (item.isMovie) R.string.details_movie else R.string.kind_series)
    val genres = item.genreIds.orEmpty().filter { it != 16 }.take(2).mapNotNull { genreName(it) }
    val year = item.date.take(4).takeIf { it.length == 4 }
    Text(
        text = (listOf(kind) + genres + listOfNotNull(year)).joinToString("  ·  "),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** A short line per title, the current one lit. Drawn, not laid out, so it follows the finger. */
@Composable
private fun PageMarks(pager: PagerState, count: Int, modifier: Modifier = Modifier) {
    val lit = MaterialTheme.colorScheme.primary
    val rest = MaterialTheme.colorScheme.outlineVariant
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier
            .size(width = (count * 18 - 4).dp, height = 4.dp)
            .clearAndSetSemantics { }
            .drawBehind {
                val line = 14.dp.toPx()
                val step = 18.dp.toPx()
                val at = pager.currentPage % count + pager.currentPageOffsetFraction
                repeat(count) { index ->
                    val x = index * step
                    // The first title comes after the last one.
                    val away = abs(at - index).let { minOf(it, count - it) }
                    drawRoundRect(
                        lerp(rest, lit, (1f - away).coerceIn(0f, 1f)),
                        topLeft = Offset(if (rtl) size.width - x - line else x, 0f),
                        size = Size(line, size.height),
                        cornerRadius = CornerRadius(size.height / 2f)
                    )
                }
            }
    )
}

/** The app's name, and the way to Settings and other profiles. */
@Composable
internal fun HomeTopBar(
    profile: Profile?,
    onSettingsClick: () -> Unit,
    onSwitchProfile: () -> Unit,
    onKidsTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        // A kids profile keeps Settings out of reach; leaving takes a hold on the avatar.
        if (profile?.isKids != true) {
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.cd_settings))
            }
        }
        ProfileSwitchButton(profile = profile, onSwitch = onSwitchProfile, onKidsTap = onKidsTap)
    }
}

/** Whether it can have been released by now; an unknown date counts as out. */
internal fun AnimeDto.isOut(): Boolean {
    val out = date.takeIf { it.isNotBlank() } ?: return true
    return runCatching { !LocalDate.parse(out).isAfter(LocalDate.now()) }.getOrDefault(true)
}
