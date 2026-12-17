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

import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId

const val DAILY_MIX_ID_PREFIX: String = "daily-mix-"
private const val MS_PER_DAY = 86_400_000L
private const val MAX_DAILY_MIXES = 4
private const val MIN_CLUSTER_TRACKS = 3
private const val MAX_MIX_TRACKS = 25
private const val MAX_SUBTITLE_LABELS = 3
private const val SEED_MULTIPLIER = 31L
private const val MIX_INDEX_MULTIPLIER = 17L
private const val HASH_SHIFT_HIGH = 33
private const val HASH_SHIFT_LOW = 29
private const val HASH_MIX_PRIME = 0x4CF5_AD43_2745_937FL

private data class MixCluster(val fallbackLabel: String, val tracks: List<Track>)

/** Returns true when [playlistId] identifies a generated Daily Mix virtual playlist. */
fun isDailyMixPlaylistId(playlistId: PlaylistId): Boolean =
    playlistId.value.startsWith(DAILY_MIX_ID_PREFIX)

/**
 * Resolves a generated Daily Mix as a read-only smart [Playlist] using the exact deterministic
 * daily clustering rules used by [HomeCurationEngine], so Playlist Detail can display and play it.
 */
fun resolveDailyMixPlaylist(
    playlistId: PlaylistId,
    tracks: List<Track>,
    playEvents: List<PlayEvent>,
    nowEpochMs: Long,
): Playlist? {
    if (!isDailyMixPlaylistId(playlistId)) return null
    val tracksById = tracks.associateBy(Track::id)
    val stats = PlayHistoryStats.from(playEvents, tracksById, nowEpochMs)
    val daySeed = nowEpochMs / MS_PER_DAY
    val mix =
        buildDailyMixes(tracks = tracks, stats = stats, daySeed = daySeed).firstOrNull { candidate
            ->
            candidate.id == playlistId.value
        } ?: return null
    val paddedIndex = mix.index.toString().padStart(length = 2, padChar = '0')
    return Playlist(
        id = PlaylistId(mix.id),
        name = "MIX $paddedIndex",
        description = mix.subtitleLabels.joinToString(", ").ifBlank { null },
        artworkUri = mix.artworkUri,
        isSmart = true,
        trackIds = mix.trackIds,
    )
}

internal fun buildDailyMixes(
    tracks: List<Track>,
    stats: PlayHistoryStats,
    daySeed: Long,
): List<DailyMix> {
    val uniqueTracks = tracks.distinctBy { it.id }
    if (uniqueTracks.size < MIN_CLUSTER_TRACKS) {
        return emptyList()
    }
    val selectedClusters = mutableListOf<MixCluster>()
    val seenTrackSets = mutableSetOf<Set<TrackId>>()

    addClusters(collectGenreClusters(uniqueTracks, stats), selectedClusters, seenTrackSets)
    if (selectedClusters.size < MAX_DAILY_MIXES) {
        addClusters(collectArtistClusters(uniqueTracks, stats), selectedClusters, seenTrackSets)
    }
    if (selectedClusters.size < MAX_DAILY_MIXES) {
        val favorites = uniqueTracks.filter { it.isFavorite }
        if (favorites.size >= MIN_CLUSTER_TRACKS) {
            addClusters(
                listOf(MixCluster(fallbackLabel = "", tracks = favorites)),
                selectedClusters,
                seenTrackSets,
            )
        }
    }
    if (selectedClusters.isEmpty()) {
        selectedClusters.add(MixCluster(fallbackLabel = "", tracks = uniqueTracks))
    }

    return selectedClusters.mapIndexed { idx, cluster ->
        toDailyMix(cluster = cluster, mixIndex = idx + 1, daySeed = daySeed)
    }
}

private fun addClusters(
    candidates: List<MixCluster>,
    target: MutableList<MixCluster>,
    seenTrackSets: MutableSet<Set<TrackId>>,
) {
    for (cluster in candidates) {
        if (target.size >= MAX_DAILY_MIXES) {
            return
        }
        val signature = cluster.tracks.mapTo(mutableSetOf()) { it.id }
        if (seenTrackSets.add(signature)) {
            target.add(cluster)
        }
    }
}

