package com.example.hrhostclone.device.kmbox

import java.nio.ByteBuffer
import java.nio.ByteOrder

object KmboxProtocol {
    fun buildHeader(mac: Int, rand: Int, indexpts: Int, cmd: Int): ByteArray =
        ByteBuffer.allocate(16)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putInt(mac)
            .putInt(rand)
            .putInt(indexpts)
            .putInt(cmd)
            .array()

    fun buildPacket(mac: Int, rand: Int, indexpts: Int, cmd: Int, payload: ByteArray): ByteArray {
        val header = buildHeader(mac, rand, indexpts, cmd)
        return ByteBuffer.allocate(header.size + payload.size)
            .order(ByteOrder.LITTLE_ENDIAN)
            .put(header)
            .put(payload)
            .array()
    }

    fun parseConnectReply(data: ByteArray, length: Int): Int? {
        if (length < 8 || data.size < 8) return null
        return ByteBuffer.wrap(data, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
    }
}
