package com.popsta.watchit.presentation.search

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.popsta.watchit.data.images.TmdbImages
import com.popsta.watchit.data.remote.model.AnimeDto
import com.popsta.watchit.domain.model.BrowseGenre
import com.popsta.watchit.presentation.components.SeedTheme
import com.popsta.watchit.presentation.components.byWidth
import com.popsta.watchit.presentation.components.squish

/** Every genre as an index card: its name in its own colour, beside a current title of that kind. */
@Composable
internal fun GenreWall(art: Map<BrowseGenre, AnimeDto>, icon: (BrowseGenre) -> ImageVector, onGenre: (BrowseGenre) -> Unit) {
    val perRow = byWidth(compact = 2, medium = 3, expanded = 4)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BrowseGenre.entries.chunked(perRow).forEach { genres ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                genres.forEach { genre -> GenreCard(genre, art[genre], icon(genre), onGenre, Modifier.weight(1f).fillMaxHeight()) }
                repeat(perRow - genres.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun GenreCard(genre: BrowseGenre, title: AnimeDto?, icon: ImageVector, onGenre: (BrowseGenre) -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    SeedTheme(genre.seed) {
        Surface(
            onClick = { onGenre(genre) },
            interactionSource = interaction,
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = modifier.squish(interaction, 0.96f)
        ) {
            Row(Modifier.heightIn(min = 76.dp).padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(genre.labelRes),
                    // A long name in some languages is parted with a hyphen, never just cut.
                    style = MaterialTheme.typography.titleSmall.copy(hyphens = Hyphens.Auto),
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 4.dp)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f))
                ) {
                    val picture = title?.posterPath ?: title?.backdropPath
                    if (picture == null) Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
                    else AsyncImage(
                        model = TmdbImages.url("w154", picture),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/** Only the hue is used; the theme decides how light or dark it is. Neighbours on the wall are far apart. */
internal val BrowseGenre.seed: Color
    get() = when (this) {
        BrowseGenre.ANIME -> Color(0xFF9C4DE0)
        BrowseGenre.ACTION -> Color(0xFFE8590C)
        BrowseGenre.COMEDY -> Color(0xFFE0B000)
        BrowseGenre.DRAMA -> Color(0xFF4C6FE8)
        BrowseGenre.SCI_FI -> Color(0xFF00A5C4)
        BrowseGenre.ROMANCE -> Color(0xFFE64980)
        BrowseGenre.HORROR -> Color(0xFF2F9E44)
        BrowseGenre.MYSTERY -> Color(0xFF6741D9)
        BrowseGenre.CRIME -> Color(0xFFB08020)
        BrowseGenre.THRILLER -> Color(0xFFE03131)
        BrowseGenre.ANIMATION -> Color(0xFF74B816)
        BrowseGenre.FAMILY -> Color(0xFF1C8FE0)
        BrowseGenre.DOCUMENTARY -> Color(0xFF12A594)
    }