private fun collectGenreClusters(tracks: List<Track>, stats: PlayHistoryStats): List<MixCluster> {
    val grouped = linkedMapOf<String, MutableList<Track>>()
    val displayNames = mutableMapOf<String, String>()
    for (track in tracks) {
        val genre = track.genres.firstOrNull()?.primaryGenre?.trim().orEmpty()
        if (genre.isNotEmpty()) {
            val key = genre.lowercase()
            val _ = displayNames.getOrPut(key) { genre }
            grouped.getOrPut(key) { mutableListOf() }.add(track)
        }
    }
    return rankClusters(grouped, displayNames, stats)
}

private fun collectArtistClusters(tracks: List<Track>, stats: PlayHistoryStats): List<MixCluster> {
    val grouped = linkedMapOf<String, MutableList<Track>>()
    val displayNames = mutableMapOf<String, String>()
    for (track in tracks) {
        val artistKey = track.artistIds.firstOrNull()?.value ?: track.artistDisplayName.lowercase()
        if (artistKey.isNotBlank()) {
            val _ = displayNames.getOrPut(artistKey) { track.artistDisplayName }
            grouped.getOrPut(artistKey) { mutableListOf() }.add(track)
        }
    }
    return rankClusters(grouped, displayNames, stats)
}

private fun rankClusters(
    grouped: Map<String, List<Track>>,
    displayNames: Map<String, String>,
    stats: PlayHistoryStats,
): List<MixCluster> =
    grouped.entries
        .asSequence()
        .filter { [_, items] -> items.size >= MIN_CLUSTER_TRACKS }
        .sortedWith(
            compareByDescending<Map.Entry<String, List<Track>>> { [_, items] ->
                    items.sumOf { track -> stats.totalPlaysByTrack[track.id] ?: 0 }
                }
                .thenByDescending { [_, items] -> items.count { it.isFavorite } }
                .thenByDescending { [_, items] -> items.size }
                .thenBy { [key, _] -> key },
        )
        .map { [key, items] ->
            MixCluster(fallbackLabel = displayNames[key].orEmpty(), tracks = items)
        }
        .toList()

private fun toDailyMix(cluster: MixCluster, mixIndex: Int, daySeed: Long): DailyMix {
    val orderedTracks =
        cluster.tracks
            .sortedWith(
                compareBy<Track> { deterministicSortKey(daySeed, mixIndex, it.id) }
                    .thenBy { it.id.value },
            )
            .take(MAX_MIX_TRACKS)
    val subtitleLabels = extractSubtitleLabels(orderedTracks, cluster.fallbackLabel)
    return DailyMix(
        id = "$DAILY_MIX_ID_PREFIX$mixIndex",
        index = mixIndex,
        subtitleLabels = subtitleLabels,
        artworkUri = orderedTracks.firstNotNullOfOrNull { it.artworkUri },
        trackIds = orderedTracks.map { it.id },
    )
}

private fun extractSubtitleLabels(tracks: List<Track>, fallbackLabel: String): List<String> {
    val artistCounts = linkedMapOf<String, Int>()
    for (track in tracks) {
        val name = track.artistDisplayName.trim()
        if (name.isNotEmpty()) {
            artistCounts[name] = (artistCounts[name] ?: 0) + 1
        }
    }
    val topArtists =
        artistCounts.entries
            .asSequence()
            .sortedByDescending { it.value }
            .map { it.key }
            .take(MAX_SUBTITLE_LABELS)
            .toList()
    if (topArtists.isNotEmpty()) {
        return topArtists
    }
    return if (fallbackLabel.isNotBlank()) listOf(fallbackLabel) else emptyList()
}

private fun deterministicSortKey(daySeed: Long, mixIndex: Int, trackId: TrackId): Long {
    var hash =
        daySeed * SEED_MULTIPLIER + mixIndex * MIX_INDEX_MULTIPLIER + trackId.value.hashCode()
    hash = hash xor (hash ushr HASH_SHIFT_HIGH)
    hash *= HASH_MIX_PRIME
    hash = hash xor (hash ushr HASH_SHIFT_LOW)
    return hash
}
