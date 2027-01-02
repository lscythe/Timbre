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

package dev.lscythe.app.timbre.domain.library.search

import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.model.TrackSource
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class SearchExamplesTest :
    FunSpec({
        fun song(
            id: String,
            artist: String,
            year: Int? = null,
            mimeType: String? = null,
            isFavorite: Boolean = false,
        ) =
            Track(
                id = TrackId(id),
                title = "Song $id",
                artistDisplayName = artist,
                durationMs = 200_000L,
                releaseYear = year,
                isFavorite = isFavorite,
                sources =
                    listOf(
                        TrackSource(
                            sourceId = SourceId("builtin.local"),
                            providerTrackId = id,
                            uri = "content://media/$id",
                            mimeType = mimeType,
                        ),
                    ),
            )

        fun idsFound(query: String, tracks: List<Track>) =
            LibrarySearchEngine.search(query, tracks, emptyList(), emptyList(), emptyList())
                .tracks
                .map { track -> track.id.value }

        test("uses the most common artist, year and format in the library") {
            val tracks =
                listOf(
                    song("1", "Kwame", 2019, "audio/ogg; codecs=opus"),
                    song("2", "Marlowe Fen", 2024, "audio/flac", isFavorite = true),
                    song("3", "Marlowe Fen", 2024, "audio/flac"),
                )

            val examples = LibrarySearchEngine.examplesFrom(tracks)

            examples.filters.shouldContainExactly(
                "artist:\"Marlowe Fen\"",
                "year:2024",
                "flac",
                "liked",
            )
            examples.mix shouldBe "artist:\"Marlowe Fen\" year:2024 flac"
        }

        test("the mix describes one real song, so it always finds something") {
            val tracks =
                listOf(
                    song("1", "Marlowe", 2001, "audio/ogg; codecs=opus"),
                    song("2", "Marlowe"),
                    song("3", "Kwame", 2024, "audio/flac"),
                    song("4", "Odu", 2024, "audio/flac"),
                )

            val mix = LibrarySearchEngine.examplesFrom(tracks).mix.shouldNotBeNull()

            mix shouldBe "artist:Marlowe year:2001 opus"
            idsFound(mix, tracks).shouldContain("1")
        }

        test("leaves out what the library cannot answer") {
            val examples = LibrarySearchEngine.examplesFrom(listOf(song("1", "Kwame")))

            examples.filters.shouldContainExactly("artist:Kwame")
            examples.mix.shouldBeNull()
        }

        test("suggests mp3 for phone songs whose file type is audio/mpeg") {
            val tracks = listOf(song("1", "Kwame", mimeType = "audio/mpeg"))

            LibrarySearchEngine.examplesFrom(tracks).filters.shouldContain("mp3")
            idsFound("mp3", tracks).shouldContainExactly("1")
        }

        test("skips missing artists and names that cannot be typed in quotes") {
            val tracks = listOf(song("1", "Unknown Artist", 2020), song("2", "The \"Real\" One"))

            LibrarySearchEngine.examplesFrom(tracks).filters.shouldContainExactly("year:2020")
        }

        test("an empty library has no examples") {
            LibrarySearchEngine.examplesFrom(emptyList()) shouldBe SearchExamples()
        }
    })
