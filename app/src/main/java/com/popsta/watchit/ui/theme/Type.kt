package com.popsta.watchit.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.popsta.watchit.R

/**
 * The app's typeface: Manrope (licence in assets/licenses). It covers Latin, Greek and Cyrillic; other
 * scripts fall back to the phone's own.
 */
@OptIn(ExperimentalTextApi::class)
val AppSans: FontFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)
        .map { weight -> Font(R.font.manrope, weight = weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))) }
)

private fun appStyle(weight: FontWeight, size: TextUnit, line: TextUnit, spacing: TextUnit = 0.sp) =
    TextStyle(fontFamily = AppSans, fontWeight = weight, fontSize = size, lineHeight = line, letterSpacing = spacing)

/** A screen's title is displayMedium, a shelf's headlineSmall, a row's titleMedium. */
val Typography = Typography(
    displayLarge = appStyle(FontWeight.Bold, 48.sp, 56.sp, (-0.5).sp),
    displayMedium = appStyle(FontWeight.Bold, 32.sp, 40.sp, (-0.4).sp),
    displaySmall = appStyle(FontWeight.Bold, 28.sp, 36.sp, (-0.3).sp),
    headlineLarge = appStyle(FontWeight.Bold, 28.sp, 36.sp, (-0.3).sp),
    headlineMedium = appStyle(FontWeight.Bold, 24.sp, 32.sp, (-0.2).sp),
    headlineSmall = appStyle(FontWeight.Bold, 20.sp, 28.sp, (-0.1).sp),
    titleLarge = appStyle(FontWeight.Bold, 18.sp, 26.sp),
    titleMedium = appStyle(FontWeight.SemiBold, 16.sp, 24.sp),
    titleSmall = appStyle(FontWeight.SemiBold, 14.sp, 20.sp),
    bodyLarge = appStyle(FontWeight.Normal, 16.sp, 24.sp),
    bodyMedium = appStyle(FontWeight.Normal, 14.sp, 20.sp),
    bodySmall = appStyle(FontWeight.Normal, 12.sp, 16.sp),
    labelLarge = appStyle(FontWeight.SemiBold, 14.sp, 20.sp),
    labelMedium = appStyle(FontWeight.SemiBold, 12.sp, 16.sp),
    labelSmall = appStyle(FontWeight.SemiBold, 11.sp, 16.sp)
)

/** What the TV layout started from; it sets its own sizes on top. */
internal val PlainTypography = Typography(
    // Display - Large, expressive, high impact
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Black, // Emphasized
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = 0.sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp
    ),

    // Headline - Primary page titles
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold, // Emphasized
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    ),

    // Title - Section headers
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold, // Emphasized
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),

    // Body - Long form content
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),

    // Label - UI elements, buttons, inputs
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)
