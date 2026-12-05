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
    })
