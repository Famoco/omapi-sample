/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.omapi

/**
 * Minimal hexadecimal encoder/decoder used to display and parse APDUs and AIDs.
 */
object Hex {

    private const val DIGITS = "0123456789ABCDEF"

    /** Encodes [bytes] as upper-case hexadecimal, optionally separating each byte with [separator]. */
    fun encode(bytes: ByteArray, separator: String = ""): String = buildString(bytes.size * (2 + separator.length)) {
        bytes.forEachIndexed { index, byte ->
            if (index > 0) append(separator)
            val value = byte.toInt() and 0xFF
            append(DIGITS[value ushr 4])
            append(DIGITS[value and 0x0F])
        }
    }

    /**
     * Decodes a hexadecimal string. Whitespace and `:` separators are ignored, so
     * `"00 A4 04 00"`, `"00:A4:04:00"` and `"00a40400"` are all accepted.
     *
     * @throws IllegalArgumentException if the string contains a non-hex character or an odd
     * number of digits.
     */
    fun decode(hex: String): ByteArray {
        val clean = hex.filterNot { it.isWhitespace() || it == ':' }
        require(clean.length % 2 == 0) { "Odd number of hex digits in \"$hex\"" }
        return ByteArray(clean.length / 2) { i ->
            val high = Character.digit(clean[2 * i], 16)
            val low = Character.digit(clean[2 * i + 1], 16)
            require(high >= 0 && low >= 0) { "Invalid hex character in \"$hex\"" }
            ((high shl 4) or low).toByte()
        }
    }
}

/** Shorthand for [Hex.encode]. */
fun ByteArray.toHex(separator: String = ""): String = Hex.encode(this, separator)
