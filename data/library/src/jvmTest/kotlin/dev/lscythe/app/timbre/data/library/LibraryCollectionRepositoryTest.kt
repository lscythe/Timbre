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

import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.database.TimbreDatabaseQueries
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.domain.library.collection.CollectionEntry
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

private const val LOCAL = "builtin.local"
private const val REMOTE = "builtin.opensubsonic"
private const val ALBUM_KIND = "ALBUM"
private const val ARTIST_KIND = "ARTIST"

private class CollectionFixture(
    val queries: TimbreDatabaseQueries,
    val repository: DefaultLibraryCollectionRepository,
) {
    fun track(
        id: String,
        sourceId: String = LOCAL,
        albumId: String? = null,
        artistId: String? = null,
        favoritedAt: Long? = null,
        addedAt: Long = 1_000L,
    ) {
        queries.upsertTrack(
            id = id,
            title = "Title $id",
            album_id = albumId,
            artist_display_name = "Artist",
            track_number = null,
            disc_number = null,
            duration_ms = 100_000L,
            release_year = null,
            artwork_uri = null,
            is_favorite = if (favoritedAt != null) 1L else 0L,
            added_at = addedAt,
        )
        queries.updateTrackFavorite(
            is_favorite = if (favoritedAt != null) 1L else 0L,
            favorited_at = favoritedAt,
            id = id,
        )
        queries.upsertTrackSource(
            "$id-$sourceId",
            id,
            sourceId,
            id,
            "file:///$id",
            "audio/flac",
            "[]",
            0L,
        )
        artistId?.let { queries.upsertTrackArtist(id, it, 0L) }
    }

    fun album(id: String) {
        queries.upsertAlbum(id, "Album $id", null, "Artist", null, null, 1L)
    }

    fun artist(id: String) {
        queries.upsertArtist(id, "Artist $id", null, null, 1L)
    }

    fun play(trackId: String, startedAt: Long) {
        queries.insertPlayEvent(trackId, LOCAL, startedAt, 1L, 1L, 0L)
    }

    fun download(trackId: String, status: String, updatedAt: Long) {
        queries.upsertDownloadItem(
            "dl-$trackId",
            trackId,
            LOCAL,
            "LOSSLESS",
            status,
            0L,
            null,
            null,
            null,
            1L,
            updatedAt,
        )
    }

    fun playlist(id: String, createdAt: Long, trackIds: List<String>) {
        queries.upsertPlaylist(id, "Playlist $id", null, null, null, null, 0L, createdAt, createdAt)
        trackIds.forEachIndexed { index, trackId ->
            queries.insertPlaylistTrack(id, trackId, index.toLong(), 1L)
        }
    }

    suspend fun saved() = repository.observeSavedCollection().first()

    suspend fun downloads() = repository.observeDownloads().first()

    suspend fun deviceFiles() = repository.observeDeviceFiles().first()
}

private fun TestScope.collectionFixture(): CollectionFixture {
    val database: TimbreDatabase = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }
    return CollectionFixture(
        database.timbreDatabaseQueries,
        DefaultLibraryCollectionRepository(database, dispatchers),
    )
}

private inline fun <reified T : CollectionEntry> List<CollectionEntry>.only(): List<T> =
    filterIsInstance<T>()

private fun CollectionEntry.sourceValues(): Set<String> =
    sourceIds.mapTo(mutableSetOf()) { sourceId -> sourceId.value }

