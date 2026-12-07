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

package dev.lscythe.app.timbre.core.audio

import dev.lscythe.app.timbre.core.data.SavedQueue
import dev.lscythe.app.timbre.core.model.PlaybackQueue
import dev.lscythe.app.timbre.core.model.QueueItem
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import kotlin.random.Random

internal data class QueueEntry(
    val entryId: Long,
    val track: Track,
    val addedAtEpochMs: Long,
)

internal data class RestoredTrackEntry(
    val track: Track,
    val addedAtEpochMs: Long,
)

internal data class QueueRemovalResult(
    val isRemovedActiveTrack: Boolean,
    val nextActiveIndex: Int,
    val hasPassedQueueEnd: Boolean = false,
)

internal class PlaybackQueueState {
    private var nextEntryId: Long = FIRST_ENTRY_ID
    private var originalEntries: List<QueueEntry> = emptyList()
    private var activeEntries: List<QueueEntry> = emptyList()

    var currentIndex: Int = NO_ACTIVE_INDEX
        private set

    var repeatMode: RepeatMode = RepeatMode.OFF

    var isShuffled: Boolean = false
        private set

    val isEmpty: Boolean
        get() = activeEntries.isEmpty()

    val currentTrack: Track?
        get() = activeEntries.getOrNull(currentIndex)?.track

    fun trackAt(index: Int): Track? = activeEntries.getOrNull(index)?.track

    fun replace(
        tracks: List<Track>,
        startIndex: Int,
        addedAtEpochMs: Long,
        random: Random,
    ): Int {
        if (tracks.isEmpty()) {
            originalEntries = emptyList()
            activeEntries = emptyList()
            currentIndex = NO_ACTIVE_INDEX
            return NO_ACTIVE_INDEX
        }

        val entries = tracks.map { track -> QueueEntry(nextEntryId++, track, addedAtEpochMs) }
        val safeStartIndex = startIndex.coerceIn(entries.indices)
        originalEntries = entries
        if (isShuffled) {
            val anchor = entries[safeStartIndex]
            val remaining =
                entries.filterIndexed { index, _ -> index != safeStartIndex }.shuffled(random)
            activeEntries = listOf(anchor) + remaining
            currentIndex = FIRST_INDEX
        } else {
            activeEntries = entries
            currentIndex = safeStartIndex
        }
        return currentIndex
    }

    fun restore(entries: List<RestoredTrackEntry>, startIndex: Int) {
        val assigned = entries.map { item ->
            QueueEntry(nextEntryId++, item.track, item.addedAtEpochMs)
        }
        originalEntries = assigned
        activeEntries = assigned
        isShuffled = false
        currentIndex =
            if (assigned.isEmpty()) NO_ACTIVE_INDEX else startIndex.coerceIn(assigned.indices)
    }

    fun append(track: Track, addedAtEpochMs: Long) {
        val entry =
            QueueEntry(entryId = nextEntryId++, track = track, addedAtEpochMs = addedAtEpochMs)
        originalEntries = originalEntries + entry
        activeEntries = activeEntries + entry
    }

    fun removeAt(index: Int): QueueRemovalResult? {
        if (index !in activeEntries.indices) {
            return null
        }

        val removed = activeEntries[index]
        val previousCurrentIndex = currentIndex
        val updatedActive = activeEntries.toMutableList().apply { removeAt(index) }
        activeEntries = updatedActive
        originalEntries =
            if (!isShuffled) {
                updatedActive
            } else {
                val originalMatchIndex = originalEntries.indexOfFirst { entry ->
                    entry.entryId == removed.entryId
                }
                if (originalMatchIndex >= FIRST_INDEX) {
                    originalEntries.toMutableList().apply { removeAt(originalMatchIndex) }
                } else {
                    originalEntries
                }
            }

        val isRemovedActive = index == previousCurrentIndex
        val hasRemovedLastEntry = index > activeEntries.lastIndex
        currentIndex =
            indexAfterRemoval(
                removedIndex = index,
                previousCurrentIndex = previousCurrentIndex,
                remainingLastIndex = activeEntries.lastIndex,
                isWrappingToStart = hasRemovedLastEntry && repeatMode == RepeatMode.ALL,
            )
        return QueueRemovalResult(
            isRemovedActiveTrack = isRemovedActive,
            nextActiveIndex = currentIndex,
            hasPassedQueueEnd =
                isRemovedActive && hasRemovedLastEntry && repeatMode != RepeatMode.ALL,
        )
    }

