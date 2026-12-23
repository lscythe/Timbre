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
import dev.lscythe.app.timbre.core.model.SongPreference
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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

class StreamResolverSongPreferenceTest :
    FunSpec({
        fun candidate(
            url: String,
            codec: String,
            sampleRateHz: Int? = null,
            bitDepth: Int? = null,
            bitrateKbps: Int? = null,
            quality: SourceAudioQuality = SourceAudioQuality.AUTO,
            isDrmProtected: Boolean = false,
        ): StreamCandidate =
            StreamCandidate(
                url = url,
                codec = codec,
                mimeType =
                    when (codec) {
                        "MP3" -> "audio/mpeg"
                        "FLAC" -> "audio/flac"
                        else -> "audio/x-ms-wma"
                    },
                sampleRateHz = sampleRateHz,
                bitDepth = bitDepth,
                bitrateKbps = bitrateKbps,
                quality = quality,
                isDrmProtected = isDrmProtected,
            )

        fun trackIn(vararg sourceIds: String): Track =
            SampleTrack1.copy(
                sources =
                    sourceIds.mapIndexed { index, id ->
                        TrackSource(SourceId(id), "p-$index", "uri-$index", priority = index)
                    },
            )

        fun serving(id: String, vararg candidates: StreamCandidate): MusicSource =
            fakeMusicSource(id) { _, _ -> candidates.toList().right() }

        fun TestScope.resolverFor(vararg sources: MusicSource): StreamResolver =
            StreamResolver(
                SourceRegistry(sources.toSet(), NoOpExternalExtensionLoader, backgroundScope),
            )

        fun preferring(preference: SongPreference): TimbreSettings =
            TimbreSettings(audioQuality = AudioQualitySettings(songPreference = preference))

        suspend fun playedUrl(
            scope: TestScope,
            preference: SongPreference,
            vararg sources: MusicSource,
        ): String =
            scope
                .resolverFor(*sources)
                .resolveAndPlay(
                    track = trackIn(*sources.map { it.manifest.id }.toTypedArray()),
                    settings = preferring(preference),
                    engine = FakePlatformAudioEngine(),
                )
                .shouldBeRight()
                .url

        test("each song preference picks its own copy") {
            runTest {
                val mp3 = serving("server.a", candidate("a", "MP3", bitrateKbps = 320))
                val flac = serving("server.b", candidate("b", "FLAC"))
                val local =
                    serving(LocalSourceId.value, candidate("local", "MP3", bitrateKbps = 128))

                playedUrl(this, SongPreference.LIST_ORDER, mp3, flac, local) shouldBe "a"
                playedUrl(this, SongPreference.BEST_QUALITY, mp3, flac, local) shouldBe "b"
                playedUrl(this, SongPreference.ON_PHONE, mp3, flac, local) shouldBe "local"
            }
        }

        test("best quality ranks lossless, depth, rate and bitrate even with missing fields") {
            runTest {
                val hiRes = candidate("flac24", "FLAC", bitDepth = 24)
                val labelledHiRes =
                    candidate("labelled", "FLAC", quality = SourceAudioQuality.HI_RES_LOSSLESS)
                val cd = candidate("flac16", "FLAC", sampleRateHz = 44_100, bitDepth = 16)
                val unlabelledFlac = candidate("flac", "FLAC")
                val mp3High = candidate("mp3-320", "MP3", bitrateKbps = 320)
                val mp3Low = candidate("mp3-128", "MP3", sampleRateHz = 48_000, bitrateKbps = 128)
                val mp3Unknown = candidate("mp3", "MP3")
                val loserToWinner =
                    listOf(
                        cd to hiRes,
                        unlabelledFlac to labelledHiRes,
                        mp3High to cd,
                        mp3High to unlabelledFlac,
                        mp3Low to mp3High,
                        mp3Unknown to mp3High,
                        mp3Low to candidate("mp3-high", "MP3", quality = SourceAudioQuality.HIGH),
                        cd to candidate("96k", "FLAC", sampleRateHz = 96_000),
                    )

                loserToWinner.forEach { pair ->
                    playedUrl(
                        this,
                        SongPreference.BEST_QUALITY,
                        serving("server.a", pair.first),
                        serving("server.b", pair.second),
                    ) shouldBe pair.second.url
                }
            }
        }

        test("best quality ties lossless copies of the same format by list order") {
            runTest {
                val first = serving("server.a", candidate("a", "FLAC"))
                val second = serving("server.b", candidate("b", "FLAC", bitrateKbps = 900))

                playedUrl(this, SongPreference.BEST_QUALITY, first, second) shouldBe "a"
            }
        }

        test("best quality ignores DRM and undecodable candidates when ranking") {
            runTest {
                val protected =
                    serving(
                        "server.a",
                        candidate("drm", "FLAC", bitDepth = 24, isDrmProtected = true),
                        candidate("a", "MP3", bitrateKbps = 128),
                    )
                val undecodable =
                    serving(
                        "server.b",
                        candidate("wma", "WMA", bitrateKbps = 900),
                        candidate("b", "MP3", bitrateKbps = 192),
                    )
                val plain = serving("server.c", candidate("c", "MP3", bitrateKbps = 320))

                playedUrl(this, SongPreference.BEST_QUALITY, protected, undecodable, plain) shouldBe
                    "c"
            }
        }

        test("best quality ranks a transcoding server by the stream it would send first") {
            runTest {
                val transcoding =
                    serving(
                        "server.a",
                        candidate("transcoded", "MP3", bitrateKbps = 128),
                        candidate("raw", "FLAC", bitDepth = 24),
                    )
                val direct = serving("server.b", candidate("b", "MP3", bitrateKbps = 320))

                playedUrl(this, SongPreference.BEST_QUALITY, transcoding, direct) shouldBe "b"
            }
        }

        test("best quality fails over in rank order with one resolve call per copy") {
            runTest {
                val calls = mutableListOf<String>()
                fun counted(id: String, stream: StreamCandidate): MusicSource =
                    fakeMusicSource(id) { _, _ ->
                        calls += id
                        listOf(stream).right()
                    }
                val engine = FakePlatformAudioEngine()
                val attempted = mutableListOf<String>()
                engine.loadResultProvider = { stream ->
                    attempted += stream.url
                    AppError.Playback.StreamUnavailable("broken ${stream.url}").left()
                }

                val error =
                    resolverFor(
                            counted("server.a", candidate("a", "MP3", bitrateKbps = 128)),
                            counted("server.b", candidate("b", "FLAC")),
                        )
                        .resolveAndPlay(
                            track = trackIn("server.a", "server.b"),
                            settings = preferring(SongPreference.BEST_QUALITY),
                            engine = engine,
                        )
                        .shouldBeLeft()

                attempted.shouldContainExactly("b", "a")
                calls.shouldContainExactly("server.a", "server.b")
                error.attemptedSourceIds.shouldContainExactly("server.b", "server.a")
                error.failures.map(AppError::message).shouldContainExactly("broken b", "broken a")
            }
        }

        test("best quality tries copies that fail to resolve last and reports them once") {
            runTest {
                val failing =
                    fakeMusicSource("server.a") { _, _ ->
                        ExtensionError.Network(message = "down").left()
                    }
                val engine = FakePlatformAudioEngine()
                engine.loadResultProvider = {
                    AppError.Playback.StreamUnavailable("broken").left()
                }

                val error =
                    resolverFor(failing, serving("server.b", candidate("b", "MP3")))
                        .resolveAndPlay(
                            track = trackIn("server.a", "server.missing", "server.b"),
                            settings = preferring(SongPreference.BEST_QUALITY),
                            engine = engine,
                        )
                        .shouldBeLeft()

                error.attemptedSourceIds.shouldContainExactly(
                    "server.b",
                    "server.a",
                    "server.missing",
                )
                error.failures
                    .map(AppError::message)
                    .shouldContainExactly(
                        "broken",
                        "down",
                        "Music source 'server.missing' is not registered",
                    )
            }
        }

        test("best quality resolves concurrently and does not wait for a slow copy") {
            runTest {
                fun delayed(id: String, delayMs: Long, stream: StreamCandidate): MusicSource =
                    fakeMusicSource(id) { _, _ ->
                        delay(delayMs)
                        listOf(stream).right()
                    }

                playedUrl(
                    this,
                    SongPreference.BEST_QUALITY,
                    delayed("server.a", 60_000, candidate("slow", "FLAC", bitDepth = 24)),
                    delayed("server.b", 2_000, candidate("b", "MP3", bitrateKbps = 128)),
                    delayed("server.c", 2_000, candidate("c", "MP3", bitrateKbps = 320)),
                ) shouldBe "c"
                testScheduler.currentTime shouldBe 3_000
            }
        }

        test("best quality still tries a slow copy after the others fail") {
            runTest {
                var slowCalls = 0
                val slow =
                    fakeMusicSource("server.a") { _, _ ->
                        slowCalls++
                        delay(5_000)
                        listOf(candidate("slow", "FLAC")).right()
                    }
                val engine = FakePlatformAudioEngine()
                engine.loadResultProvider = { stream ->
                    if (stream.url == "slow") {
                        Unit.right()
                    } else {
                        AppError.Playback.StreamUnavailable("broken").left()
                    }
                }

                resolverFor(slow, serving("server.b", candidate("b", "MP3")))
                    .resolveAndPlay(
                        track = trackIn("server.a", "server.b"),
                        settings = preferring(SongPreference.BEST_QUALITY),
                        engine = engine,
                    )
                    .shouldBeRight()
                    .url shouldBe "slow"
                slowCalls shouldBe 2
            }
        }

        test("best quality cancels every pending resolve when playback is cancelled") {
            runTest {
                var started = 0
                var cancelled = 0
                fun hanging(id: String): MusicSource =
                    fakeMusicSource(id) { _, _ ->
                        started++
                        try {
                            awaitCancellation()
                        } finally {
                            cancelled++
                        }
                    }
                val engine = FakePlatformAudioEngine()
                val resolver = resolverFor(hanging("server.a"), hanging("server.b"))

                val job = launch {
                    resolver.resolveAndPlay(
                        track = trackIn("server.a", "server.b"),
                        settings = preferring(SongPreference.BEST_QUALITY),
                        engine = engine,
                    )
                }
                testScheduler.runCurrent()
                job.cancel()
                testScheduler.runCurrent()

                started shouldBe 2
                cancelled shouldBe 2
                engine.loadedStreams.shouldBeEmpty()
            }
        }

        test("a single copy is resolved once with no timeout") {
            runTest {
                var calls = 0
                val slow =
                    fakeMusicSource("server.a") { _, _ ->
                        calls++
                        delay(60_000)
                        listOf(candidate("a", "MP3")).right()
                    }

                playedUrl(this, SongPreference.BEST_QUALITY, slow) shouldBe "a"
                calls shouldBe 1
                testScheduler.currentTime shouldBe 60_000
            }
        }
    })
