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
import java.nio.ByteOrder
import java.security.MessageDigest

internal data class ParsedFlacMetadata(
    val tags: MutableAudioTags,
    val artworkUri: String?,
    val technical: TechnicalAudioInfo,
)

internal object FlacMetadataParser {
    private const val READ_ONLY_MODE = "r"
    private const val SHA_256_ALGORITHM = "SHA-256"
    private const val ARTWORK_FILE_EXTENSION = ".img"
    private const val ARTWORK_HASH_BYTES = 16
    private const val MILLIS_PER_SECOND = 1_000L
    private const val BITS_PER_BYTE = 8L
    private const val INT_BYTES = 4
    private const val BYTE_MASK = 0xFF
    private const val SHIFT_8 = 8
    private const val SHIFT_16 = 16

    private val FlacMagic = byteArrayOf(0x66, 0x4C, 0x61, 0x43)
    private const val BLOCK_HEADER_BYTES = 4
    private const val LAST_BLOCK_MASK = 0x80
    private const val BLOCK_TYPE_MASK = 0x7F
    private const val BLOCK_STREAMINFO = 0
    private const val BLOCK_VORBIS_COMMENT = 4
    private const val BLOCK_PICTURE = 6
    private const val STREAMINFO_MIN_BYTES = 18
    private const val PACKED_OFFSET = 10
    private const val SAMPLE_RATE_SHIFT = 44
    private const val SAMPLE_RATE_MASK = 0xF_FFFFL
    private const val BIT_DEPTH_SHIFT = 36
    private const val BIT_DEPTH_MASK = 0x1FL
    private const val TOTAL_SAMPLES_MASK = 0xF_FFFF_FFFFL
    private const val PICTURE_DIMENSIONS_BYTES = 16
    private const val MAX_METADATA_BLOCK_BYTES = 16 * 1_024 * 1_024

    fun parse(file: File, artworkCacheDir: File): ParsedFlacMetadata {
        val state = ParseState()
        runCatching {
                RandomAccessFile(file, READ_ONLY_MODE).use { raf ->
                    if (hasFlacMagic(raf)) {
                        readBlocks(raf = raf, artworkCacheDir = artworkCacheDir, state = state)
                    }
                }
            }
            .getOrDefault(Unit)
        val durationMs = state.streamInfo?.durationMs ?: 0L
        val bitrateKbps =
            if (durationMs > 0L) {
                (file.length() * BITS_PER_BYTE / durationMs).toInt().takeIf { kbps -> kbps > 0 }
            } else {
                null
            }
        return ParsedFlacMetadata(
            tags = state.tags,
            artworkUri = state.artworkUri,
            technical =
                TechnicalAudioInfo(
                    durationMs = durationMs,
                    sampleRateHz = state.streamInfo?.sampleRateHz,
                    bitDepth = state.streamInfo?.bitDepth,
                    bitrateKbps = bitrateKbps,
                ),
        )
    }

    private fun hasFlacMagic(raf: RandomAccessFile): Boolean {
        if (raf.length() < FlacMagic.size) {
            return false
        }
        val magic = ByteArray(FlacMagic.size)
        raf.readFully(magic)
        return magic.contentEquals(FlacMagic)
    }

    private fun readBlocks(raf: RandomAccessFile, artworkCacheDir: File, state: ParseState) {
        val header = ByteArray(BLOCK_HEADER_BYTES)
        var hasMoreBlocks = true
        while (hasMoreBlocks && raf.filePointer <= raf.length() - BLOCK_HEADER_BYTES) {
            raf.readFully(header)
            val isLastBlock = header[0].toInt() and LAST_BLOCK_MASK != 0
            val blockType = header[0].toInt() and BLOCK_TYPE_MASK
            val blockLength = decodeBlockLength(header)
            val remainingBytes = raf.length() - raf.filePointer
            if (blockLength < 0 || blockLength > remainingBytes) {
                break
            }
            handleBlock(
                raf = raf,
                blockType = blockType,
                blockLength = blockLength,
                artworkCacheDir = artworkCacheDir,
                state = state,
            )
            hasMoreBlocks = !isLastBlock
        }
    }

    private fun decodeBlockLength(header: ByteArray): Int {
        val highByte = header[1].toInt() and BYTE_MASK shl SHIFT_16
        val midByte = header[2].toInt() and BYTE_MASK shl SHIFT_8
        val lowByte = header[3].toInt() and BYTE_MASK
        return highByte or midByte or lowByte
    }

