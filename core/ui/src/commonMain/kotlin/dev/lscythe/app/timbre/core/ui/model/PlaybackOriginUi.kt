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

package dev.lscythe.app.timbre.core.ui.model

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_cd_open_album
import dev.lscythe.app.timbre.core.i18n.common_cd_open_artist
import dev.lscythe.app.timbre.core.i18n.common_cd_open_daily_mix
import dev.lscythe.app.timbre.core.i18n.common_cd_open_library_songs
import dev.lscythe.app.timbre.core.i18n.common_cd_open_liked_songs
import dev.lscythe.app.timbre.core.i18n.common_cd_open_playlist
import dev.lscythe.app.timbre.core.i18n.common_cd_open_quick_picks
import dev.lscythe.app.timbre.core.i18n.common_cd_open_search
import dev.lscythe.app.timbre.core.i18n.common_cd_open_up_next
import dev.lscythe.app.timbre.core.i18n.common_origin_album
import dev.lscythe.app.timbre.core.i18n.common_origin_artist
import dev.lscythe.app.timbre.core.i18n.common_origin_autoplay
import dev.lscythe.app.timbre.core.i18n.common_origin_autoplay_same_mood
import dev.lscythe.app.timbre.core.i18n.common_origin_daily_mix
import dev.lscythe.app.timbre.core.i18n.common_origin_library_songs
import dev.lscythe.app.timbre.core.i18n.common_origin_liked_songs
import dev.lscythe.app.timbre.core.i18n.common_origin_playlist
import dev.lscythe.app.timbre.core.i18n.common_origin_quick_picks
import dev.lscythe.app.timbre.core.i18n.common_origin_search
import dev.lscythe.app.timbre.core.i18n.home_mood_calm_title
import dev.lscythe.app.timbre.core.i18n.home_mood_energy_title
import dev.lscythe.app.timbre.core.i18n.home_mood_focus_title
import dev.lscythe.app.timbre.core.i18n.home_mood_late_night_title
import dev.lscythe.app.timbre.core.i18n.home_mood_move_title
import dev.lscythe.app.timbre.core.i18n.home_mood_warm_title
import dev.lscythe.app.timbre.core.i18n.home_mood_wind_down_title
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.MoodAutoplayReason
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.isDailyMix

/** Destination action triggered when tapping the Now Playing playback-origin header. */
@Immutable
sealed interface PlaybackOriginAction {
    data class OpenPlaylist(val playlistId: PlaylistId, val name: String) : PlaybackOriginAction

    data class OpenAlbum(val albumId: AlbumId, val title: String) : PlaybackOriginAction

    data class OpenArtist(val artistId: ArtistId, val name: String) : PlaybackOriginAction

    data object OpenLibrarySongs : PlaybackOriginAction

    data object OpenLikedSongs : PlaybackOriginAction

    data object OpenHome : PlaybackOriginAction

    data class OpenSearch(val query: String) : PlaybackOriginAction

    data object OpenUpNext : PlaybackOriginAction
}

/** Compose-stable UI model for the Now Playing header line showing where playback started. */
@Immutable
data class PlaybackOriginUi(
    val headerLabel: String,
    val contentDescription: String,
    val action: PlaybackOriginAction,
    val headerLabelText: UiText = UiText.Dynamic(headerLabel),
    val contentDescriptionText: UiText = UiText.Dynamic(contentDescription),
)

/** Maps a domain [PlaybackOrigin] to a Compose-stable [PlaybackOriginUi]. */
fun PlaybackOrigin.toUi(): PlaybackOriginUi =
    PlaybackOriginUi(
        headerLabel = toHeaderLabel(),
        contentDescription = toContentDescription(),
        action = toOriginAction(),
        headerLabelText = toHeaderLabelText(),
        contentDescriptionText = toContentDescriptionText(),
    )

private fun PlaybackOrigin.toHeaderLabel(): String =
    when (this) {
        is PlaybackOrigin.Playlist ->
            if (playlistId.isDailyMix) {
                "DAILY MIX · MIX ${dailyMixNumber()}"
            } else {
                "PLAYLIST · ${name.trim().uppercase()}"
            }
        is PlaybackOrigin.Album -> "ALBUM · ${title.trim().uppercase()}"
        is PlaybackOrigin.Artist -> "ARTIST · ${name.trim().uppercase()}"
        PlaybackOrigin.LibrarySongs -> "YOUR LIBRARY · SONGS"
        PlaybackOrigin.LikedSongs -> "YOUR LIBRARY · LIKED SONGS"
        PlaybackOrigin.QuickPicks -> "QUICK PICKS"
        is PlaybackOrigin.Search -> "SEARCH · \"${query.trim().uppercase()}\""
        is PlaybackOrigin.Autoplay ->
            "AUTOPLAY · " +
                reason.trim().ifBlank { PlaybackOrigin.DEFAULT_AUTOPLAY_REASON }.uppercase()
    }

