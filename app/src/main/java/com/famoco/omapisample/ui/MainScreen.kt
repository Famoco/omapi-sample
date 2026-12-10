/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.famoco.omapisample.omapi.ChannelType
import com.famoco.omapisample.omapi.ReaderInfo
import com.famoco.omapisample.omapi.toHex
import com.famoco.omapisample.ui.theme.FamocoCard
import com.famoco.omapisample.ui.theme.FamocoDimens
import com.famoco.omapisample.ui.theme.FamocoLogoWhite
import com.famoco.omapisample.ui.theme.LinkButton
import com.famoco.omapisample.ui.theme.PrimaryButton
import com.famoco.omapisample.ui.theme.SecondaryButton
import com.famoco.omapisample.ui.theme.StatusBadge
import com.famoco.omapisample.ui.theme.Tone
import com.famoco.omapisample.ui.theme.famoco
import com.famoco.omapisample.util.DeviceInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = famoco.surfacePage,
        topBar = {
            // Navigation on Dark Green with the white logo.
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FamocoLogoWhite()
                        Spacer(Modifier.width(FamocoDimens.SpaceMd))
                        Text("OMAPI Sample", style = MaterialTheme.typography.titleLarge)
                    }
                },
                actions = {
                    if (state.isBusy) {
                        CircularProgressIndicator(
                            color = famoco.textOnDark,
                            strokeWidth = 2.dp,
                            modifier = Modifier.padding(end = FamocoDimens.SpaceLg).size(20.dp),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = famoco.surfaceNavigation,
                    titleContentColor = famoco.textOnDark,
                    actionIconContentColor = famoco.textOnDark,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(FamocoDimens.SpaceLg),
            verticalArrangement = Arrangement.spacedBy(FamocoDimens.SpaceMd),
        ) {
            item { ServiceCard(state, onRefresh = viewModel::refresh) }
            state.deviceInfo?.let { info -> item { IdentityCard(info) } }
            item { ReadersCard(state.readers, state.selectedReader, onSelect = viewModel::selectReader) }
            item { CommandCard(state, viewModel) }
            item { LogCard(state.log, onClear = viewModel::clearLog) }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) = FamocoCard(Modifier.fillMaxWidth()) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = famoco.textHeading)
    content()
}

@Composable
private fun ServiceCard(state: UiState, onRefresh: () -> Unit) = Section("OMAPI service") {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(FamocoDimens.SpaceSm)) {
        when (val service = state.service) {
            ServiceState.Connecting -> StatusBadge("Connecting", Tone.INFO)
            is ServiceState.Connected -> {
                StatusBadge("Connected", Tone.SUCCESS)
                Text("OMAPI version ${service.version}")
            }
            is ServiceState.Unavailable -> StatusBadge("Unavailable", Tone.DANGER)
        }
    }
    (state.service as? ServiceState.Unavailable)?.let { Text(it.reason, color = famoco.textDanger) }
    state.deviceInfo?.let { info ->
        Text(
            "Declared features: eSE ${info.hasEseFeature.mark()}   UICC ${info.hasUiccFeature.mark()}   " +
                "SD ${info.hasSdFeature.mark()}",
            style = MaterialTheme.typography.bodySmall,
            color = famoco.textMuted,
        )
    }
    SecondaryButton(onClick = onRefresh, enabled = !state.isBusy) { Text("Refresh") }
}

/** The values a Secure Element issuer needs to write an access rule for this app. */
@Composable
private fun IdentityCard(info: DeviceInfo) = Section("App identity for access rules") {
    SelectionContainer {
        Column(verticalArrangement = Arrangement.spacedBy(FamocoDimens.SpaceXs)) {
            LabeledValue("Package", info.packageName)
            info.certificateSha1.forEach { LabeledValue("Certificate SHA-1", it) }
            info.certificateSha256.forEach { LabeledValue("Certificate SHA-256", it) }
        }
    }
}

