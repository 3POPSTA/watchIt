@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.popsta.watchit.presentation.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.popsta.watchit.R
import com.popsta.watchit.data.settings.ThemeMode
import com.popsta.watchit.ui.theme.BadgeShape
import com.popsta.watchit.ui.theme.BrandBackground
import com.popsta.watchit.ui.theme.artworkColorScheme

/** The launcher icon's two layers, so this is the real mark rather than a lookalike. */
@Composable
internal fun AppMark(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(BadgeShape)
            .background(BrandBackground),
        contentAlignment = Alignment.Center
    ) {
        // A launcher shows only the middle two thirds of the layer, so the rest is let run over the edge here too.
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.requiredSize(size * 1.5f))
    }
}

/** Light, dark or whatever the phone does, each shown as a tiny page. Picking one changes everything at once. */
@Composable
internal fun ThemeLooks(chosen: ThemeMode, seed: Color, maxWidth: Dp, onPick: (ThemeMode) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val light = remember(seed) { artworkColorScheme(seed, dark = false) }
    val dark = remember(seed) { artworkColorScheme(seed, dark = true) }
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.widthIn(max = maxWidth).fillMaxWidth().padding(vertical = 12.dp).selectableGroup()) {
        listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM).forEach { mode ->
            val picked = mode == chosen
            val corner by animateDpAsState(if (picked) 20.dp else 14.dp, ExpressiveMotion.spatialSpec(), label = "Look corner")
            Surface(
                selected = picked,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onPick(mode)
                },
                shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
                color = if (picked) colors.primary else colors.surfaceContainerHighest,
                contentColor = if (picked) colors.onPrimary else colors.onSurface,
                modifier = Modifier.weight(1f)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(8.dp)) {
                    val inner = RoundedCornerShape((corner - 8.dp).coerceAtLeast(6.dp))
                    Box(Modifier.fillMaxWidth().aspectRatio(0.72f).clip(inner)) {
                        TinyPage(if (mode == ThemeMode.DARK) dark else light)
                        if (mode == ThemeMode.SYSTEM) TinyPage(dark, Modifier.clip(LowerHalf))
                    }
                    Text(
                        stringResource(
                            when (mode) {
                                ThemeMode.LIGHT -> R.string.st_theme_light
                                ThemeMode.DARK -> R.string.st_theme_dark
                                ThemeMode.SYSTEM -> R.string.welcome_like_phone
                            }
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }
    }
}

/** Everything under the line from the top right corner to the bottom left. */
private val LowerHalf: Shape = GenericShape { size, _ ->
    moveTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
private fun TinyPage(scheme: ColorScheme, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier.fillMaxSize().background(scheme.background).padding(8.dp)) {
        Box(Modifier.fillMaxWidth().weight(1.5f).background(scheme.primaryContainer, RoundedCornerShape(12.dp)))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            listOf(scheme.tertiaryContainer, scheme.surfaceContainerHighest, scheme.secondaryContainer).forEach {
                Box(Modifier.weight(1f).fillMaxHeight().background(it, RoundedCornerShape(6.dp)))
            }
        }
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            listOf(scheme.primary, scheme.outlineVariant, scheme.outlineVariant).forEach { Box(Modifier.size(8.dp).background(it, CircleShape)) }
        }
    }
}
