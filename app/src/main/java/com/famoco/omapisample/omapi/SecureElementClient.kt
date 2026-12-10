/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.omapi

import android.content.Context
import android.se.omapi.Channel
import android.se.omapi.Reader
import android.se.omapi.SEService
import android.se.omapi.Session
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Coroutine-friendly wrapper around the Open Mobile API ([android.se.omapi]).
 *
 * The OMAPI object model is:
 *
 * ```
 * SEService ──► Reader (eSE1, SIM1, SD1…) ──► Session ──► Channel (basic or logical) ──► transmit(APDU)
 * ```
 *
 * This class takes care of the parts that are easy to get wrong:
 *
 * - **Asynchronous connection.** [SEService] binds to the system Secure Element service and
 *   reports readiness through a callback. [connect] turns it into a suspending call with a timeout,
 *   because the callback never fires on a device without an OMAPI service.
 * - **Threading.** Every OMAPI call is a blocking Binder call to the SE service, and APDU exchanges
 *   can take hundreds of milliseconds. All calls run on [ioDispatcher], never on the main thread.
 * - **Resource release.** Sessions and channels are scarce: a Secure Element typically supports
 *   only a few logical channels (often 3 or 4). [withChannel] always closes them, even on error.
 *
 * Typical usage:
 *
 * ```kotlin
 * val client = SecureElementClient(context)
 * val cplc = client.withChannel("eSE1", aid = Hex.decode("A000000151000000")) { channel ->
 *     channel.transmit(CommandApdu.getData(0x9F7F))
 * }
 * client.close()
 * ```
 *
 * Errors are reported with the exceptions documented by [android.se.omapi]; see
 * [describeOmapiError] to turn them into a readable diagnosis.
 *
 * @param context any context; only its application context is retained
 * @param ioDispatcher dispatcher used for the blocking OMAPI calls
 */
