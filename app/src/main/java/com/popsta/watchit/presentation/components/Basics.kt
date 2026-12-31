package com.popsta.watchit.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/** Every labelled button in the phone and tablet app: a soft rectangle that tightens under the finger. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun buttonShapes(): ButtonShapes = ButtonDefaults.shapes(shape = RoundedCornerShape(12.dp), pressedShape = RoundedCornerShape(10.dp))

/** The same for buttons that are only an icon. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun iconButtonShapes(): IconButtonShapes = IconButtonDefaults.shapes(shape = RoundedCornerShape(14.dp), pressedShape = RoundedCornerShape(8.dp))

/** How far along something is: a plain straight line. */
@Composable
fun ProgressLine(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.secondaryContainer
) = LinearProgressIndicator(
    progress = progress,
    modifier = modifier,
    color = color,
    trackColor = trackColor,
    strokeCap = StrokeCap.Round,
    gapSize = 0.dp,
    drawStopIndicator = {}
)

/** The same line for work whose length isn't known. */
@Composable
fun ProgressLine(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.secondaryContainer
) = LinearProgressIndicator(modifier = modifier, color = color, trackColor = trackColor, strokeCap = StrokeCap.Round)

/** Keeps the clock readable on a page that scrolls under it. Goes over the list, at the top. */
@Composable
fun StatusBarCover(modifier: Modifier = Modifier) = Spacer(
    modifier
        .fillMaxWidth()
        .windowInsetsTopHeight(WindowInsets.statusBars)
        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
)
