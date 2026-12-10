/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.famoco.omapisample.R

/** Card: card surface, 1 dp Dark 100 border, radius 16, no shadow. */
@Composable
fun FamocoCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = famoco.surfaceCard, contentColor = famoco.textBody),
        border = BorderStroke(FamocoDimens.Hairline, famoco.borderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(FamocoDimens.SpaceLg),
            verticalArrangement = Arrangement.spacedBy(FamocoDimens.SpaceSm),
            content = content,
        )
    }
}

/** Primary button: always Myrtille, Myrtille 700 when pressed. One per screen. */
@Composable
fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        interactionSource = interaction,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (pressed) famoco.actionBgActive else famoco.actionBg,
            contentColor = famoco.actionFg,
            disabledContainerColor = famoco.actionDisabledBg,
            disabledContentColor = famoco.actionDisabledFg,
        ),
        content = content,
    )
}

/** Secondary button: thin Dark 100 outline, Myrtille text. */
@Composable
fun SecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(FamocoDimens.Hairline, famoco.borderDefault),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = famoco.textLink,
            disabledContentColor = famoco.actionDisabledFg,
        ),
        content = content,
    )
}

/** Discreet action: Myrtille text, no background. */
@Composable
fun LinkButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.textButtonColors(contentColor = famoco.textLink),
        content = content,
    )
}

/** Tones of [StatusBadge]. */
enum class Tone { SUCCESS, INFO, NEUTRAL, DANGER }

/** Status: always a word in a pill, never a color alone. */
@Composable
fun StatusBadge(text: String, tone: Tone, modifier: Modifier = Modifier) {
    val (background, foreground) = when (tone) {
        Tone.SUCCESS -> famoco.statusSuccess to famoco.textOnAccent
        Tone.INFO -> famoco.statusInfo to famoco.textOnBrand
        Tone.NEUTRAL -> famoco.statusNeutral to famoco.textOnAccent
        // White on the danger color is not contrasted enough for small text: soft background instead.
        Tone.DANGER -> famoco.statusDangerSoft to famoco.textDanger
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = foreground,
        modifier = modifier
            .background(background, RoundedCornerShape(percent = 50))
            .padding(horizontal = FamocoDimens.SpaceMd, vertical = 2.dp),
    )
}

/** White horizontal logo, for the Dark Green navigation bar. */
@Composable
fun FamocoLogoWhite(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.famoco_logo_horizontal_white),
        contentDescription = "Famoco",
        modifier = modifier.height(24.dp),
    )
}
