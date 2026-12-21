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

import androidx.datastore.core.DataStore
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class LocalMusicSourceTest :
    FunSpec({
        context("manifest and source identifiers") {
            test("exposes built-in local library manifest and stable source ID") {
                val source =
                    LocalMusicSource(
                        scanner = FakeLocalAudioScanner(),
                        settingsRepository = TimbreSettingsRepository(InMemorySettingsDataStore()),
                    )

                source.manifest.id shouldBe LocalMusicSource.SOURCE_ID
                source.manifest.id shouldBe "builtin.local"
                source.manifest.name shouldBe "Local Library"
                source.manifest.version shouldBe "1.0.0"
                source.manifest.apiVersion shouldBe ExtensionManifest.CURRENT_API_VERSION
                source.manifest.author shouldBe "Timbre"
                source.manifest.isBuiltIn shouldBe true
                source.manifest.capabilities.shouldContainExactlyInAnyOrder(
                    ExtensionCapability.BROWSE_LIBRARY,
                    ExtensionCapability.SEARCH,
                    ExtensionCapability.STREAM_AUDIO,
                )
                LocalSourceIds.LOCAL_SOURCE_ID shouldBe "builtin.local"
                LocalSourceIds.Local shouldBe SourceId("builtin.local")
            }
        }

        context("AudioQualityInferrer") {
            test("classifies hi-res lossless by 96 kHz sample rate or 24-bit depth") {
                AudioQualityInferrer.infer(
                    codec = "FLAC",
                    sampleRateHz = 96_000,
                    bitDepth = 16,
                    bitrateKbps = null,
                ) shouldBe SourceAudioQuality.HI_RES_LOSSLESS

                AudioQualityInferrer.infer(
                    codec = "flac",
                    sampleRateHz = 44_100,
                    bitDepth = 24,
                    bitrateKbps = null,
                ) shouldBe SourceAudioQuality.HI_RES_LOSSLESS

                AudioQualityInferrer.infer(
                    codec = "WAV",
                    sampleRateHz = 192_000,
                    bitDepth = 24,
                    bitrateKbps = 9_216,
                ) shouldBe SourceAudioQuality.HI_RES_LOSSLESS
            }

            test("classifies CD-quality lossless codecs as LOSSLESS") {
                listOf("FLAC", "ALAC", "WAV", "AIFF", "PCM").forEach { codec ->
                    AudioQualityInferrer.infer(
                        codec = codec,
                        sampleRateHz = 44_100,
                        bitDepth = 16,
                        bitrateKbps = 1_411,
                    ) shouldBe SourceAudioQuality.LOSSLESS
                }
            }

            test("classifies lossy codecs by bitrate thresholds with HIGH fallback") {
                AudioQualityInferrer.infer(
                    codec = "MP3",
                    sampleRateHz = 44_100,
                    bitDepth = null,
                    bitrateKbps = 320,
                ) shouldBe SourceAudioQuality.HIGH

                AudioQualityInferrer.infer(
                    codec = "MP3",
                    sampleRateHz = 44_100,
                    bitDepth = null,
                    bitrateKbps = 192,
                ) shouldBe SourceAudioQuality.MEDIUM

                AudioQualityInferrer.infer(
                    codec = "MP3",
                    sampleRateHz = 44_100,
                    bitDepth = null,
                    bitrateKbps = 96,
                ) shouldBe SourceAudioQuality.LOW

                AudioQualityInferrer.infer(
                    codec = "OPUS",
                    sampleRateHz = 48_000,
                    bitDepth = null,
                    bitrateKbps = null,
                ) shouldBe SourceAudioQuality.HIGH
            }
        }

        context("catalog scanning, search, and stream resolution") {
            test("forwards configured localMusicFolders from settings and caches results") {
                runTest {
                    val configuredFolders = listOf("/music/flac", "/music/archive")
                    val tracks =
                        listOf(
                            sampleTrack(
                                id = "1",
                                title = "Midnight City",
                                artist = "M83",
                                album = "Hurry Up, We're Dreaming",
                            ),
                            sampleTrack(
                                id = "2",
                                title = "Starlight",
                                artist = "Muse",
                                album = "Black Holes and Revelations",
                            ),
                            sampleTrack(
                                id = "3",
                                title = "Midnight Sun",
                                artist = "Zara",
                                album = "Nightfall",
                            ),
                        )
                    val scanner = FakeLocalAudioScanner(scanResult = CatalogScan(tracks).right())
                    val settingsRepo =
                        TimbreSettingsRepository(
                            InMemorySettingsDataStore(
                                TimbreSettings(localMusicFolders = configuredFolders),
                            ),
                        )
                    val source = LocalMusicSource(scanner, settingsRepo)

                    source.search("midnight", limit = 10).shouldBeRight().shouldBeEmpty()

                    val scanned = source.scanCatalog().shouldBeRight()
                    scanned.tracks.shouldContainExactly(tracks)
                    scanner.lastScannedFolders shouldBe configuredFolders
                    scanner.lastSkippedFolders shouldBe TimbreSettings().localLibrary.skippedFolders

                    source.search("   ", limit = 10).shouldBeRight().shouldBeEmpty()
                    source.search("midnight", limit = 0).shouldBeRight().shouldBeEmpty()

                    source
                        .search("MIDNIGHT", limit = 10)
                        .shouldBeRight()
                        .map(SourceTrack::providerTrackId)
                        .shouldContainExactly("1", "3")

                    source
                        .search("midnight", limit = 1)
                        .shouldBeRight()
                        .map(SourceTrack::providerTrackId)
                        .shouldContainExactly("1")

                    source
                        .search("muse", limit = 10)
                        .shouldBeRight()
                        .map(SourceTrack::providerTrackId)
                        .shouldContainExactly("2")

                    source
                        .search("revelations", limit = 10)
                        .shouldBeRight()
                        .map(SourceTrack::providerTrackId)
                        .shouldContainExactly("2")
                }
            }

            test("propagates Unauthorized error from scanner during scanCatalog") {
                runTest {
                    val error = ExtensionError.Unauthorized("Permission denied")
                    val scanner = FakeLocalAudioScanner(scanResult = error.left())
                    val source =
                        LocalMusicSource(
                            scanner = scanner,
                            settingsRepository =
                                TimbreSettingsRepository(InMemorySettingsDataStore()),
                        )

                    source.scanCatalog().shouldBeLeft() shouldBe error
                }
            }

            test("wraps single StreamCandidate on resolveStreams and propagates errors") {
                runTest {
                    val candidate =
                        StreamCandidate(
                            url = "file:///music/track.flac",
                            codec = "FLAC",
                            mimeType = "audio/flac",
                            sampleRateHz = 96_000,
                            bitDepth = 24,
                            quality = SourceAudioQuality.HI_RES_LOSSLESS,
                        )
                    val scanner = FakeLocalAudioScanner(streamResult = candidate.right())
                    val source =
                        LocalMusicSource(
                            scanner = scanner,
                            settingsRepository =
                                TimbreSettingsRepository(InMemorySettingsDataStore()),
                        )

                    source
                        .resolveStreams(
                            providerTrackId = "/music/track.flac",
                            requestedQuality = SourceAudioQuality.HI_RES_LOSSLESS,
                        )
                        .shouldBeRight()
                        .shouldContainExactly(candidate)
                    scanner.lastResolvedTrackId shouldBe "/music/track.flac"

                    val missingError = ExtensionError.NotFound("Missing track")
                    val missingSource =
                        LocalMusicSource(
                            scanner = FakeLocalAudioScanner(streamResult = missingError.left()),
                            settingsRepository =
                                TimbreSettingsRepository(InMemorySettingsDataStore()),
                        )
                    missingSource
                        .resolveStreams(
                            providerTrackId = "missing",
                            requestedQuality = SourceAudioQuality.AUTO,
                        )
                        .shouldBeLeft() shouldBe missingError
                }
            }
        }
    })