class SecureElementClient(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AutoCloseable {

    private val appContext = context.applicationContext
    private val connectionMutex = Mutex()

    @Volatile
    private var service: SEService? = null

    /** `true` once connected to the OMAPI service, and until [close] or a service crash. */
    val isConnected: Boolean
        get() = service?.isConnected == true

    /**
     * Connects to the OMAPI system service, or returns the existing connection.
     *
     * Safe to call concurrently and repeatedly: callers share one [SEService]. A stale
     * connection (for instance after the SE service process restarted) is replaced.
     *
     * @throws OmapiUnavailableException if the service does not answer within [timeoutMillis],
     * which usually means that the device has no OMAPI service.
     */
    suspend fun connect(timeoutMillis: Long = DEFAULT_CONNECT_TIMEOUT_MS): SEService = connectionMutex.withLock {
        service?.let { current ->
            if (current.isConnected) return current
            current.shutdownQuietly()
            service = null
        }

        val connected = CompletableDeferred<Unit>()
        // The listener is called once the binding to the SE service is established. It only
        // completes a deferred, so it can safely run directly on the calling (main) thread.
        val newService = SEService(appContext, Runnable::run) { connected.complete(Unit) }
        try {
            withTimeout(timeoutMillis) { connected.await() }
        } catch (e: TimeoutCancellationException) {
            newService.shutdownQuietly()
            throw OmapiUnavailableException(
                "The OMAPI service did not respond within $timeoutMillis ms. " +
                    "This device may not provide a Secure Element service.",
                e,
            )
        } catch (e: Throwable) {
            newService.shutdownQuietly()
            throw e
        }
        Log.i(TAG, "Connected to OMAPI service, version ${newService.version}")
        service = newService
        newService
    }

    /** Returns the version of the OMAPI specification implemented by the device, e.g. `"3.3"`. */
    suspend fun omapiVersion(): String = withContext(ioDispatcher) { connect().version }

    /**
     * Lists the Secure Element readers exposed by the device.
     *
     * Reader names follow the OMAPI convention: `eSE1`, `eSE2`… for embedded Secure Elements,
     * `SIM1`, `SIM2`… for UICCs, and `SD1`… for secure micro SD cards.
     */
    suspend fun readers(): List<Reader> = withContext(ioDispatcher) { connect().readers.toList() }

    /**
     * Describes every reader: whether a Secure Element is present and, if so, its ATR.
     *
     * Reading the ATR only requires opening a session: it is not subject to access control.
     * [ReaderInfo.atr] is `null` when the SE does not expose it (common for UICCs).
     */
    suspend fun readerInfos(): List<ReaderInfo> = withContext(ioDispatcher) {
        connect().readers.map { reader ->
            val present = reader.isSecureElementPresent
            val atr = if (present) {
                runCatching { reader.withSession { it.atr } }
                    .onFailure { Log.w(TAG, "Cannot read the ATR of ${reader.name}", it) }
                    .getOrNull()
            } else {
                null
            }
            ReaderInfo(reader.name, present, atr)
        }
    }

    /**
     * Opens a channel to an applet, runs [block] with it, then closes the channel and its session.
     *
     * The applet identified by [aid] is selected when the channel is opened; its answer to SELECT
     * is available from [Channel.getSelectResponse].
     *
     * @param readerName name of the reader, as returned by [readers]
     * @param aid AID of the applet to select; `null` selects the default applet (basic channel)
     * or opens a channel without selection, depending on the SE
     * @param channelType logical channel (recommended) or basic channel
     * @param p2 P2 byte of the SELECT command sent by OMAPI, `0x00` for "first or only occurrence"
     * @param block code to run with the open channel; called on [ioDispatcher]
     * @throws IllegalArgumentException if [readerName] does not exist
     * @throws java.io.IOException if the SE is absent or an I/O error occurs
     * @throws SecurityException if access control denies access to this applet
     * @throws java.util.NoSuchElementException if the applet is not found on the SE
     * @throws ChannelUnavailableException if no channel is available
     */
    suspend fun <T> withChannel(
        readerName: String,
        aid: ByteArray?,
        channelType: ChannelType = ChannelType.LOGICAL,
        p2: Byte = 0x00,
        block: (Channel) -> T,
    ): T = withContext(ioDispatcher) {
        val reader = connect().readers.firstOrNull { it.name == readerName }
            ?: throw IllegalArgumentException("Unknown reader \"$readerName\"")

        reader.withSession { session ->
            val channel = when (channelType) {
                ChannelType.LOGICAL -> session.openLogicalChannel(aid, p2)
                ChannelType.BASIC -> session.openBasicChannel(aid, p2)
            } ?: throw ChannelUnavailableException(
                when (channelType) {
                    ChannelType.LOGICAL -> "No logical channel available on $readerName."
                    ChannelType.BASIC -> "The basic channel of $readerName is busy or not available to apps."
                },
            )
            // android.se.omapi.Channel implements java.nio.channels.Channel, hence Closeable.
            channel.use(block)
        }
    }

    /**
     * Disconnects from the OMAPI service. All sessions and channels opened through it are closed.
     * The client can be reconnected afterwards with [connect].
     */
    override fun close() {
        service?.shutdownQuietly()
        service = null
    }

    private inline fun <T> Reader.withSession(block: (Session) -> T): T {
        val session = openSession()
        try {
            return block(session)
        } finally {
            session.close()
        }
    }

    private fun SEService.shutdownQuietly() {
        runCatching { shutdown() }.onFailure { Log.w(TAG, "SEService.shutdown() failed", it) }
    }

    companion object {
        private const val TAG = "SecureElementClient"

        /**
         * Default time to wait for the OMAPI service binding. The connection callback is
         * delivered through the main thread, so it can be delayed while the app starts up.
         */
        const val DEFAULT_CONNECT_TIMEOUT_MS = 10_000L
    }
}

/** Type of channel to open on a [Session]. */
enum class ChannelType {
    /**
     * Logical channel (channels 1 to 19). Preferred: several applications can talk to
     * different applets of the same SE at the same time.
     */
    LOGICAL,

    /**
     * Basic channel (channel 0). Shared by the whole device; most Secure Elements and
     * access control policies do not allow apps to use it.
     */
    BASIC,
}

/**
 * Description of a Secure Element reader.
 *
 * @property name reader name, e.g. `eSE1` or `SIM1`
 * @property isSecureElementPresent `false` for instance when no SIM card is inserted
 * @property atr Answer To Reset of the SE, `null` if unavailable
 */
class ReaderInfo(
    val name: String,
    val isSecureElementPresent: Boolean,
    val atr: ByteArray?,
)

/** Sends [command] on this channel and wraps the answer. */
fun Channel.transmit(command: CommandApdu): ResponseApdu = ResponseApdu(transmit(command.toBytes()))
