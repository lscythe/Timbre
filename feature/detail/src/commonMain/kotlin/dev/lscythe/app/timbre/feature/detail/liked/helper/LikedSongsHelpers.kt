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

package dev.lscythe.app.timbre.feature.detail.liked.helper

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_duration_hours_upper
import dev.lscythe.app.timbre.core.i18n.detail_duration_min_upper
import dev.lscythe.app.timbre.core.i18n.detail_release_kind_single
import dev.lscythe.app.timbre.core.i18n.detail_song_count_upper
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.feature.detail.common.formatCompactCount
import dev.lscythe.app.timbre.feature.detail.liked.LikedSongRowUi
import dev.lscythe.app.timbre.feature.detail.liked.LikedSongSortOrder
import dev.lscythe.app.timbre.feature.detail.liked.LikedSongsUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private const val MS_PER_MINUTE = 60_000L
private const val MINUTES_PER_HOUR = 60L

internal data class LikedSongsSnapshot(
    val allTracks: List<Track>,
    val playEvents: List<PlayEvent>,
    val sortOrder: LikedSongSortOrder,
    val searchQuery: String,
    val currentlyPlayingTrackId: TrackId?,
    val localSourceId: SourceId,
)

internal fun buildLikedSongsUiState(snapshot: LikedSongsSnapshot): LikedSongsUiState {
    val likedTracks = snapshot.allTracks.filter(Track::isFavorite)
    val playCounts = snapshot.playEvents.groupingBy(PlayEvent::trackId).eachCount()
    val filteredSongs =
        filterAndSortLikedSongs(
            tracks = likedTracks,
            sortOrder = snapshot.sortOrder,
            searchQuery = snapshot.searchQuery,
        )
    return LikedSongsUiState(
        metaLine = buildLikedMetaLine(likedTracks),
        totalSongCount = likedTracks.size,
        sortOrder = snapshot.sortOrder,
        searchQuery = snapshot.searchQuery,
        songs =
            buildLikedSongRows(
                filteredSongs,
                playCounts,
                snapshot.sortOrder,
                snapshot.localSourceId,
            ),
        currentlyPlayingTrackId = snapshot.currentlyPlayingTrackId,
        isAllLocal =
            likedTracks.isEmpty() ||
                likedTracks.all { track ->
                    track.sources.any { source -> source.sourceId == snapshot.localSourceId }
                },
        isLoading = false,
    )
}

internal fun filterAndSortLikedSongs(
    tracks: List<Track>,
    sortOrder: LikedSongSortOrder,
    searchQuery: String,
): List<Track> {
    val trimmed = searchQuery.trim()
    val filtered =
        if (trimmed.isEmpty()) {
            tracks
        } else {
            tracks.filter { track ->
                track.title.contains(trimmed, ignoreCase = true) ||
                    track.artistDisplayName.contains(trimmed, ignoreCase = true) ||
                    track.albumTitle?.contains(trimmed, ignoreCase = true) == true
            }
        }
    return when (sortOrder) {
        LikedSongSortOrder.RECENTLY_ADDED ->
            filtered.sortedWith(
                compareByDescending<Track>(Track::addedAtEpochMs).thenBy { it.title.lowercase() },
            )
        LikedSongSortOrder.TITLE_AZ -> filtered.sortedBy { it.title.lowercase() }
        LikedSongSortOrder.ARTIST ->
            filtered.sortedWith(
                compareBy<Track> { it.artistDisplayName.lowercase() }
                    .thenBy { it.title.lowercase() },
            )
        LikedSongSortOrder.ALBUM ->
            filtered.sortedWith(
                compareBy<Track> { it.albumTitle?.lowercase() ?: "\uFFFF" }
                    .thenBy { it.discNumber ?: 0 }
                    .thenBy { it.trackNumber ?: Int.MAX_VALUE }
                    .thenBy { it.title.lowercase() },
            )
    }
}

private fun buildLikedSongRows(
    tracks: List<Track>,
    playCounts: Map<TrackId, Int>,
    sortOrder: LikedSongSortOrder,
    localSourceId: SourceId,
): ImmutableList<LikedSongRowUi> =
    tracks
        .mapIndexed { index, track ->
            val plays = playCounts[track.id] ?: 0
            val groupLabel = resolveGroupLabel(track, sortOrder)
            val prevGroupLabel =
                if (index > 0) resolveGroupLabel(tracks[index - 1], sortOrder) else null
            val subtitle = buildList {
                add(track.artistDisplayName)
                track.albumTitle?.takeIf(String::isNotBlank)?.let(::add)
            }
                .joinToString(separator = " · ")
            LikedSongRowUi(
                rank = index + 1,
                track = track.toUi(),
                subtitle = subtitle,
                groupHeader =
                    if (groupLabel != null && groupLabel != prevGroupLabel) {
                        groupLabel
                    } else {
                        null
                    },
                formattedPlayCount = if (plays > 0) formatCompactCount(plays) else null,
                isLocalTrack = track.sources.any { it.sourceId == localSourceId },
            )
        }
        .toImmutableList()

private fun resolveGroupLabel(track: Track, sortOrder: LikedSongSortOrder): UiText? =
    when (sortOrder) {
        LikedSongSortOrder.ALBUM ->
            track.albumTitle?.takeIf(String::isNotBlank)?.let { UiText.Dynamic(it.uppercase()) }
                ?: UiText.Resource(I18nRes.string.detail_release_kind_single)
        LikedSongSortOrder.ARTIST ->
            track.artistDisplayName.takeIf(String::isNotBlank)?.let {
                UiText.Dynamic(it.uppercase())
            }
        LikedSongSortOrder.RECENTLY_ADDED,
        LikedSongSortOrder.TITLE_AZ -> null
    }

private fun buildLikedMetaLine(tracks: List<Track>): UiText {
    val totalMinutes = (tracks.sumOf(Track::durationMs) / MS_PER_MINUTE).coerceAtLeast(0L)
    val durationPart: UiText? =
        when {
            totalMinutes >= MINUTES_PER_HOUR ->
                UiText.Resource(
                    I18nRes.string.detail_duration_hours_upper,
                    totalMinutes / MINUTES_PER_HOUR,
                )
            totalMinutes > 0L ->
                UiText.Resource(I18nRes.string.detail_duration_min_upper, totalMinutes)
            else -> null
        }
    return UiText.Joined(
        buildList {
            add(
                UiText.Plural(
                    I18nRes.plurals.detail_song_count_upper,
                    tracks.size,
                    tracks.size,
                ),
            )
            if (durationPart != null) add(durationPart)
        }
            .toImmutableList(),
    )
}
