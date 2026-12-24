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

internal class MutableAudioTags {
    var title: String? = null
    var artistName: String? = null
    var albumTitle: String? = null
    var albumArtistName: String? = null
    var trackNumber: Int? = null
    var discNumber: Int? = null
    var releaseYear: Int? = null
    var recordingMbid: String? = null
    var isrc: String? = null
    val genres: MutableList<String> = mutableListOf()

    fun applyField(key: String, rawValue: String) {
        val value = rawValue.trim()
        if (value.isEmpty()) {
            return
        }
        when (key) {
            TAG_TITLE -> title = value
            TAG_ARTIST -> artistName = value
            TAG_ALBUM -> albumTitle = value
            TAG_ALBUM_ARTIST -> albumArtistName = value
            TAG_TRACK_NUMBER ->
                trackNumber = value.substringBefore('/').trim().toIntOrNull()?.takeIf { n -> n > 0 }
            TAG_DISC_NUMBER ->
                discNumber = value.substringBefore('/').trim().toIntOrNull()?.takeIf { n -> n > 0 }
            TAG_DATE,
            TAG_YEAR -> releaseYear = value.take(YEAR_DIGITS).toIntOrNull()?.takeIf { y -> y > 0 }
            TAG_RECORDING_MBID -> recordingMbid = value
            TAG_ISRC -> isrc = value
            TAG_GENRE ->
                value
                    .replace(Id3GenrePrefixRegex, "")
                    .trim()
                    .takeIf(String::isNotEmpty)
                    ?.let(genres::add)
        }
    }

    companion object {
        const val TAG_TITLE = "TITLE"
        const val TAG_ARTIST = "ARTIST"
        const val TAG_ALBUM = "ALBUM"
        const val TAG_ALBUM_ARTIST = "ALBUMARTIST"
        const val TAG_TRACK_NUMBER = "TRACKNUMBER"
        const val TAG_DISC_NUMBER = "DISCNUMBER"
        const val TAG_DATE = "DATE"
        const val TAG_YEAR = "YEAR"
        const val TAG_GENRE = "GENRE"
        const val TAG_RECORDING_MBID = "MUSICBRAINZ_TRACKID"
        const val TAG_ISRC = "ISRC"
        private const val YEAR_DIGITS = 4
        private val Id3GenrePrefixRegex = Regex("""^\(\d+\)""")
    }
}
