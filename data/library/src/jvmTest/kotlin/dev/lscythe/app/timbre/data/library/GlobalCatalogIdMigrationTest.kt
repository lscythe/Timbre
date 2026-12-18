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

package dev.lscythe.app.timbre.data.library

import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.database.TimbreDatabaseQueries
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

private const val GLOBAL_ARTIST = "artist:marlowe-fen"
private const val GLOBAL_ALBUM = "album:marlowe-fen:night-ferry"
private const val LOCAL_ARTIST = "builtin.local:artist:marlowe-fen"
private const val LOCAL_ALBUM = "builtin.local:album:marlowe-fen:night-ferry"
private const val SERVER_ARTIST = "server:alpha:artist:marlowe-fen"
private const val SERVER_ALBUM = "server:alpha:album:marlowe-fen:night-ferry"
private const val ARTIST_KIND = "ARTIST"
private const val ALBUM_KIND = "ALBUM"

private fun newQueries(): TimbreDatabaseQueries =
    TimbreDatabase(JvmDatabaseDriverFactory.inMemory().createDriver()).timbreDatabaseQueries

private fun TimbreDatabaseQueries.seedTrack(
    trackId: String,
    artistId: String,
    albumId: String,
    position: Long = 0L,
) {
    upsertArtist(artistId, "Marlowe Fen", null, null, 1L)
    upsertAlbum(albumId, "Night Ferry", artistId, "Marlowe Fen", null, null, 1L)
    upsertTrack(
        trackId,
        "Harbour Lights",
        albumId,
        "Marlowe Fen",
        null,
        null,
        1L,
        null,
        null,
        0L,
        1L,
    )
    upsertTrackArtist(trackId, artistId, position)
}

private fun TimbreDatabaseQueries.seedLegacyFromTwoSources() {
    seedTrack("t-local", LOCAL_ARTIST, LOCAL_ALBUM)
    seedTrack("t-server", SERVER_ARTIST, SERVER_ALBUM, position = 2L)
}

private fun TimbreDatabaseQueries.snapshot(): List<Any?> =
    listOf(
        selectAllArtists().executeAsList(),
        selectAllAlbums().executeAsList(),
        selectAllTrackArtists().executeAsList(),
        selectTracksByAlbumId(GLOBAL_ALBUM).executeAsList(),
        selectSavedItemIds(ARTIST_KIND).executeAsList(),
        selectSavedItemIds(ALBUM_KIND).executeAsList(),
    )

class GlobalCatalogIdMigrationTest :
    FunSpec({
        test("two sources with the same artist and album share one artist and one album") {
            runTest {
                val library =
                    twoSourceLibrary(
                        local = listOf(harbourLights("file-1")),
                        server = listOf(harbourLights("srv-1")),
                    )

                library.syncLocal()
                library.syncServer()

                library.repository
                    .observeArtists()
                    .first()
                    .map { it.id.value }
                    .shouldContainExactly(GLOBAL_ARTIST)
                library.repository
                    .observeAlbums()
                    .first()
                    .map { it.id.value }
                    .shouldContainExactly(GLOBAL_ALBUM)
            }
        }

        test("legacy rows from two sources collapse into one global artist and album") {
            val queries = newQueries()
            queries.seedLegacyFromTwoSources()

            GlobalCatalogIdMigrator.migrate(queries)

            queries
                .selectAllArtists()
                .executeAsList()
                .map { it.id }
                .shouldContainExactly(GLOBAL_ARTIST)
            queries
                .selectAllAlbums()
                .executeAsList()
                .map { it.id }
                .shouldContainExactly(GLOBAL_ALBUM)
        }

        test("migration keeps every track artist link with its position") {
            val queries = newQueries()
            queries.seedLegacyFromTwoSources()

            GlobalCatalogIdMigrator.migrate(queries)

            queries
                .selectAllTrackArtists()
                .executeAsList()
                .map {
                    Triple(it.track_id, it.artist_id, it.position)
                }
                .shouldContainExactlyInAnyOrder(
                    Triple("t-local", GLOBAL_ARTIST, 0L),
                    Triple("t-server", GLOBAL_ARTIST, 2L),
                )
        }

        test("migration repoints album artist and track album") {
            val queries = newQueries()
            queries.seedLegacyFromTwoSources()

            GlobalCatalogIdMigrator.migrate(queries)

            queries.selectAllAlbums().executeAsList().single().artist_id shouldBe GLOBAL_ARTIST
            queries
                .selectTracksByAlbumId(GLOBAL_ALBUM)
                .executeAsList()
                .map { it.id }
                .shouldContainExactlyInAnyOrder("t-local", "t-server")
        }

        test("saved artists and albums survive and are not lost when both legacy ids were saved") {
            val queries = newQueries()
            queries.seedLegacyFromTwoSources()
            queries.insertSavedItem(ARTIST_KIND, LOCAL_ARTIST, 1L)
            queries.insertSavedItem(ARTIST_KIND, SERVER_ARTIST, 2L)
            queries.insertSavedItem(ALBUM_KIND, SERVER_ALBUM, 3L)

            GlobalCatalogIdMigrator.migrate(queries)

            queries
                .selectSavedItemIds(ARTIST_KIND)
                .executeAsList()
                .shouldContainExactly(GLOBAL_ARTIST)
            queries
                .selectSavedItemIds(ALBUM_KIND)
                .executeAsList()
                .shouldContainExactly(GLOBAL_ALBUM)
        }

        test("running the migration twice changes nothing the second time") {
            val queries = newQueries()
            queries.seedLegacyFromTwoSources()
            queries.insertSavedItem(ARTIST_KIND, LOCAL_ARTIST, 1L)
            GlobalCatalogIdMigrator.migrate(queries)
            val afterFirstRun = queries.snapshot()

            GlobalCatalogIdMigrator.migrate(queries)

            queries.snapshot() shouldBe afterFirstRun
        }

        test("a database that only has global ids is untouched") {
            val queries = newQueries()
            queries.seedTrack("t-1", GLOBAL_ARTIST, GLOBAL_ALBUM)
            queries.insertSavedItem(ARTIST_KIND, GLOBAL_ARTIST, 1L)
            val before = queries.snapshot()

            GlobalCatalogIdMigrator.migrate(queries)

            queries.snapshot() shouldBe before
            queries.selectAllArtists().executeAsList() shouldHaveSize 1
        }
    })
