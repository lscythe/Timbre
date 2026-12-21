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

package dev.lscythe.app.timbre.source.local

import dev.lscythe.app.timbre.core.preferences.LocalAudioFileType
import dev.lscythe.app.timbre.core.preferences.LocalCoverArtPreference
import dev.lscythe.app.timbre.core.preferences.LocalLibrarySettings
import dev.lscythe.app.timbre.extension.api.SourceTrack
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class LocalScanFilterTest :
    FunSpec({
        test("leaves folder skipping to the scanners") {
            val track =
                sampleTrack(
                    providerTrackId = "/Recordings/Music/voice.mp3",
                    uri = "file:///Recordings/Music/voice.mp3",
                )
            val settings = LocalLibrarySettings(skippedFolders = listOf("Recordings"))

            LocalScanFilter.filterTrack(track, settings) shouldBe track
        }

        test("filters out disabled audio file extensions") {
            val flacTrack =
                sampleTrack(
                    providerTrackId = "/music/song.flac",
                    uri = "file:///music/song.flac",
                    mimeType = "audio/flac",
                )
            val mp3Track =
                sampleTrack(
                    providerTrackId = "/music/song.mp3",
                    uri = "file:///music/song.mp3",
                    mimeType = "audio/mpeg",
                )
            val settings = LocalLibrarySettings(enabledFileTypes = setOf(LocalAudioFileType.FLAC))

            LocalScanFilter.filterTrack(flacTrack, settings) shouldBe flacTrack
            LocalScanFilter.filterTrack(mp3Track, settings) shouldBe null
        }

        test("clears artworkUri when cover art preference is NONE") {
            val track =
                sampleTrack(
                    providerTrackId = "/music/song.flac",
                    uri = "file:///music/song.flac",
                    artworkUri = "file:///art/cover.jpg",
                )
            val settings = LocalLibrarySettings(coverArtPreference = LocalCoverArtPreference.NONE)

            LocalScanFilter.filterTrack(track, settings)?.artworkUri shouldBe null
        }
    })

private fun sampleTrack(
    providerTrackId: String,
    uri: String,
    mimeType: String? = "audio/mpeg",
    artworkUri: String? = null,
): SourceTrack =
    SourceTrack(
        providerTrackId = providerTrackId,
        title = "Track",
        artistName = "Artist",
        durationMs = 120_000L,
        uri = uri,
        mimeType = mimeType,
        artworkUri = artworkUri,
    )
