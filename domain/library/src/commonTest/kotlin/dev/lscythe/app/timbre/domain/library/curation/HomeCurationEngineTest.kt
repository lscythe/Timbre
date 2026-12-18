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

package dev.lscythe.app.timbre.domain.library.curation

import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.GenreTag
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

private const val DAY_MS = 86_400_000L
private const val BASE_NOW_MS = 1_750_000_000_000L

private fun testTrack(
    id: String,
    artistId: String = "artist-1",
    artistName: String = "Artist $artistId",
    albumId: String? = "album-1",
    genre: String? = null,
    isFavorite: Boolean = false,
    addedAtEpochMs: Long = BASE_NOW_MS - DAY_MS,
    artworkUri: String? = "art://$id",
): Track =
    Track(
        id = TrackId(id),
        title = "Track $id",
        artistIds = listOf(ArtistId(artistId)),
        artistDisplayName = artistName,
        albumId = albumId?.let(::AlbumId),
        albumTitle = albumId?.let { "Album $it" },
        durationMs = 180_000L,
        artworkUri = artworkUri,
        isFavorite = isFavorite,
        genres = genre?.let { listOf(GenreTag(primaryGenre = it)) }.orEmpty(),
        addedAtEpochMs = addedAtEpochMs,
    )

private fun testAlbum(
    id: String,
    artistId: String = "artist-1",
    artistName: String = "Artist $artistId",
    releaseYear: Int? = 2024,
): Album =
    Album(
        id = AlbumId(id),
        title = "Album $id",
        artistId = ArtistId(artistId),
        artistName = artistName,
        releaseYear = releaseYear,
        artworkUri = "art://album/$id",
    )

private fun testArtist(id: String, name: String = "Artist $id"): Artist =
    Artist(id = ArtistId(id), name = name, artworkUri = "art://artist/$id")

private fun testPlaylist(id: String, trackIds: List<TrackId> = emptyList()): Playlist =
    Playlist(id = PlaylistId(id), name = "Playlist $id", trackIds = trackIds)

private fun playEvent(
    trackId: String,
    startedAtEpochMs: Long,
    isSkipped: Boolean = false,
): PlayEvent =
    PlayEvent(
        trackId = TrackId(trackId),
        sourceId = SourceId("local"),
        startedAtEpochMs = startedAtEpochMs,
        playedDurationMs = if (isSkipped) 5_000L else 180_000L,
        isCompleted = !isSkipped,
        isSkipped = isSkipped,
    )

