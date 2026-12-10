/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.omapi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandApduTest {

    private fun CommandApdu.hex() = toBytes().toHex()

    @Test
    fun `case 1 is the header only`() {
        assertEquals("00700000", CommandApdu(0x00, 0x70, 0x00, 0x00).hex())
    }

    @Test
    fun `case 2 short encodes Le, 256 as 00`() {
        assertEquals("80CA9F7F00", CommandApdu.getData(0x9F7F).hex())
        assertEquals("00B0000010", CommandApdu(0x00, 0xB0, 0x00, 0x00, ne = 16).hex())
    }

    @Test
    fun `case 3 short encodes Lc and data`() {
        val apdu = CommandApdu(0x00, 0x20, 0x00, 0x01, Hex.decode("31323334"))
        assertEquals("002000010431323334", apdu.hex())
    }

    @Test
    fun `case 4 short encodes Lc, data and Le`() {
        val apdu = CommandApdu(0x80, 0x50, 0x00, 0x00, Hex.decode("0102030405060708"), ne = 256)
        assertEquals("80500000080102030405060708" + "00", apdu.hex())
    }

    @Test
    fun `case 2 extended when Le exceeds 256`() {
        val apdu = CommandApdu(0x00, 0xB0, 0x00, 0x00, ne = 0x0400)
        assertTrue(apdu.isExtended)
        assertEquals("00B00000" + "000400", apdu.hex())
        assertEquals("00B00000" + "000000", CommandApdu(0x00, 0xB0, 0x00, 0x00, ne = 65_536).hex())
    }

    @Test
    fun `case 3 and 4 extended when data exceeds 255 bytes`() {
        val data = ByteArray(300) { 0x11 }
        val case3 = CommandApdu(0x00, 0xD6, 0x00, 0x00, data).toBytes()
        assertEquals(4 + 3 + 300, case3.size)
        assertEquals("00D60000" + "00012C", case3.copyOfRange(0, 7).toHex())

        val case4 = CommandApdu(0x00, 0xD6, 0x00, 0x00, data, ne = 256).toBytes()
        assertEquals(4 + 3 + 300 + 2, case4.size)
        assertEquals("0100", case4.copyOfRange(case4.size - 2, case4.size).toHex())
    }

    @Test
    fun `short form is used up to the limits`() {
        assertFalse(CommandApdu(0x00, 0x00, 0x00, 0x00, ByteArray(255), ne = 256).isExtended)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects out of range header byte`() {
        CommandApdu(0x100, 0x00, 0x00, 0x00)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects Ne of zero`() {
        CommandApdu(0x00, 0x00, 0x00, 0x00, ne = 0)
    }

    @Test
    fun `data is defensively copied`() {
        val data = byteArrayOf(1, 2, 3)
        val apdu = CommandApdu(0x00, 0x00, 0x00, 0x00, data)
        data[0] = 9
        apdu.data[1] = 9
        assertEquals("00000000" + "03010203", apdu.hex())
    }
}
