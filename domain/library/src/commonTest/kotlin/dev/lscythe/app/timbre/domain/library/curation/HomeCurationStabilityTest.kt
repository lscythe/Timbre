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

import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.GenreTag
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.domain.library.TrackPlayAggregate
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

private const val STABILITY_DAY_MS = 86_400_000L
private const val STABILITY_HOUR_MS = 3_600_000L
private const val STABILITY_BASE_NOW_MS = 1_797_440_000_000L

class HomeCurationStabilityTest :
    FunSpec({
        test("REVISIT and LONG_TIME_NO_HEAR work from SQL aggregates even with empty events") {
            val oldAlbum = Album(id = AlbumId("al-old"), title = "Old Album", artistName = "Artist")
            val oldTrack = stabilityTrack(id = "t-old", albumId = "al-old", genre = "Indie")
            val aggregate =
                TrackPlayAggregate(
                    trackId = oldTrack.id,
                    totalPlays = 3,
                    nonSkippedPlays = 3,
                    recentNonSkippedPlays = 0,
                    playsBeforeDayStart = 3,
                    lastNonSkippedAtEpochMs = STABILITY_BASE_NOW_MS - 30 * STABILITY_DAY_MS,
                )

            val feed =
                HomeCurationEngine.buildHomeFeed(
                    HomeCurationInput(
                        tracks = listOf(oldTrack),
                        albums = listOf(oldAlbum),
                        playEvents = emptyList(),
                        playAggregates = listOf(aggregate),
                        albumFilter = HomeAlbumFilter.REVISIT,
                        nowEpochMs = STABILITY_BASE_NOW_MS,
                    ),
                )

            feed.albums.map { it.id } shouldContainExactly listOf(oldAlbum.id)
            feed.quickPicks.first().reason shouldBe QuickPickReason.LONG_TIME_NO_HEAR
        }

        test("Daily Mix uses semantic cluster IDs and does not reorder on same-day plays") {
            val jazzTracks = (1..3).map { stabilityTrack("j-$it", genre = "Jazz") }
            val rockTracks = (1..3).map { stabilityTrack("r-$it", genre = "Rock") }
            val tracks = jazzTracks + rockTracks
            val startOfDay = STABILITY_BASE_NOW_MS / STABILITY_DAY_MS * STABILITY_DAY_MS
            val priorEvents =
                listOf(
                    stabilityEvent("j-1", startedAtEpochMs = startOfDay - STABILITY_DAY_MS),
                    stabilityEvent("j-2", startedAtEpochMs = startOfDay - STABILITY_DAY_MS),
                )
            val sameDayRockPlays =
                (1..5).map { idx ->
                    stabilityEvent("r-1", startedAtEpochMs = startOfDay + idx * 60_000L)
                }

            val before =
                HomeCurationEngine.buildHomeFeed(
                    HomeCurationInput(
                        tracks = tracks,
                        playEvents = priorEvents,
                        nowEpochMs = startOfDay + STABILITY_HOUR_MS,
                        startOfLocalDayEpochMs = startOfDay,
                    ),
                )
            val after =
                HomeCurationEngine.buildHomeFeed(
                    HomeCurationInput(
                        tracks = tracks,
                        playEvents = priorEvents + sameDayRockPlays,
                        nowEpochMs = startOfDay + 2 * STABILITY_HOUR_MS,
                        startOfLocalDayEpochMs = startOfDay,
                    ),
                )

            before.dailyMixes
                .map { it.id }
                .filter { it.startsWith("daily-mix-genre-") } shouldContainExactly
                listOf("daily-mix-genre-jazz", "daily-mix-genre-rock")
            after.dailyMixes shouldBe before.dailyMixes
        }

        test("Daily Mix IDs stay distinct and deterministic when genre slugs collide") {
            val dashedTracks = (1..3).map { stabilityTrack("dash-$it", genre = "Hip-Hop") }
            val spacedTracks = (1..3).map { stabilityTrack("space-$it", genre = "Hip Hop") }
            val tracks = dashedTracks + spacedTracks

            fun buildFeedMixes() =
                HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(tracks = tracks, nowEpochMs = STABILITY_BASE_NOW_MS),
                    )
                    .dailyMixes

            val allMixes = buildFeedMixes()
            val mixes = allMixes.filter { it.id.startsWith("daily-mix-genre-") }

            allMixes.map { it.id }.toSet().size shouldBe allMixes.size
            mixes.size shouldBe 2
            mixes.all { isDailyMixPlaylistId(PlaylistId(it.id)) } shouldBe true
            val tracksById = mixes.associate { it.id to it.trackIds.map(TrackId::value).toSet() }
            tracksById.values.toSet() shouldBe
                setOf(
                    dashedTracks.map { it.id.value }.toSet(),
                    spacedTracks.map { it.id.value }.toSet(),
                )
            buildFeedMixes() shouldBe allMixes
        }

        test("legacy numeric Daily Mix IDs resolve to the matching mix by one-based position") {
            val tracks =
                (1..3).map { stabilityTrack("j-$it", genre = "Jazz") } +
                    (1..3).map { stabilityTrack("r-$it", genre = "Rock") }
            val fixedTimeProvider = stabilityFixedTimeProvider(STABILITY_BASE_NOW_MS)
            val currentMixIds =
                HomeCurationEngine.buildHomeFeed(
                        HomeCurationInput(tracks = tracks, nowEpochMs = STABILITY_BASE_NOW_MS),
                    )
                    .dailyMixes
                    .map { it.id }

            fun resolve(id: String) =
                resolveDailyMixPlaylist(
                    playlistId = PlaylistId(id),
                    tracks = tracks,
                    playAggregates = emptyList(),
                    localTimeProvider = fixedTimeProvider,
                )

            val legacySecond = resolve("daily-mix-2")
            legacySecond?.id shouldBe PlaylistId(currentMixIds[1])
            legacySecond?.trackIds shouldBe resolve(currentMixIds[1])?.trackIds
            resolve("daily-mix-1")?.id shouldBe PlaylistId(currentMixIds[0])
            resolve("daily-mix-0") shouldBe null
            resolve("daily-mix-99") shouldBe null
        }

        test("UTC+7 local hour bucketing and local midnight rollover match Jakarta time") {
            val offsetMs = 7L * STABILITY_HOUR_MS
            val jakartaProvider =
                object : LocalTimeProvider {
                    override fun nowEpochMs(): Long = 13L * STABILITY_HOUR_MS

                    override fun localHourAt(epochMs: Long): Int =
                        ((epochMs + offsetMs) / STABILITY_HOUR_MS).mod(24L).toInt()

                    override fun localDayKey(epochMs: Long): Long =
                        (epochMs + offsetMs) / STABILITY_DAY_MS

                    override fun startOfLocalDayEpochMs(epochMs: Long): Long =
                        (epochMs + offsetMs) / STABILITY_DAY_MS * STABILITY_DAY_MS - offsetMs

                    override fun millisUntilNextHour(epochMs: Long): Long = STABILITY_HOUR_MS
                }
            val eveningTrack = stabilityTrack("t-ev", genre = "Experimental")
            val morningTrack = stabilityTrack("t-mo", genre = "Experimental")
            val now = jakartaProvider.nowEpochMs()
            val events =
                listOf(
                    stabilityEvent("t-ev", startedAtEpochMs = now - STABILITY_DAY_MS),
                    stabilityEvent(
                        "t-mo",
                        startedAtEpochMs = 2L * STABILITY_HOUR_MS - STABILITY_DAY_MS,
                    ),
                )
            val feed =
                HomeCurationEngine.buildHomeFeed(
                    HomeCurationInput(
                        tracks = listOf(morningTrack, eveningTrack),
                        playEvents = events,
                        nowEpochMs = now,
                        localHour = jakartaProvider.localHour(),
                        localDayKey = jakartaProvider.localDayKey(now),
                        startOfLocalDayEpochMs = jakartaProvider.startOfLocalDayEpochMs(now),
                        localHourOf = jakartaProvider::localHourAt,
                    ),
                )

            feed.timeOfDayBucket shouldBe TimeOfDayBucket.EVENING
            feed.suggestedMood?.trackIds?.first() shouldBe eveningTrack.id
        }

        test("genre keyword matching respects word boundaries so rap does not match trap") {
            val trapTrack = stabilityTrack("t-trap", genre = "Trap")
            val rapTrack = stabilityTrack("t-rap", genre = "Cloud Rap")

            val feed =
                HomeCurationEngine.buildHomeFeed(
                    HomeCurationInput(
                        tracks = listOf(trapTrack, rapTrack),
                        nowEpochMs = STABILITY_BASE_NOW_MS,
                        localHour = 9,
                    ),
                )

            feed.suggestedMood?.mood shouldBe ListeningMood.ENERGY
            feed.suggestedMood?.trackIds?.first() shouldBe rapTrack.id
        }
    })

