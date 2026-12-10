/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Famoco design tokens used by this sample.
 *
 * Colors: Green Electric `#85D94C`, Dark Green `#003B3B`, Myrtille `#595EEC` and
 * Light Grey `#F5F7FD`. Screens use the roles of [FamocoScheme], never the raw palette.
 */
object FamocoPalette {
    val GreenElectric = Color(0xFF85D94C)
    val DarkGreen = Color(0xFF003B3B)
    val Myrtille = Color(0xFF595EEC)
    val Myrtille700 = Color(0xFF3D41BB)
    val LightGrey = Color(0xFFF5F7FD)
    val White = Color(0xFFFFFFFF)
}

/**
 * Colors by role.
 *
 * Rules:
 * - pages on Light Grey, white cards, navigation on Dark Green;
 * - the primary button is always Myrtille ([actionBg]), Myrtille 700 when pressed;
 * - Green Electric is an accent and the success color, never a button nor text on white;
 * - a status is always a word in a badge, never a color alone.
 */
data class FamocoScheme(
    val surfacePage: Color,
    val surfaceCard: Color,
    val surfaceNavigation: Color,
    val textHeading: Color,
    val textBody: Color,
    val textMuted: Color,
    val textOnDark: Color,
    val textOnAccent: Color,
    val textOnBrand: Color,
    val textLink: Color,
    val textDanger: Color,
    val borderSubtle: Color,
    val borderDefault: Color,
    val actionBg: Color,
    val actionBgActive: Color,
    val actionFg: Color,
    val actionBgSubtle: Color,
    val actionDisabledBg: Color,
    val actionDisabledFg: Color,
    val statusSuccess: Color,
    val statusInfo: Color,
    val statusNeutral: Color,
    val statusDangerSoft: Color,
) {
    companion object {
        val Light = FamocoScheme(
            surfacePage = FamocoPalette.LightGrey,
            surfaceCard = FamocoPalette.White,
            surfaceNavigation = FamocoPalette.DarkGreen,
            textHeading = FamocoPalette.DarkGreen,
            textBody = FamocoPalette.DarkGreen,
            textMuted = Color(0xFF336262),
            textOnDark = FamocoPalette.White,
            textOnAccent = FamocoPalette.DarkGreen,
            textOnBrand = FamocoPalette.White,
            textLink = FamocoPalette.Myrtille,
            textDanger = Color(0xFFB04340),
            borderSubtle = Color(0xFFCCD8D8),
            borderDefault = Color(0xFF99B1B1),
            actionBg = FamocoPalette.Myrtille,
            actionBgActive = FamocoPalette.Myrtille700,
            actionFg = FamocoPalette.White,
            actionBgSubtle = Color(0xFFDEDFFB),
            actionDisabledBg = Color(0xFFCCD8D8),
            actionDisabledFg = Color(0xFF668989),
            statusSuccess = FamocoPalette.GreenElectric,
            statusInfo = FamocoPalette.Myrtille,
            statusNeutral = Color(0xFF77DAC9),
            statusDangerSoft = Color(0xFFF8E3E2),
        )

        /**
         * Dark theme, derived from the palette (Dark Green
         * surfaces, light text, same action colors), with AA contrast for every text/background pair.
         */
        val Dark = FamocoScheme(
            surfacePage = Color(0xFF002929),
            surfaceCard = FamocoPalette.DarkGreen,
            surfaceNavigation = FamocoPalette.DarkGreen,
            textHeading = FamocoPalette.White,
            textBody = FamocoPalette.LightGrey,
            textMuted = Color(0xFF99B1B1),
            textOnDark = FamocoPalette.White,
            textOnAccent = FamocoPalette.DarkGreen,
            textOnBrand = FamocoPalette.White,
            textLink = Color(0xFF9B9EF4),
            textDanger = Color(0xFFE68F8D),
            borderSubtle = Color(0xFF245656),
            borderDefault = Color(0xFF336262),
            actionBg = FamocoPalette.Myrtille,
            actionBgActive = FamocoPalette.Myrtille700,
            actionFg = FamocoPalette.White,
            actionBgSubtle = Color(0xFF16365A),
            actionDisabledBg = Color(0xFF1A4F4F),
            actionDisabledFg = Color(0xFF668989),
            statusSuccess = FamocoPalette.GreenElectric,
            statusInfo = FamocoPalette.Myrtille,
            statusNeutral = Color(0xFF77DAC9),
            statusDangerSoft = Color(0xFF303231),
        )
    }
}

/** Spacing, radii and borders. */
object FamocoDimens {
    val SpaceXs = 4.dp
    val SpaceSm = 8.dp
    val SpaceMd = 12.dp
    val SpaceLg = 16.dp
    val SpaceXl = 24.dp
    val RadiusButton = 10.dp
    val RadiusCard = 16.dp
    val Hairline = 1.dp
}
