package com.popsta.watchit.presentation.details

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.popsta.watchit.R
import com.popsta.watchit.data.images.TmdbImages
import com.popsta.watchit.data.remote.model.AnimeDetailsDto
import com.popsta.watchit.domain.model.BrowseGenre
import com.popsta.watchit.presentation.components.ExpressiveMotion
import com.popsta.watchit.presentation.components.floating
import com.popsta.watchit.presentation.components.iconButtonShapes
import com.popsta.watchit.presentation.components.rememberTilt
import com.popsta.watchit.presentation.components.sharedArtwork
import com.popsta.watchit.presentation.home.HERO_ORIGIN
import com.popsta.watchit.ui.theme.ExpressiveShapes
import java.util.Locale

/** How tall the picture across the top is. */
internal val detailsBackdropHeight: Dp
    @Composable get() {
        val config = LocalConfiguration.current
        return if (config.screenWidthDp < 600) config.screenWidthDp.dp * 0.68f else (config.screenHeightDp.dp * 0.46f).coerceIn(240.dp, 420.dp)
    }

/** How far the page's own sheet comes up over the foot of the picture, and the poster above the sheet. */
private val SheetOverlap = 28.dp
private val PosterRise = 60.dp

internal val detailsPosterWidth: Dp
    @Composable get() = if (LocalConfiguration.current.screenWidthDp < 600) 116.dp else 156.dp

/**
 * A wide picture across the top, the page as a sheet laid over its foot, and the poster standing on the
 * edge between them beside the name. It needs only what the tapped card knew, so it is on screen from
 * the first frame; [details] fills in the facts when they arrive.
 */