class LibraryCollectionRepositoryTest :
    FunSpec({
        context("saved collection") {
            test("liked songs is omitted when no tracks are liked") {
                runTest {
                    val fixture = collectionFixture()

                    fixture.saved().only<CollectionEntry.LikedSongs>().shouldBeEmpty()
                }
            }

            test("liked songs aggregates the newest like and newest play of liked tracks") {
                runTest {
                    val fixture = collectionFixture()
                    fixture.track("a", favoritedAt = 2_000L)
                    fixture.track("b", favoritedAt = 5_000L)
                    fixture.track("c")
                    fixture.play("a", 7_000L)
                    fixture.play("b", 6_000L)
                    fixture.play("c", 9_000L)

                    val liked = fixture.saved().only<CollectionEntry.LikedSongs>().single()

                    liked.trackCount shouldBe 2
                    liked.savedAtEpochMs shouldBe 5_000L
                    liked.lastPlayedAtEpochMs shouldBe 7_000L
                }
            }

            test("every liked track is a track entry with its like and play times") {
                runTest {
                    val fixture = collectionFixture()
                    fixture.track("a", favoritedAt = 2_000L, addedAt = 500L)
                    fixture.track("b")
                    fixture.play("a", 3_000L)
                    fixture.play("a", 4_000L)

                    val entry = fixture.saved().only<CollectionEntry.TrackEntry>().single()

                    entry.track.id.value shouldBe "a"
                    entry.track.sources.single().sourceId.value shouldBe LOCAL
                    entry.savedAtEpochMs shouldBe 2_000L
                    entry.lastPlayedAtEpochMs shouldBe 4_000L
                    entry.addedAtEpochMs shouldBe 500L
                }
            }

            test("playlists carry creation time, newest play over their tracks and size") {
                runTest {
                    val fixture = collectionFixture()
                    fixture.track("a")
                    fixture.track("b")
                    fixture.track("c")
                    fixture.playlist("p1", createdAt = 800L, trackIds = listOf("a", "b"))
                    fixture.playlist("empty", createdAt = 900L, trackIds = emptyList())
                    fixture.play("b", 3_000L)
                    fixture.play("c", 9_000L)

                    val entries = fixture.saved().only<CollectionEntry.PlaylistEntry>()

                    val populated = entries.single { it.playlist.id.value == "p1" }
                    populated.savedAtEpochMs shouldBe 800L
                    populated.addedAtEpochMs shouldBe 800L
                    populated.lastPlayedAtEpochMs shouldBe 3_000L
                    populated.trackCount shouldBe 2
                    val empty = entries.single { it.playlist.id.value == "empty" }
                    empty.trackCount shouldBe 0
                    empty.lastPlayedAtEpochMs shouldBe null
                }
            }

            test("entries carry every source that holds one of their tracks") {
                runTest {
                    val fixture = collectionFixture()
                    fixture.album("al1")
                    fixture.artist("ar1")
                    fixture.track("a", favoritedAt = 1L, albumId = "al1")
                    fixture.track("b", sourceId = REMOTE, favoritedAt = 2L, artistId = "ar1")
                    fixture.queries.insertSavedItem(ALBUM_KIND, "al1", 1L)
                    fixture.queries.insertSavedItem(ARTIST_KIND, "ar1", 1L)
                    fixture.playlist("mixed", createdAt = 1L, trackIds = listOf("a", "b"))
                    fixture.playlist("empty", createdAt = 1L, trackIds = emptyList())

                    val saved = fixture.saved()

                    saved.only<CollectionEntry.LikedSongs>().single().sourceValues() shouldBe
                        setOf(LOCAL, REMOTE)
                    saved.only<CollectionEntry.AlbumEntry>().single().sourceValues() shouldBe
                        setOf(LOCAL)
                    saved.only<CollectionEntry.ArtistEntry>().single().sourceValues() shouldBe
                        setOf(REMOTE)
                    saved.only<CollectionEntry.PlaylistEntry>().associate { entry ->
                        entry.playlist.id.value to entry.sourceValues()
                    } shouldBe mapOf("mixed" to setOf(LOCAL, REMOTE), "empty" to emptySet())
                    saved.only<CollectionEntry.TrackEntry>().associate { entry ->
                        entry.track.id.value to entry.sourceValues()
                    } shouldBe mapOf("a" to setOf(LOCAL), "b" to setOf(REMOTE))
                }
            }

            test("saved albums carry save time, newest play, newest added and size") {
                runTest {
                    val fixture = collectionFixture()
                    fixture.album("al1")
                    fixture.album("unsaved")
                    fixture.track("a", albumId = "al1", addedAt = 100L)
                    fixture.track("b", albumId = "al1", addedAt = 300L)
                    fixture.track("c", albumId = "unsaved")
                    fixture.queries.insertSavedItem(ALBUM_KIND, "al1", 4_000L)
                    fixture.play("a", 6_000L)

                    val entry = fixture.saved().only<CollectionEntry.AlbumEntry>().single()

                    entry.album.id.value shouldBe "al1"
                    entry.savedAtEpochMs shouldBe 4_000L
                    entry.lastPlayedAtEpochMs shouldBe 6_000L
                    entry.addedAtEpochMs shouldBe 300L
                    entry.trackCount shouldBe 2
                }
            }

            test("followed artists carry follow time, newest play, newest added and size") {
                runTest {
                    val fixture = collectionFixture()
                    fixture.artist("ar1")
                    fixture.artist("unfollowed")
                    fixture.track("a", artistId = "ar1", addedAt = 100L)
                    fixture.track("b", artistId = "ar1", addedAt = 200L)
                    fixture.track("c", artistId = "unfollowed")
                    fixture.queries.insertSavedItem(ARTIST_KIND, "ar1", 4_500L)
                    fixture.play("b", 8_000L)

                    val entry = fixture.saved().only<CollectionEntry.ArtistEntry>().single()

                    entry.artist.id.value shouldBe "ar1"
                    entry.savedAtEpochMs shouldBe 4_500L
                    entry.lastPlayedAtEpochMs shouldBe 8_000L
                    entry.addedAtEpochMs shouldBe 200L
                    entry.trackCount shouldBe 2
                }
            }
        }

        context("downloads") {
            test("only tracks with a completed download are included, dated by the latest one") {
                runTest {
                    val fixture = collectionFixture()
                    fixture.track("done")
                    fixture.track("queued")
                    fixture.download("done", "COMPLETED", 5_000L)
                    fixture.download("queued", "DOWNLOADING", 6_000L)

                    val entry = fixture.downloads().only<CollectionEntry.TrackEntry>().single()

                    entry.track.id.value shouldBe "done"
                    entry.savedAtEpochMs shouldBe 5_000L
                }
            }

            test("an album is included only when every track is downloaded") {
                runTest {
                    val fixture = collectionFixture()
                    fixture.album("full")
                    fixture.album("partial")
                    fixture.album("failed")
                    fixture.track("f1", albumId = "full")
                    fixture.track("f2", albumId = "full")
                    fixture.track("p1", albumId = "partial")
                    fixture.track("p2", albumId = "partial")
                    fixture.track("x1", albumId = "failed")
                    fixture.track("x2", albumId = "failed")
                    fixture.download("f1", "COMPLETED", 2_000L)
                    fixture.download("f2", "COMPLETED", 3_000L)
                    fixture.download("p1", "COMPLETED", 2_000L)
                    fixture.download("x1", "COMPLETED", 2_000L)
                    fixture.download("x2", "FAILED", 2_500L)

                    val albums = fixture.downloads().only<CollectionEntry.AlbumEntry>()

                    albums.map { it.album.id.value }.shouldContainExactlyInAnyOrder("full")
                    albums.single().savedAtEpochMs shouldBe 3_000L
                    albums.single().trackCount shouldBe 2
                }
            }

            test("a playlist is included only when non empty and fully downloaded") {
                runTest {
                    val fixture = collectionFixture()
                    fixture.track("a")
                    fixture.track("b")
                    fixture.track("c")
                    fixture.playlist("full", 1L, listOf("a", "b"))
                    fixture.playlist("partial", 1L, listOf("a", "c"))
                    fixture.playlist("empty", 1L, emptyList())
                    fixture.download("a", "COMPLETED", 2_000L)
                    fixture.download("b", "COMPLETED", 4_000L)

                    val playlists = fixture.downloads().only<CollectionEntry.PlaylistEntry>()

                    playlists.map { it.playlist.id.value }.shouldContainExactlyInAnyOrder("full")
                    playlists.single().savedAtEpochMs shouldBe 4_000L
                }
            }

            test("nothing downloaded yields no entries") {
                runTest {
                    val fixture = collectionFixture()
                    fixture.track("a")

                    fixture.downloads().shouldBeEmpty()
                }
            }
        }

        context("device files") {
            test("local tracks are included saved or not and remote only tracks are excluded") {
                runTest {
                    val fixture = collectionFixture()
                    fixture.track("liked", favoritedAt = 2_000L)
                    fixture.track("plain")
                    fixture.track("remote", sourceId = REMOTE)
                    fixture.play("plain", 7_000L)

                    val tracks = fixture.deviceFiles().only<CollectionEntry.TrackEntry>()

                    tracks
                        .map { it.track.id.value }
                        .shouldContainExactlyInAnyOrder("liked", "plain")
                    tracks.single { it.track.id.value == "liked" }.savedAtEpochMs shouldBe 2_000L
                    tracks.single { it.track.id.value == "plain" }.lastPlayedAtEpochMs shouldBe
                        7_000L
                }
            }

            test("albums and artists count only local tracks") {
                runTest {
                    val fixture = collectionFixture()
                    fixture.album("mixed")
                    fixture.album("remoteOnly")
                    fixture.artist("ar")
                    fixture.artist("remoteArtist")
                    fixture.track("l1", albumId = "mixed", artistId = "ar", addedAt = 100L)
                    fixture.track("l2", albumId = "mixed", artistId = "ar", addedAt = 400L)
                    fixture.track(
                        "r1",
                        sourceId = REMOTE,
                        albumId = "mixed",
                        artistId = "ar",
                        addedAt = 900L,
                    )
                    fixture.track("r2", sourceId = REMOTE, albumId = "remoteOnly")
                    fixture.track("r3", sourceId = REMOTE, artistId = "remoteArtist")
                    fixture.play("l1", 5_000L)

                    val entries = fixture.deviceFiles()

                    val album = entries.only<CollectionEntry.AlbumEntry>().single()
                    album.album.id.value shouldBe "mixed"
                    album.trackCount shouldBe 2
                    album.addedAtEpochMs shouldBe 400L
                    album.lastPlayedAtEpochMs shouldBe 5_000L
                    val artist = entries.only<CollectionEntry.ArtistEntry>().single()
                    artist.artist.id.value shouldBe "ar"
                    artist.trackCount shouldBe 2
                    artist.addedAtEpochMs shouldBe 400L
                    entries.none { it is CollectionEntry.LikedSongs } shouldBe true
                }
            }
        }
    })
