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

        test("maps all eight PlaybackOrigin variants to exact header labels and actions") {
            PlaybackOrigin.Playlist(PlaylistId("pl-1"), "Late Bus Home").toUi().let { ui ->
                ui.headerLabel shouldBe "PLAYLIST · LATE BUS HOME"
                ui.action shouldBe
                    PlaybackOriginAction.OpenPlaylist(PlaylistId("pl-1"), "Late Bus Home")
            }
            PlaybackOrigin.Album(AlbumId("al-1"), "Low Tide Radio").toUi().let { ui ->
                ui.headerLabel shouldBe "ALBUM · LOW TIDE RADIO"
                ui.action shouldBe PlaybackOriginAction.OpenAlbum(AlbumId("al-1"), "Low Tide Radio")
            }
            PlaybackOrigin.Artist(ArtistId("ar-1"), "Marlowe Fen").toUi().let { ui ->
                ui.headerLabel shouldBe "ARTIST · MARLOWE FEN"
                ui.action shouldBe PlaybackOriginAction.OpenArtist(ArtistId("ar-1"), "Marlowe Fen")
            }
            PlaybackOrigin.LibrarySongs.toUi().let { ui ->
                ui.headerLabel shouldBe "YOUR LIBRARY · SONGS"
                ui.action shouldBe PlaybackOriginAction.OpenLibrarySongs
            }
            PlaybackOrigin.LikedSongs.toUi().let { ui ->
                ui.headerLabel shouldBe "YOUR LIBRARY · LIKED SONGS"
                ui.action shouldBe PlaybackOriginAction.OpenLikedSongs
            }
            PlaybackOrigin.QuickPicks.toUi().let { ui ->
                ui.headerLabel shouldBe "QUICK PICKS"
                ui.action shouldBe PlaybackOriginAction.OpenHome
            }
            PlaybackOrigin.Search("Harbour").toUi().let { ui ->
                ui.headerLabel shouldBe "SEARCH · \"HARBOUR\""
                ui.action shouldBe PlaybackOriginAction.OpenSearch("Harbour")
            }
            PlaybackOrigin.Autoplay("Same mood").toUi().let { ui ->
                ui.headerLabel shouldBe "AUTOPLAY · SAME MOOD"
                ui.action shouldBe PlaybackOriginAction.OpenUpNext
            }
        }
    })
