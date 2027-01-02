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

internal object Mp4MetadataParser {
    private const val TYPE_BYTES = 4
    private const val HEADER_BYTES = 8
    private const val LONG_HEADER_BYTES = 16
    private const val SIZE_TO_END = 0L
    private const val SIZE_IS_LONG = 1L
    private const val VERSION_BYTES = 4
    private const val DATA_PREFIX_BYTES = 8
    private const val MAX_TEXT_BYTES = 1_024L
    private const val MAX_SIBLING_ATOMS = 10_000
    private const val ITUNES_MEAN = "com.apple.iTunes"
    private const val LYRICS_ATOM = "\u00a9lyr"

    private val FreeFormNameToTagKey =
        mapOf(
            "musicbrainz track id" to MutableAudioTags.TAG_RECORDING_MBID,
            "isrc" to MutableAudioTags.TAG_ISRC,
        )

    fun isMp4(channel: FileChannel): Boolean = runCatching {
        channel.position(TYPE_BYTES.toLong())
        String(channel.readFully(TYPE_BYTES), Charsets.ISO_8859_1) == "ftyp"
    }
        .getOrDefault(false)

    fun parse(channel: FileChannel): MutableAudioTags {
        val tags = MutableAudioTags()
        val _ = runCatching {
            val items = findItemList(channel) ?: return@runCatching
            channel
                .atomsIn(items.start, items.end)
                .filter { atom -> atom.type == "----" }
                .forEach { atom -> applyFreeForm(channel, atom, tags) }
        }
        return tags
    }

    fun readLyrics(channel: FileChannel): String? {
        val items = findItemList(channel) ?: return null
        val lyrics = channel.findAtom(LYRICS_ATOM, items.start, items.end) ?: return null
        val data = channel.findAtom("data", lyrics.start, lyrics.end)
        return channel.readText(data, DATA_PREFIX_BYTES, MAX_LYRICS_BYTES.toLong())
    }

    private fun findItemList(channel: FileChannel): Atom? {
        val movie = channel.findAtom("moov", 0L, channel.size()) ?: return null
        val userData = channel.findAtom("udta", movie.start, movie.end) ?: return null
        val metadata = channel.findAtom("meta", userData.start, userData.end) ?: return null
        return channel.findAtom("ilst", metadata.start + VERSION_BYTES, metadata.end)
    }

    private fun applyFreeForm(channel: FileChannel, freeForm: Atom, tags: MutableAudioTags) {
        val parts = channel.atomsIn(freeForm.start, freeForm.end).associateBy(Atom::type)
        if (channel.readText(parts["mean"], VERSION_BYTES) != ITUNES_MEAN) return
        val name = channel.readText(parts["name"], VERSION_BYTES)?.lowercase()
        val key = FreeFormNameToTagKey[name] ?: return
        val value = channel.readText(parts["data"], DATA_PREFIX_BYTES) ?: return
        tags.applyField(key = key, rawValue = value)
    }

    private fun FileChannel.readText(
        atom: Atom?,
        prefixBytes: Int,
        maxBytes: Long = MAX_TEXT_BYTES,
    ): String? {
        if (atom == null) return null
        val textStart = atom.start + prefixBytes
        val byteCount = atom.end - textStart
        if (byteCount !in 1..maxBytes) return null
        position(textStart)
        return String(readFully(byteCount.toInt()), Charsets.UTF_8)
    }

    private fun FileChannel.findAtom(type: String, start: Long, end: Long): Atom? =
        atomsIn(start, end).find { atom -> atom.type == type }

    private fun FileChannel.atomsIn(start: Long, end: Long): Sequence<Atom> =
        generateSequence(readAtom(start, end)) { previous -> readAtom(previous.end, end) }
            .take(MAX_SIBLING_ATOMS)

    private fun FileChannel.readAtom(offset: Long, parentEnd: Long): Atom? {
        if (parentEnd - offset < HEADER_BYTES) return null
        position(offset)
        val header = readFully(HEADER_BYTES)
        val shortSize = ByteBuffer.wrap(header).int.toUInt().toLong()
        val headerBytes = if (shortSize == SIZE_IS_LONG) LONG_HEADER_BYTES else HEADER_BYTES
        val size =
            when (shortSize) {
                SIZE_TO_END -> parentEnd - offset
                SIZE_IS_LONG -> ByteBuffer.wrap(readFully(Long.SIZE_BYTES)).long
                else -> shortSize
            }
        if (size !in headerBytes..parentEnd - offset) return null
        return Atom(
            type = String(header, TYPE_BYTES, TYPE_BYTES, Charsets.ISO_8859_1),
            start = offset + headerBytes,
            end = offset + size,
        )
    }

    private class Atom(val type: String, val start: Long, val end: Long)
}