private fun PlaybackOrigin.toHeaderLabelText(): UiText =
    when (this) {
        is PlaybackOrigin.Playlist ->
            if (playlistId.isDailyMix) {
                UiText.Resource(I18nRes.string.common_origin_daily_mix, dailyMixNumber())
            } else {
                UiText.Resource(I18nRes.string.common_origin_playlist, name.trim().uppercase())
            }
        is PlaybackOrigin.Album ->
            UiText.Resource(I18nRes.string.common_origin_album, title.trim().uppercase())
        is PlaybackOrigin.Artist ->
            UiText.Resource(I18nRes.string.common_origin_artist, name.trim().uppercase())
        PlaybackOrigin.LibrarySongs -> UiText.Resource(I18nRes.string.common_origin_library_songs)
        PlaybackOrigin.LikedSongs -> UiText.Resource(I18nRes.string.common_origin_liked_songs)
        PlaybackOrigin.QuickPicks -> UiText.Resource(I18nRes.string.common_origin_quick_picks)
        is PlaybackOrigin.Search ->
            UiText.Resource(I18nRes.string.common_origin_search, query.trim().uppercase())
        is PlaybackOrigin.Autoplay -> toAutoplayHeaderLabelText()
    }

private fun PlaybackOrigin.Autoplay.toAutoplayHeaderLabelText(): UiText {
    val trimmed = reason.trim()
    val reasonArg: Any =
        if (
            trimmed.isBlank() ||
                trimmed.equals(PlaybackOrigin.DEFAULT_AUTOPLAY_REASON, ignoreCase = true)
        ) {
            UiText.Resource(I18nRes.string.common_origin_autoplay_same_mood)
        } else {
            MoodAutoplayReason.fromOriginReason(trimmed)?.toTitleText() ?: trimmed.uppercase()
        }
    return UiText.Resource(I18nRes.string.common_origin_autoplay, reasonArg)
}

private fun MoodAutoplayReason.toTitleText(): UiText =
    UiText.Resource(
        when (this) {
            MoodAutoplayReason.WIND_DOWN -> I18nRes.string.home_mood_wind_down_title
            MoodAutoplayReason.CALM -> I18nRes.string.home_mood_calm_title
            MoodAutoplayReason.FOCUS -> I18nRes.string.home_mood_focus_title
            MoodAutoplayReason.LATE_NIGHT -> I18nRes.string.home_mood_late_night_title
            MoodAutoplayReason.ENERGY -> I18nRes.string.home_mood_energy_title
            MoodAutoplayReason.WARM -> I18nRes.string.home_mood_warm_title
            MoodAutoplayReason.MOVE -> I18nRes.string.home_mood_move_title
        },
    )

private fun PlaybackOrigin.toContentDescription(): String =
    when (this) {
        is PlaybackOrigin.Playlist ->
            if (playlistId.isDailyMix) {
                "Open Daily Mix ${dailyMixNumber()}"
            } else {
                "Open playlist ${name.trim()}"
            }
        is PlaybackOrigin.Album -> "Open album ${title.trim()}"
        is PlaybackOrigin.Artist -> "Open artist ${name.trim()}"
        PlaybackOrigin.LibrarySongs -> "Open Library Songs"
        PlaybackOrigin.LikedSongs -> "Open Liked Songs"
        PlaybackOrigin.QuickPicks -> "Open Home Quick Picks"
        is PlaybackOrigin.Search -> "Open search for ${query.trim()}"
        is PlaybackOrigin.Autoplay -> "Open Up next queue"
    }

private fun PlaybackOrigin.toContentDescriptionText(): UiText =
    when (this) {
        is PlaybackOrigin.Playlist ->
            if (playlistId.isDailyMix) {
                UiText.Resource(I18nRes.string.common_cd_open_daily_mix, dailyMixNumber())
            } else {
                UiText.Resource(I18nRes.string.common_cd_open_playlist, name.trim())
            }
        is PlaybackOrigin.Album ->
            UiText.Resource(I18nRes.string.common_cd_open_album, title.trim())
        is PlaybackOrigin.Artist ->
            UiText.Resource(I18nRes.string.common_cd_open_artist, name.trim())
        PlaybackOrigin.LibrarySongs -> UiText.Resource(I18nRes.string.common_cd_open_library_songs)
        PlaybackOrigin.LikedSongs -> UiText.Resource(I18nRes.string.common_cd_open_liked_songs)
        PlaybackOrigin.QuickPicks -> UiText.Resource(I18nRes.string.common_cd_open_quick_picks)
        is PlaybackOrigin.Search ->
            UiText.Resource(I18nRes.string.common_cd_open_search, query.trim())
        is PlaybackOrigin.Autoplay -> UiText.Resource(I18nRes.string.common_cd_open_up_next)
    }

fun PlaybackOrigin.Playlist.dailyMixNumber(): String =
    name.filter(Char::isDigit).ifEmpty { name.trim() }

private fun PlaybackOrigin.toOriginAction(): PlaybackOriginAction =
    when (this) {
        is PlaybackOrigin.Playlist -> PlaybackOriginAction.OpenPlaylist(playlistId, name.trim())
        is PlaybackOrigin.Album -> PlaybackOriginAction.OpenAlbum(albumId, title.trim())
        is PlaybackOrigin.Artist -> PlaybackOriginAction.OpenArtist(artistId, name.trim())
        PlaybackOrigin.LibrarySongs -> PlaybackOriginAction.OpenLibrarySongs
        PlaybackOrigin.LikedSongs -> PlaybackOriginAction.OpenLikedSongs
        PlaybackOrigin.QuickPicks -> PlaybackOriginAction.OpenHome
        is PlaybackOrigin.Search -> PlaybackOriginAction.OpenSearch(query.trim())
        is PlaybackOrigin.Autoplay -> PlaybackOriginAction.OpenUpNext
    }
