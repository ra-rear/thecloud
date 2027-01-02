package com.drdisagree.teledrive.presentation.preview.pdf

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.Inflater

internal data class PdfPageText(val pageIndex: Int, val text: String)

internal data class PdfSearchMatch(val pageIndex: Int, val count: Int)

private const val MAX_SEARCH_FILE_BYTES = 25L * 1024L * 1024L
private const val MAX_INFLATED_STREAM_BYTES = 4 * 1024 * 1024

private val BYTES_BT = "BT".toByteArray()
private val BYTES_OBJ = " obj".toByteArray()
private val BYTES_ENDOBJ = "endobj".toByteArray()
private val BYTES_STREAM = "stream".toByteArray()
private val BYTES_ENDSTREAM = "endstream".toByteArray()
private val BYTES_FLATE = "/FlateDecode".toByteArray()

private val MULTI_SPACE_REGEX = Regex("[ \\t]+")
private val TRIM_NEWLINE_REGEX = Regex(" *\\n *")
private val MULTI_NEWLINE_REGEX = Regex("\\n{3,}")

/**
 * Pure-Kotlin, zero-dependency PDF text extractor for fast in-app search.
 * Capped to avoid OOM on giant or binary-heavy PDFs.
 */
internal fun extractPdfPages(path: String, maxPageCount: Int): List<PdfPageText> {
    val file = File(path)
    if (!file.isFile || file.length() > MAX_SEARCH_FILE_BYTES || maxPageCount <= 0) return emptyList()
    val data = runCatching { file.readBytes() }.getOrNull() ?: return emptyList()
    val objects = parseObjects(data)
    val streams = mutableListOf<Pair<Int, String>>()
    for ((num, body) in objects) {
        val raw = streamData(body) ?: continue
        val decoded = decodeStream(body, raw)
        if (!containsBytes(decoded, BYTES_BT)) continue
        val text = cleanup(extractText(decoded))
        if (text.isNotBlank()) streams.add(num to text)
    }
    streams.sortBy { it.first }
    return streams.mapIndexed { i, (_, text) ->
        PdfPageText(pageIndex = i.coerceAtMost(maxPageCount - 1), text = text)
    }
}

internal fun findPdfMatches(pages: List<PdfPageText>, query: String): List<PdfSearchMatch> {
    val q = query.trim()
    if (q.isEmpty() || pages.isEmpty()) return emptyList()
    val qLower = q.lowercase()
    val countsByPage = linkedMapOf<Int, Int>()
    for (page in pages) {
        val hay = page.text.lowercase()
        var idx = 0
        var count = 0
        while (true) {
            val found = hay.indexOf(qLower, idx)
            if (found < 0) break
            count++
            idx = found + qLower.length
        }
        if (count > 0) {
            countsByPage[page.pageIndex] = (countsByPage[page.pageIndex] ?: 0) + count
        }
    }
    return countsByPage.entries.map { PdfSearchMatch(it.key, it.value) }
}

private fun containsBytes(hay: ByteArray, needle: ByteArray): Boolean = indexOfBytes(hay, needle, 0) >= 0

private fun indexOfBytes(hay: ByteArray, needle: ByteArray, start: Int): Int {
    if (needle.isEmpty() || hay.size < needle.size) return -1
    outer@ for (i in start..(hay.size - needle.size)) {
        for (j in needle.indices) if (hay[i + j] != needle[j]) continue@outer
        return i
    }
    return -1
}

private fun lastIndexOfBytes(hay: ByteArray, needle: ByteArray): Int {
    if (needle.isEmpty() || hay.size < needle.size) return -1
    outer@ for (i in (hay.size - needle.size) downTo 0) {
        for (j in needle.indices) if (hay[i + j] != needle[j]) continue@outer
        return i
    }
    return -1
}

private fun isSpace(b: Byte): Boolean =
    b == ' '.code.toByte() || b == '\t'.code.toByte() || b == '\r'.code.toByte() ||
        b == '\n'.code.toByte() || b == 12.toByte() || b == 0.toByte()

private fun parseObjects(data: ByteArray): Map<Int, ByteArray> {
    val map = linkedMapOf<Int, ByteArray>()
    var i = 0
    while (i < data.size) {
        val pos = indexOfBytes(data, BYTES_OBJ, i)
        if (pos < 0) break
        var q = pos
        while (q > 0 && isSpace(data[q - 1])) q--
        while (q > 0 && data[q - 1].toInt().toChar().isDigit()) q--
        while (q > 0 && isSpace(data[q - 1])) q--
        val numEnd = q
        while (q > 0 && data[q - 1].toInt().toChar().isDigit()) q--
        val numStart = q
        if (numStart < numEnd) {
            val num = String(data, numStart, numEnd - numStart).trim().toIntOrNull()
            if (num != null) {
                val bodyStart = pos + 4
                val end = indexOfBytes(data, BYTES_ENDOBJ, bodyStart).let { if (it < 0) data.size else it }
                map[num] = data.copyOfRange(bodyStart, end)
                i = (end + 6).coerceAtLeast(i + 1)
                continue
            }
        }
        i = pos + 4
    }
    return map
}

