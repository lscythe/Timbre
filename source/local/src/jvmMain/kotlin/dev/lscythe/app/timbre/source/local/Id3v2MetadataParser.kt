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

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer

internal object Id3v2MetadataParser {
    private const val READ_ONLY_MODE = "r"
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
    private const val MAX_TAG_BYTES = 4 * 1_024 * 1_024
    private const val SYNCHSAFE_BYTE_MASK = 0x7F
    private const val SYNCHSAFE_BITS_PER_BYTE = 7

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

    fun parse(file: File): MutableAudioTags = runCatching {
        RandomAccessFile(file, READ_ONLY_MODE).use { raf ->
            val header = readHeader(raf) ?: return@use MutableAudioTags()
            val tagData = ByteArray(header.tagBytesToRead)
            raf.readFully(tagData)
            val startOffset = resolveStartOffset(tagData, header)
            parseFrames(tagData, header.majorVersion, startOffset)
        }
    }
        .getOrDefault(MutableAudioTags())

    private fun readHeader(raf: RandomAccessFile): Id3Header? {
        if (raf.length() < HEADER_BYTES) {
            return null
        }
        val rawHeader = ByteArray(HEADER_BYTES)
        raf.readFully(rawHeader)
        val hasId3Magic =
            rawHeader[0] == Id3Magic[0] &&
                rawHeader[1] == Id3Magic[1] &&
                rawHeader[2] == Id3Magic[2]
        val majorVersion = rawHeader[VERSION_OFFSET].toInt() and BYTE_MASK
        val isSupportedVersion = majorVersion == VERSION_2_3 || majorVersion == VERSION_2_4
        val declaredSize = readSynchsafeInt(rawHeader, SIZE_OFFSET)
        val maxBytes =
            minOf(
                    declaredSize.toLong(),
                    raf.length() - HEADER_BYTES,
                    MAX_TAG_BYTES.toLong(),
                )
                .toInt()
        return if (hasId3Magic && isSupportedVersion && maxBytes > 0) {
            Id3Header(
                majorVersion = majorVersion,
                hasExtendedHeader = rawHeader[FLAGS_OFFSET].toInt() and EXTENDED_HEADER_FLAG != 0,
                tagBytesToRead = maxBytes,
            )
        } else {
            null
        }
    }

    private fun resolveStartOffset(tagData: ByteArray, header: Id3Header): Int {
        if (!header.hasExtendedHeader || tagData.size < INT_BYTES) {
            return 0
        }
        return if (header.majorVersion == VERSION_2_4) {
            val extSize = readSynchsafeInt(tagData, 0)
            if (extSize < 0 || extSize > tagData.size) {
                tagData.size
            } else {
                extSize
            }
        } else {
            val extSize = ByteBuffer.wrap(tagData, 0, INT_BYTES).int
            if (extSize < 0 || extSize > tagData.size - INT_BYTES) {
                tagData.size
            } else {
                INT_BYTES + extSize
            }
        }
    }

    private fun parseFrames(
        data: ByteArray,
        majorVersion: Int,
        startOffset: Int,
    ): MutableAudioTags {
        val tags = MutableAudioTags()
        var offset = startOffset
        while (offset <= data.size - FRAME_HEADER_BYTES && data[offset].toInt() != 0) {
            val frameId = String(data, offset, FRAME_ID_BYTES, Charsets.ISO_8859_1)
            val frameSize =
                if (majorVersion == VERSION_2_4) {
                    readSynchsafeInt(data, offset + FRAME_ID_BYTES)
                } else {
                    ByteBuffer.wrap(data, offset + FRAME_ID_BYTES, INT_BYTES).int
                }
            val payloadStart = offset + FRAME_HEADER_BYTES
            if (frameSize <= 0 || frameSize > data.size - payloadStart) {
                break
            }
            val normalizedKey = FrameToTagKey[frameId]
            if (normalizedKey != null) {
                val payload = data.copyOfRange(payloadStart, payloadStart + frameSize)
                decodeText(payload)?.let { value ->
                    tags.applyField(key = normalizedKey, rawValue = value)
                }
            } else if (frameId == FRAME_UNIQUE_FILE_ID) {
                val payload = data.copyOfRange(payloadStart, payloadStart + frameSize)
                decodeMusicBrainzRecordingId(payload)?.let { mbid ->
                    tags.applyField(key = MutableAudioTags.TAG_RECORDING_MBID, rawValue = mbid)
                }
            }
            offset = payloadStart + frameSize
        }
        return tags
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
        val charset =
            when (payload[0].toInt() and BYTE_MASK) {
                ENCODING_ISO_8859_1 -> Charsets.ISO_8859_1
                ENCODING_UTF_16 -> Charsets.UTF_16
                ENCODING_UTF_16_BE -> Charsets.UTF_16BE
                ENCODING_UTF_8 -> Charsets.UTF_8
                else -> return null
            }
        return String(payload, 1, payload.size - 1, charset)
            .substringBefore('\u0000')
            .trim()
            .ifBlank { null }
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
        val tagBytesToRead: Int,
    )
}
