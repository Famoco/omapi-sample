/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.famoco.omapisample.omapi.ChannelType
import com.famoco.omapisample.omapi.Hex
import com.famoco.omapisample.omapi.ReaderInfo
import com.famoco.omapisample.omapi.ResponseApdu
import com.famoco.omapisample.omapi.SecureElementClient
import com.famoco.omapisample.omapi.describeOmapiError
import com.famoco.omapisample.omapi.toHex
import com.famoco.omapisample.util.DeviceInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** State of the connection to the OMAPI system service. */
sealed interface ServiceState {
    data object Connecting : ServiceState
    data class Connected(val version: String) : ServiceState
    data class Unavailable(val reason: String) : ServiceState
}

/** One line of the on-screen log. */
data class LogEntry(val time: String, val kind: Kind, val text: String) {
    enum class Kind { INFO, COMMAND, RESPONSE, ERROR }
}

/** Ready-made examples to fill the form. */
enum class Preset(
    val label: String,
    val aid: String,
    val apdus: String,
    val channelType: ChannelType = ChannelType.LOGICAL,
) {
    /** Reads the Card Production Life Cycle data from the GlobalPlatform Issuer Security Domain. */
    CPLC(label = "ISD: GET CPLC", aid = "A000000151000000", apdus = "80CA9F7F00"),

    /** Selects the contactless payment directory; the answer is the FCI returned to SELECT. */
    PPSE(label = "Payment: PPSE", aid = "325041592E5359532E4444463031", apdus = ""),

    /**
     * NXP MIFARE SAM AV2 `SAM_GetRandom`: returns Le random bytes (here 8).
     *
     * A SAM is not a GlobalPlatform card: it has no applet to select and does not support
     * logical channels. It is therefore used through the basic channel, without AID. Select
     * the SAM reader first (its name depends on the device, e.g. `AT901` on the Famoco FX808).
     */
    SAM_AV2_GET_RANDOM(
        label = "SAM AV2: Get Random",
        aid = "",
        apdus = "# SAM_GetRandom, Le = 8 bytes\n8084000008",
        channelType = ChannelType.BASIC,
    ),

    /** Empty form for your own applet. */
    CUSTOM(label = "Custom", aid = "", apdus = ""),
}

/** Everything the screen displays. */
data class UiState(
    val service: ServiceState = ServiceState.Connecting,
    val deviceInfo: DeviceInfo? = null,
    val readers: List<ReaderInfo> = emptyList(),
    val selectedReader: String? = null,
    val channelType: ChannelType = ChannelType.LOGICAL,
    val aid: String = Preset.CPLC.aid,
    val p2: String = "00",
    val apdus: String = Preset.CPLC.apdus,
    val isBusy: Boolean = false,
    val log: List<LogEntry> = emptyList(),
)

/**
 * Drives the sample screen. All the OMAPI logic is delegated to [SecureElementClient]: this class
 * only validates the form, sequences the calls and logs the exchanges.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val client = SecureElementClient(application)

    private val _state = MutableStateFlow(UiState(deviceInfo = DeviceInfo.read(application)))
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        refresh()
    }

    /** (Re)connects to the OMAPI service and lists the readers. */
    fun refresh() = launchExclusive {
        _state.update { it.copy(service = ServiceState.Connecting) }
        try {
            val version = client.omapiVersion()
            val readers = client.readerInfos()
            _state.update { current ->
                current.copy(
                    service = ServiceState.Connected(version),
                    readers = readers,
                    // Keep the selection if still valid, else pick the first SE present.
                    selectedReader = current.selectedReader?.takeIf { name -> readers.any { it.name == name } }
                        ?: readers.firstOrNull { it.isSecureElementPresent }?.name,
                )
            }
            log(LogEntry.Kind.INFO, "OMAPI $version, ${readers.size} reader(s): ${readers.joinToString { it.name }}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val reason = describeOmapiError(e)
            _state.update { it.copy(service = ServiceState.Unavailable(reason), readers = emptyList()) }
            log(LogEntry.Kind.ERROR, reason)
        }
    }

    fun selectReader(name: String) = _state.update { it.copy(selectedReader = name) }
    fun setChannelType(type: ChannelType) = _state.update { it.copy(channelType = type) }
    fun setAid(value: String) = _state.update { it.copy(aid = value) }
    fun setP2(value: String) = _state.update { it.copy(p2 = value) }
    fun setApdus(value: String) = _state.update { it.copy(apdus = value) }
    fun clearLog() = _state.update { it.copy(log = emptyList()) }

    fun applyPreset(preset: Preset) = _state.update {
        it.copy(channelType = preset.channelType, aid = preset.aid, p2 = "00", apdus = preset.apdus)
    }

    /**
     * Opens a channel to the applet, sends each APDU of the script in order, and closes the channel.
     */
    fun run() {
        val form = _state.value
        val request = try {
            parseForm(form)
        } catch (e: IllegalArgumentException) {
            log(LogEntry.Kind.ERROR, e.message ?: "Invalid input")
            return
        }

        launchExclusive {
            val aidText = request.aid?.toHex() ?: "none"
            log(LogEntry.Kind.INFO, "${request.reader}: opening ${request.channelType.name.lowercase()} channel, AID=$aidText")
            try {
                client.withChannel(request.reader, request.aid, request.channelType, request.p2) { channel ->
                    channel.selectResponse?.let { select ->
                        log(LogEntry.Kind.RESPONSE, "SELECT: ${ResponseApdu(select)}")
                    }
                    for (command in request.commands) {
                        log(LogEntry.Kind.COMMAND, command.toHex(" "))
                        log(LogEntry.Kind.RESPONSE, ResponseApdu(channel.transmit(command)).toString())
                    }
                }
                log(LogEntry.Kind.INFO, "Channel closed")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log(LogEntry.Kind.ERROR, describeOmapiError(e))
            }
        }
    }

    override fun onCleared() {
        client.close()
    }

    private class Request(
        val reader: String,
        val channelType: ChannelType,
        val aid: ByteArray?,
        val p2: Byte,
        val commands: List<ByteArray>,
    )

    /** Validates the form. Script lines that are blank or start with `#` are ignored. */
    private fun parseForm(form: UiState): Request {
        val reader = requireNotNull(form.selectedReader) { "Select a reader first" }
        val aid = form.aid.takeIf { it.isNotBlank() }?.let { Hex.decode(it) }
        require(aid == null || aid.size in 5..16) { "An AID is 5 to 16 bytes long" }
        val p2 = Hex.decode(form.p2).singleOrNull() ?: throw IllegalArgumentException("P2 must be one byte")
        val commands = form.apdus.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { line -> Hex.decode(line).also { require(it.size >= 4) { "APDU too short: $line" } } }
        return Request(reader, form.channelType, aid, p2, commands)
    }

    /** Runs [block] unless an operation is already in progress, and flags the UI as busy meanwhile. */
    private fun launchExclusive(block: suspend () -> Unit) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                _state.update { it.copy(isBusy = false) }
            }
        }
    }

    /** Thread-safe: may be called from the OMAPI worker thread. */
    private fun log(kind: LogEntry.Kind, text: String) {
        val entry = LogEntry(LocalTime.now().format(TIME_FORMAT), kind, text)
        _state.update { it.copy(log = it.log + entry) }
    }

    private companion object {
        val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
    }
}
