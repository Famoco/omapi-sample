/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.famoco.omapisample.R

/** The Famoco roles of the current theme, for what Material 3 does not name (statuses, navigation…). */
val LocalFamoco = staticCompositionLocalOf { FamocoScheme.Light }

/** Shortcut for [LocalFamoco] in composables. */
val famoco: FamocoScheme
    @Composable get() = LocalFamoco.current

/** Montserrat (SIL Open Font License). See third_party/montserrat. */
private val BrandFont = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_bold, FontWeight.Bold),
)

private fun heading(size: Int) = TextStyle(fontFamily = BrandFont, fontWeight = FontWeight.Bold, fontSize = size.sp)
private fun body(size: Int) = TextStyle(fontFamily = BrandFont, fontWeight = FontWeight.Normal, fontSize = size.sp)

private val FamocoTypography = Typography(
    titleLarge = heading(20),
    titleMedium = heading(17),
    titleSmall = heading(15),
    bodyLarge = body(16),
    bodyMedium = body(15),
    bodySmall = body(13),
    labelLarge = heading(15),
    labelMedium = body(13),
    labelSmall = body(12),
)

/** Buttons: radius 10. Cards: radius 16 (`shapes.medium` is the Material 3 card shape). */
private val FamocoShapes = Shapes(
    extraSmall = RoundedCornerShape(FamocoDimens.RadiusButton),
    small = RoundedCornerShape(FamocoDimens.RadiusButton),
    medium = RoundedCornerShape(FamocoDimens.RadiusCard),
    large = RoundedCornerShape(FamocoDimens.RadiusCard),
    extraLarge = RoundedCornerShape(FamocoDimens.RadiusCard),
)

/**
 * Maps the Famoco roles onto Material 3, so that standard components (text fields, radio buttons,
 * segmented buttons, progress) use the Famoco colors without per-component colors.
 */
private fun materialColors(s: FamocoScheme, dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = s.textLink,
    onPrimary = s.actionFg,
    primaryContainer = s.actionBgSubtle,
    onPrimaryContainer = s.textHeading,
    secondary = s.actionBgActive,
    onSecondary = s.actionFg,
    secondaryContainer = s.actionBgSubtle,
    onSecondaryContainer = s.textHeading,
    tertiary = s.statusNeutral,
    onTertiary = s.textOnAccent,
    background = s.surfacePage,
    onBackground = s.textBody,
    surface = s.surfaceCard,
    onSurface = s.textBody,
    surfaceVariant = s.surfaceCard,
    onSurfaceVariant = s.textMuted,
    surfaceContainerLowest = s.surfaceCard,
    surfaceContainerLow = s.surfaceCard,
    surfaceContainer = s.surfaceCard,
    surfaceContainerHigh = s.surfaceCard,
    surfaceContainerHighest = s.surfaceCard,
    outline = s.borderDefault,
    outlineVariant = s.borderSubtle,
    error = s.textDanger,
    onError = s.textOnDark,
    errorContainer = s.statusDangerSoft,
    onErrorContainer = s.textBody,
)

/** Famoco theme: light, or the derived dark theme when the system is in dark mode. */
@Composable
fun OmapiSampleTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val scheme = if (dark) FamocoScheme.Dark else FamocoScheme.Light
    CompositionLocalProvider(LocalFamoco provides scheme) {
        MaterialTheme(
            colorScheme = remember(dark) { materialColors(scheme, dark) },
            typography = FamocoTypography,
            shapes = FamocoShapes,
            content = content,
        )
    }
}
