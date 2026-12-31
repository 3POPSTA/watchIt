package com.popsta.watchit.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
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
import coil3.compose.AsyncImage
import com.popsta.watchit.R
import com.popsta.watchit.data.images.TmdbImages
import com.popsta.watchit.data.remote.model.AnimeDto
import com.popsta.watchit.data.repository.TitleArt
import com.popsta.watchit.domain.model.Profile
import com.popsta.watchit.domain.model.WatchProgress
import com.popsta.watchit.presentation.components.AppMark
import com.popsta.watchit.presentation.components.ArtworkTheme
import com.popsta.watchit.presentation.components.TitleLogo
import com.popsta.watchit.presentation.components.TitlePreview
import com.popsta.watchit.presentation.components.TitlePreviews
import com.popsta.watchit.presentation.components.buttonShapes
import com.popsta.watchit.presentation.components.floating
import com.popsta.watchit.presentation.components.rememberTilt
import com.popsta.watchit.presentation.components.sharedArtwork
import com.popsta.watchit.presentation.components.squish
import com.popsta.watchit.presentation.profiles.ProfileSwitchButton
import java.time.LocalDate
import kotlin.math.abs

internal val AnimeDto.kind: String get() = if (isMovie) "movie" else "tv"
internal val AnimeDto.titleKey: String get() = "$kind:$id"

/** How tall the feature card is on a wide window, where its words stand beside the picture. */
internal val wideFeatureHeight: Dp
    @Composable get() = (LocalConfiguration.current.screenHeightDp.dp * 0.5f).coerceIn(260.dp, 380.dp)

/** How far the feature cards keep from the edges, which leaves a sliver of the next one in sight. */
internal val FeatureEdge = 24.dp

/**
 * The top of Home: a few titles worth starting, as framed cards to swipe through. Each has its picture
 * with the title's own lettering, what kind of thing it is, and the two ways in.
 */
@Composable
internal fun HomeHero(
    items: List<AnimeDto>,
    art: Map<String, TitleArt>,
    pager: PagerState,
    progress: List<WatchProgress>,
    onOpen: (AnimeDto) -> Unit,
    onPlay: (AnimeDto, WatchProgress?) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pager,
            key = { items[it].titleKey },
            contentPadding = PaddingValues(horizontal = if (items.size > 1) FeatureEdge else 16.dp),
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val item = items[page]
            ArtworkTheme(item.posterPath) {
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
        if (items.size > 1) PageMarks(pager, items.size, Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp))
    }
}

/** Marks artwork that sets off from here: a wide picture, not a poster. */
internal const val HERO_ORIGIN = "hero/"

@Composable
private fun FeatureCard(item: AnimeDto, art: TitleArt?, resume: WatchProgress?, onOpen: () -> Unit, onPlay: (WatchProgress?) -> Unit) {
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(24.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .squish(interaction, 0.985f)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = stringResource(R.string.misc_open_title, item.name),
                onClick = onOpen
            )
    ) {
        if (wide) {
            Row(Modifier.height(wideFeatureHeight)) {
                FeatureWords(item, resume, onOpen, onPlay, overviewLines = 4, Modifier.weight(1f).align(Alignment.CenterVertically).padding(24.dp))
                FeaturePicture(item, art, Modifier.weight(1.5f).fillMaxHeight())
            }
        } else {
            Column {
                FeaturePicture(item, art, Modifier.fillMaxWidth().aspectRatio(4f / 3f))
                FeatureWords(item, resume, onOpen, onPlay, overviewLines = 2, Modifier.padding(16.dp))
            }
        }
    }
}

@Composable
private fun FeaturePicture(item: AnimeDto, art: TitleArt?, modifier: Modifier) {
    val tilt = rememberTilt()
    val scrim = MaterialTheme.colorScheme.scrim
    Box(modifier.clipToBounds().background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
        AsyncImage(
            model = TmdbImages.url("w1280", item.backdropPath ?: item.posterPath),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = if (item.backdropPath != null) Alignment.Center else Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .sharedArtwork("$HERO_ORIGIN${item.titleKey}", RoundedCornerShape(24.dp))
                .floating(tilt)
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to scrim.copy(alpha = 0.78f))))
        TitleLogo(
            name = item.name,
            art = art,
            centered = false,
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
            maxWidth = 220.dp,
            maxHeight = 88.dp,
            area = 11_000f,
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
        )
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
                val at = pager.currentPage + pager.currentPageOffsetFraction
                repeat(count) { index ->
                    val x = index * step
                    drawRoundRect(
                        lerp(rest, lit, (1f - abs(at - index)).coerceIn(0f, 1f)),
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
        AppMark(36.dp)
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 10.dp).semantics { heading() }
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
