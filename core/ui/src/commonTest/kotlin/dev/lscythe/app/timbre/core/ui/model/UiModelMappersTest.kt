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
import dev.lscythe.app.timbre.core.i18n.common_genre_other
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
import dev.lscythe.app.timbre.core.i18n.common_subgenre_general
import dev.lscythe.app.timbre.core.i18n.home_mood_late_night_title
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.AudioStreamInfo
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.model.TrackSource
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class UiModelMappersTest :
    FunSpec({
        test("maps domain Track, Album, and Artist to stable UI models") {
            val track =
                Track(
                    id = TrackId("track-1"),
                    title = "Harbour Lights",
                    artistDisplayName = "Marlowe Fen",
                    albumId = AlbumId("album-1"),
                    albumTitle = "Low Tide Radio",
                    durationMs = 271_000L,
                    artworkUri = "content://art/1",
                    isFavorite = true,
                    sources =
                        listOf(
                            TrackSource(
                                sourceId = SourceId("builtin.local"),
                                providerTrackId = "1",
                                uri = "content://media/1",
                                mimeType = "audio/flac",
                            ),
                        ),
                )
            val trackUi = track.toUi()
            trackUi.id shouldBe TrackId("track-1")
            trackUi.subtitle shouldBe "Marlowe Fen · Low Tide Radio"
            trackUi.formattedDuration shouldBe "4:31"
            trackUi.glyphSeed shouldBe "Harbour Lights"
            trackUi.primarySourceId shouldBe SourceId("builtin.local")
            trackUi.primaryMimeType shouldBe "audio/flac"
            trackUi.primaryUri shouldBe "content://media/1"

            val albumUi =
                Album(
                        id = AlbumId("album-1"),
                        title = "Low Tide Radio",
                        artistId = ArtistId("artist-1"),
                        artistName = "Marlowe Fen",
                        releaseYear = 2025,
                    )
                    .toUi()
            albumUi.title shouldBe "Low Tide Radio"
            albumUi.artistName shouldBe "Marlowe Fen"

            val artistUi = Artist(id = ArtistId("artist-1"), name = "Marlowe Fen").toUi()
            artistUi.name shouldBe "Marlowe Fen"
        }

        test("maps lossless and lossy AudioStreamInfo to shared AudioStreamUi labels") {
            val flacUi =
                AudioStreamInfo(
                        codec = "flac",
                        sampleRateHz = 96_000,
                        bitDepth = 24,
                        bitrateKbps = 2_534,
                        quality = AudioQuality.HI_RES_LOSSLESS,
                        decoderKind = DecoderKind.PLATFORM_NATIVE,
                        sourceId = SourceId("builtin.local"),
                    )
                    .toUi()
            flacUi.isLossless shouldBe true
            flacUi.bitDepth shouldBe 24
            flacUi.chipLabel shouldBe "FLAC · 24/96 · 2,534 KBPS"
            flacUi.compactLabel shouldBe "FLAC 24/96"

            val mp3Ui =
                AudioStreamInfo(
                        codec = "mp3",
                        sampleRateHz = 44_100,
                        bitDepth = 16,
                        bitrateKbps = 320,
                        quality = AudioQuality.HIGH,
                        decoderKind = DecoderKind.PLATFORM_NATIVE,
                        sourceId = SourceId("builtin.local"),
                    )
                    .toUi()
            mp3Ui.isLossless shouldBe false
            mp3Ui.bitDepth shouldBe null
            mp3Ui.chipLabel shouldBe "MP3 · 44.1 KHZ · 320 KBPS"
            mp3Ui.compactLabel shouldBe "MP3 44.1 KHZ"
        }

        test("maps a Daily Mix playlist origin to localized resources keyed by its mix number") {
            PlaybackOrigin.Playlist(PlaylistId("daily-mix-genre-jazz"), "01").toUi().let { ui ->
                ui.headerLabelText shouldBe
                    UiText.Resource(I18nRes.string.common_origin_daily_mix, "01")
                ui.contentDescriptionText shouldBe
                    UiText.Resource(I18nRes.string.common_cd_open_daily_mix, "01")
                ui.action shouldBe
                    PlaybackOriginAction.OpenPlaylist(PlaylistId("daily-mix-genre-jazz"), "01")
            }
        }

        test("maps all eight PlaybackOrigin variants to exact header labels and actions") {
            PlaybackOrigin.Playlist(PlaylistId("pl-1"), "Late Bus Home").toUi().let { ui ->
                ui.headerLabel shouldBe "PLAYLIST · LATE BUS HOME"
                ui.headerLabelText shouldBe
                    UiText.Resource(I18nRes.string.common_origin_playlist, "LATE BUS HOME")
                ui.contentDescriptionText shouldBe
                    UiText.Resource(I18nRes.string.common_cd_open_playlist, "Late Bus Home")
                ui.action shouldBe
                    PlaybackOriginAction.OpenPlaylist(PlaylistId("pl-1"), "Late Bus Home")
            }
            PlaybackOrigin.Album(AlbumId("al-1"), "Low Tide Radio").toUi().let { ui ->
                ui.headerLabel shouldBe "ALBUM · LOW TIDE RADIO"
                ui.headerLabelText shouldBe
                    UiText.Resource(I18nRes.string.common_origin_album, "LOW TIDE RADIO")
                ui.contentDescriptionText shouldBe
                    UiText.Resource(I18nRes.string.common_cd_open_album, "Low Tide Radio")
                ui.action shouldBe PlaybackOriginAction.OpenAlbum(AlbumId("al-1"), "Low Tide Radio")
            }
            PlaybackOrigin.Artist(ArtistId("ar-1"), "Marlowe Fen").toUi().let { ui ->
                ui.headerLabel shouldBe "ARTIST · MARLOWE FEN"
                ui.headerLabelText shouldBe
                    UiText.Resource(I18nRes.string.common_origin_artist, "MARLOWE FEN")
                ui.contentDescriptionText shouldBe
                    UiText.Resource(I18nRes.string.common_cd_open_artist, "Marlowe Fen")
                ui.action shouldBe PlaybackOriginAction.OpenArtist(ArtistId("ar-1"), "Marlowe Fen")
            }
            PlaybackOrigin.LibrarySongs.toUi().let { ui ->
                ui.headerLabel shouldBe "YOUR LIBRARY · SONGS"
                ui.headerLabelText shouldBe
                    UiText.Resource(I18nRes.string.common_origin_library_songs)
                ui.contentDescriptionText shouldBe
                    UiText.Resource(I18nRes.string.common_cd_open_library_songs)
                ui.action shouldBe PlaybackOriginAction.OpenLibrarySongs
            }
            PlaybackOrigin.LikedSongs.toUi().let { ui ->
                ui.headerLabel shouldBe "YOUR LIBRARY · LIKED SONGS"
                ui.headerLabelText shouldBe
                    UiText.Resource(I18nRes.string.common_origin_liked_songs)
                ui.contentDescriptionText shouldBe
                    UiText.Resource(I18nRes.string.common_cd_open_liked_songs)
                ui.action shouldBe PlaybackOriginAction.OpenLikedSongs
            }
            PlaybackOrigin.QuickPicks.toUi().let { ui ->
                ui.headerLabel shouldBe "QUICK PICKS"
                ui.headerLabelText shouldBe
                    UiText.Resource(I18nRes.string.common_origin_quick_picks)
                ui.contentDescriptionText shouldBe
                    UiText.Resource(I18nRes.string.common_cd_open_quick_picks)
                ui.action shouldBe PlaybackOriginAction.OpenHome
            }
            PlaybackOrigin.Search("Harbour").toUi().let { ui ->
                ui.headerLabel shouldBe "SEARCH · \"HARBOUR\""
                ui.headerLabelText shouldBe
                    UiText.Resource(I18nRes.string.common_origin_search, "HARBOUR")
                ui.contentDescriptionText shouldBe
                    UiText.Resource(I18nRes.string.common_cd_open_search, "Harbour")
                ui.action shouldBe PlaybackOriginAction.OpenSearch("Harbour")
            }
            PlaybackOrigin.Autoplay("Same mood").toUi().let { ui ->
                ui.headerLabel shouldBe "AUTOPLAY · SAME MOOD"
                ui.headerLabelText shouldBe
                    UiText.Resource(
                        I18nRes.string.common_origin_autoplay,
                        UiText.Resource(I18nRes.string.common_origin_autoplay_same_mood),
                    )
                ui.contentDescriptionText shouldBe
                    UiText.Resource(I18nRes.string.common_cd_open_up_next)
                ui.action shouldBe PlaybackOriginAction.OpenUpNext
            }
            PlaybackOrigin.Autoplay("   ").toUi().let { ui ->
                ui.headerLabelText shouldBe
                    UiText.Resource(
                        I18nRes.string.common_origin_autoplay,
                        UiText.Resource(I18nRes.string.common_origin_autoplay_same_mood),
                    )
            }
            PlaybackOrigin.Autoplay("Late night").toUi().let { ui ->
                ui.headerLabelText shouldBe
                    UiText.Resource(
                        I18nRes.string.common_origin_autoplay,
                        UiText.Resource(I18nRes.string.home_mood_late_night_title),
                    )
            }
        }

        test("groupPlaylistsByGenre uses localized UiText resources for fallback genre labels") {
            val groups =
                groupPlaylistsByGenre(
                    listOf(
                        PlaylistUi(
                            id = PlaylistId("pl-1"),
                            name = "Untitled Mix",
                            primaryGenre = null,
                            subgenre = null,
                            songCount = 2,
                            isCreatedByYou = true,
                        ),
                    ),
                )
            groups.single().genreNameText shouldBe
                UiText.Resource(I18nRes.string.common_genre_other)
            groups.single().subgenres.single().labelText shouldBe
                UiText.Resource(I18nRes.string.common_subgenre_general)
        }
    })
