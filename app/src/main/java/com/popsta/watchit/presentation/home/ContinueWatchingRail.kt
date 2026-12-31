package com.popsta.watchit.presentation.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.popsta.watchit.R
import com.popsta.watchit.data.images.TmdbImages
import com.popsta.watchit.domain.model.WatchProgress
import com.popsta.watchit.presentation.components.ProgressLine
import com.popsta.watchit.presentation.components.byWidth
import com.popsta.watchit.presentation.components.squish
import com.popsta.watchit.ui.theme.BadgeShape
import java.time.LocalTime

/** What the viewer is part way through, latest first: a still, how far in, and where they are. */
@Composable
fun ContinueWatchingRail(
    items: List<WatchProgress>,
    left: Map<String, LeftToWatch>,
    onResume: (WatchProgress) -> Unit,
    onOpenDetails: (WatchProgress) -> Unit,
    onRemove: (WatchProgress) -> Unit
) {
    val width = byWidth(compact = 268.dp, medium = 300.dp, expanded = 340.dp)
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(items, key = { "${it.mediaType}:${it.tmdbId}" }) { item ->
            ContinueCard(
                item = item,
                finish = left[item.key]?.finishLine(),
                episodesLeft = left[item.key]?.episodes ?: 0,
                onResume = { onResume(item) },
                onOpenDetails = { onOpenDetails(item) },
                onRemove = { onRemove(item) },
                modifier = Modifier.width(width).animateItem()
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContinueCard(
    item: WatchProgress,
    finish: FinishLine?,
    episodesLeft: Int,
    onResume: () -> Unit,
    onOpenDetails: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .squish(interaction, 0.975f)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onResume,
                onClickLabel = stringResource(R.string.cd_resume),
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuOpen = true
                },
                onLongClickLabel = stringResource(R.string.misc_more_options)
            )
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            AsyncImage(
                model = TmdbImages.url("w780", item.stillPath ?: item.backdropPath ?: item.posterPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f))))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(12.dp)
            ) {
                Surface(
                    shape = BadgeShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp)) }
                }
                if (item.fraction > 0f) {
                    ProgressLine(
                        progress = { item.fraction },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.32f),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (finish != null) FinishBadge(finish, episodesLeft, Modifier.align(Alignment.TopStart).padding(10.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 2.dp, top = 6.dp)) {
            Column(Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    item.whereYouAre(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.misc_more_options), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.hero_about)) },
                        onClick = {
                            menuOpen = false
                            onOpenDetails()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.continue_remove)) },
                        onClick = {
                            menuOpen = false
                            onRemove()
                        }
                    )
                }
            }
        }
    }
}

/** The end of a show is in sight, and how near it is. */
@Composable
private fun FinishBadge(finish: FinishLine, episodes: Int, modifier: Modifier) {
    val tonight = remember { LocalTime.now().hour.let { it >= 17 || it < 4 } }
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer, modifier = modifier) {
        Row(Modifier.padding(start = 10.dp, end = 14.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.SportsScore, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                text = when (finish) {
                    FinishLine.LAST_EPISODE -> stringResource(R.string.finish_last)
                    FinishLine.ONE_SITTING -> stringResource(if (tonight) R.string.finish_tonight else R.string.finish_today, episodes)
                    FinishLine.FEW_LEFT -> stringResource(R.string.finish_left, episodes)
                    FinishLine.CAUGHT_UP -> if (episodes == 1) stringResource(R.string.finish_caught_up_one) else stringResource(R.string.finish_caught_up, episodes)
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

/** "Season 2, episode 4 · 18 min left", or "Next: season 2, episode 5" when that one hasn't begun. */
@Composable
internal fun WatchProgress.whereYouAre(): String {
    val left = stringResource(R.string.details_minutes_left, ((durationMs - positionMs) / 60_000L).coerceAtLeast(1L))
    return when {
        isUpNext && !isMovie -> stringResource(R.string.continue_next_episode, season, episode)
        isMovie -> left
        else -> stringResource(R.string.episode_in_words, season, episode) + "  ·  " + left
    }
}
