package com.popsta.watchit.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * The brand palette, used unless dynamic color is on: deep teal from the app icon, and the amber of its
 * play button as the accent. Every pair clears 4.5:1.
 */
internal fun brandDarkColorScheme(): ColorScheme = darkColorScheme(
    primary = Color(0xFF80DADA),
    onPrimary = Color(0xFF00514A),
    primaryContainer = Color(0xFF00655F),
    onPrimaryContainer = Color(0xFFC4EDEF),
    inversePrimary = Color(0xFF00736D),
    secondary = Color(0xFFAECED1),
    onSecondary = Color(0xFF2A4647),
    secondaryContainer = Color(0xFF274141),
    onSecondaryContainer = Color(0xFFA8C7C8),
    tertiary = Color(0xFFFFCB85),
    onTertiary = Color(0xFF452B00),
    tertiaryContainer = Color(0xFFFFBB60),
    onTertiaryContainer = Color(0xFF734B00),
    error = Color(0xFFF97386),
    onError = Color(0xFF490013),
    errorContainer = Color(0xFF871C34),
    onErrorContainer = Color(0xFFFF97A3),
    background = Color(0xFF0A1010),
    onBackground = Color(0xFFDAE9EC),
    surface = Color(0xFF0A1010),
    onSurface = Color(0xFFDAE9EC),
    surfaceVariant = Color(0xFF1D2929),
    onSurfaceVariant = Color(0xFFA1AFB1),
    surfaceTint = Color(0xFF80DADA),
    outline = Color(0xFF6B797B),
    outlineVariant = Color(0xFF3F4B4C),
    inverseSurface = Color(0xFFF4FBFF),
    inverseOnSurface = Color(0xFF4F5758),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF232F30),
    surfaceDim = Color(0xFF0A1010),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0E1515),
    surfaceContainer = Color(0xFF121C1C),
    surfaceContainerHigh = Color(0xFF192222),
    surfaceContainerHighest = Color(0xFF1D2929),
)

internal fun brandLightColorScheme(): ColorScheme = lightColorScheme(
    primary = Color(0xFF00736D),
    onPrimary = Color(0xFFF1FBFE),
    primaryContainer = Color(0xFF009F9A),
    onPrimaryContainer = Color(0xFF000000),
    inversePrimary = Color(0xFF00AAA6),
    secondary = Color(0xFF496566),
    onSecondary = Color(0xFFF1FBFE),
    secondaryContainer = Color(0xFFCAEAED),
    onSecondaryContainer = Color(0xFF3D5859),
    tertiary = Color(0xFF7D5200),
    onTertiary = Color(0xFFFFF6EC),
    tertiaryContainer = Color(0xFFFFBA5D),
    onTertiaryContainer = Color(0xFF724900),
    error = Color(0xFFA8364B),
    onError = Color(0xFFFFF7F7),
    errorContainer = Color(0xFFF97386),
    onErrorContainer = Color(0xFF6E0523),
    background = Color(0xFFF4FBFF),
    onBackground = Color(0xFF2A3636),
    surface = Color(0xFFF4FBFF),
    onSurface = Color(0xFF2A3636),
    surfaceVariant = Color(0xFFD7E6E9),
    onSurfaceVariant = Color(0xFF556263),
    surfaceTint = Color(0xFF00736D),
    outline = Color(0xFF707E80),
    outlineVariant = Color(0xFFA6B5B8),
    inverseSurface = Color(0xFF0A1010),
    inverseOnSurface = Color(0xFF979FA1),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF4FBFF),
    surfaceDim = Color(0xFFCEDDE0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEBF6FA),
    surfaceContainer = Color(0xFFE4F1F4),
    surfaceContainerHigh = Color(0xFFDFECEE),
    surfaceContainerHighest = Color(0xFFD7E6E9),
)

/**
 * The AMOLED variant of a dark scheme: the page is true black, so an OLED panel can switch those
 * pixels off, while raised surfaces step up in tiny increments so cards, sheets and settings rows
 * still read as separate layers.
 *
 * Accent roles are left untouched, which keeps wallpaper colors when dynamic color is on. The
 * neutral text and outline roles are pinned here instead of being inherited: a wallpaper-derived
 * scheme can return tinted neutrals, and those are exactly the colors that go unreadable once the
 * surface under them becomes black.
 */
internal fun ColorScheme.withAmoledSurfaces(): ColorScheme = copy(
    background = AmoledBackground,
    onBackground = AmoledOnSurface,
    surface = AmoledSurface,
    onSurface = AmoledOnSurface,
    surfaceVariant = AmoledSurfaceVariant,
    onSurfaceVariant = AmoledOnSurfaceVariant,
    // Elevation is expressed by the container steps below, not by a tinted overlay; a tint here
    // would put a purple cast back on a surface that is supposed to be black.
    surfaceTint = AmoledBackground,
    surfaceDim = AmoledSurfaceDim,
    surfaceBright = AmoledSurfaceBright,
    surfaceContainerLowest = AmoledSurfaceContainerLowest,
    surfaceContainerLow = AmoledSurfaceContainerLow,
    surfaceContainer = AmoledSurfaceContainer,
    surfaceContainerHigh = AmoledSurfaceContainerHigh,
    surfaceContainerHighest = AmoledSurfaceContainerHighest,
    inverseSurface = AmoledInverseSurface,
    inverseOnSurface = AmoledInverseOnSurface,
    outline = AmoledOutline,
    outlineVariant = AmoledOutlineVariant,
    scrim = Color.Black
)

/**
 * Text and icons drawn on artwork, video or a scrim. Light in every theme: the scrim is black in
 * light and dark alike, which is why the theme's inverse colours (dark in a dark theme) cannot be
 * used there.
 */
val ColorScheme.onScrim: Color get() = Color.White
