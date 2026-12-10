/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.omapi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponseApduTest {

    @Test
    fun `splits data and status word`() {
        val response = ResponseApdu(Hex.decode("0102039000"))
        assertEquals("010203", response.data.toHex())
        assertEquals(0x90, response.sw1)
        assertEquals(0x00, response.sw2)
        assertEquals(0x9000, response.sw)
        assertTrue(response.isSuccess)
    }

    @Test
    fun `status word only`() {
        val response = ResponseApdu(Hex.decode("6A82"))
        assertEquals(0, response.data.size)
        assertFalse(response.isSuccess)
        assertEquals("SW=6A82 (File or application not found)", response.toString())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects responses without status word`() {
        ResponseApdu(byteArrayOf(0x90.toByte()))
    }

    @Test
    fun `describes parameterized status words`() {
        assertEquals("16 more byte(s) available (GET RESPONSE)", StatusWords.describe(0x6110))
        assertEquals("Wrong Le, exact length is 32", StatusWords.describe(0x6C20))
        assertEquals("Verification failed, 2 retry(ies) left", StatusWords.describe(0x63C2))
        assertEquals("Unknown status", StatusWords.describe(0x1234))
    }
}
