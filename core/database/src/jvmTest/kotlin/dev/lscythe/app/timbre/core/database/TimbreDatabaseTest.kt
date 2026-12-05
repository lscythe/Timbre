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

package dev.lscythe.app.timbre.core.database

import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.DownloadStatus
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class TimbreDatabaseTest :
    FunSpec({
        test("enforces foreign key cascades across tracks and track sources") {
            val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
            val queries = database.timbreDatabaseQueries

            queries.upsertArtist("artist-1", "Ludovico Einaudi", "Einaudi", null, 1_000L)
            queries.upsertAlbum(
                id = "album-1",
                title = "Una Mattina",
                artist_id = "artist-1",
                artist_name = "Ludovico Einaudi",
                release_year = 2004L,
                artwork_uri = null,
                updated_at = 1_000L,
            )
            queries.upsertTrack(
                id = "track-1",
                title = "Nuvole Bianche",
                album_id = "album-1",
                artist_display_name = "Ludovico Einaudi",
                track_number = 12L,
                disc_number = 1L,
                duration_ms = 357_000L,
                release_year = 2004L,
                artwork_uri = null,
                is_favorite = 1L,
                added_at = 2_000L,
            )
            queries.upsertTrackSource(
                id = "ts-1",
                track_id = "track-1",
                source_id = "builtin.local",
                provider_track_id = "local-1",
                uri = "file:///music/nuvole.flac",
                mime_type = "audio/flac",
                available_qualities_json = """["LOSSLESS","HI_RES_LOSSLESS"]""",
                priority = 0L,
            )
            queries.upsertTrackSource(
                id = "ts-2",
                track_id = "track-1",
                source_id = "builtin.opensubsonic",
                provider_track_id = "sub-1",
                uri = "https://nas.local/stream/sub-1",
                mime_type = "audio/flac",
                available_qualities_json = """["LOSSLESS"]""",
                priority = 1L,
            )

            queries
                .selectTrackSourcesByTrackId("track-1")
                .executeAsList()
                .map { it.source_id }
                .shouldContainExactly("builtin.local", "builtin.opensubsonic")

            queries.deleteTrackById("track-1")
            queries.selectTrackSourcesByTrackId("track-1").executeAsList().shouldBeEmpty()
        }

        test("groups playlists by primary genre and subgenre") {
            val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
            val queries = database.timbreDatabaseQueries

            queries.upsertPlaylist("pl-3", "Unsorted", null, null, null, null, 0L, 1L, 1L)
            queries.upsertPlaylist(
                id = "pl-2",
                name = "Deep Ambient",
                description = null,
                artwork_uri = null,
                primary_genre = "Electronic",
                subgenre = "Ambient",
                is_smart = 0L,
                created_at = 1L,
                updated_at = 1L,
            )
            queries.upsertPlaylist(
                id = "pl-1",
                name = "Classical Piano",
                description = null,
                artwork_uri = null,
                primary_genre = "Classical",
                subgenre = "Solo Piano",
                is_smart = 0L,
                created_at = 1L,
                updated_at = 1L,
            )

            queries
                .selectPlaylistsGroupedByGenre()
                .executeAsList()
                .map { it.id }
                .shouldContainExactly("pl-1", "pl-2", "pl-3")
        }

        test("tracks play events, download status transitions, and FTS5 search") {
            val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
            val queries = database.timbreDatabaseQueries

            queries.upsertTrack(
                id = "track-2",
                title = "Experience",
                album_id = null,
                artist_display_name = "Ludovico Einaudi",
                track_number = 1L,
                disc_number = 1L,
                duration_ms = 315_000L,
                release_year = 2013L,
                artwork_uri = null,
                is_favorite = 0L,
                added_at = 3_000L,
            )
            queries.insertPlayEvent("track-2", "builtin.local", 10_000L, 315_000L, 1L, 0L)
            queries.selectRecentPlayEvents(5L).executeAsList().single().track_id shouldBe "track-2"

            queries.upsertDownloadItem(
                id = "dl-1",
                track_id = "track-2",
                source_id = "builtin.opensubsonic",
                requested_quality = AudioQuality.LOSSLESS.name,
                status = DownloadStatus.QUEUED.name,
                bytes_downloaded = 0L,
                total_bytes = 32_000_000L,
                local_file_path = null,
                failure_reason = null,
                created_at = 10_000L,
                updated_at = 10_000L,
            )
            queries.updateDownloadProgress(
                status = DownloadStatus.COMPLETED.name,
                bytes_downloaded = 32_000_000L,
                total_bytes = 32_000_000L,
                local_file_path = "/downloads/experience.flac",
                failure_reason = null,
                updated_at = 11_000L,
                id = "dl-1",
            )
            queries.selectDownloadById("dl-1").executeAsOne().status shouldBe
                DownloadStatus.COMPLETED.name

            queries.upsertTrackFts(
                track_id = "track-2",
                title = "Experience",
                artist_display_name = "Ludovico Einaudi",
                album_title = "In a Time Lapse",
                genres = "Classical Neoclassical",
            )
            queries
                .searchTrackIdsFts("einaudi*")
                .executeAsList()
                .map { it.track_id }
                .shouldContainExactly("track-2")
        }
    })
