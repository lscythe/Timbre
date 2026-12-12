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

package dev.lscythe.app.timbre.data.playback

import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.AudioQualitySettings
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class StreamResolverTest :
    FunSpec({
        test("fails over on network errors, DRM streams, unsupported codecs, and engine failure") {
            runTest {
                val failingSource =
                    fakeMusicSource(id = "source.primary") { _, _ ->
                        ExtensionError.Network(message = "Upstream timeout").left()
                    }
                val unsupportedSource =
                    fakeMusicSource(id = "source.unsupported") { _, _ ->
                        listOf(
                                StreamCandidate(
                                    url = "https://drm.example/track.mp4",
                                    codec = "AAC",
                                    mimeType = "audio/mp4a-latm",
                                    quality = SourceAudioQuality.HIGH,
                                    isDrmProtected = true,
                                ),
                                StreamCandidate(
                                    url = "https://unsupported.example/track.wma",
                                    codec = "WMA",
                                    mimeType = "audio/x-ms-wma",
                                    quality = SourceAudioQuality.HIGH,
                                ),
                            )
                            .right()
                    }
                val fallbackSource =
                    fakeMusicSource(id = "source.fallback") { _, _ ->
                        listOf(
                                StreamCandidate(
                                    url = "https://fallback.example/bad.flac",
                                    codec = "FLAC",
                                    mimeType = "audio/flac",
                                    sampleRateHz = 44_100,
                                    quality = SourceAudioQuality.LOSSLESS,
                                ),
                                StreamCandidate(
                                    url = "https://fallback.example/good.flac",
                                    codec = "FLAC",
                                    mimeType = "audio/flac",
                                    sampleRateHz = 48_000,
                                    bitrateKbps = 960,
                                    bitDepth = 24,
                                    quality = SourceAudioQuality.LOSSLESS,
                                ),
                            )
                            .right()
                    }
                val registry =
                    SourceRegistry(
                        builtInSources = setOf(failingSource, unsupportedSource, fallbackSource),
                        externalExtensionLoader = NoOpExternalExtensionLoader,
                        scope = backgroundScope,
                    )
                val engine = FakePlatformAudioEngine()
                engine.loadResultProvider = { stream ->
                    if (stream.url.endsWith("bad.flac")) {
                        AppError.Playback.UnsupportedCodec(
                                codec = "FLAC",
                                sampleRateHz = 44_100,
                                message = "Corrupt frame",
                            )
                            .left()
                    } else {
                        Unit.right()
                    }
                }
                val multiSourceTrack =
                    SampleTrack1.copy(
                        sources =
                            listOf(
                                TrackSource(
                                    SourceId("source.primary"),
                                    "p-1",
                                    "https://p/1",
                                    priority = 0,
                                ),
                                TrackSource(
                                    SourceId("source.unsupported"),
                                    "u-1",
                                    "https://u/1",
                                    priority = 1,
                                ),
                                TrackSource(
                                    SourceId("source.fallback"),
                                    "f-1",
                                    "https://f/1",
                                    priority = 2,
                                ),
                            ),
                    )

                val resolved =
                    StreamResolver(registry)
                        .resolveAndPlay(
                            track = multiSourceTrack,
                            settings = TimbreSettings(),
                            engine = engine,
                        )
                        .shouldBeRight()

                resolved.url shouldBe "https://fallback.example/good.flac"
                resolved.streamInfo.sourceId shouldBe SourceId("source.fallback")
                resolved.streamInfo.sampleRateHz shouldBe 48_000
                resolved.streamInfo.bitDepth shouldBe 24
                resolved.streamInfo.decoderKind shouldBe DecoderKind.PLATFORM_NATIVE
            }
        }

        test("returns AllProvidersExhausted when track has no sources or every source fails") {
            runTest {
                val registry =
                    SourceRegistry(
                        builtInSources =
                            setOf(
                                fakeMusicSource("source.one") { _, _ ->
                                    ExtensionError.NotFound(message = "Missing").left()
                                },
                            ),
                        externalExtensionLoader = NoOpExternalExtensionLoader,
                        scope = backgroundScope,
                    )
                val engine = FakePlatformAudioEngine()
                val resolver = StreamResolver(registry)

                val noSourcesError =
                    resolver
                        .resolveAndPlay(
                            track = SampleTrack1.copy(sources = emptyList()),
                            settings = TimbreSettings(),
                            engine = engine,
                        )
                        .shouldBeLeft()
                noSourcesError.attemptedSourceIds.shouldBeEmpty()
                noSourcesError.trackTitle shouldBe SampleTrack1.title
                noSourcesError.failures.shouldBeEmpty()

                val failingTrack =
                    SampleTrack1.copy(
                        sources =
                            listOf(
                                TrackSource(
                                    SourceId("source.one"),
                                    "1",
                                    "https://one",
                                    priority = 0,
                                ),
                                TrackSource(
                                    SourceId("source.missing"),
                                    "2",
                                    "https://two",
                                    priority = 1,
                                ),
                            ),
                    )
                val exhausted =
                    resolver
                        .resolveAndPlay(
                            track = failingTrack,
                            settings = TimbreSettings(),
                            engine = engine,
                        )
                        .shouldBeLeft()
                exhausted.attemptedSourceIds.shouldContainExactly("source.one", "source.missing")
                exhausted.trackTitle shouldBe SampleTrack1.title
                exhausted.failures.shouldContainExactly(
                    AppError.Source.ProviderFailure(
                        sourceId = "source.one",
                        message = "Missing",
                        isContentMissing = true,
                    ),
                    AppError.Source.NotFound(
                        sourceId = "source.missing",
                        message = "Music source 'source.missing' is not registered",
                    ),
                )
            }
        }

        test("caps requested quality under metered network Data Saver") {
            runTest {
                val requestedQualities = mutableListOf<SourceAudioQuality>()
                val source =
                    fakeMusicSource(LocalSourceId.value) { id, quality ->
                        requestedQualities += quality
                        listOf(defaultFlacCandidate("file:///$id.flac")).right()
                    }
                val registry =
                    SourceRegistry(
                        builtInSources = setOf(source),
                        externalExtensionLoader = NoOpExternalExtensionLoader,
                        scope = backgroundScope,
                    )
                val settings =
                    TimbreSettings(
                        audioQuality =
                            AudioQualitySettings(streamingQuality = AudioQuality.HI_RES_LOSSLESS),
                    )

                StreamResolver(registry)
                    .resolveAndPlay(
                        track = SampleTrack1,
                        settings = settings,
                        engine = FakePlatformAudioEngine(),
                        isMeteredNetwork = true,
                    )
                    .shouldBeRight()

                requestedQualities.shouldContainExactly(SourceAudioQuality.HIGH)
            }
        }

        test("aborts before engine.loadAndPlay when coroutine is cancelled during resolveStreams") {
            runTest {
                val resolveGate = CompletableDeferred<Unit>()
                val source =
                    fakeMusicSource(LocalSourceId.value) { id, _ ->
                        resolveGate.await()
                        listOf(defaultFlacCandidate("file:///$id.flac")).right()
                    }
                val registry =
                    SourceRegistry(
                        builtInSources = setOf(source),
                        externalExtensionLoader = NoOpExternalExtensionLoader,
                        scope = backgroundScope,
                    )
                val engine = FakePlatformAudioEngine()
                var isCompletedNormally = false

                val job = launch {
                    StreamResolver(registry)
                        .resolveAndPlay(
                            track = SampleTrack1,
                            settings = TimbreSettings(),
                            engine = engine,
                        )
                    isCompletedNormally = true
                }
                testScheduler.runCurrent()
                job.cancel()
                resolveGate.complete(Unit)
                testScheduler.runCurrent()

                job.isCancelled shouldBe true
                isCompletedNormally shouldBe false
                engine.loadedStreams.shouldBeEmpty()
            }
        }
    })
