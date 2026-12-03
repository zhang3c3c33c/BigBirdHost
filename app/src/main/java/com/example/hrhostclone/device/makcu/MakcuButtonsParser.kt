package com.example.hrhostclone.device.makcu

import java.io.ByteArrayOutputStream

object MakcuButtonsParser {
    data class Options(
        val allowBareButtonsToken: Boolean,
        val strictBinaryZeroGuard: Boolean,
    )

    class State {
        internal val pendingBytes = ByteArrayOutputStream()
        internal var snapshotMaskCache: Int = 0
    }

    data class Result(
        val mask: Int,
        val source: String,
        val dataPreview: ByteArray,
    )

    private val buttonsCallRegex = Regex(
        """(?:k[mM]\.|[mM]\.)?buttons\(\s*([0-9a-fbx]+)\s*\)""",
        RegexOption.IGNORE_CASE,
    )
    private val buttonsKvRegex = Regex(
        """(?:k[mM]\.|[mM]\.)?buttons\s*[:=]\s*([0-9a-fbx]+)""",
        RegexOption.IGNORE_CASE,
    )
    private val buttonAliasRegexes = listOf(
        0x01 to Regex("""(?:km\.|kM\.|m\.|M\.)?(?:left|lbutton)\s*[:=\(]\s*([01])\s*\)?""", RegexOption.IGNORE_CASE),
        0x02 to Regex("""(?:km\.|kM\.|m\.|M\.)?(?:right|rbutton)\s*[:=\(]\s*([01])\s*\)?""", RegexOption.IGNORE_CASE),
        0x04 to Regex("""(?:km\.|kM\.|m\.|M\.)?(?:middle|mbutton)\s*[:=\(]\s*([01])\s*\)?""", RegexOption.IGNORE_CASE),
        0x08 to Regex("""(?:km\.|kM\.|m\.|M\.)?(?:side1|x1|xbutton1)\s*[:=\(]\s*([01])\s*\)?""", RegexOption.IGNORE_CASE),
        0x10 to Regex("""(?:km\.|kM\.|m\.|M\.)?(?:side2|x2|xbutton2)\s*[:=\(]\s*([01])\s*\)?""", RegexOption.IGNORE_CASE),
    )
    private val binaryTokens = listOf("km.buttons", "kM.buttons", "m.buttons", "M.buttons")
        .map { it.toByteArray(Charsets.US_ASCII) }
    private val bareButtonsToken = "buttons".toByteArray(Charsets.US_ASCII)

    fun reset(state: State) {
        state.snapshotMaskCache = 0
        state.pendingBytes.reset()
    }

    fun parse(state: State, buffer: ByteArray, count: Int, options: Options): Result? {
        if (count > 0) state.pendingBytes.write(buffer, 0, count)
        val data = state.pendingBytes.toByteArray()
        if (data.isEmpty()) return null

        fun emit(mask: Int, consumed: Int, source: String): Result {
            trimPending(state, data, consumed)
            return Result(mask and 0xFFFF, source, data.copyOf())
        }

        parseV2ButtonsFrame(data)?.let { return emit(it.first, it.second, "v2") }
        val text = data.toString(Charsets.ISO_8859_1)
        buttonsCallRegex.findAll(text).lastOrNull()?.let { match ->
            parseMaskToken(match.groupValues.getOrNull(1))?.let { return emit(it, match.range.last + 1, "text()") }
        }
        buttonsKvRegex.findAll(text).lastOrNull()?.let { match ->
            parseMaskToken(match.groupValues.getOrNull(1))?.let { return emit(it, match.range.last + 1, "text:=") }
        }
        parsePerButtonEvents(text, state)?.let { return emit(it.first, it.second, "event") }
        parseBinaryAfterButtonsToken(data, options.allowBareButtonsToken)?.let { return emit(it.first, it.second, "token") }
        parseBinaryButtonsFrameStrict(data, options.strictBinaryZeroGuard)?.let { return emit(it.first, it.second, "binary") }
        parseHidStyleButtonsReport(data)?.let { return emit(it.first, it.second, "hid") }

        if (data.size > 64) trimPending(state, data, data.size - 64)
        return null
    }

    private fun parsePerButtonEvents(text: String, state: State): Pair<Int, Int>? {
        var consumed = -1
        var matched = false
        buttonAliasRegexes.forEach { (bit, regex) ->
            regex.findAll(text).forEach { match ->
                matched = true
                state.snapshotMaskCache = if (match.groupValues.getOrNull(1) == "1") {
                    state.snapshotMaskCache or bit
                } else {
                    state.snapshotMaskCache and bit.inv()
                }
                consumed = maxOf(consumed, match.range.last + 1)
            }
        }
        return if (matched && consumed > 0) (state.snapshotMaskCache and 0x1F) to consumed else null
    }

