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

package dev.lscythe.app.timbre.feature.detail.artist

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

enum class DiscographyFilter(val label: String) {
    ALL("ALL"),
    ALBUMS("ALBUMS"),
    SINGLES_AND_EPS("SINGLES & EPS"),
}

@Immutable
data class ArtistPopularTrackUi(
    val rank: Int,
    val track: TrackUi,
    val albumSubtitle: String,
    val formattedPlayCount: String?,
)

@Immutable
data class ArtistBiographyUi(
    val summaryText: String,
    val sourceCaption: String,
    val songCount: Int,
    val albumCount: Int,
    val totalPlays: Int,
    val activeYearsLabel: String?,
)

@Immutable
data class ArtistDetailUiState(
    val artistId: ArtistId = ArtistId(""),
    val artistName: String = "",
    val artworkUri: String? = null,
    val heroMetaLine: String = "",
    val collapsedSubtitle: String = "",
    val isFollowing: Boolean = false,
    val isPlayingThisArtist: Boolean = false,
    val currentlyPlayingTrackId: TrackId? = null,
    val popularTracks: ImmutableList<ArtistPopularTrackUi> = persistentListOf(),
    val hasMorePopularSongs: Boolean = false,
    val latestRelease: ArtistReleaseUi? = null,
    val discographyFilter: DiscographyFilter = DiscographyFilter.ALL,
    val discography: ImmutableList<ArtistReleaseUi> = persistentListOf(),
    val hasMoreReleases: Boolean = false,
    val genreMapClusterLabel: String = "LOCAL COLLECTION",
    val relatedArtists: ImmutableList<ArtistUi> = persistentListOf(),
    val biography: ArtistBiographyUi =
        ArtistBiographyUi(
            summaryText = "",
            sourceCaption = "",
            songCount = 0,
            albumCount = 0,
            totalPlays = 0,
            activeYearsLabel = null,
        ),
    val isFound: Boolean = false,
    val isLoading: Boolean = true,
)

sealed interface ArtistDetailEffect {
    data class ShowMessage(val message: String) : ArtistDetailEffect
}

sealed interface ArtistDetailAction {
    data object PlayAll : ArtistDetailAction

    data object ShuffleAll : ArtistDetailAction

    data object StartArtistMix : ArtistDetailAction

    data object ToggleFollow : ArtistDetailAction

    data class PlayTrack(val trackId: TrackId) : ArtistDetailAction

    data class PlayRelease(val albumId: AlbumId) : ArtistDetailAction

    data class SelectDiscographyFilter(val filter: DiscographyFilter) : ArtistDetailAction

    data object OpenGenreMap : ArtistDetailAction

    data object ShareArtist : ArtistDetailAction

    data object PinToSpeedDial : ArtistDetailAction

    data object DontPlayArtist : ArtistDetailAction
}
