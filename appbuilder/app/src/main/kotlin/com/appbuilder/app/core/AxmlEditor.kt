package com.appbuilder.app.core

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * محرر حقيقي لملف AndroidManifest.xml الثنائي (AXML).
 * يعيد بناء أول "String Pool chunk" فقط (الذي يحمل كل النصوص الحرفية مثل اسم الحزمة
 * واسم التطبيق)، ويترك بقية الملف (خرائط الموارد والعناصر) كما هي بدون تغيير، لأن كل
 * تلك الأجزاء تشير إلى النصوص عبر فهرس (index) وليس إزاحة بايت (offset)، فتبقى صحيحة
 * تلقائياً طالما لم يتغير ترتيب النصوص، فقط محتواها.
 *
 * قيود معروفة وموثّقة (بدل التظاهر بدعمها): لا يدعم style spans داخل النصوص
 * (styleCount يجب أن يساوي صفراً، وهو الحال الطبيعي في AndroidManifest.xml المبني
 * بـ AAPT2 الحديث).
 */
object AxmlEditor {

    private const val CHUNK_STRING_POOL = 0x0001
    private const val UTF8_FLAG = 0x100

    class UnsupportedAxmlException(message: String) : Exception(message)

    /** يستبدل كل نص مطابق تماماً في [replacements] (قديم -> جديد) داخل حوض النصوص الأول. */
    fun replaceStrings(manifestBytes: ByteArray, replacements: Map<String, String>): ByteArray {
        val buf = ByteBuffer.wrap(manifestBytes).order(ByteOrder.LITTLE_ENDIAN)

        // Outer ResXMLTree_header
        val outerType = buf.getShort(0).toInt() and 0xFFFF
        if (outerType != 0x0003) throw UnsupportedAxmlException("ليس ملف AndroidManifest.xml ثنائي صالح")
        val outerHeaderSize = buf.getShort(2).toInt() and 0xFFFF

        // First chunk right after outer header must be the string pool
        val poolOffset = outerHeaderSize
        val poolType = buf.getShort(poolOffset).toInt() and 0xFFFF
        if (poolType != CHUNK_STRING_POOL) throw UnsupportedAxmlException("حوض النصوص غير موجود في الموضع المتوقع")
        val poolHeaderSize = buf.getShort(poolOffset + 2).toInt() and 0xFFFF
        val poolChunkSize = buf.getInt(poolOffset + 4)
        val stringCount = buf.getInt(poolOffset + 8)
        val styleCount = buf.getInt(poolOffset + 12)
        val flags = buf.getInt(poolOffset + 16)
        if (styleCount != 0) throw UnsupportedAxmlException("حوض نصوص بأنماط غير مدعوم حالياً")
        val isUtf8 = (flags and UTF8_FLAG) != 0

        // Read existing strings in order
        val stringsStartAbs = poolOffset + buf.getInt(poolOffset + 20)
        val offsets = IntArray(stringCount) { i -> buf.getInt(poolOffset + poolHeaderSize + i * 4) }
        val strings = ArrayList<String>(stringCount)
        for (i in 0 until stringCount) {
            val absOffset = stringsStartAbs + offsets[i]
            strings.add(if (isUtf8) readUtf8String(buf, absOffset) else readUtf16String(buf, absOffset))
        }

        // Apply replacements: substring-based (not just exact match), so derived strings that
        // embed the old value as a prefix/part (e.g. an auto-generated permission name built
        // from the package name) are kept consistent too, not just the one exact attribute.
        var changed = false
        for (i in strings.indices) {
            var s = strings[i]
            for ((old, new) in replacements) {
                if (old.isNotEmpty() && s.contains(old)) {
                    s = s.replace(old, new)
                    changed = true
                }
            }
            strings[i] = s
        }
        if (!changed) return manifestBytes

        // Rebuild string pool chunk
        val newPoolChunk = buildStringPoolChunk(strings, isUtf8, flags)

        // Assemble: outer header (unchanged) + new pool chunk + everything after old pool chunk
        val tailStart = poolOffset + poolChunkSize
        val tail = manifestBytes.copyOfRange(tailStart, manifestBytes.size)
        val head = manifestBytes.copyOfRange(0, poolOffset)

        val out = ByteArrayOutputStream()
        out.write(head)
        out.write(newPoolChunk)
        out.write(tail)
        val result = out.toByteArray()

        // Patch outer chunk's total size field (bytes 4..7 of outer header)
        val resultBuf = ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN)
        resultBuf.putInt(4, result.size)
        return result
    }

    private fun readUtf8String(buf: ByteBuffer, offset: Int): String {
        var pos = offset
        // UTF-8 pool: character-length then byte-length, each 1 or 2 bytes
        pos += skipUtf8Len(buf, pos) // char length (unused)
        val byteLenInfo = readUtf8Len(buf, pos)
        pos += byteLenInfo.second
        val byteLen = byteLenInfo.first
        val bytes = ByteArray(byteLen)
        for (i in 0 until byteLen) bytes[i] = buf.get(pos + i)
        return String(bytes, Charsets.UTF_8)
    }

    private fun skipUtf8Len(buf: ByteBuffer, pos: Int): Int = readUtf8Len(buf, pos).second

    private fun readUtf8Len(buf: ByteBuffer, pos: Int): Pair<Int, Int> {
        val b0 = buf.get(pos).toInt() and 0xFF
        return if (b0 and 0x80 != 0) {
            val b1 = buf.get(pos + 1).toInt() and 0xFF
            Pair(((b0 and 0x7F) shl 8) or b1, 2)
        } else {
            Pair(b0, 1)
        }
    }

    private fun readUtf16String(buf: ByteBuffer, offset: Int): String {
        var pos = offset
        val u0 = buf.getShort(pos).toInt() and 0xFFFF
        val len: Int
        if (u0 and 0x8000 != 0) {
            val u1 = buf.getShort(pos + 2).toInt() and 0xFFFF
            len = ((u0 and 0x7FFF) shl 16) or u1
            pos += 4
        } else {
            len = u0
            pos += 2
        }
        val chars = CharArray(len)
        for (i in 0 until len) chars[i] = buf.getChar(pos + i * 2)
        return String(chars)
    }

    private fun buildStringPoolChunk(strings: List<String>, isUtf8: Boolean, originalFlags: Int): ByteArray {
        val headerSize = 28
        val offsets = IntArray(strings.size)
        val dataOut = ByteArrayOutputStream()
        for ((i, s) in strings.withIndex()) {
            offsets[i] = dataOut.size()
            if (isUtf8) writeUtf8String(dataOut, s) else writeUtf16String(dataOut, s)
        }
        var stringData = dataOut.toByteArray()
        // 4-byte align the whole strings data region
        val pad = (4 - (stringData.size % 4)) % 4
        if (pad > 0) stringData = stringData + ByteArray(pad)

        val stringsStart = headerSize + strings.size * 4
        val chunkSize = stringsStart + stringData.size

        val out = ByteArrayOutputStream()
        val header = ByteBuffer.allocate(headerSize).order(ByteOrder.LITTLE_ENDIAN)
        header.putShort(0, CHUNK_STRING_POOL.toShort())
        header.putShort(2, headerSize.toShort())
        header.putInt(4, chunkSize)
        header.putInt(8, strings.size)
        header.putInt(12, 0) // styleCount
        header.putInt(16, originalFlags)
        header.putInt(20, stringsStart)
        header.putInt(24, 0) // stylesStart
        out.write(header.array())
        val offsetsBuf = ByteBuffer.allocate(strings.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (o in offsets) offsetsBuf.putInt(o)
        out.write(offsetsBuf.array())
        out.write(stringData)
        return out.toByteArray()
    }

    private fun writeUtf16String(out: ByteArrayOutputStream, s: String) {
        val len = s.length
        if (len < 0x8000) {
            out.write(len and 0xFF)
            out.write((len shr 8) and 0xFF)
        } else {
            val hi = ((len shr 16) and 0x7FFF) or 0x8000
            out.write(hi and 0xFF); out.write((hi shr 8) and 0xFF)
            out.write(len and 0xFF); out.write((len shr 8) and 0xFF)
        }
        for (c in s) {
            out.write(c.code and 0xFF)
            out.write((c.code shr 8) and 0xFF)
        }
        out.write(0); out.write(0) // null terminator
    }

    private fun writeUtf8String(out: ByteArrayOutputStream, s: String) {
        val utf8 = s.toByteArray(Charsets.UTF_8)
        writeUtf8Len(out, s.length) // char length
        writeUtf8Len(out, utf8.size) // byte length
        out.write(utf8)
        out.write(0) // null terminator
    }

    private fun writeUtf8Len(out: ByteArrayOutputStream, len: Int) {
        if (len < 0x80) {
            out.write(len)
        } else {
            out.write(((len shr 8) and 0x7F) or 0x80)
            out.write(len and 0xFF)
        }
    }
}
