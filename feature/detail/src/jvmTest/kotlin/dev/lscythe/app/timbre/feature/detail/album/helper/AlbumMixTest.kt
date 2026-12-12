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

package dev.lscythe.app.timbre.feature.detail.album.helper

import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.GenreTag
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe

class AlbumMixTest :
    FunSpec({
        val artist = ArtistId("artist")
        val otherArtist = ArtistId("other")

        fun track(id: String, artistId: ArtistId, genre: String) =
            Track(
                id = TrackId(id),
                title = id,
                artistIds = listOf(artistId),
                artistDisplayName = artistId.value,
                durationMs = 1_000L,
                genres = listOf(GenreTag(primaryGenre = genre)),
            )

        test("plays the album, then the artist's other songs and same-genre songs, then the rest") {
            val albumTracks = listOf(track("a1", artist, "Rock"), track("a2", artist, "Rock"))
            val sameArtist = track("s1", artist, "Jazz")
            val sameGenre = track("g1", otherArtist, "Rock")
            val unrelated = track("u1", otherArtist, "Jazz")
            val library = albumTracks + listOf(unrelated, sameGenre, sameArtist)

            val mix = buildAlbumMix(albumTracks, library, artistId = artist)

            mix.take(2).map { it.id.value } shouldContainExactlyInAnyOrder listOf("a1", "a2")
            mix.subList(2, 4).map { it.id.value } shouldContainExactlyInAnyOrder listOf("s1", "g1")
            mix.last().id.value shouldBe "u1"
        }
    })
