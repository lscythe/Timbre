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
import io.kotest.matchers.collections.shouldHaveSize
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

        test("distinct pairs disappear when either track is deleted") {
            val queries =
                createTimbreDatabase(JvmDatabaseDriverFactory.inMemory()).timbreDatabaseQueries
            listOf("track-a", "track-b", "track-c").forEach { id ->
                queries.upsertTrack(id, id, null, "Artist", null, null, 1_000L, null, null, 0L, 1L)
            }
            queries.insertTrackDistinctPair("track-a", "track-b")
            queries.insertTrackDistinctPair("track-b", "track-c")
            queries.insertTrackDistinctPair("track-a", "track-b")

            queries.selectAllTrackDistinctPairs().executeAsList() shouldHaveSize 2

            queries.deleteTrackById("track-b")

            queries.selectAllTrackDistinctPairs().executeAsList().shouldBeEmpty()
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

            queries.rebuildTrackFts()
            queries
                .searchTrackIdsFts("einaudi*")
                .executeAsList()
                .map { it.track_id }
                .shouldContainExactly("track-2")
        }

        test("queries albums, artists, ordered album tracks, favorites, and artist tracks") {
            val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
            val queries = database.timbreDatabaseQueries

            queries.upsertArtist("artist-b", "The Beatles", "Beatles, The", null, 1_000L)
            queries.upsertArtist("artist-a", "Adele", null, null, 1_000L)
            queries.upsertAlbum("album-2", "Abbey Road", "artist-b", "The Beatles", 1969L, null, 1L)
            queries.upsertAlbum("album-1", "21", "artist-a", "Adele", 2011L, null, 1L)

            queries
                .selectAllArtists()
                .executeAsList()
                .map { it.id }
                .shouldContainExactly("artist-a", "artist-b")
            queries
                .selectAllAlbums()
                .executeAsList()
                .map { it.id }
                .shouldContainExactly("album-1", "album-2")

            queries.upsertTrack(
                id = "t-d2-1",
                title = "Disc 2 Track 1",
                album_id = "album-2",
                artist_display_name = "The Beatles",
                track_number = 1L,
                disc_number = 2L,
                duration_ms = 200_000L,
                release_year = 1969L,
                artwork_uri = null,
                is_favorite = 0L,
                added_at = 1_000L,
            )
            queries.upsertTrack(
                id = "t-d1-2",
                title = "Something",
                album_id = "album-2",
                artist_display_name = "The Beatles",
                track_number = 2L,
                disc_number = 1L,
                duration_ms = 183_000L,
                release_year = 1969L,
                artwork_uri = null,
                is_favorite = 0L,
                added_at = 2_000L,
            )
            queries.upsertTrack(
                id = "t-d1-1",
                title = "Come Together",
                album_id = "album-2",
                artist_display_name = "The Beatles",
                track_number = 1L,
                disc_number = 1L,
                duration_ms = 259_000L,
                release_year = 1969L,
                artwork_uri = null,
                is_favorite = 0L,
                added_at = 3_000L,
            )
            queries.upsertTrackArtist("t-d1-1", "artist-b", 0L)
            queries.upsertTrackArtist("t-d1-2", "artist-b", 0L)

            queries
                .selectTracksByAlbumId("album-2")
                .executeAsList()
                .map { it.id }
                .shouldContainExactly("t-d1-1", "t-d1-2", "t-d2-1")
            queries
                .selectTracksByArtistId("artist-b")
                .executeAsList()
                .map { it.id }
                .shouldContainExactly("t-d1-1", "t-d1-2")

            queries.updateTrackFavorite(1L, 5_000L, "t-d1-1")
            queries.selectTrackById("t-d1-1").executeAsOne().is_favorite shouldBe 1L
            queries.selectTrackById("t-d1-1").executeAsOne().favorited_at shouldBe 5_000L
        }

        test("updates existing rows without cascading deletes and prunes orphaned catalog rows") {
            val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
            val queries = database.timbreDatabaseQueries

            queries.upsertArtist("a-1", "Artist One", null, null, 1_000L)
            queries.upsertAlbum("alb-1", "Album One", "a-1", "Artist One", 2020L, null, 1_000L)
            queries.upsertTrack(
                id = "tr-1",
                title = "Track One",
                album_id = "alb-1",
                artist_display_name = "Artist One",
                track_number = 1L,
                disc_number = 1L,
                duration_ms = 180_000L,
                release_year = 2020L,
                artwork_uri = null,
                is_favorite = 1L,
                added_at = 1_000L,
            )
            queries.upsertTrackArtist("tr-1", "a-1", 0L)
            queries.upsertTrackSource(
                id = "src-1",
                track_id = "tr-1",
                source_id = "builtin.local",
                provider_track_id = "p-1",
                uri = "file:///one.flac",
                mime_type = "audio/flac",
                available_qualities_json = "[]",
                priority = 0L,
            )
            queries.insertQueueItemIfTrackExists(0L, "builtin.local", 1_500L, 1L, "tr-1")
            queries.insertPlayEvent("tr-1", "builtin.local", 1_600L, 180_000L, 1L, 0L)

            // Re-upserting artist, album, and track preserves dependent rows.
            queries.upsertArtist("a-1", "Artist One", null, null, 2_000L)
            queries.upsertAlbum("alb-1", "Album One", "a-1", "Artist One", 2020L, null, 2_000L)
            queries.upsertTrack(
                id = "tr-1",
                title = "Track One (Remastered)",
                album_id = "alb-1",
                artist_display_name = "Artist One",
                track_number = 1L,
                disc_number = 1L,
                duration_ms = 180_000L,
                release_year = 2020L,
                artwork_uri = null,
                is_favorite = 1L,
                added_at = 1_000L,
            )

            queries.selectTrackById("tr-1").executeAsOne().album_id shouldBe "alb-1"
            queries.selectQueueItems().executeAsList().map { it.track_id } shouldBe listOf("tr-1")
            queries.selectRecentPlayEvents(10L).executeAsList().map { it.track_id } shouldBe
                listOf("tr-1")

            // Deleting the sole track source orphans track, album, and artist.
            queries.deleteTrackSourceById("src-1")
            queries.deleteOrphanTracks()
            queries.deleteOrphanAlbums()
            queries.deleteOrphanArtists()

            queries.selectAllTracks().executeAsList().shouldBeEmpty()
            queries.selectAllAlbums().executeAsList().shouldBeEmpty()
            queries.selectAllArtists().executeAsList().shouldBeEmpty()
            queries.clearQueueItems()
            queries.selectQueueItems().executeAsList().shouldBeEmpty()
        }

        test("persists, updates, toggles, and deletes server accounts") {
            val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
            val queries = database.timbreDatabaseQueries

            queries.upsertServerAccount(
                id = "srv-2",
                source_id = "opensubsonic:srv-2",
                display_name = "Studio Navidrome",
                base_url = "https://studio.example.com",
                username = "alex",
                credential_id = "cred-2",
                is_enabled = 1L,
                created_at = 2_000L,
                server_type = "OPENSUBSONIC",
                use_legacy_auth = 1L,
                last_synced_at = null,
                last_sync_error = null,
                track_count = 0L,
            )
            queries.upsertServerAccount(
                id = "srv-1",
                source_id = "opensubsonic:srv-1",
                display_name = "Home NAS",
                base_url = "https://nas.example.com",
                username = "lscythe",
                credential_id = "cred-1",
                is_enabled = 1L,
                created_at = 1_000L,
                server_type = "OPENSUBSONIC",
                use_legacy_auth = 0L,
                last_synced_at = null,
                last_sync_error = null,
                track_count = 0L,
            )

            queries
                .selectAllServerAccounts()
                .executeAsList()
                .map { it.id }
                .shouldContainExactly("srv-1", "srv-2")

            queries.updateServerAccountSyncStatus(
                last_synced_at = 5_000L,
                last_sync_error = "Temporary timeout",
                track_count = 420L,
                id = "srv-1",
            )
            val synced = queries.selectServerAccountById("srv-1").executeAsOne()
            synced.last_synced_at shouldBe 5_000L
            synced.last_sync_error shouldBe "Temporary timeout"
            synced.track_count shouldBe 420L
            synced.server_type shouldBe "OPENSUBSONIC"
            synced.use_legacy_auth shouldBe 0L

            queries.updateServerAccountEnabled(is_enabled = 0L, id = "srv-1")
            queries.selectServerAccountById("srv-1").executeAsOne().is_enabled shouldBe 0L
            queries
                .selectEnabledServerAccounts()
                .executeAsList()
                .map { it.id }
                .shouldContainExactly("srv-2")

            queries.deleteServerAccountById("srv-1")
            queries.selectServerAccountById("srv-1").executeAsOneOrNull() shouldBe null
            queries
                .selectAllServerAccounts()
                .executeAsList()
                .map { it.id }
                .shouldContainExactly("srv-2")
        }

        test("migration 7 creates the imported playlist table") {
            val driver = JvmDatabaseDriverFactory.inMemory().createDriver()
            driver.execute(null, "DROP TABLE imported_playlist", 0)

            TimbreDatabase.Schema.migrate(driver, 7L, 8L).value

            val database = TimbreDatabase(driver)
            database.timbreDatabaseQueries.insertImportedPlaylist("pl-1", "builtin.local")
            database.timbreDatabaseQueries
                .selectImportedPlaylistById("pl-1")
                .executeAsOne()
                .is_detached shouldBe 0L
        }
    })
