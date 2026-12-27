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

import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.GenreTag
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.model.TrackSource
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class LibrarySearchEngineTest :
    FunSpec({
        val marlowe = Artist(id = ArtistId("a1"), name = "Marlowe Fen")
        val kwame = Artist(id = ArtistId("a2"), name = "Kwame Odu")
        val lowTide =
            Album(
                id = AlbumId("al1"),
                title = "Low Tide Radio",
                artistId = marlowe.id,
                artistName = marlowe.name,
                releaseYear = 2024,
            )
        val sunMarket =
            Album(
                id = AlbumId("al2"),
                title = "Sun Market",
                artistId = kwame.id,
                artistName = kwame.name,
                releaseYear = 2023,
            )
        val harbourLights =
            Track(
                id = TrackId("t1"),
                title = "Harbour Lights",
                artistIds = listOf(marlowe.id),
                artistDisplayName = marlowe.name,
                albumId = lowTide.id,
                albumTitle = lowTide.title,
                durationMs = 271_000L,
                releaseYear = 2024,
                isFavorite = true,
                genres = listOf(GenreTag("Jazz")),
                sources =
                    listOf(
                        TrackSource(
                            sourceId = SourceId("nas"),
                            providerTrackId = "1",
                            uri = "https://nas/harbour.flac",
                            mimeType = "audio/flac",
                        ),
                    ),
            )
        val nightMarket =
            Track(
                id = TrackId("t2"),
                title = "Night Market",
                artistIds = listOf(kwame.id),
                artistDisplayName = kwame.name,
                albumId = sunMarket.id,
                albumTitle = sunMarket.title,
                durationMs = 238_000L,
                releaseYear = 2024,
                isFavorite = false,
                genres = listOf(GenreTag("Indie")),
                sources =
                    listOf(
                        TrackSource(
                            sourceId = SourceId("builtin.local"),
                            providerTrackId = "2",
                            uri = "file:///music/night.flac",
                            mimeType = "audio/flac",
                        ),
                    ),
            )
        val lowSeason =
            Track(
                id = TrackId("t3"),
                title = "Low Season",
                artistIds = listOf(marlowe.id),
                artistDisplayName = marlowe.name,
                albumId = null,
                albumTitle = "Single",
                durationMs = 233_000L,
                releaseYear = 2022,
                isFavorite = true,
                sources =
                    listOf(
                        TrackSource(
                            sourceId = SourceId("builtin.local"),
                            providerTrackId = "3",
                            uri = "file:///music/season.opus",
                            mimeType = "audio/ogg; codecs=opus",
                        ),
                    ),
            )
        val playlist =
            Playlist(
                id = PlaylistId("p1"),
                name = "Night Drives",
                trackIds = listOf(nightMarket.id),
            )

        val tracks = listOf(harbourLights, nightMarket, lowSeason)
        val albums = listOf(lowTide, sunMarket)
        val artists = listOf(marlowe, kwame)
        val playlists = listOf(playlist)

        test("ranks artist as top result when searching artist name") {
            val results = LibrarySearchEngine.search("marlowe", tracks, albums, artists, playlists)
            val top = results.topResult.shouldBeInstanceOf<TopSearchResult.ArtistResult>()
            top.artist shouldBe marlowe
            top.songCount shouldBe 2
            results.tracks.shouldHaveSize(2)
            results.artists.shouldHaveSize(1)
            results.albums.shouldHaveSize(1)
        }

        test("filtered query returns matching tracks and album with zero artists") {
            val results =
                LibrarySearchEngine.search("year:2024 flac", tracks, albums, artists, playlists)
            results.parsedQuery.hasActiveFilters shouldBe true
            results.artists.shouldBeEmpty()
            results.tracks.map(Track::id).shouldContainExactly(harbourLights.id, nightMarket.id)
            results.albums.map { it.album.id }.shouldContainExactly(lowTide.id, sunMarket.id)
            val top = results.topResult.shouldBeInstanceOf<TopSearchResult.TrackResult>()
            top.track.id shouldBe harbourLights.id
        }

        test("suggest returns prioritized completions and instant matches") {
            val suggestions =
                LibrarySearchEngine.suggest(
                    rawQuery = "har",
                    recentQueries = listOf("harbour"),
                    tracks = tracks,
                    albums = albums,
                    artists = artists,
                )
            suggestions.queryCompletions.first() shouldBe "harbour"
            suggestions.instantMatches.first() shouldBe
                SearchSuggestionMatch.TrackMatch(harbourLights)
        }

        test("findDidYouMean suggests Harbour Lights for typo") {
            val candidate =
                LibrarySearchEngine.findDidYouMean("harbr lites", tracks, albums, artists)
            candidate.shouldNotBeNull().queryText shouldBe "Harbour Lights"
        }

        test("findMatchRanges locates non-overlapping case-insensitive spans") {
            val ranges = LibrarySearchEngine.findMatchRanges("Harbour Lights", listOf("har", "our"))
            ranges.shouldContainExactly(0..2, 4..6)
        }
    })