private fun streamData(body: ByteArray): ByteArray? {
    val sp = indexOfBytes(body, BYTES_STREAM, 0)
    if (sp < 0) return null
    var start = sp + 6
    if (start < body.size && body[start] == '\r'.code.toByte()) start++
    if (start < body.size && body[start] == '\n'.code.toByte()) start++
    val ep = lastIndexOfBytes(body, BYTES_ENDSTREAM)
    if (ep <= start) return null
    return body.copyOfRange(start, ep)
}

private fun decodeStream(body: ByteArray, raw: ByteArray): ByteArray {
    val dictEnd = indexOfBytes(body, BYTES_STREAM, 0).let { if (it < 0) body.size else it }
    val dict = body.copyOfRange(0, dictEnd)
    if (!containsBytes(dict, BYTES_FLATE)) return raw
    val inflater = Inflater()
    return try {
        inflater.setInput(raw)
        val out = ByteArrayOutputStream(minOf(raw.size * 2, 16 * 1024))
        val buf = ByteArray(4096)
        while (!inflater.finished() && !inflater.needsInput() && out.size() < MAX_INFLATED_STREAM_BYTES) {
            val n = inflater.inflate(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
        }
        out.toByteArray()
    } catch (_: Exception) {
        raw
    } finally {
        inflater.end()
    }
}

private fun extractText(content: ByteArray): String {
    val out = StringBuilder()
    var i = 0
    while (i < content.size) {
        val b = content[i].toInt() and 0xFF
        when {
            b == '('.code -> {
                val (s, next) = readLiteral(content, i)
                out.append(s)
                i = next
            }
            b == '<'.code && content.getOrNull(i + 1)?.toInt()?.and(0xFF) != '<'.code -> {
                val (s, next) = readHex(content, i)
                out.append(s)
                i = next
            }
            b.toChar().isLetter() -> {
                val start = i
                while (i < content.size && (content[i].toInt() and 0xFF).toChar().isLetter()) i++
                val op = String(content, start, i - start)
                if (op == "Td" || op == "TD" || op == "T*" || op == "ET" || op == "'" || op == "\"") {
                    out.append('\n')
                }
            }
            b == '-'.code || b.toChar().isDigit() -> {
                var j = i
                if (content[j].toInt().toChar() == '-') j++
                while (j < content.size) {
                    val c = (content[j].toInt() and 0xFF).toChar()
                    if (c.isDigit() || c == '.') j++ else break
                }
                val num = String(content, i, j - i).toDoubleOrNull()
                if (num != null && num < -180.0) out.append(' ')
                i = j
            }
            else -> i++
        }
    }
    return out.toString()
}

private fun readLiteral(content: ByteArray, start: Int): Pair<String, Int> {
    val out = StringBuilder()
    var i = start + 1
    var depth = 1
    while (i < content.size && depth > 0) {
        val b = content[i].toInt() and 0xFF
        when (b) {
            '\\'.code -> {
                if (i + 1 < content.size) {
                    val n = content[i + 1].toInt() and 0xFF
                    when (n) {
                        'n'.code -> { out.append('\n'); i += 2 }
                        'r'.code -> { out.append('\r'); i += 2 }
                        't'.code -> { out.append('\t'); i += 2 }
                        'b'.code -> { out.append('\b'); i += 2 }
                        'f'.code -> { out.append('\u000c'); i += 2 }
                        '('.code, ')'.code, '\\'.code -> { out.append(n.toChar()); i += 2 }
                        in '0'.code..'7'.code -> {
                            var j = i + 1
                            var valOct = 0
                            var digits = 0
                            while (j < content.size && digits < 3 && (content[j].toInt() and 0xFF) in '0'.code..'7'.code) {
                                valOct = valOct * 8 + ((content[j].toInt() and 0xFF) - '0'.code)
                                j++
                                digits++
                            }
                            out.append(valOct.toChar())
                            i = j
                        }
                        '\r'.code -> {
                            i += 2
                            if (i < content.size && (content[i].toInt() and 0xFF) == '\n'.code) i++
                        }
                        '\n'.code -> i += 2
                        else -> { out.append(n.toChar()); i += 2 }
                    }
                } else i++
            }
            '('.code -> { depth++; out.append('('); i++ }
            ')'.code -> { depth--; if (depth > 0) out.append(')'); i++ }
            else -> { out.append(b.toChar()); i++ }
        }
    }
    return out.toString() to i
}

private fun readHex(content: ByteArray, start: Int): Pair<String, Int> {
    var i = start + 1
    val sb = StringBuilder()
    while (i < content.size) {
        val b = content[i].toInt() and 0xFF
        if (b == '>'.code) { i++; break }
        val c = b.toChar()
        if (!c.isWhitespace()) sb.append(c)
        i++
    }
    val hex = sb.toString()
    val out = StringBuilder(hex.length / 2)
    var j = 0
    while (j + 1 < hex.length) {
        hex.substring(j, j + 2).toIntOrNull(16)?.let { out.append(it.toChar()) }
        j += 2
    }
    return out.toString() to i
}

private fun cleanup(s: String): String =
    s.replace('\u0000', ' ')
        .replace("\r", "\n")
        .replace(MULTI_SPACE_REGEX, " ")
        .replace(TRIM_NEWLINE_REGEX, "\n")
        .replace(MULTI_NEWLINE_REGEX, "\n\n")
        .trim()
