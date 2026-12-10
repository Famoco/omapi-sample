/*
 * Copyright 2026 Famoco
 * SPDX-License-Identifier: Apache-2.0
 */
package com.famoco.omapisample.omapi

/**
 * An ISO/IEC 7816-4 command APDU.
 *
 * Builds the four APDU cases, in short or extended length form depending on the size of
 * [data] and [ne]:
 *
 * | Case | Contents                  |
 * |------|---------------------------|
 * | 1    | CLA INS P1 P2             |
 * | 2    | CLA INS P1 P2 Le          |
 * | 3    | CLA INS P1 P2 Lc Data     |
 * | 4    | CLA INS P1 P2 Lc Data Le  |
 *
 * Note that, with OMAPI, applet selection is performed by
 * [android.se.omapi.Session.openLogicalChannel] / [android.se.omapi.Session.openBasicChannel]:
 * the OMAPI service rejects `SELECT by DF name` and `MANAGE CHANNEL` commands sent through
 * [android.se.omapi.Channel.transmit]. It also sets the logical channel number in the CLA
 * byte, so commands can be built with the channel bits set to 0.
 *
 * @property cla class byte (0x00..0xFF)
 * @property ins instruction byte (0x00..0xFF)
 * @property p1 first parameter (0x00..0xFF)
 * @property p2 second parameter (0x00..0xFF)
 * @property data command data field, empty if absent (at most 65 535 bytes)
 * @property ne maximum number of response bytes expected, `null` if no Le field (1..65 536)
 */
class CommandApdu(
    val cla: Int,
    val ins: Int,
    val p1: Int,
    val p2: Int,
    data: ByteArray = ByteArray(0),
    val ne: Int? = null,
) {
    private val dataField: ByteArray = data.copyOf()

    /** A copy of the command data field. */
    val data: ByteArray get() = dataField.copyOf()

    init {
        require(cla in BYTE_RANGE) { "CLA out of range: $cla" }
        require(ins in BYTE_RANGE) { "INS out of range: $ins" }
        require(p1 in BYTE_RANGE) { "P1 out of range: $p1" }
        require(p2 in BYTE_RANGE) { "P2 out of range: $p2" }
        require(dataField.size <= MAX_EXTENDED_LENGTH - 1) { "Data too long: ${dataField.size} bytes" }
        require(ne == null || ne in 1..MAX_EXTENDED_LENGTH) { "Ne out of range: $ne" }
    }

    /** `true` if this command needs the extended length encoding. */
    val isExtended: Boolean
        get() = dataField.size > MAX_SHORT_LC || (ne != null && ne > MAX_SHORT_LENGTH)

    /** Serializes the command as it is sent to the Secure Element. */
    fun toBytes(): ByteArray {
        val out = ArrayList<Byte>(HEADER_SIZE + dataField.size + 5)
        out += cla.toByte()
        out += ins.toByte()
        out += p1.toByte()
        out += p2.toByte()

        val extended = isExtended
        if (dataField.isNotEmpty()) {
            if (extended) {
                out += 0x00
                out += (dataField.size ushr 8).toByte()
                out += dataField.size.toByte()
            } else {
                out += dataField.size.toByte()
            }
            dataField.forEach { out += it }
        }
        ne?.let { expected ->
            if (extended) {
                // In case 2E the Le field is preceded by a 0x00 byte; in case 4E the Lc
                // field already starts with it. 65 536 is encoded as 0x0000.
                if (dataField.isEmpty()) out += 0x00
                val le = if (expected == MAX_EXTENDED_LENGTH) 0 else expected
                out += (le ushr 8).toByte()
                out += le.toByte()
            } else {
                // 256 is encoded as 0x00.
                out += (if (expected == MAX_SHORT_LENGTH) 0 else expected).toByte()
            }
        }
        return out.toByteArray()
    }

    override fun toString(): String = toBytes().toHex(" ")

    companion object {
        private val BYTE_RANGE = 0x00..0xFF
        private const val HEADER_SIZE = 4
        private const val MAX_SHORT_LC = 255
        private const val MAX_SHORT_LENGTH = 256
        private const val MAX_EXTENDED_LENGTH = 65_536

        /**
         * GlobalPlatform `GET DATA` command, e.g. `getData(0x9F7F)` reads the CPLC
         * (Card Production Life Cycle) data from the Issuer Security Domain.
         */
        fun getData(tag: Int, cla: Int = 0x80): CommandApdu =
            CommandApdu(cla, 0xCA, (tag ushr 8) and 0xFF, tag and 0xFF, ne = MAX_SHORT_LENGTH)
    }
}
