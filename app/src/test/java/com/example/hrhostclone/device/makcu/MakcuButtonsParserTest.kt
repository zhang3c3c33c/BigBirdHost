package com.example.hrhostclone.device.makcu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MakcuButtonsParserTest {
    private val options = MakcuButtonsParser.Options(
        allowBareButtonsToken = true,
        strictBinaryZeroGuard = true,
    )

    @Test
    fun v2ZeroMask_releasesHeldButton() {
        val state = MakcuButtonsParser.State()
        val press = byteArrayOf(0x50, 0x02, 0x01, 0x00, 0x01)
        val release = byteArrayOf(0x50, 0x02, 0x01, 0x00, 0x00)

        assertEquals(1, MakcuButtonsParser.parse(state, press, press.size, options)?.mask)
        assertEquals(0, MakcuButtonsParser.parse(state, release, release.size, options)?.mask)
    }

    @Test
    fun fragmentedTextFrame_isBufferedUntilComplete() {
        val state = MakcuButtonsParser.State()

        assertNull(MakcuButtonsParser.parse(state, "km.but".toByteArray(), 6, options))
        assertEquals(2, MakcuButtonsParser.parse(state, "tons(2)".toByteArray(), 7, options)?.mask)
    }

    @Test
    fun perButtonEvents_keepSnapshotAcrossMessages() {
        val state = MakcuButtonsParser.State()
        val left = "left=1".toByteArray()
        val right = "right=1".toByteArray()
        val releaseLeft = "left=0".toByteArray()

        assertEquals(1, MakcuButtonsParser.parse(state, left, left.size, options)?.mask)
        assertEquals(3, MakcuButtonsParser.parse(state, right, right.size, options)?.mask)
        assertEquals(2, MakcuButtonsParser.parse(state, releaseLeft, releaseLeft.size, options)?.mask)
    }
}
