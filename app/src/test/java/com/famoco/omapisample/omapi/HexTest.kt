/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.omapi

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class HexTest {

    @Test
    fun `encode produces upper-case hex`() {
        assertEquals("00A4FF7F", Hex.encode(byteArrayOf(0x00, 0xA4.toByte(), 0xFF.toByte(), 0x7F)))
    }

    @Test
    fun `encode inserts separator between bytes only`() {
        assertEquals("90:00", byteArrayOf(0x90.toByte(), 0x00).toHex(":"))
        assertEquals("", ByteArray(0).toHex(" "))
    }

    @Test
    fun `decode ignores case, spaces and colons`() {
        val expected = byteArrayOf(0x80.toByte(), 0xCA.toByte(), 0x9F.toByte(), 0x7F, 0x00)
        assertArrayEquals(expected, Hex.decode("80CA9F7F00"))
        assertArrayEquals(expected, Hex.decode("80 ca 9f 7f 00"))
        assertArrayEquals(expected, Hex.decode("80:CA:9F:7F:00"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `decode rejects odd length`() {
        Hex.decode("ABC")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `decode rejects non-hex characters`() {
        Hex.decode("0G")
    }
}
