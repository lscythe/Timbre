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

fun List<CollectionEntry>.sortedFor(sort: CollectionSort): List<CollectionEntry> {
    val (pinned, rest) = partition { it is CollectionEntry.LikedSongs }
    return pinned + rest.sortedWith(sort.comparator())
}

private val titleAscending: Comparator<CollectionEntry> =
    compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }

private fun CollectionSort.comparator(): Comparator<CollectionEntry> =
    when (this) {
        CollectionSort.RECENT_ACTIVITY ->
            newestFirst { listOfNotNull(it.savedAtEpochMs, it.lastPlayedAtEpochMs).maxOrNull() }
        CollectionSort.RECENTLY_SAVED -> newestFirst { it.savedAtEpochMs }
        CollectionSort.RECENTLY_PLAYED -> newestFirst { it.lastPlayedAtEpochMs }
        CollectionSort.RECENTLY_ADDED -> newestFirst { it.addedAtEpochMs }
        CollectionSort.TITLE_ASCENDING -> titleAscending
        CollectionSort.TITLE_DESCENDING -> titleAscending.reversed()
    }

private fun newestFirst(key: (CollectionEntry) -> Long?): Comparator<CollectionEntry> =
    compareByDescending<CollectionEntry, Long?>(nullsFirst(naturalOrder())) { key(it) }
        .then(titleAscending)