class HomeCurationEngineTest :
    FunSpec({
        context("TimeOfDayBucket.fromHour") {
            test("maps morning, afternoon, evening, and night hours accurately") {
                (5..11).forEach { hour ->
                    TimeOfDayBucket.fromHour(hour) shouldBe TimeOfDayBucket.MORNING
                }
                (12..16).forEach { hour ->
                    TimeOfDayBucket.fromHour(hour) shouldBe TimeOfDayBucket.AFTERNOON
                }
                (17..21).forEach { hour ->
                    TimeOfDayBucket.fromHour(hour) shouldBe TimeOfDayBucket.EVENING
                }
                listOf(22, 23, 0, 4).forEach { hour ->
                    TimeOfDayBucket.fromHour(hour) shouldBe TimeOfDayBucket.NIGHT
                }
            }
        }

        context("empty library") {
            test("returns empty collections and null suggested mood") {
                val feed =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(nowEpochMs = BASE_NOW_MS, localHour = 9),
                    )

                feed.timeOfDayBucket shouldBe TimeOfDayBucket.MORNING
                feed.speedDial.shouldBeEmpty()
                feed.quickPicks.shouldBeEmpty()
                feed.dailyMixes.shouldBeEmpty()
                feed.suggestedMood.shouldBeNull()
                feed.albumRecommendations.shouldBeEmpty()
                feed.yourArtists.shouldBeEmpty()
                feed.albums.shouldBeEmpty()
            }
        }

        context("Speed Dial") {
            test("places LikedSongs first when favorites exist and omits it when none exist") {
                val favTrack = testTrack("t1", isFavorite = true)
                val normalTrack = testTrack("t2", isFavorite = false)
                val album = testAlbum("album-1")

                val withFav =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            tracks = listOf(favTrack, normalTrack),
                            albums = listOf(album),
                            nowEpochMs = BASE_NOW_MS,
                        ),
                    )
                withFav.speedDial.first() shouldBe SpeedDialItem.LikedSongs(1)

                val withoutFav =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            tracks = listOf(normalTrack),
                            albums = listOf(album),
                            nowEpochMs = BASE_NOW_MS,
                        ),
                    )
                withoutFav.speedDial.none { it is SpeedDialItem.LikedSongs } shouldBe true
            }

            test("caps at 6, interleaves types, boosts pinned entities, and avoids duplicates") {
                val playlists = (1..4).map { idx -> testPlaylist("pl-$idx") }
                val albums = (1..4).map { idx -> testAlbum("al-$idx", artistId = "ar-$idx") }
                val artists = (1..4).map { idx -> testArtist("ar-$idx") }
                val pinnedTrack =
                    testTrack(
                        id = "pinned-track",
                        artistId = "ar-4",
                        albumId = "al-4",
                        isFavorite = true,
                    )

                val feed =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            tracks = listOf(pinnedTrack),
                            playlists = playlists + playlists.first(),
                            albums = albums + albums.first(),
                            artists = artists + artists.first(),
                            pinnedTrackIds = setOf(pinnedTrack.id),
                            nowEpochMs = BASE_NOW_MS,
                        ),
                    )

                feed.speedDial shouldHaveSize 6
                feed.speedDial.distinct() shouldHaveSize 6
                feed.speedDial[0] shouldBe SpeedDialItem.LikedSongs(1)
                (feed.speedDial[1] is SpeedDialItem.PlaylistItem) shouldBe true
                feed.speedDial[2] shouldBe SpeedDialItem.AlbumItem(albums[3])
                feed.speedDial[3] shouldBe SpeedDialItem.ArtistItem(artists[3])
            }
        }

        context("Quick Picks") {
            test("tags ON_REPEAT and LONG_TIME_NO_HEAR, ignores skipped-only, and caps at 12") {
                val repeatTrack = testTrack("repeat")
                val oldTrack = testTrack("old")
                val skippedTrack = testTrack("skipped")
                val pinnedTrack = testTrack("pinned")
                val extraTracks = (1..15).map { idx -> testTrack("extra-$idx") }

                val events =
                    listOf(
                        playEvent("repeat", BASE_NOW_MS - DAY_MS),
                        playEvent("repeat", BASE_NOW_MS - 2 * DAY_MS),
                        playEvent("old", BASE_NOW_MS - 20 * DAY_MS),
                        playEvent("skipped", BASE_NOW_MS - DAY_MS, isSkipped = true),
                        playEvent("skipped", BASE_NOW_MS - 2 * DAY_MS, isSkipped = true),
                        playEvent("skipped", BASE_NOW_MS - 3 * DAY_MS, isSkipped = true),
                    )

                val feed =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            tracks =
                                listOf(repeatTrack, oldTrack, skippedTrack, pinnedTrack) +
                                    extraTracks,
                            playEvents = events,
                            pinnedTrackIds = setOf(pinnedTrack.id),
                            nowEpochMs = BASE_NOW_MS,
                        ),
                    )

                feed.quickPicks shouldHaveSize 12
                feed.quickPicks.first { it.track.id == repeatTrack.id }.reason shouldBe
                    QuickPickReason.ON_REPEAT
                feed.quickPicks.first { it.track.id == oldTrack.id }.reason shouldBe
                    QuickPickReason.LONG_TIME_NO_HEAR
                val skippedEntry = feed.quickPicks.firstOrNull { it.track.id == skippedTrack.id }
                (skippedEntry == null || skippedEntry.reason == QuickPickReason.NONE) shouldBe true
                feed.quickPicks.any { it.track.id == pinnedTrack.id } shouldBe true
            }
        }

        context("Daily Mix") {
            test("returns empty when fewer than 3 tracks exist") {
                val feed =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            tracks = listOf(testTrack("t1", genre = "Jazz"), testTrack("t2")),
                            nowEpochMs = BASE_NOW_MS,
                        ),
                    )

                feed.dailyMixes.shouldBeEmpty()
            }

            test("builds up to 4 genre mixes deterministically for the same daySeed") {
                val genres = listOf("Shoegaze", "Jazz", "Ambient", "Techno", "Folk")
                val tracks = genres.flatMapIndexed { gIdx, genre ->
                    (1..4).map { tIdx ->
                        testTrack(
                            id = "g$gIdx-t$tIdx",
                            artistId = "artist-$gIdx-$tIdx",
                            genre = genre,
                        )
                    }
                }

                val input = HomeCurationInput(tracks = tracks, nowEpochMs = BASE_NOW_MS)
                val feedA = HomeCurationEngine.buildHomeFeed(input)
                val feedB = HomeCurationEngine.buildHomeFeed(input)

                feedA.dailyMixes shouldHaveSize 4
                feedA.dailyMixes.map { it.index } shouldContainExactly listOf(1, 2, 3, 4)
                feedA.dailyMixes shouldBe feedB.dailyMixes
                feedA.dailyMixes.all { it.trackIds.size >= 3 } shouldBe true
            }

            test("falls back to artist and favorites clusters when genres are sparse") {
                val tracks =
                    listOf(
                        testTrack("a1", artistId = "ar-a", isFavorite = false),
                        testTrack("a2", artistId = "ar-a", isFavorite = false),
                        testTrack("a3", artistId = "ar-a", isFavorite = false),
                        testTrack("f1", artistId = "ar-1", isFavorite = true),
                        testTrack("f2", artistId = "ar-2", isFavorite = true),
                        testTrack("f3", artistId = "ar-3", isFavorite = true),
                    )

                val feed =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(tracks = tracks, nowEpochMs = BASE_NOW_MS),
                    )

                feed.dailyMixes shouldHaveSize 2
                feed.dailyMixes.all { it.trackIds.size >= 3 } shouldBe true
            }
        }

        context("Suggested Mood") {
            test("selects default mood per bucket and rotates cleanly with moodOffset") {
                val tracks = listOf(testTrack("t1", genre = "Ambient"))

                val expectedDefaults =
                    mapOf(
                        9 to ListeningMood.ENERGY,
                        14 to ListeningMood.FOCUS,
                        19 to ListeningMood.WIND_DOWN,
                        23 to ListeningMood.LATE_NIGHT,
                    )
                expectedDefaults.forEach { [hour, expectedMood] ->
                    val feed =
                        HomeCurationEngine.buildHomeFeed(
                            HomeCurationInput(
                                tracks = tracks,
                                nowEpochMs = BASE_NOW_MS,
                                localHour = hour,
                            ),
                        )
                    feed.suggestedMood.shouldNotBeNull().mood shouldBe expectedMood
                }

                val rotated =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            tracks = tracks,
                            nowEpochMs = BASE_NOW_MS,
                            localHour = 19,
                            moodOffset = 1,
                        ),
                    )
                rotated.suggestedMood.shouldNotBeNull().mood shouldBe ListeningMood.CALM

                val wrapped =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            tracks = tracks,
                            nowEpochMs = BASE_NOW_MS,
                            localHour = 19,
                            moodOffset = ListeningMood.entries.size,
                        ),
                    )
                wrapped.suggestedMood.shouldNotBeNull().mood shouldBe ListeningMood.WIND_DOWN
            }

            test("matches genre keywords first and falls back when genres do not match") {
                val ambientTrack = testTrack("amb", genre = "Ambient")
                val metalTrack = testTrack("met", genre = "Heavy Metal")

                val matchedFeed =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            tracks = listOf(metalTrack, ambientTrack),
                            nowEpochMs = BASE_NOW_MS,
                            localHour = 19,
                        ),
                    )
                val matchedMood = matchedFeed.suggestedMood.shouldNotBeNull()
                matchedMood.trackIds.first() shouldBe ambientTrack.id

                val fallbackFeed =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            tracks = listOf(testTrack("unknown", genre = "Experimental Noise")),
                            nowEpochMs = BASE_NOW_MS,
                            localHour = 19,
                        ),
                    )
                fallbackFeed.suggestedMood.shouldNotBeNull().trackIds.shouldNotBeEmpty()
            }
        }

        context("Album Recommendations") {
            test("produces up to 2 distinct albums for NEW_FROM_ARTIST and SIMILAR_TO_ALBUM") {
                val topAlbum = testAlbum("al-top", artistId = "ar-1", releaseYear = 2020)
                val newerAlbum = testAlbum("al-new", artistId = "ar-1", releaseYear = 2025)
                val similarAlbum = testAlbum("al-sim", artistId = "ar-2", releaseYear = 2023)
                val otherAlbum = testAlbum("al-other", artistId = "ar-3", releaseYear = 2023)

                val tracks =
                    listOf(
                        testTrack("t-top", artistId = "ar-1", albumId = "al-top", genre = "Jazz"),
                        testTrack("t-new", artistId = "ar-1", albumId = "al-new", genre = "Jazz"),
                        testTrack("t-sim", artistId = "ar-2", albumId = "al-sim", genre = "Jazz"),
                        testTrack(
                            "t-oth",
                            artistId = "ar-3",
                            albumId = "al-other",
                            genre = "Metal",
                        ),
                    )
                val events =
                    listOf(
                        playEvent("t-top", BASE_NOW_MS - DAY_MS),
                        playEvent("t-top", BASE_NOW_MS - 2 * DAY_MS),
                    )

                val feed =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            tracks = tracks,
                            albums = listOf(topAlbum, newerAlbum, similarAlbum, otherAlbum),
                            playEvents = events,
                            followedArtistIds = setOf(ArtistId("ar-1")),
                            nowEpochMs = BASE_NOW_MS,
                        ),
                    )

                feed.albumRecommendations shouldHaveSize 2
                feed.albumRecommendations.map { it.album.id }.distinct() shouldHaveSize 2
                feed.albumRecommendations[0] shouldBe
                    AlbumRecommendation(
                        album = newerAlbum,
                        reason = AlbumRecommendationReason.NEW_FROM_ARTIST,
                        referenceLabel = newerAlbum.artistName,
                    )
                feed.albumRecommendations[1] shouldBe
                    AlbumRecommendation(
                        album = similarAlbum,
                        reason = AlbumRecommendationReason.SIMILAR_TO_ALBUM,
                        referenceLabel = topAlbum.title,
                    )
            }
        }

        context("Albums filter") {
            test("NEW sorts by addedAtEpochMs then releaseYear and caps at 6") {
                val albums =
                    (1..8).map { idx ->
                        testAlbum(id = "al-$idx", releaseYear = 2010 + idx)
                    }
                val tracks =
                    listOf(
                        testTrack("t-8", albumId = "al-8", addedAtEpochMs = 5_000L),
                        testTrack("t-7", albumId = "al-7", addedAtEpochMs = 5_000L),
                        testTrack("t-6", albumId = "al-6", addedAtEpochMs = 4_000L),
                        testTrack("t-5", albumId = "al-5", addedAtEpochMs = 3_000L),
                        testTrack("t-4", albumId = "al-4", addedAtEpochMs = 2_000L),
                        testTrack("t-3", albumId = "al-3", addedAtEpochMs = 1_000L),
                    )

                val feed =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            tracks = tracks,
                            albums = albums,
                            albumFilter = HomeAlbumFilter.NEW,
                            nowEpochMs = BASE_NOW_MS,
                        ),
                    )

                feed.albums shouldHaveSize 6
                feed.albums.map { it.id } shouldContainExactly
                    listOf("al-8", "al-7", "al-6", "al-5", "al-4", "al-3").map(::AlbumId)
            }

            test("SAVED returns only savedAlbumIds capped at 6") {
                val albums =
                    (1..8).map { idx -> testAlbum(id = "al-$idx", releaseYear = 2010 + idx) }
                val savedIds = (1..7).map { idx -> AlbumId("al-$idx") }.toSet()

                val feed =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            albums = albums,
                            savedAlbumIds = savedIds,
                            albumFilter = HomeAlbumFilter.SAVED,
                            nowEpochMs = BASE_NOW_MS,
                        ),
                    )

                feed.albums shouldHaveSize 6
                feed.albums.all { it.id in savedIds } shouldBe true
                feed.albums.map { it.id } shouldContain AlbumId("al-7")
            }

            test("REVISIT returns played albums ordered oldest lastPlayedEpochMs first, cap 6") {
                val albums = (1..8).map { idx -> testAlbum(id = "al-$idx") }
                val tracks = (1..8).map { idx -> testTrack(id = "t-$idx", albumId = "al-$idx") }
                val events =
                    (1..7).map { idx ->
                        playEvent("t-$idx", startedAtEpochMs = BASE_NOW_MS - idx * DAY_MS)
                    }

                val feed =
                    HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(
                            tracks = tracks,
                            albums = albums,
                            playEvents = events,
                            albumFilter = HomeAlbumFilter.REVISIT,
                            nowEpochMs = BASE_NOW_MS,
                        ),
                    )

                feed.albums shouldHaveSize 6
                feed.albums.map { it.id } shouldContainExactly
                    listOf("al-7", "al-6", "al-5", "al-4", "al-3", "al-2").map(::AlbumId)
            }
        }
    })
