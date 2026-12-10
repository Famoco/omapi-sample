/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.omapi

/**
 * An ISO/IEC 7816-4 response APDU: an optional data field followed by the two status bytes
 * SW1 SW2.
 *
 * @param bytes the raw response, as returned by [android.se.omapi.Channel.transmit] or
 * [android.se.omapi.Channel.getSelectResponse]
 * @throws IllegalArgumentException if [bytes] is shorter than the two status bytes
 */
class ResponseApdu(bytes: ByteArray) {

    private val raw: ByteArray = bytes.copyOf()

    init {
        require(raw.size >= 2) { "A response APDU holds at least SW1 SW2, got ${raw.size} byte(s)" }
    }

    /** The response data field, without the status word. */
    val data: ByteArray get() = raw.copyOfRange(0, raw.size - 2)

    val sw1: Int get() = raw[raw.size - 2].toInt() and 0xFF
    val sw2: Int get() = raw[raw.size - 1].toInt() and 0xFF

    /** The status word, e.g. `0x9000`. */
    val sw: Int get() = (sw1 shl 8) or sw2

    /** `true` if the command completed successfully (SW = 9000). */
    val isSuccess: Boolean get() = sw == StatusWords.SUCCESS

    /** A copy of the full response, data and status word. */
    fun toBytes(): ByteArray = raw.copyOf()

    override fun toString(): String = buildString {
        if (raw.size > 2) append(data.toHex(" ")).append("  ")
        append("SW=%04X (%s)".format(sw, StatusWords.describe(sw)))
    }
}

/** Human-readable descriptions of the most common ISO/IEC 7816-4 and GlobalPlatform status words. */
object StatusWords {

    const val SUCCESS = 0x9000

    private val KNOWN = mapOf(
        0x9000 to "Success",
        0x6281 to "Part of returned data may be corrupted",
        0x6282 to "End of file reached before reading Le bytes",
        0x6283 to "Selected file or application invalidated",
        0x6700 to "Wrong length",
        0x6881 to "Logical channel not supported",
        0x6882 to "Secure messaging not supported",
        0x6982 to "Security status not satisfied",
        0x6983 to "Authentication method blocked",
        0x6984 to "Reference data not usable",
        0x6985 to "Conditions of use not satisfied",
        0x6986 to "Command not allowed",
        0x6999 to "Applet selection failed",
        0x6A80 to "Incorrect parameters in the data field",
        0x6A81 to "Function not supported",
        0x6A82 to "File or application not found",
        0x6A84 to "Not enough memory space",
        0x6A86 to "Incorrect parameters P1-P2",
        0x6A88 to "Referenced data not found",
        0x6B00 to "Wrong parameters P1-P2",
        0x6D00 to "Instruction not supported",
        0x6E00 to "Class not supported",
        0x6F00 to "No precise diagnosis",
    )

    /** Returns a short description of [sw], or `"Unknown status"` if it is not a common one. */
    fun describe(sw: Int): String {
        KNOWN[sw]?.let { return it }
        val sw1 = sw ushr 8
        val sw2 = sw and 0xFF
        return when {
            sw1 == 0x61 -> "$sw2 more byte(s) available (GET RESPONSE)"
            sw1 == 0x6C -> "Wrong Le, exact length is $sw2"
            sw1 == 0x63 && sw2 and 0xF0 == 0xC0 -> "Verification failed, ${sw2 and 0x0F} retry(ies) left"
            sw1 == 0x62 || sw1 == 0x63 -> "Warning"
            else -> "Unknown status"
        }
    }
}