@Composable
private fun ReadersCard(readers: List<ReaderInfo>, selected: String?, onSelect: (String) -> Unit) = Section("Readers") {
    if (readers.isEmpty()) Text("No reader found.", color = famoco.textMuted)
    readers.forEach { reader ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(
                    selected = reader.name == selected,
                    enabled = reader.isSecureElementPresent,
                    role = Role.RadioButton,
                    onClick = { onSelect(reader.name) },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = reader.name == selected, onClick = null, enabled = reader.isSecureElementPresent)
            Spacer(Modifier.width(FamocoDimens.SpaceSm))
            Column(Modifier.weight(1f)) {
                Text(reader.name, style = MaterialTheme.typography.titleSmall)
                reader.atr?.let { atr ->
                    SelectionContainer { Text("ATR ${atr.toHex(" ")}", style = mono(), color = famoco.textMuted) }
                }
            }
            if (reader.isSecureElementPresent) {
                StatusBadge("SE present", Tone.SUCCESS)
            } else {
                StatusBadge("No SE", Tone.NEUTRAL)
            }
        }
    }
}

@Composable
private fun CommandCard(state: UiState, viewModel: MainViewModel) = Section("Channel and APDUs") {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(FamocoDimens.SpaceSm)) {
        Preset.entries.forEach { preset ->
            SecondaryButton(onClick = { viewModel.applyPreset(preset) }) { Text(preset.label) }
        }
    }

    val types = ChannelType.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        types.forEachIndexed { index, type ->
            SegmentedButton(
                selected = state.channelType == type,
                onClick = { viewModel.setChannelType(type) },
                shape = SegmentedButtonDefaults.itemShape(index, types.size, MaterialTheme.shapes.small),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = famoco.actionBgSubtle,
                    activeContentColor = famoco.textHeading,
                    activeBorderColor = famoco.borderDefault,
                    inactiveContainerColor = famoco.surfaceCard,
                    inactiveContentColor = famoco.textBody,
                    inactiveBorderColor = famoco.borderDefault,
                ),
            ) {
                // Short single-line labels: the check mark of the selected button takes room,
                // and two-line labels would give the buttons different heights.
                Text(
                    text = if (type == ChannelType.LOGICAL) "Logical" else "Basic",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(FamocoDimens.SpaceSm)) {
        HexField("AID", state.aid, viewModel::setAid, Modifier.weight(1f))
        HexField("P2", state.p2, viewModel::setP2, Modifier.width(72.dp))
    }
    HexField(
        label = "APDUs (one per line, # for comments)",
        value = state.apdus,
        onValueChange = viewModel::setApdus,
        modifier = Modifier.fillMaxWidth(),
        singleLine = false,
    )
    PrimaryButton(
        onClick = viewModel::run,
        enabled = !state.isBusy && state.selectedReader != null,
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Open channel and send") }
}

@Composable
private fun LogCard(log: List<LogEntry>, onClear: () -> Unit) = FamocoCard(Modifier.fillMaxWidth()) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Log", style = MaterialTheme.typography.titleMedium, color = famoco.textHeading, modifier = Modifier.weight(1f))
        LinkButton(onClick = onClear) { Text("Clear") }
    }
    if (log.isEmpty()) Text("No exchange yet.", color = famoco.textMuted)
    SelectionContainer {
        Column(verticalArrangement = Arrangement.spacedBy(FamocoDimens.SpaceXs)) {
            log.forEach { LogLine(it) }
        }
    }
}

@Composable
private fun HexField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
) = OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    singleLine = singleLine,
    minLines = if (singleLine) 1 else 3,
    textStyle = mono(),
    shape = MaterialTheme.shapes.small,
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
    modifier = modifier,
)

@Composable
private fun LabeledValue(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = famoco.textMuted)
        Text(value, style = mono())
    }
}

@Composable
private fun LogLine(entry: LogEntry) {
    val color = when (entry.kind) {
        LogEntry.Kind.INFO -> famoco.textMuted
        LogEntry.Kind.COMMAND -> famoco.textLink
        LogEntry.Kind.RESPONSE -> famoco.textBody
        LogEntry.Kind.ERROR -> famoco.textDanger
    }
    val prefix = when (entry.kind) {
        LogEntry.Kind.COMMAND -> ">> "
        LogEntry.Kind.RESPONSE -> "<< "
        else -> ""
    }
    Text("${entry.time}  $prefix${entry.text}", style = mono(), color = color)
}

/** Hexadecimal data stays in a monospace font, for alignment and readability. */
@Composable
private fun mono(): TextStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)

private fun Boolean?.mark() = when (this) {
    true -> "✓"
    false -> "×"
    null -> "n/a" // Features only exist from Android 11.
}
