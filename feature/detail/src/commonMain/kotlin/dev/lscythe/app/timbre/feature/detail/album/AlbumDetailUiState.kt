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

package dev.lscythe.app.timbre.feature.detail.album

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_release_kind_album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class AlbumTrackRowUi(
    val displayNumber: Int,
    val track: TrackUi,
)

@Immutable
data class AlbumDetailUiState(
    val albumId: AlbumId = AlbumId(""),
    val title: String = "",
    val artworkUri: String? = null,
    val artistId: ArtistId? = null,
    val artistName: String = "",
    val artistArtworkUri: String? = null,
    val releaseEyebrow: UiText = UiText.Resource(I18nRes.string.detail_release_kind_album),
    val heroMetaLine: UiText = UiText.Dynamic(""),
    val collapsedSubtitle: String = "",
    val releaseFooterPrimary: UiText = UiText.Dynamic(""),
    val releaseFooterSecondary: UiText = UiText.Dynamic(""),
    val isBookmarked: Boolean = false,
    val isLocalAlbum: Boolean = false,
    val currentlyPlayingTrackId: TrackId? = null,
    val tracks: ImmutableList<AlbumTrackRowUi> = persistentListOf(),
    val moreByArtist: ImmutableList<ArtistReleaseUi> = persistentListOf(),
    val playlists: ImmutableList<PlaylistUi> = persistentListOf(),
    val isFound: Boolean = false,
    val isLoading: Boolean = true,
)

sealed interface AlbumDetailEffect {
    data class ShowMessage(val message: UiText) : AlbumDetailEffect
}

sealed interface AlbumDetailAction {
    sealed interface Playback : AlbumDetailAction

    sealed interface Catalog : AlbumDetailAction

    data object PlayAll : Playback

    data object ShuffleAll : Playback

    data object StartAlbumMix : Playback

    data object PlayNext : Playback

    data object AddToQueue : Playback

    data class PlayTrack(val trackId: TrackId) : Playback

    data class PlayRelatedAlbum(val albumId: AlbumId) : Playback

    data object ToggleBookmark : Catalog

    data object DownloadAlbum : Catalog

    data object AddToPlaylist : Catalog

    data class SaveToPlaylists(val playlistIds: List<PlaylistId>) : Catalog

    data class CreatePlaylistWithAlbum(
        val name: String,
        val description: String?,
        val artworkUri: String?,
    ) : Catalog

    data object ShareAlbum : Catalog

    data object ViewCredits : Catalog
}
