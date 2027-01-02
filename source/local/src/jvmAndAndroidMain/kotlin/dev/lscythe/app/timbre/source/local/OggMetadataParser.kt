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
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

internal object OggMetadataParser {
    private const val BYTE_MASK = 0xFF
    private const val PAGE_HEADER_BYTES = 27
    private const val FLAGS_OFFSET = 5
    private const val FIRST_PAGE_FLAG = 0x02
    private const val SERIAL_OFFSET = 14
    private const val SEGMENT_COUNT_OFFSET = 26
    private const val FULL_SEGMENT_BYTES = 255
    private const val MAX_HEADER_BYTES = 16 * 1_024 * 1_024

    private val PageMagic = "OggS".toByteArray()
    private val IdentificationMagics =
        listOf("\u0001vorbis".toByteArray(), "OpusHead".toByteArray())
    private val CommentMagics = listOf("\u0003vorbis".toByteArray(), "OpusTags".toByteArray())

    fun isOgg(channel: FileChannel): Boolean = runCatching {
        channel.position(0L)
        channel.readFully(PageMagic.size).contentEquals(PageMagic)
    }
        .getOrDefault(false)

    fun parse(channel: FileChannel): MutableAudioTags {
        val tags = MutableAudioTags()
        val _ = runCatching {
            val comments = readComments(channel) ?: return@runCatching
            FlacMetadataParser.parseVorbisComments(payload = comments, tags = tags)
        }
        return tags
    }

    fun readLyrics(channel: FileChannel): String? =
        readComments(channel)?.let(FlacMetadataParser::lyricsIn)

    private fun readComments(channel: FileChannel): ByteArray? {
        channel.position(0L)
        val packet = readCommentPacket(channel) ?: return null
        val magic = CommentMagics.find(packet::startsWith) ?: return null
        return packet.copyOfRange(magic.size, packet.size)
    }

    private fun readCommentPacket(channel: FileChannel): ByteArray? {
        val serial = findAudioStream(channel) ?: return null
        val packet = ByteArrayOutputStream()
        while (true) {
            val page = readPage(channel) ?: return null
            if (page.serial != serial) continue
            val lastSegment = page.segmentSizes.indexOfFirst { size -> size < FULL_SEGMENT_BYTES }
            if (lastSegment >= 0) {
                packet.write(page.body, 0, page.segmentSizes.take(lastSegment + 1).sum())
                return packet.toByteArray()
            }
            packet.write(page.body)
        }
    }

    private fun findAudioStream(channel: FileChannel): Int? = generateSequence {
        readPage(channel)
    }
        .takeWhile(OggPage::isFirst)
        .find { page -> IdentificationMagics.any(page.body::startsWith) }
        ?.serial

    private fun readPage(channel: FileChannel): OggPage? {
        if (channel.position() >= MAX_HEADER_BYTES) return null
        val header = channel.readFully(PAGE_HEADER_BYTES)
        if (!header.startsWith(PageMagic)) return null
        val segmentCount = header[SEGMENT_COUNT_OFFSET].toInt() and BYTE_MASK
        val segmentSizes =
            channel.readFully(segmentCount).map { size -> size.toInt() and BYTE_MASK }
        return OggPage(
            isFirst = header[FLAGS_OFFSET].toInt() and FIRST_PAGE_FLAG != 0,
            serial = ByteBuffer.wrap(header).getInt(SERIAL_OFFSET),
            segmentSizes = segmentSizes,
            body = channel.readFully(segmentSizes.sum()),
        )
    }

    private class OggPage(
        val isFirst: Boolean,
        val serial: Int,
        val segmentSizes: List<Int>,
        val body: ByteArray,
    )
}