    fun setCurrentIndex(index: Int): Boolean {
        if (index !in activeEntries.indices) {
            return false
        }
        currentIndex = index
        return true
    }

    fun nextIndex(isManualSkip: Boolean): Int? {
        if (activeEntries.isEmpty()) {
            return null
        }
        return when {
            !isManualSkip && repeatMode == RepeatMode.ONE ->
                currentIndex.takeIf { it in activeEntries.indices }
            currentIndex + 1 < activeEntries.size -> currentIndex + 1
            repeatMode == RepeatMode.ALL -> FIRST_INDEX
            else -> null
        }
    }

    fun previousIndex(): Int? {
        if (activeEntries.isEmpty()) {
            return null
        }
        return when {
            currentIndex > FIRST_INDEX -> currentIndex - 1
            repeatMode == RepeatMode.ALL -> activeEntries.lastIndex
            else -> FIRST_INDEX
        }
    }

    fun toggleShuffle(random: Random) {
        if (!isShuffled) {
            isShuffled = true
            if (currentIndex in activeEntries.indices) {
                val currentEntry = activeEntries[currentIndex]
                val remaining =
                    activeEntries
                        .filterIndexed { index, _ -> index != currentIndex }
                        .shuffled(random)
                activeEntries = listOf(currentEntry) + remaining
                currentIndex = FIRST_INDEX
            } else {
                activeEntries = originalEntries.shuffled(random)
            }
        } else {
            isShuffled = false
            val currentEntry = activeEntries.getOrNull(currentIndex)
            activeEntries = originalEntries
            currentIndex =
                if (currentEntry == null) {
                    NO_ACTIVE_INDEX
                } else {
                    originalEntries
                        .indexOfFirst { entry -> entry.entryId == currentEntry.entryId }
                        .takeIf { it >= FIRST_INDEX } ?: FIRST_INDEX
                }
        }
    }

    fun toQueueItems(): List<QueueItem> = activeEntries.mapIndexed { position, entry ->
        QueueItem(
            position = position,
            trackId = entry.track.id,
            sourceId = entry.track.sources.firstOrNull()?.sourceId ?: SourceId(UNKNOWN_SOURCE),
            addedAtEpochMs = entry.addedAtEpochMs,
        )
    }

    fun toSavedQueue(): SavedQueue =
        SavedQueue(items = toQueueItems(), currentPosition = currentIndex.takeIf { it >= 0 })

    fun toPlaybackQueue(): PlaybackQueue =
        PlaybackQueue(
            items = toQueueItems(),
            currentIndex = currentIndex,
            repeatMode = repeatMode,
            isShuffled = isShuffled,
        )

    companion object {
        const val NO_ACTIVE_INDEX: Int = -1
        const val FIRST_INDEX: Int = 0
        const val UNKNOWN_SOURCE: String = "unknown"
        private const val FIRST_ENTRY_ID: Long = 1L
    }
}

private fun indexAfterRemoval(
    removedIndex: Int,
    previousCurrentIndex: Int,
    remainingLastIndex: Int,
    isWrappingToStart: Boolean,
): Int =
    when {
        remainingLastIndex < PlaybackQueueState.FIRST_INDEX -> PlaybackQueueState.NO_ACTIVE_INDEX
        removedIndex < previousCurrentIndex -> previousCurrentIndex - 1
        removedIndex > previousCurrentIndex -> previousCurrentIndex
        isWrappingToStart -> PlaybackQueueState.FIRST_INDEX
        else -> removedIndex.coerceAtMost(remainingLastIndex)
    }
