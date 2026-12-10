/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.omapi

import java.io.IOException

/** Base class of the errors raised by this sample on top of the [android.se.omapi] exceptions. */
open class OmapiException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** The OMAPI system service is not available on this device. */
class OmapiUnavailableException(message: String, cause: Throwable? = null) : OmapiException(message, cause)

/** No channel could be opened: all logical channels are in use, or the basic channel is not available. */
class ChannelUnavailableException(message: String) : OmapiException(message)

/**
 * Explains an exception thrown by [android.se.omapi] in terms of its most likely cause.
 *
 * The OMAPI specification uses standard Java exceptions with a precise meaning; mapping them is
 * the first step when troubleshooting an integration.
 */
fun describeOmapiError(error: Throwable): String {
    val detail = error.message?.let { " ($it)" }.orEmpty()
    return when (error) {
        is OmapiException -> error.message.orEmpty()

        is SecurityException ->
            "Access denied by the Secure Element access control$detail. The SE must hold an " +
                "access rule (ARA-M or ARF) for this AID and this app's signing certificate. " +
                "See docs/ACCESS_CONTROL.md."

        is NoSuchElementException ->
            "Applet not found: no applet with this AID could be selected on the Secure Element$detail."

        is IOException ->
            "Communication error with the Secure Element: it is absent, was removed, or an I/O " +
                "error occurred$detail. On some devices, a SELECT of an applet that is not " +
                "installed is also reported this way."

        is UnsupportedOperationException ->
            "Operation not supported by the Secure Element, e.g. logical channels or this P2 " +
                "value for SELECT$detail."

        is IllegalStateException ->
            "The OMAPI service is not connected, or the session/channel is already closed$detail."

        is IllegalArgumentException ->
            "Invalid argument$detail. Note that MANAGE CHANNEL and SELECT by DF name commands " +
                "cannot be sent with transmit(): use openLogicalChannel() to select an applet."

        else -> "${error.javaClass.simpleName}$detail"
    }
}