@Composable
internal fun DetailsHero(
    name: String,
    posterPath: String?,
    backdropPath: String?,
    details: AnimeDetailsDto?,
    isMovie: Boolean,
    origin: String?,
    scrolled: () -> Float
) {
    val tilt = rememberTilt()
    val backdropHeight = detailsBackdropHeight
    val scrim = MaterialTheme.colorScheme.scrim
    val page = MaterialTheme.colorScheme.background
    // A picture that set off from Home's feature card is a wide one; from anywhere else it is a poster.
    val fromFeature = origin?.startsWith(HERO_ORIGIN) == true
    Box(Modifier.fillMaxWidth().clipToBounds()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(backdropHeight)
                .sharedArtwork(origin.takeIf { fromFeature }, RectangleShape)
                .clipToBounds()
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            AsyncImage(
                model = TmdbImages.url("w1280", backdropPath ?: posterPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = if (backdropPath != null) Alignment.Center else Alignment.TopCenter,
                modifier = Modifier.fillMaxSize().graphicsLayer { translationY = scrolled() * 0.35f }.floating(tilt)
            )
            // Keeps the clock and the buttons at the top readable over a bright picture.
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to scrim.copy(alpha = 0.5f), 0.45f to Color.Transparent)))
        }
        Box(
            Modifier
                .matchParentSize()
                .padding(top = backdropHeight - SheetOverlap)
                .background(page, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = backdropHeight - SheetOverlap - PosterRise)
                .widthIn(max = 840.dp)
                .fillMaxWidth()
        ) {
            val shape = RoundedCornerShape(14.dp)
            AsyncImage(
                model = TmdbImages.url("w342", posterPath ?: backdropPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(detailsPosterWidth)
                    .aspectRatio(0.68f)
                    .sharedArtwork(origin.takeIf { !fromFeature }, shape)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Column(Modifier.weight(1f).padding(top = PosterRise + 14.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                if (details != null) DetailsFacts(details, isMovie, Modifier.padding(top = 6.dp))
                details?.tagline?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

/** "8.4 · 2024 · 3 seasons · New episodes coming". */
@Composable
private fun DetailsFacts(details: AnimeDetailsDto, isMovie: Boolean, modifier: Modifier = Modifier) {
    val parts = buildList {
        details.date.take(4).takeIf { it.length == 4 }?.let(::add)
        if (isMovie) {
            details.runtime?.takeIf { it > 0 }?.let { add(formatRuntime(it)) }
        } else {
            details.numberOfSeasons?.takeIf { it > 0 }?.let {
                add(if (it == 1) stringResource(R.string.season_count_one) else stringResource(R.string.season_count_other, it))
            }
            details.friendlyStatus()?.let { add(it) }
        }
    }
    val rating = details.voteAverage.takeIf { it > 0 }?.let { String.format(Locale.getDefault(), "%.1f", it) }
    val spoken = listOfNotNull(rating?.let { stringResource(R.string.cd_rated_format, it) }).plus(parts).joinToString(". ")
    val strong = SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
    Row(modifier = modifier.semantics(mergeDescendants = true) { contentDescription = spoken }) {
        if (rating != null) {
            Icon(
                Icons.Default.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp, end = 4.dp).size(16.dp)
            )
        }
        // One text, so a second line starts under the rating; each fact stays in one piece.
        Text(
            buildAnnotatedString {
                rating?.let { withStyle(strong) { append(it) } }
                if (rating != null && parts.isNotEmpty()) append("\u00A0 · ")
                append(parts.joinToString("\u00A0 · ") { it.replace(' ', '\u00A0') })
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** What TMDB's status means to someone deciding whether to start a series. */
@Composable
internal fun AnimeDetailsDto.friendlyStatus(): String? = when (status) {
    "Returning Series", "In Production", "Planned", "Pilot" -> stringResource(R.string.series_going)
    "Ended" -> stringResource(R.string.series_finished)
    "Canceled" -> stringResource(R.string.status_cancelled)
    else -> null
}

/** What it is about. A tap anywhere on the text opens the rest. */
@Composable
internal fun Overview(text: String, modifier: Modifier = Modifier, collapsedLines: Int = 4) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var cut by remember { mutableStateOf(false) }
    val label = stringResource(if (expanded) R.string.action_show_less else R.string.action_read_more)
    Column(
        modifier = modifier
            .clickable(
                enabled = cut || expanded,
                interactionSource = null,
                indication = null,
                onClickLabel = label
            ) { expanded = !expanded }
            .animateContentSize(ExpressiveMotion.finiteSizeSpec())
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = if (expanded) Int.MAX_VALUE else collapsedLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) cut = it.hasVisualOverflow }
        )
        if (cut || expanded) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
            )
        }
    }
}

/** Genres and the people behind it, each leading somewhere. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TitleLinks(
    details: AnimeDetailsDto,
    onOpenGenre: (BrowseGenre) -> Unit,
    onOpenPerson: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val genres = details.genres.orEmpty()
        .mapNotNull { dto -> BrowseGenre.entries.firstOrNull { !it.isAnime && (it.movieGenreId == dto.id || it.tvGenreId == dto.id) }?.let { it to dto.name } }
        .distinctBy { it.first }
    val makers = details.makers
    if (genres.isEmpty() && makers.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        genres.forEach { (genre, name) ->
            AssistChip(onClick = { onOpenGenre(genre) }, label = { Text(name) }, shape = ExpressiveShapes.large)
        }
        makers.take(2).forEach { person ->
            AssistChip(
                onClick = { onOpenPerson(person.id) },
                label = { Text(stringResource(R.string.details_by, person.name), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                shape = ExpressiveShapes.large
            )
        }
    }
}

/** Back and share, floating over the artwork; a solid bar with the name once it has scrolled away. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DetailsTopBar(title: String, shown: () -> Float, onBack: () -> Unit, onShare: (() -> Unit)?) {
    val bar = MaterialTheme.colorScheme.surfaceContainer
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { drawRect(bar, alpha = shown()) }
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        BarButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), onBack)
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .graphicsLayer {
                    alpha = shown()
                    translationY = (1f - shown()) * 16.dp.toPx()
                }
        )
        if (onShare != null) BarButton(Icons.Default.Share, stringResource(R.string.cd_share), onShare)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BarButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        shapes = iconButtonShapes(),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.82f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.size(48.dp)
    ) {
        Icon(icon, contentDescription = label)
    }
}