private fun stabilityFixedTimeProvider(nowEpochMs: Long): LocalTimeProvider =
    object : LocalTimeProvider {
        override fun nowEpochMs(): Long = nowEpochMs

        override fun localHourAt(epochMs: Long): Int =
            (epochMs / STABILITY_HOUR_MS).mod(24L).toInt()

        override fun localDayKey(epochMs: Long): Long = epochMs / STABILITY_DAY_MS

        override fun startOfLocalDayEpochMs(epochMs: Long): Long =
            epochMs / STABILITY_DAY_MS * STABILITY_DAY_MS

        override fun millisUntilNextHour(epochMs: Long): Long = STABILITY_HOUR_MS
    }

private fun stabilityTrack(
    id: String,
    albumId: String? = null,
    genre: String,
): Track =
    Track(
        id = TrackId(id),
        title = "Track $id",
        artistIds = listOf(ArtistId("ar-1")),
        artistDisplayName = "Artist 1",
        albumId = albumId?.let(::AlbumId),
        durationMs = 180_000L,
        genres = listOf(GenreTag(primaryGenre = genre)),
    )

private fun stabilityEvent(trackId: String, startedAtEpochMs: Long): PlayEvent =
    PlayEvent(
        trackId = TrackId(trackId),
        sourceId = SourceId("local"),
        startedAtEpochMs = startedAtEpochMs,
        playedDurationMs = 180_000L,
        isCompleted = true,
        isSkipped = false,
    )
