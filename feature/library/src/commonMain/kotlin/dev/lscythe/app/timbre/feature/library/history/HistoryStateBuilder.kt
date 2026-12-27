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

package dev.lscythe.app.timbre.feature.library.history

import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.history_group_earlier
import dev.lscythe.app.timbre.core.i18n.history_group_this_week
import dev.lscythe.app.timbre.core.i18n.history_group_today
import dev.lscythe.app.timbre.core.i18n.history_group_yesterday
import dev.lscythe.app.timbre.core.i18n.history_time_days_ago
import dev.lscythe.app.timbre.core.i18n.history_time_hours_ago
import dev.lscythe.app.timbre.core.i18n.history_time_just_now
import dev.lscythe.app.timbre.core.i18n.history_time_minutes_ago
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.toUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60L * MINUTE_MS
private const val DAY_MS = 24L * HOUR_MS
private const val WEEK_LOOKBACK_DAYS = 6L

internal data class HistoryBuildInput(
    val playEvents: List<PlayEvent>,
    val tracks: List<Track>,
    val searchQuery: String,
    val currentlyPlayingTrackId: TrackId?,
    val nowEpochMs: Long,
    val localTimeProvider: LocalTimeProvider,
)

private data class ResolvedHistoryEvent(
    val event: PlayEvent,
    val track: Track,
)

private enum class HistoryBucket {
    TODAY,
    YESTERDAY,
    THIS_WEEK,
    EARLIER,
}

internal fun buildHistoryUiState(input: HistoryBuildInput): Pair<HistoryUiState, List<Track>> {
    val tracksById = input.tracks.associateBy(Track::id)
    val resolvedAll =
        input.playEvents.sortedByDescending(PlayEvent::startedAtEpochMs).mapNotNull { event ->
            tracksById[event.trackId]?.let { track -> ResolvedHistoryEvent(event, track) }
        }
    val trimmedQuery = input.searchQuery.trim()
    val filtered =
        if (trimmedQuery.isEmpty()) {
            resolvedAll
        } else {
            resolvedAll.filter { item -> matchesQuery(item.track, trimmedQuery) }
        }
    val entries = mapHistoryEntries(filtered, input)
    val queueTracks = filtered.map(ResolvedHistoryEvent::track).distinctBy(Track::id)
    return HistoryUiState(
        searchQuery = input.searchQuery,
        entries = entries,
        totalPlayCount = resolvedAll.size,
        isLoading = false,
    ) to queueTracks
}

private fun mapHistoryEntries(
    filtered: List<ResolvedHistoryEvent>,
    input: HistoryBuildInput,
): ImmutableList<HistoryEntryUi> {
    val todayDayKey = input.localTimeProvider.localDayKey(input.nowEpochMs)
    val startOfTodayMs = input.localTimeProvider.startOfLocalDayEpochMs(input.nowEpochMs)
    var previousBucket: HistoryBucket? = null
    return filtered
        .map { item ->
            val bucket =
                classifyBucket(
                    startedAtEpochMs = item.event.startedAtEpochMs,
                    todayDayKey = todayDayKey,
                    startOfTodayMs = startOfTodayMs,
                    localTimeProvider = input.localTimeProvider,
                )
            val header =
                if (bucket != previousBucket) {
                    previousBucket = bucket
                    bucket.toHeaderUiText()
                } else {
                    null
                }
            HistoryEntryUi(
                eventId = item.event.id,
                track = item.track.toUi(),
                subtitle = formatSubtitle(item.track),
                groupHeader = header,
                relativeTime =
                    formatRelativeTime(
                        startedAtEpochMs = item.event.startedAtEpochMs,
                        nowEpochMs = input.nowEpochMs,
                    ),
                isCurrent = item.track.id == input.currentlyPlayingTrackId,
            )
        }
        .toImmutableList()
}

private fun matchesQuery(track: Track, query: String): Boolean =
    track.title.contains(query, ignoreCase = true) ||
        track.artistDisplayName.contains(query, ignoreCase = true) ||
        track.albumTitle?.contains(query, ignoreCase = true) == true

private fun classifyBucket(
    startedAtEpochMs: Long,
    todayDayKey: Long,
    startOfTodayMs: Long,
    localTimeProvider: LocalTimeProvider,
): HistoryBucket =
    when {
        localTimeProvider.localDayKey(startedAtEpochMs) == todayDayKey -> {
            HistoryBucket.TODAY
        }
        startedAtEpochMs >= startOfTodayMs - DAY_MS -> {
            HistoryBucket.YESTERDAY
        }
        startedAtEpochMs >= startOfTodayMs - WEEK_LOOKBACK_DAYS * DAY_MS -> {
            HistoryBucket.THIS_WEEK
        }
        else -> {
            HistoryBucket.EARLIER
        }
    }

private fun HistoryBucket.toHeaderUiText(): UiText =
    when (this) {
        HistoryBucket.TODAY -> UiText.Resource(I18nRes.string.history_group_today)
        HistoryBucket.YESTERDAY -> UiText.Resource(I18nRes.string.history_group_yesterday)
        HistoryBucket.THIS_WEEK -> UiText.Resource(I18nRes.string.history_group_this_week)
        HistoryBucket.EARLIER -> UiText.Resource(I18nRes.string.history_group_earlier)
    }

private fun formatSubtitle(track: Track): String = buildList {
    add(track.artistDisplayName)
    track.albumTitle?.takeIf(String::isNotBlank)?.let(::add)
}
    .joinToString(separator = " · ")

private fun formatRelativeTime(startedAtEpochMs: Long, nowEpochMs: Long): UiText {
    val elapsedMs = (nowEpochMs - startedAtEpochMs).coerceAtLeast(0L)
    return when {
        elapsedMs < MINUTE_MS -> {
            UiText.Resource(I18nRes.string.history_time_just_now)
        }
        elapsedMs < HOUR_MS -> {
            UiText.Resource(I18nRes.string.history_time_minutes_ago, elapsedMs / MINUTE_MS)
        }
        elapsedMs < DAY_MS -> {
            UiText.Resource(I18nRes.string.history_time_hours_ago, elapsedMs / HOUR_MS)
        }
        else -> {
            UiText.Resource(I18nRes.string.history_time_days_ago, elapsedMs / DAY_MS)
        }
    }
}