    private fun handleBlock(
        raf: RandomAccessFile,
        blockType: Int,
        blockLength: Int,
        artworkCacheDir: File,
        state: ParseState,
    ) {
        val isSupportedBlock =
            blockType == BLOCK_STREAMINFO ||
                blockType == BLOCK_VORBIS_COMMENT ||
                blockType == BLOCK_PICTURE && state.artworkUri == null
        if (!isSupportedBlock || blockLength > MAX_METADATA_BLOCK_BYTES) {
            raf.seek(raf.filePointer + blockLength)
            return
        }
        val payload = ByteArray(blockLength)
        raf.readFully(payload)
        when (blockType) {
            BLOCK_STREAMINFO -> state.streamInfo = parseStreamInfo(payload)
            BLOCK_VORBIS_COMMENT -> parseVorbisComments(payload, state.tags)
            BLOCK_PICTURE -> state.artworkUri = parsePicture(payload, artworkCacheDir)
        }
    }

    private fun parseStreamInfo(payload: ByteArray): FlacStreamInfo? {
        if (payload.size < STREAMINFO_MIN_BYTES) {
            return null
        }
        val packed = ByteBuffer.wrap(payload).order(ByteOrder.BIG_ENDIAN).getLong(PACKED_OFFSET)
        val sampleRateHz = (packed ushr SAMPLE_RATE_SHIFT and SAMPLE_RATE_MASK).toInt()
        val bitDepth = ((packed ushr BIT_DEPTH_SHIFT and BIT_DEPTH_MASK) + 1L).toInt()
        val totalSamples = packed and TOTAL_SAMPLES_MASK
        val durationMs =
            if (sampleRateHz > 0 && totalSamples > 0L) {
                totalSamples * MILLIS_PER_SECOND / sampleRateHz
            } else {
                0L
            }
        return FlacStreamInfo(
            sampleRateHz = sampleRateHz.takeIf { rate -> rate > 0 },
            bitDepth = bitDepth.takeIf { bits -> bits > 0 },
            durationMs = durationMs,
        )
    }

    private fun parseVorbisComments(payload: ByteArray, tags: MutableAudioTags) {
        val buffer = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN)
        if (buffer.remaining() < INT_BYTES) {
            return
        }
        val vendorLength = buffer.int
        if (
            vendorLength < 0 ||
                buffer.remaining() < INT_BYTES ||
                vendorLength > buffer.remaining() - INT_BYTES
        ) {
            return
        }
        buffer.position(buffer.position() + vendorLength)
        val commentCount = buffer.int
        var index = 0
        while (index < commentCount && buffer.remaining() >= INT_BYTES) {
            val commentLength = buffer.int
            if (commentLength <= 0 || commentLength > buffer.remaining()) {
                break
            }
            val entryBytes = ByteArray(commentLength)
            buffer.get(entryBytes)
            val entry = entryBytes.toString(Charsets.UTF_8)
            val separatorIndex = entry.indexOf('=')
            if (separatorIndex > 0) {
                val key = entry.substring(0, separatorIndex).trim().uppercase()
                val value = entry.substring(separatorIndex + 1).trim()
                tags.applyField(key = key, rawValue = value)
            }
            index++
        }
    }

    private fun parsePicture(payload: ByteArray, artworkCacheDir: File): String? {
        val buffer = ByteBuffer.wrap(payload).order(ByteOrder.BIG_ENDIAN)
        val imageBytes =
            runCatching {
                buffer.int
                val mimeLength = buffer.int
                require(mimeLength >= 0 && mimeLength <= buffer.remaining())
                buffer.position(buffer.position() + mimeLength)
                val descriptionLength = buffer.int
                require(descriptionLength >= 0 && buffer.remaining() >= PICTURE_DIMENSIONS_BYTES)
                require(descriptionLength <= buffer.remaining() - PICTURE_DIMENSIONS_BYTES)
                buffer.position(buffer.position() + descriptionLength + PICTURE_DIMENSIONS_BYTES)
                val imageLength = buffer.int
                require(imageLength > 0 && imageLength <= buffer.remaining())
                ByteArray(imageLength).also(buffer::get)
            }
                .getOrNull() ?: return null
        val digest = MessageDigest.getInstance(SHA_256_ALGORITHM).digest(imageBytes)
        val hashPrefix =
            digest.take(ARTWORK_HASH_BYTES).joinToString(separator = "") { byte ->
                "%02x".format(byte.toInt() and BYTE_MASK)
            }
        artworkCacheDir.mkdirs()
        val artworkFile = File(artworkCacheDir, "$hashPrefix$ARTWORK_FILE_EXTENSION")
        if (!artworkFile.exists()) {
            artworkFile.writeBytes(imageBytes)
        }
        return artworkFile.canonicalFile.toURI().toString()
    }

    private data class FlacStreamInfo(
        val sampleRateHz: Int?,
        val bitDepth: Int?,
        val durationMs: Long,
    )

    private class ParseState {
        val tags: MutableAudioTags = MutableAudioTags()
        var streamInfo: FlacStreamInfo? = null
        var artworkUri: String? = null
    }
}
