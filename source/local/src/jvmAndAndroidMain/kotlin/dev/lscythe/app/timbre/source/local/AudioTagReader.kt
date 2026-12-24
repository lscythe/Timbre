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

import java.io.EOFException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

internal fun readAudioTags(channel: FileChannel): MutableAudioTags =
    when {
        FlacMetadataParser.isFlac(channel) -> FlacMetadataParser.parse(channel).tags
        OggMetadataParser.isOgg(channel) -> OggMetadataParser.parse(channel)
        Mp4MetadataParser.isMp4(channel) -> Mp4MetadataParser.parse(channel)
        else -> Id3v2MetadataParser.parse(channel)
    }

internal fun FileChannel.readFully(byteCount: Int): ByteArray {
    val bytes = ByteArray(byteCount)
    val buffer = ByteBuffer.wrap(bytes)
    while (buffer.hasRemaining()) {
        if (read(buffer) < 0) {
            throw EOFException()
        }
    }
    return bytes
}