    private fun parseBinaryAfterButtonsToken(data: ByteArray, allowBareToken: Boolean): Pair<Int, Int>? {
        val tokens = if (allowBareToken) binaryTokens + bareButtonsToken else binaryTokens
        tokens.forEach { token ->
            val tokenIndex = indexOf(data, token)
            if (tokenIndex < 0) return@forEach
            val nextIndex = tokenIndex + token.size
            if (nextIndex >= data.size) return@forEach
            val value = data[nextIndex].toInt() and 0xFF
            if (value <= 0x1F) return value to (nextIndex + 1)
        }
        return null
    }

    private fun parseBinaryButtonsFrameStrict(data: ByteArray, strictZeroGuard: Boolean): Pair<Int, Int>? {
        for (index in 0 until (data.size - 2)) {
            if ((data[index].toInt() and 0xFF) != BUTTONS_COMMAND) continue
            val previous = if (index > 0) data[index - 1].toInt() and 0xFF else -1
            if (!(index == 0 || previous == 0x0A || previous == 0x0D || previous == 0x3E || previous < 0x20)) continue
            val low = data[index + 1].toInt() and 0xFF
            val high = data[index + 2].toInt() and 0xFF
            if (high != 0 || low !in 0..0x1F) continue
            if (strictZeroGuard && low == 0) {
                val next = if (index + 3 < data.size) data[index + 3].toInt() and 0xFF else 0x0A
                if (!(index + 3 >= data.size || next == 0x02 || next == 0x0A || next == 0x0D || next == 0x3E || next < 0x20)) continue
            }
            return low to (index + 3)
        }
        return null
    }

    private fun parseHidStyleButtonsReport(data: ByteArray): Pair<Int, Int>? {
        if (data.size < 4) return null
        val start = (data.size - 32).coerceAtLeast(0)
        for (index in (data.size - 4) downTo start) {
            val first = data[index].toInt() and 0xFF
            if (first !in 0..0x1F) continue
            val tail = IntArray(3) { data[index + it + 1].toInt() and 0xFF }
            if (tail.all { it in 0x20..0x7E }) continue
            if ((tail[0] == 0x3E && tail[1] == 0x3E) || (tail[1] == 0x3E && tail[2] == 0x3E)) continue
            if ((first == 0x0A || first == 0x0D || first == 0x09) && tail.any { it in 0x20..0x7E }) continue
            return first to (index + 4)
        }
        return null
    }

    private fun parseV2ButtonsFrame(data: ByteArray): Pair<Int, Int>? {
        var index = 0
        while (index + 4 <= data.size) {
            if ((data[index].toInt() and 0xFF) != FRAME_HEAD) {
                index++
                continue
            }
            val command = data[index + 1].toInt() and 0xFF
            val length = (data[index + 2].toInt() and 0xFF) or ((data[index + 3].toInt() and 0xFF) shl 8)
            if (length > 1024) {
                index++
                continue
            }
            val frameEnd = index + 4 + length
            if (frameEnd > data.size) return null
            if (command == BUTTONS_COMMAND && length > 0) {
                val first = data[index + 4].toInt() and 0xFF
                val second = if (length > 1) data[index + 5].toInt() and 0xFF else 0
                val configAck = length >= 2 && first in 0..2 && second in 1..255
                if (!configAck && length == 1 && first <= 0x1F) return first to frameEnd
                if (!configAck && length >= 2) {
                    val mask = (first or (second shl 8)) and 0xFFFF
                    if ((second == 0 && first <= 0x1F) || (mask != 0 && (second == 0 || first == 0))) return mask to frameEnd
                }
            }
            index = frameEnd
        }
        return null
    }

    private fun trimPending(state: State, data: ByteArray, consumed: Int) {
        val safe = consumed.coerceIn(0, data.size)
        state.pendingBytes.reset()
        if (safe < data.size) state.pendingBytes.write(data, safe, data.size - safe)
    }

    private fun indexOf(source: ByteArray, target: ByteArray): Int {
        if (target.isEmpty() || source.size < target.size) return -1
        for (start in 0..(source.size - target.size)) {
            if (target.indices.all { source[start + it] == target[it] }) return start
        }
        return -1
    }

    private fun parseMaskToken(raw: String?): Int? {
        val token = raw?.trim()?.lowercase()?.ifBlank { return null } ?: return null
        return when {
            token.startsWith("0x") -> token.removePrefix("0x").toIntOrNull(16)
            token.startsWith("0b") -> token.removePrefix("0b").toIntOrNull(2)
            token.any { it in 'a'..'f' } -> token.toIntOrNull(16)
            else -> token.toIntOrNull()
        }
    }

    private const val FRAME_HEAD = 0x50
    private const val BUTTONS_COMMAND = 0x02
}
