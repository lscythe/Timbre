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

package dev.lscythe.app.timbre.domain.library.collection

import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

private fun album(
    title: String,
    saved: Long? = null,
    played: Long? = null,
    added: Long? = null,
): CollectionEntry.AlbumEntry =
    CollectionEntry.AlbumEntry(
        album = Album(id = AlbumId("id-$title"), title = title, artistName = "Artist"),
        trackCount = 1,
        savedAtEpochMs = saved,
        lastPlayedAtEpochMs = played,
        addedAtEpochMs = added,
    )

private fun playlist(title: String, saved: Long? = null, played: Long? = null) =
    CollectionEntry.PlaylistEntry(
        playlist = Playlist(id = PlaylistId("id-$title"), name = title),
        trackCount = 1,
        savedAtEpochMs = saved,
        lastPlayedAtEpochMs = played,
        addedAtEpochMs = saved,
    )

private fun List<CollectionEntry>.titles(): List<String> = map { it.title }

private val liked =
    CollectionEntry.LikedSongs(trackCount = 3, savedAtEpochMs = 1L, lastPlayedAtEpochMs = null)

class CollectionSortTest :
    FunSpec({
        test("liked songs stays first for every sort") {
            val entries =
                listOf(album("Zed", saved = 9_000L, played = 9_000L, added = 9_000L), liked)

            CollectionSort.entries.forEach { sort ->
                entries.sortedFor(sort).first() shouldBe liked
            }
        }

        test("recent activity uses the newest of saved and played, descending") {
            val entries =
                listOf(
                    album("OldSavedRecentPlay", saved = 100L, played = 900L),
                    album("NewSaved", saved = 500L, played = 200L),
                    album("Never"),
                )

            entries
                .sortedFor(CollectionSort.RECENT_ACTIVITY)
                .titles()
                .shouldContainExactly("OldSavedRecentPlay", "NewSaved", "Never")
        }

        test("recently saved sorts by saved time descending with missing last") {
            val entries =
                listOf(
                    album("NoSave", played = 999L),
                    album("Old", saved = 1L),
                    album("New", saved = 2L),
                )

            entries
                .sortedFor(CollectionSort.RECENTLY_SAVED)
                .titles()
                .shouldContainExactly("New", "Old", "NoSave")
        }

        test("recently played sorts by played time descending with missing last") {
            val entries =
                listOf(
                    album("Unplayed", saved = 999L),
                    album("Old", played = 1L),
                    album("New", played = 2L),
                )

            entries
                .sortedFor(CollectionSort.RECENTLY_PLAYED)
                .titles()
                .shouldContainExactly("New", "Old", "Unplayed")
        }

        test("recently added sorts by added time descending with missing last") {
            val entries = listOf(album("None"), album("Old", added = 1L), album("New", added = 2L))

            entries
                .sortedFor(CollectionSort.RECENTLY_ADDED)
                .titles()
                .shouldContainExactly("New", "Old", "None")
        }

        test("title sorts are case insensitive in both directions") {
            val entries = listOf(album("banana"), album("Apple"), album("cherry"))

            entries
                .sortedFor(CollectionSort.TITLE_ASCENDING)
                .titles()
                .shouldContainExactly("Apple", "banana", "cherry")
            entries
                .sortedFor(CollectionSort.TITLE_DESCENDING)
                .titles()
                .shouldContainExactly("cherry", "banana", "Apple")
        }

        test("ties break by case insensitive title ascending") {
            val entries =
                listOf(
                    album("beta", saved = 5L),
                    album("Alpha", saved = 5L),
                    playlist("gamma", saved = 5L),
                    album("delta"),
                    album("Charlie"),
                )

            entries
                .sortedFor(CollectionSort.RECENTLY_SAVED)
                .titles()
                .shouldContainExactly("Alpha", "beta", "gamma", "Charlie", "delta")
        }
    })
