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

import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.charset.Charset

internal object Id3v2MetadataParser {
    private const val INT_BYTES = 4
    private const val BYTE_MASK = 0xFF
    private val Id3Magic = byteArrayOf(0x49, 0x44, 0x33)
    private const val HEADER_BYTES = 10
    private const val VERSION_OFFSET = 3
    private const val FLAGS_OFFSET = 5
    private const val SIZE_OFFSET = 6
    private const val VERSION_2_3 = 3
    private const val VERSION_2_4 = 4
    private const val EXTENDED_HEADER_FLAG = 0x40
    private const val FRAME_HEADER_BYTES = 10
    private const val FRAME_ID_BYTES = 4
    private const val FRAME_UNIQUE_FILE_ID = "UFID"
    private const val MUSICBRAINZ_UFID_OWNER = "http://musicbrainz.org"
    private const val ENCODING_ISO_8859_1 = 0
    private const val ENCODING_UTF_16 = 1
    private const val ENCODING_UTF_16_BE = 2
    private const val ENCODING_UTF_8 = 3
    private const val MAX_FRAME_BYTES = 1_024 * 1_024
    private const val SYNCHSAFE_BYTE_MASK = 0x7F
    private const val SYNCHSAFE_BITS_PER_BYTE = 7
    private const val FRAME_LYRICS = "USLT"
    private const val LYRICS_PREFIX_BYTES = 4

    private val FrameToTagKey =
        mapOf(
            "TIT2" to MutableAudioTags.TAG_TITLE,
            "TPE1" to MutableAudioTags.TAG_ARTIST,
            "TPE2" to MutableAudioTags.TAG_ALBUM_ARTIST,
            "TALB" to MutableAudioTags.TAG_ALBUM,
            "TRCK" to MutableAudioTags.TAG_TRACK_NUMBER,
            "TPOS" to MutableAudioTags.TAG_DISC_NUMBER,
            "TDRC" to MutableAudioTags.TAG_DATE,
            "TYER" to MutableAudioTags.TAG_YEAR,
            "TCON" to MutableAudioTags.TAG_GENRE,
            "TSRC" to MutableAudioTags.TAG_ISRC,
        )

    fun parse(channel: FileChannel): MutableAudioTags = runCatching {
        channel.position(0L)
        val header = readHeader(channel) ?: return@runCatching MutableAudioTags()
        if (header.hasExtendedHeader) {
            skipExtendedHeader(channel, header.majorVersion)
        }
        parseFrames(channel, header)
    }
        .getOrDefault(MutableAudioTags())

    private fun readHeader(channel: FileChannel): Id3Header? {
        val rawHeader = channel.readFully(HEADER_BYTES)
        val hasId3Magic =
            rawHeader[0] == Id3Magic[0] &&
                rawHeader[1] == Id3Magic[1] &&
                rawHeader[2] == Id3Magic[2]
        val majorVersion = rawHeader[VERSION_OFFSET].toInt() and BYTE_MASK
        val isSupportedVersion = majorVersion == VERSION_2_3 || majorVersion == VERSION_2_4
        val declaredSize = readSynchsafeInt(rawHeader, SIZE_OFFSET)
        return if (hasId3Magic && isSupportedVersion) {
            Id3Header(
                majorVersion = majorVersion,
                hasExtendedHeader = rawHeader[FLAGS_OFFSET].toInt() and EXTENDED_HEADER_FLAG != 0,
                tagEnd = minOf(HEADER_BYTES + declaredSize.toLong(), channel.size()),
            )
        } else {
            null
        }
    }

    private fun skipExtendedHeader(channel: FileChannel, majorVersion: Int) {
        val rawSize = channel.readFully(INT_BYTES)
        val remainingBytes =
            if (majorVersion == VERSION_2_4) {
                readSynchsafeInt(rawSize, 0) - INT_BYTES
            } else {
                ByteBuffer.wrap(rawSize).int
            }
        channel.position(channel.position() + remainingBytes)
    }

    fun readLyrics(channel: FileChannel): String? {
        channel.position(0L)
        val header = readHeader(channel) ?: return null
        if (header.hasExtendedHeader) {
            skipExtendedHeader(channel, header.majorVersion)
        }
        var lyrics: String? = null
        forEachFrame(channel, header) { frameId, frameSize ->
            if (lyrics == null && frameId == FRAME_LYRICS && frameSize <= MAX_FRAME_BYTES) {
                lyrics = decodeLyrics(channel.readFully(frameSize))
            }
        }
        return lyrics
    }

