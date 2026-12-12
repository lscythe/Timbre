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

package dev.lscythe.app.timbre.domain.playback

import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.GenreTag
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

internal fun track(
    id: String,
    artist: String = "other-artist",
    genre: String = "other-genre",
): Track =
    Track(
        id = TrackId(id),
        title = id,
        artistIds = listOf(ArtistId(artist)),
        artistDisplayName = artist,
        durationMs = 1_000L,
        genres = listOf(GenreTag(primaryGenre = genre)),
    )

class TrackMixTest :
    FunSpec({
        test("mix starts with the seed and never repeats it") {
            val seed = track("seed")
            val mix = buildTrackMix(seed, listOf(track("a"), seed, track("b")))

            mix.first() shouldBe seed
            mix.count { it.id == seed.id } shouldBe 1
        }

        test("tracks sharing the seed artist or genre come before unrelated ones") {
            val seed = track("seed", artist = "artist", genre = "Shoegaze")
            val sameArtist = track("same-artist", artist = "artist")
            val sameGenre = track("same-genre", genre = "shoegaze")
            val unrelated = (1..5).map { index -> track("unrelated-$index") }

            val mix = buildTrackMix(seed, unrelated + seed + sameArtist + sameGenre)

            mix.drop(1).take(2) shouldContainExactlyInAnyOrder listOf(sameArtist, sameGenre)
        }

        test("mix is capped at 25 tracks") {
            val seed = track("seed")
            val library = (1..40).map { index -> track("track-$index") } + seed

            buildTrackMix(seed, library) shouldHaveSize 25
        }
    })
