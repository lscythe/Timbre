/*
 * Copyright (C) 2026 Lscythe
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package dev.lscythe.app.timbre.source.local

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.channels.FileChannel

internal const val MAX_LYRICS_BYTES = 1_024 * 1_024

internal val SidecarExtensions = listOf("ttml", "lrc")

private val UTF_8_MARK = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
private val UTF_16_LE_MARK = byteArrayOf(0xFF.toByte(), 0xFE.toByte())
private val UTF_16_BE_MARK = byteArrayOf(0xFE.toByte(), 0xFF.toByte())

internal fun readEmbeddedLyrics(channel: FileChannel): String? = runCatching {
    when {
        FlacMetadataParser.isFlac(channel) -> FlacMetadataParser.readLyrics(channel)
        OggMetadataParser.isOgg(channel) -> OggMetadataParser.readLyrics(channel)
        Mp4MetadataParser.isMp4(channel) -> Mp4MetadataParser.readLyrics(channel)
        else -> Id3v2MetadataParser.readLyrics(channel)
    }
}
    .getOrNull()
    ?.trim()
    ?.ifEmpty { null }

internal fun readSidecarText(input: InputStream): String? {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (output.size() <= MAX_LYRICS_BYTES) {
        val count = input.read(buffer)
        if (count < 0) return decodeSidecar(output.toByteArray())
        output.write(buffer, 0, count)
    }
    return null
}

private fun decodeSidecar(bytes: ByteArray): String? {
    val [mark, charset] =
        listOf(
                UTF_8_MARK to Charsets.UTF_8,
                UTF_16_LE_MARK to Charsets.UTF_16LE,
                UTF_16_BE_MARK to Charsets.UTF_16BE,
            )
            .firstOrNull { [mark, _] -> bytes.startsWith(mark) } ?: byteArrayOf() to Charsets.UTF_8
    return String(bytes, mark.size, bytes.size - mark.size, charset).ifBlank { null }
}

internal fun ByteArray.startsWith(prefix: ByteArray): Boolean =
    size >= prefix.size && prefix.indices.all { index -> this[index] == prefix[index] }