    private fun decodeLyrics(payload: ByteArray): String? {
        if (payload.size <= LYRICS_PREFIX_BYTES) {
            return null
        }
        val encoding = payload[0].toInt() and BYTE_MASK
        val charset = charsetFor(encoding) ?: return null
        val unit = if (encoding == ENCODING_UTF_16 || encoding == ENCODING_UTF_16_BE) 2 else 1
        val terminator =
            (LYRICS_PREFIX_BYTES..payload.size - unit step unit).firstOrNull { index ->
                (index..<index + unit).all { payload[it].toInt() == 0 }
            } ?: return null
        val textStart = terminator + unit
        return String(payload, textStart, payload.size - textStart, charset)
            .trimEnd('\u0000')
            .ifBlank { null }
    }

    private fun parseFrames(channel: FileChannel, header: Id3Header): MutableAudioTags {
        val tags = MutableAudioTags()
        forEachFrame(channel, header) { frameId, frameSize ->
            val isWanted = frameId in FrameToTagKey || frameId == FRAME_UNIQUE_FILE_ID
            if (isWanted && frameSize <= MAX_FRAME_BYTES) {
                applyFrame(tags, frameId, channel.readFully(frameSize))
            }
        }
        return tags
    }

    private fun forEachFrame(
        channel: FileChannel,
        header: Id3Header,
        action: (frameId: String, frameSize: Int) -> Unit,
    ) {
        while (channel.position() <= header.tagEnd - FRAME_HEADER_BYTES) {
            val frameHeader = channel.readFully(FRAME_HEADER_BYTES)
            val frameId = String(frameHeader, 0, FRAME_ID_BYTES, Charsets.ISO_8859_1)
            val frameSize =
                if (header.majorVersion == VERSION_2_4) {
                    readSynchsafeInt(frameHeader, FRAME_ID_BYTES)
                } else {
                    ByteBuffer.wrap(frameHeader, FRAME_ID_BYTES, INT_BYTES).int
                }
            val payloadStart = channel.position()
            val isPadding = frameHeader[0].toInt() == 0
            if (isPadding || frameSize <= 0 || frameSize > header.tagEnd - payloadStart) {
                break
            }
            action(frameId, frameSize)
            channel.position(payloadStart + frameSize)
        }
    }

    private fun applyFrame(tags: MutableAudioTags, frameId: String, payload: ByteArray) {
        val key = FrameToTagKey[frameId] ?: MutableAudioTags.TAG_RECORDING_MBID
        val value =
            if (frameId == FRAME_UNIQUE_FILE_ID) {
                decodeMusicBrainzRecordingId(payload)
            } else {
                decodeText(payload)
            }
        if (value != null) {
            tags.applyField(key = key, rawValue = value)
        }
    }

    private fun decodeMusicBrainzRecordingId(payload: ByteArray): String? {
        val ownerEnd = payload.indexOf(0)
        if (ownerEnd < 0) {
            return null
        }
        val owner = String(payload, 0, ownerEnd, Charsets.ISO_8859_1)
        if (owner != MUSICBRAINZ_UFID_OWNER) {
            return null
        }
        return String(payload, ownerEnd + 1, payload.size - ownerEnd - 1, Charsets.ISO_8859_1)
            .trim()
            .ifBlank { null }
    }

    private fun decodeText(payload: ByteArray): String? {
        if (payload.size <= 1) {
            return null
        }
        val charset = charsetFor(payload[0].toInt() and BYTE_MASK) ?: return null
        return String(payload, 1, payload.size - 1, charset)
            .substringBefore('\u0000')
            .trim()
            .ifBlank { null }
    }

    private fun charsetFor(encoding: Int): Charset? =
        when (encoding) {
            ENCODING_ISO_8859_1 -> Charsets.ISO_8859_1
            ENCODING_UTF_16 -> Charsets.UTF_16
            ENCODING_UTF_16_BE -> Charsets.UTF_16BE
            ENCODING_UTF_8 -> Charsets.UTF_8
            else -> null
        }

    private fun readSynchsafeInt(bytes: ByteArray, offset: Int): Int {
        var result = 0
        for (index in 0..<INT_BYTES) {
            val masked = bytes[offset + index].toInt() and SYNCHSAFE_BYTE_MASK
            result = result shl SYNCHSAFE_BITS_PER_BYTE or masked
        }
        return result
    }

    private data class Id3Header(
        val majorVersion: Int,
        val hasExtendedHeader: Boolean,
        val tagEnd: Long,
    )
}
