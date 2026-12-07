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

package dev.lscythe.app.timbre.extension.api

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json

class ExtensionApiTest :
    FunSpec({
        test("music source returns typed tracks and stream candidates via Either") {
            val manifest =
                ExtensionManifest(
                    id = "builtin.local",
                    name = "Local Files",
                    version = "1.0.0",
                    author = "Timbre",
                    capabilities =
                        setOf(
                            ExtensionCapability.BROWSE_LIBRARY,
                            ExtensionCapability.STREAM_AUDIO,
                        ),
                    isBuiltIn = true,
                )
            val source =
                object : MusicSource {
                    override val manifest: ExtensionManifest = manifest

                    override suspend fun search(
                        query: String,
                        limit: Int,
                    ): Either<ExtensionError, List<SourceTrack>> =
                        if (query.isBlank()) {
                            ExtensionError.NotFound("Empty query").left()
                        } else {
                            listOf(
                                    SourceTrack(
                                        providerTrackId = "track-1",
                                        title = "Nuvole Bianche",
                                        artistName = "Ludovico Einaudi",
                                        albumTitle = "Una Mattina",
                                        durationMs = 357_000L,
                                    ),
                                )
                                .right()
                        }

                    override suspend fun resolveStreams(
                        providerTrackId: String,
                        requestedQuality: SourceAudioQuality,
                    ): Either<ExtensionError, List<StreamCandidate>> =
                        listOf(
                                StreamCandidate(
                                    url = "file:///music/nuvole.flac",
                                    codec = "FLAC",
                                    mimeType = "audio/flac",
                                    sampleRateHz = 96_000,
                                    bitrateKbps = 2_800,
                                    bitDepth = 24,
                                    fileSizeBytes = 52_428_800L,
                                    quality = SourceAudioQuality.HI_RES_LOSSLESS,
                                ),
                            )
                            .right()
                }

            source.search(" ", limit = 10).shouldBeLeft(ExtensionError.NotFound("Empty query"))
            val tracks = source.search("Nuvole", limit = 10).shouldBeRight()
            tracks.map(SourceTrack::providerTrackId).shouldContainExactly("track-1")
            val streams =
                source.resolveStreams("track-1", SourceAudioQuality.LOSSLESS).shouldBeRight()
            streams.single().codec shouldBe "FLAC"
        }

        test("catalog music source scans populated SourceTrack metadata and round-trips JSON") {
            val manifest =
                ExtensionManifest(
                    id = "builtin.local",
                    name = "Local Files",
                    version = "1.0.0",
                    author = "Timbre",
                    capabilities =
                        setOf(
                            ExtensionCapability.BROWSE_LIBRARY,
                            ExtensionCapability.STREAM_AUDIO,
                        ),
                    isBuiltIn = true,
                )
            val expectedTrack =
                SourceTrack(
                    providerTrackId = "local:/music/01-intro.flac",
                    title = "Intro",
                    artistName = "Ludovico Einaudi",
                    albumTitle = "Una Mattina",
                    trackNumber = 1,
                    discNumber = 1,
                    durationMs = 215_000L,
                    releaseYear = 2004,
                    artworkUri = "file:///music/cover.jpg",
                    genres = listOf("Contemporary Classical", "Piano"),
                    uri = "file:///music/01-intro.flac",
                    mimeType = "audio/flac",
                    sampleRateHz = 96_000,
                    bitrateKbps = 2_800,
                    bitDepth = 24,
                    fileSizeBytes = 41_943_040L,
                )
            val catalogSource =
                object : CatalogMusicSource {
                    override val manifest: ExtensionManifest = manifest

                    override suspend fun scanCatalog(): Either<ExtensionError, CatalogScan> =
                        CatalogScan(listOf(expectedTrack)).right()

                    override suspend fun search(
                        query: String,
                        limit: Int,
                    ): Either<ExtensionError, List<SourceTrack>> = listOf(expectedTrack).right()

                    override suspend fun resolveStreams(
                        providerTrackId: String,
                        requestedQuality: SourceAudioQuality,
                    ): Either<ExtensionError, List<StreamCandidate>> =
                        emptyList<StreamCandidate>().right()
                }

            val scanned = catalogSource.scanCatalog().shouldBeRight()
            scanned.tracks.shouldContainExactly(expectedTrack)

            val encoded = Json.encodeToString(SourceTrack.serializer(), expectedTrack)
            val decoded = Json.decodeFromString(SourceTrack.serializer(), encoded)
            decoded shouldBe expectedTrack
        }

        test("catalog music source returns typed Unauthorized error on scanCatalog failure") {
            val manifest =
                ExtensionManifest(
                    id = "builtin.local",
                    name = "Local Files",
                    version = "1.0.0",
                    author = "Timbre",
                    capabilities = setOf(ExtensionCapability.BROWSE_LIBRARY),
                    isBuiltIn = true,
                )
            val error = ExtensionError.Unauthorized("Storage permission denied")
            val catalogSource =
                object : CatalogMusicSource {
                    override val manifest: ExtensionManifest = manifest

                    override suspend fun scanCatalog(): Either<ExtensionError, CatalogScan> =
                        error.left()

                    override suspend fun search(
                        query: String,
                        limit: Int,
                    ): Either<ExtensionError, List<SourceTrack>> = emptyList<SourceTrack>().right()

                    override suspend fun resolveStreams(
                        providerTrackId: String,
                        requestedQuality: SourceAudioQuality,
                    ): Either<ExtensionError, List<StreamCandidate>> =
                        emptyList<StreamCandidate>().right()
                }

            catalogSource.scanCatalog().shouldBeLeft(error)
        }

        test("scan coverage decides which stored track URIs a scan was able to see") {
            val sdCard = "content://media/1234-5678/audio/media/7"
            val internal = "content://media/external_primary/audio/media/3"

            ScanCoverage.Complete.covers(sdCard) shouldBe true

            val mountedOnly = ScanCoverage.Only(setOf("content://media/external_primary/"))
            mountedOnly.covers(internal) shouldBe true
            mountedOnly.covers(sdCard) shouldBe false

            val missingDrive = ScanCoverage.AllExcept(setOf("file:/Volumes/FLAC/"))
            missingDrive.covers("file:/Volumes/FLAC/album/01.flac") shouldBe false
            missingDrive.covers("file:/Users/me/Music/01.flac") shouldBe true
        }
    })
