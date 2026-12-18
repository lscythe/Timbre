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

package dev.lscythe.app.timbre.feature.home

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.home_daily_mix_card_title
import dev.lscythe.app.timbre.core.i18n.home_daily_mix_default_subtitle
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.MoodAutoplayReason
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.domain.library.curation.AlbumRecommendation
import dev.lscythe.app.timbre.domain.library.curation.DailyMix
import dev.lscythe.app.timbre.domain.library.curation.HomeAlbumFilter
import dev.lscythe.app.timbre.domain.library.curation.HomeFeed
import dev.lscythe.app.timbre.domain.library.curation.ListeningMood
import dev.lscythe.app.timbre.domain.library.curation.QuickPickEntry
import dev.lscythe.app.timbre.domain.library.curation.SpeedDialItem
import dev.lscythe.app.timbre.domain.library.curation.SuggestedMoodSet
import kotlinx.collections.immutable.toImmutableList

private const val DAILY_MIX_INDEX_WIDTH = 2

internal data class HomeMappingContext(
    val tracks: List<Track>,
    val selectedAlbumFilter: HomeAlbumFilter,
    val currentlyPlayingTrackId: TrackId?,
    val isPlaybackActive: Boolean,
    val isCatalogEmpty: Boolean,
    val localSourceId: SourceId,
)

private class HomeCatalogMetrics(
    val tracksByAlbum: Map<AlbumId, List<Track>>,
    val trackCountByArtist: Map<ArtistId, Int>,
    val localSourceId: SourceId,
) {
    fun toAlbumUi(album: Album): AlbumUi {
        val albumTracks = tracksByAlbum[album.id].orEmpty()
        val isSavedLocally = albumTracks.any { track ->
            track.sources.any { source -> source.sourceId == localSourceId }
        }
        return album.toUi(trackCount = albumTracks.size, isSavedLocally = isSavedLocally)
    }

    fun toArtistUi(artist: Artist): ArtistUi =
        artist.toUi(trackCount = trackCountByArtist[artist.id] ?: 0)
}

internal fun HomeFeed.toHomeUiState(context: HomeMappingContext): HomeUiState {
    val metrics = buildCatalogMetrics(context.tracks, context.localSourceId)
    return HomeUiState(
        isLoading = false,
        isCatalogEmpty = context.isCatalogEmpty,
        timeOfDayBucket = timeOfDayBucket,
        greeting = timeOfDayBucket.greetingText(),
        suggestedSectionTitle = timeOfDayBucket.suggestedTitleText(),
        suggestedSectionEyebrow = timeOfDayBucket.suggestedEyebrowText(),
        speedDial = speedDial.map { item -> item.toUi(metrics) }.toImmutableList(),
        quickPicks = quickPicks.map(QuickPickEntry::toUi).toImmutableList(),
        dailyMixes = dailyMixes.map(DailyMix::toUi).toImmutableList(),
        suggestedMood = suggestedMood?.toUi(),
        albumRecommendations =
            albumRecommendations.map { rec -> rec.toUi(metrics) }.toImmutableList(),
        yourArtists = yourArtists.map(metrics::toArtistUi).toImmutableList(),
        selectedAlbumFilter = context.selectedAlbumFilter,
        albums = albums.map(metrics::toAlbumUi).toImmutableList(),
        currentlyPlayingTrackId = context.currentlyPlayingTrackId,
        isPlaybackActive = context.isPlaybackActive,
    )
}

internal fun formatDailyMixIndex(index: Int): String =
    index.toString().padStart(DAILY_MIX_INDEX_WIDTH, '0')

internal fun ListeningMood.autoplayReason(): String =
    when (this) {
        ListeningMood.WIND_DOWN -> MoodAutoplayReason.WIND_DOWN
        ListeningMood.CALM -> MoodAutoplayReason.CALM
        ListeningMood.FOCUS -> MoodAutoplayReason.FOCUS
        ListeningMood.LATE_NIGHT -> MoodAutoplayReason.LATE_NIGHT
        ListeningMood.ENERGY -> MoodAutoplayReason.ENERGY
        ListeningMood.WARM -> MoodAutoplayReason.WARM
        ListeningMood.MOVE -> MoodAutoplayReason.MOVE
    }.originReason

private fun buildCatalogMetrics(tracks: List<Track>, localSourceId: SourceId): HomeCatalogMetrics {
    val tracksByAlbum = mutableMapOf<AlbumId, MutableList<Track>>()
    val trackCountByArtist = mutableMapOf<ArtistId, Int>()
    for (track in tracks) {
        val albumId = track.albumId
        if (albumId != null) {
            tracksByAlbum.getOrPut(albumId) { mutableListOf() }.add(track)
        }
        for (artistId in track.artistIds) {
            trackCountByArtist[artistId] = (trackCountByArtist[artistId] ?: 0) + 1
        }
    }
    return HomeCatalogMetrics(
        tracksByAlbum = tracksByAlbum,
        trackCountByArtist = trackCountByArtist,
        localSourceId = localSourceId,
    )
}

private fun SpeedDialItem.toUi(metrics: HomeCatalogMetrics): SpeedDialTileUi =
    when (this) {
        is SpeedDialItem.LikedSongs -> SpeedDialTileUi.LikedSongs(trackCount = trackCount)
        is SpeedDialItem.PlaylistItem -> SpeedDialTileUi.PlaylistTile(playlist = playlist.toUi())
        is SpeedDialItem.AlbumItem -> SpeedDialTileUi.AlbumTile(album = metrics.toAlbumUi(album))
        is SpeedDialItem.ArtistItem ->
            SpeedDialTileUi.ArtistTile(artist = metrics.toArtistUi(artist))
    }

private fun QuickPickEntry.toUi(): QuickPickRowUi =
    QuickPickRowUi(track = track.toUi(), reason = reason, badgeText = reason.badgeText())

private fun DailyMix.toUi(): DailyMixCardUi {
    val indexLabel = formatDailyMixIndex(index)
    val subtitle =
        if (subtitleLabels.isNotEmpty()) {
            UiText.Dynamic(subtitleLabels.joinToString(", "))
        } else {
            UiText.Resource(I18nRes.string.home_daily_mix_default_subtitle)
        }
    return DailyMixCardUi(
        id = id,
        index = index,
        indexLabel = indexLabel,
        title = UiText.Resource(I18nRes.string.home_daily_mix_card_title, indexLabel),
        subtitle = subtitle,
        artworkUri = artworkUri,
        trackCount = trackIds.size,
    )
}

private fun SuggestedMoodSet.toUi(): SuggestedMoodCardUi =
    SuggestedMoodCardUi(
        bucket = bucket,
        mood = mood,
        title = mood.titleText(),
        subtitle = mood.subtitleText(),
        trackCount = trackIds.size,
    )

private fun AlbumRecommendation.toUi(metrics: HomeCatalogMetrics): AlbumRecommendationUi =
    AlbumRecommendationUi(
        album = metrics.toAlbumUi(album),
        reason = reason,
        reasonText = reason.reasonText(referenceLabel),
        referenceLabel = referenceLabel,
    )
