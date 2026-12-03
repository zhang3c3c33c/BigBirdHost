package com.example.hrhostclone.device.kmbox

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KmboxProtocolTest {
    @Test
    fun header_usesLittleEndianWireOrder() {
        val header = KmboxProtocol.buildHeader(0x11223344, 0x55667788, 1, 0x10203040)

        assertArrayEquals(byteArrayOf(0x44, 0x33, 0x22, 0x11), header.copyOfRange(0, 4))
        assertArrayEquals(byteArrayOf(0x40, 0x30, 0x20, 0x10), header.copyOfRange(12, 16))
    }

    @Test
    fun connectReply_readsRandomValueFromSecondWord() {
        val reply = byteArrayOf(1, 2, 3, 4, 0x44, 0x33, 0x22, 0x11)

        assertEquals(0x11223344, KmboxProtocol.parseConnectReply(reply, reply.size))
        assertNull(KmboxProtocol.parseConnectReply(reply, 7))
    }
}
