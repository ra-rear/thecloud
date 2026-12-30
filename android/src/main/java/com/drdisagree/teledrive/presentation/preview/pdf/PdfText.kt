package com.drdisagree.teledrive.presentation.preview.pdf

import java.io.File
import java.util.zip.Inflater

internal data class PdfPageText(val page: Int, val text: String)

internal fun extractPdfPages(path: String): List<PdfPageText> {
    val data = runCatching { File(path).readBytes() }.getOrNull() ?: return emptyList()
    val objects = parseObjects(data)
    val streams = mutableListOf<Pair<Int, String>>()
    for ((num, body) in objects) {
        val raw = streamData(body) ?: continue
        val decoded = decodeStream(body, raw)
        if (!containsBytes(decoded, "BT".toByteArray())) continue
        val text = cleanup(extractText(decoded))
        if (text.isNotBlank()) streams.add(num to text)
    }
    streams.sortBy { it.first }
    return streams.mapIndexed { i, (_, text) -> PdfPageText(i + 1, text) }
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

private fun isSpace(b: Byte): Boolean = b == ' '.code.toByte() || b == '\t'.code.toByte() || b == '\r'.code.toByte() || b == '\n'.code.toByte() || b == 12.toByte() || b == 0.toByte()

private fun parseObjects(data: ByteArray): Map<Int, ByteArray> {
    val map = linkedMapOf<Int, ByteArray>()
    var i = 0
    val obj = " obj".toByteArray()
    val endobj = "endobj".toByteArray()
    while (i < data.size) {
        val pos = indexOfBytes(data, obj, i)
        if (pos < 0) break
        var q = pos
        while (q > 0 && isSpace(data[q - 1])) q--
        while (q > 0 && data[q - 1].toInt().toChar().isDigit()) q-- // gen
        while (q > 0 && isSpace(data[q - 1])) q--
        val numEnd = q
        while (q > 0 && data[q - 1].toInt().toChar().isDigit()) q--
        val numStart = q
        if (numStart < numEnd) {
            val num = runCatching { String(data, numStart, numEnd - numStart).trim().toInt() }.getOrNull()
            if (num != null) {
                val bodyStart = pos + 4
                val end = indexOfBytes(data, endobj, bodyStart).let { if (it < 0) data.size else it }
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
    val stream = "stream".toByteArray()
    val endstream = "endstream".toByteArray()
    val sp = indexOfBytes(body, stream, 0)
    if (sp < 0) return null
    var start = sp + 6
    if (start < body.size && body[start] == '\r'.code.toByte()) start++
    if (start < body.size && body[start] == '\n'.code.toByte()) start++
    val ep = lastIndexOfBytes(body, endstream)
    if (ep <= start) return null
    return body.copyOfRange(start, ep)
}

private fun decodeStream(body: ByteArray, raw: ByteArray): ByteArray {
    val dictEnd = indexOfBytes(body, "stream".toByteArray(), 0).let { if (it < 0) body.size else it }
    val dict = body.copyOfRange(0, dictEnd)
    if (containsBytes(dict, "/FlateDecode".toByteArray())) {
        return runCatching {
            val inflater = Inflater()
            inflater.setInput(raw)
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(1024)
            while (!inflater.finished() && !inflater.needsInput()) {
                val n = inflater.inflate(buf)
                if (n <= 0) break
                out.write(buf, 0, n)
            }
            inflater.end()
            out.toByteArray()
        }.getOrElse { raw }
    }
    return raw
}

private fun extractText(content: ByteArray): String {
    val out = StringBuilder()
    var i = 0
    while (i < content.size) {
        val b = content[i].toInt() and 0xFF
        when {
            b == '('.code -> {
                val (s, next) = readLiteral(content, i)
                out.append(s); i = next
            }
            b == '<'.code && content.getOrNull(i + 1)?.toInt()?.and(0xFF) != '<'.code -> {
                val (s, next) = readHex(content, i)
                out.append(s); i = next
            }
            b.toChar().isLetter() -> {
                val start = i
                while (i < content.size && (content[i].toInt() and 0xFF).toChar().isLetter()) i++
                val op = String(content, start, i - start)
                if (op == "Td" || op == "TD" || op == "T*" || op == "ET" || op == "'" || op == "\"") out.append('\n')
            }
            b == '-'.code || b.toChar().isDigit() -> {
                var j = i
                if (content[j].toInt().toChar() == '-') j++
                while (j < content.size) {
                    val c = (content[j].toInt() and 0xFF).toChar()
                    if (c.isDigit() || c == '.') j++ else break
                }
                val num = runCatching { String(content, i, j - i).toDouble() }.getOrNull()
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
                            var oct = ""
                            while (j < content.size && oct.length < 3 && (content[j].toInt() and 0xFF) in '0'.code..'7'.code) {
                                oct += (content[j].toInt() and 0xFF).toChar(); j++
                            }
                            val v = oct.toIntOrNull(8) ?: 0
                            out.append(v.toChar()); i = j
                        }
                        '\r'.code -> { i += 2; if (i - 1 < content.size && (content[i - 1].toInt() and 0xFF) == '\n'.code) i++ }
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
        if (c.isWhitespace()) { i++; continue }
        sb.append(c); i++
    }
    val hex = sb.toString()
    val out = StringBuilder()
    var j = 0
    while (j + 1 < hex.length) {
        val v = hex.substring(j, j + 2).toIntOrNull(16)
        if (v != null) out.append(v.toChar())
        j += 2
    }
    return out.toString() to i
}

private fun cleanup(s: String): String {
    return s.replace('\u0000', ' ')
        .replace("\r", "\n")
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex(" *\\n *"), "\n")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}