private fun sampleTrack(
    id: String,
    title: String,
    artist: String,
    album: String?,
): SourceTrack =
    SourceTrack(
        providerTrackId = id,
        title = title,
        artistName = artist,
        albumTitle = album,
        durationMs = 240_000L,
    )

private class FakeLocalAudioScanner(
    private val scanResult: Either<ExtensionError, CatalogScan> =
        CatalogScan(tracks = emptyList()).right(),
    private val streamResult: Either<ExtensionError, StreamCandidate> =
        ExtensionError.NotFound("Not configured").left(),
) : LocalAudioScanner {
    var lastScannedFolders: List<String>? = null
    var lastSkippedFolders: List<String>? = null
    var lastResolvedTrackId: String? = null

    override suspend fun scan(
        configuredFolders: List<String>,
        skippedFolders: List<String>,
    ): Either<ExtensionError, CatalogScan> {
        lastScannedFolders = configuredFolders
        lastSkippedFolders = skippedFolders
        return scanResult
    }

    override suspend fun resolveStream(
        providerTrackId: String,
    ): Either<ExtensionError, StreamCandidate> {
        lastResolvedTrackId = providerTrackId
        return streamResult
    }
}

private class InMemorySettingsDataStore(
    initial: TimbreSettings = TimbreSettings(),
) : DataStore<TimbreSettings> {
    private val state = MutableStateFlow(initial)

    override val data: Flow<TimbreSettings> = state

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}
