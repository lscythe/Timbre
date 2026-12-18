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

package dev.lscythe.app.timbre.source.opensubsonic

import dev.lscythe.app.timbre.core.network.createTimbreHttpClient
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.ScanCoverage
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import java.util.Collections
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class OpenSubsonicMusicSourceTest :
    FunSpec({
        context("manifest") {
            test("exposes built-in OpenSubsonic manifest for account") {
                val handler: MockRequestHandler = {
                    respond(content = "", status = HttpStatusCode.OK)
                }
                withMockClient(handler) { httpClient ->
                    val config = sourceTestConfig(accountId = "navidrome-1", displayName = "Home")
                    val source =
                        OpenSubsonicMusicSource(
                            config,
                            OpenSubsonicApiClient(httpClient, config),
                        )

                    source.manifest.id shouldBe "builtin.opensubsonic.navidrome-1"
                    source.manifest.name shouldBe "Home"
                    source.manifest.apiVersion shouldBe ExtensionManifest.CURRENT_API_VERSION
                    source.manifest.isBuiltIn shouldBe true
                    source.manifest.capabilities.shouldContainExactlyInAnyOrder(
                        ExtensionCapability.BROWSE_LIBRARY,
                        ExtensionCapability.SEARCH,
                        ExtensionCapability.STREAM_AUDIO,
                    )
                }
            }
        }

        context("scanCatalog") {
            test("keeps paging when the server caps pages below the requested size") {
                runTest {
                    val requestedOffsets = mutableListOf<Int>()
                    val allAlbumIds = listOf("alb-1", "alb-2", "alb-3", "alb-4", "alb-5")
                    val serverPageCap = 2

                    val handler: MockRequestHandler = { request ->
                        when (request.url.encodedPath) {
                            OpenSubsonicEndpoints.GET_ALBUM_LIST_2_PATH -> {
                                val offset = request.url.parameters["offset"]?.toInt() ?: 0
                                requestedOffsets += offset
                                val albumsJson =
                                    allAlbumIds.drop(offset).take(serverPageCap).joinToString(
                                        ",",
                                    ) { id ->
                                        """{"id":"$id","name":"Album $id"}"""
                                    }
                                okJson(albumList2Envelope(albumsJson))
                            }
                            OpenSubsonicEndpoints.GET_ALBUM_PATH -> {
                                okJson(albumDetailEnvelope(request.url.parameters["id"].orEmpty()))
                            }
                            else -> {
                                respond(content = "", status = HttpStatusCode.NotFound)
                            }
                        }
                    }

                    withMockClient(handler) { httpClient ->
                        val config = sourceTestConfig(accountId = "acct-1")
                        val source =
                            OpenSubsonicMusicSource(
                                config,
                                OpenSubsonicApiClient(httpClient, config),
                            )

                        source.scanCatalog().shouldBeRight()

                        requestedOffsets.shouldContainExactly(0, 2, 4, 5)
                    }
                }
            }

            test("does not treat an empty album list as a complete catalog") {
                runTest {
                    val handler: MockRequestHandler = { request ->
                        if (
                            request.url.encodedPath == OpenSubsonicEndpoints.GET_ALBUM_LIST_2_PATH
                        ) {
                            okJson(albumList2Envelope(""))
                        } else {
                            respond(content = "", status = HttpStatusCode.NotFound)
                        }
                    }

                    withMockClient(handler) { httpClient ->
                        val config = sourceTestConfig(accountId = "acct-1")
                        val source =
                            OpenSubsonicMusicSource(
                                config,
                                OpenSubsonicApiClient(httpClient, config),
                            )

                        val scan = source.scanCatalog().shouldBeRight()

                        scan.tracks.shouldBeEmpty()
                        scan.coverage shouldBe ScanCoverage.Only(emptySet())
                    }
                }
            }

            test("paginates getAlbumList2 across 2 pages, fetches albums, maps and deduplicates") {
                runTest {
                    val requestedOffsets = mutableListOf<Int>()
                    val fetchedAlbumIds = Collections.synchronizedList(mutableListOf<String>())
                    val firstPageAlbumsJson =
                        (1..500).joinToString(",") { index ->
                            """{"id":"alb-$index","name":"Album $index"}"""
                        }

                    val handler: MockRequestHandler = { request ->
                        when (request.url.encodedPath) {
                            OpenSubsonicEndpoints.GET_ALBUM_LIST_2_PATH -> {
                                val offset = request.url.parameters["offset"]?.toInt() ?: 0
                                request.url.parameters["size"]?.toInt() shouldBe 500
                                requestedOffsets += offset
                                val albumsJson =
                                    if (offset == 0) {
                                        firstPageAlbumsJson
                                    } else {
                                        """{"id":"alb-501","name":"Album 501"}"""
                                    }
                                okJson(albumList2Envelope(albumsJson))
                            }
                            OpenSubsonicEndpoints.GET_ALBUM_PATH -> {
                                val albumId = request.url.parameters["id"].orEmpty()
                                fetchedAlbumIds += albumId
                                okJson(albumDetailEnvelope(albumId))
                            }
                            else -> {
                                respond(content = "", status = HttpStatusCode.NotFound)
                            }
                        }
                    }

                    withMockClient(handler) { httpClient ->
                        val config = sourceTestConfig(accountId = "acct-1")
                        val source =
                            OpenSubsonicMusicSource(
                                config,
                                OpenSubsonicApiClient(httpClient, config),
                            )

                        val scan = source.scanCatalog().shouldBeRight()
                        requestedOffsets.shouldContainExactly(0, 500, 501)
                        fetchedAlbumIds shouldHaveSize 501
                        scan.coverage shouldBe ScanCoverage.Complete
                        scan.tracks
                            .map(SourceTrack::providerTrackId)
                            .shouldContainExactly("song-1", "song-dup", "song-501")

                        val firstTrack = scan.tracks[0]
                        firstTrack.title shouldBe "Horizon"
                        firstTrack.artistName shouldBe "Solaris feat. Luna"
                        firstTrack.albumTitle shouldBe "First Light"
                        firstTrack.albumArtistName shouldBe "Solaris"
                        firstTrack.trackNumber shouldBe 1
                        firstTrack.discNumber shouldBe 1
                        firstTrack.durationMs shouldBe 215_000L
                        firstTrack.releaseYear shouldBe 2024
                        firstTrack.uri shouldBe "opensubsonic://acct-1/song/song-1"
                        firstTrack.artworkUri shouldBe
                            OpenSubsonicArtworkUri.encode("acct-1", "al-1/cover")
                        firstTrack.genres.shouldContainExactly("Electronic", "Ambient")
                        firstTrack.mimeType shouldBe "audio/flac"
                        firstTrack.sampleRateHz shouldBe 96_000
                        firstTrack.bitDepth shouldBe 24
                        firstTrack.bitrateKbps shouldBe 2_800
                        firstTrack.fileSizeBytes shouldBe 54_321_000L
                        firstTrack.recordingMbid shouldBe "189002e7-3285-4e2e-92a3-7f6c30d407a2"
                        firstTrack.isrc shouldBe "GBABC2600001"

                        val untaggedTrack = scan.tracks[1]
                        untaggedTrack.recordingMbid shouldBe null
                        untaggedTrack.isrc shouldBe null

                        val fallbackTrack = scan.tracks[2]
                        fallbackTrack.albumTitle shouldBe "Album alb-501"
                        fallbackTrack.uri shouldBe "opensubsonic://acct-1/song/song-501"
                        fallbackTrack.artworkUri shouldBe
                            OpenSubsonicArtworkUri.encode("acct-1", "alb-cover-alb-501")
                        fallbackTrack.releaseYear shouldBe 2022
                        fallbackTrack.genres.shouldContainExactly("Synthwave")
                    }
                }
            }

            test("fails fast on getAlbum error and cancels queued album fetches") {
                runTest {
                    val requestedAlbums = Collections.synchronizedList(mutableListOf<String>())
                    val albumsJson =
                        (1..20).joinToString(",") { index ->
                            """{"id":"alb-$index","name":"Album $index"}"""
                        }
                    val neverCompletes = CompletableDeferred<Unit>()
                    val handler: MockRequestHandler = { request ->
                        when (request.url.encodedPath) {
                            OpenSubsonicEndpoints.GET_ALBUM_LIST_2_PATH -> {
                                okJson(albumList2Envelope(albumsJson))
                            }
                            OpenSubsonicEndpoints.GET_ALBUM_PATH -> {
                                val albumId = request.url.parameters["id"].orEmpty()
                                requestedAlbums += albumId
                                if (albumId == "alb-1") {
                                    respond(
                                        content = "denied",
                                        status = HttpStatusCode.Unauthorized,
                                    )
                                } else {
                                    neverCompletes.await()
                                    okJson(albumDetailEnvelope(albumId))
                                }
                            }
                            else -> {
                                respond(content = "", status = HttpStatusCode.NotFound)
                            }
                        }
                    }

                    withMockClient(handler) { httpClient ->
                        val config = sourceTestConfig()
                        val source =
                            OpenSubsonicMusicSource(
                                config = config,
                                apiClient = OpenSubsonicApiClient(httpClient, config),
                                maxAlbumConcurrency = 2,
                            )

                        source
                            .scanCatalog()
                            .shouldBeLeft()
                            .shouldBeInstanceOf<ExtensionError.Unauthorized>()
                        requestedAlbums.size shouldBeLessThan 20
                    }
                }
            }

            test("propagates external CancellationException out of scanCatalog") {
                runTest {
                    val albumStarted = CompletableDeferred<Unit>()
                    val neverCompletes = CompletableDeferred<Unit>()
                    val handler: MockRequestHandler = { request ->
                        when (request.url.encodedPath) {
                            OpenSubsonicEndpoints.GET_ALBUM_LIST_2_PATH -> {
                                okJson(albumList2Envelope("""{"id":"alb-1","name":"Album 1"}"""))
                            }
                            OpenSubsonicEndpoints.GET_ALBUM_PATH -> {
                                albumStarted.complete(Unit)
                                neverCompletes.await()
                                okJson(albumDetailEnvelope("alb-1"))
                            }
                            else -> {
                                respond(content = "", status = HttpStatusCode.NotFound)
                            }
                        }
                    }

                    withMockClient(handler) { httpClient ->
                        val config = sourceTestConfig()
                        val source =
                            OpenSubsonicMusicSource(
                                config,
                                OpenSubsonicApiClient(httpClient, config),
                            )
                        var caught: Throwable? = null
                        val job = launch {
                            caught = shouldThrow<CancellationException> { source.scanCatalog() }
                        }
                        albumStarted.await()
                        job.cancel(CancellationException("external cancel"))
                        job.join()
                        caught.shouldBeInstanceOf<CancellationException>()
                    }
                }
            }
        }

        context("search") {
            test("calls search3.view and maps results while skipping blank or zero-limit queries") {
                runTest {
                    var lastQuery: String? = null
                    var lastSongCount: String? = null
                    val handler: MockRequestHandler = { request ->
                        request.url.encodedPath shouldBe OpenSubsonicEndpoints.SEARCH_3_PATH
                        lastQuery = request.url.parameters["query"]
                        lastSongCount = request.url.parameters["songCount"]
                        okJson(search3Envelope())
                    }

                    withMockClient(handler) { httpClient ->
                        val config = sourceTestConfig(accountId = "acct-1")
                        val source =
                            OpenSubsonicMusicSource(
                                config,
                                OpenSubsonicApiClient(httpClient, config),
                            )

                        source.search("   ", limit = 10).shouldBeRight().shouldBeEmpty()
                        source.search("midnight", limit = 0).shouldBeRight().shouldBeEmpty()
                        lastQuery shouldBe null

                        val results = source.search("  midnight drive ", limit = 15).shouldBeRight()
                        lastQuery shouldBe "midnight drive"
                        lastSongCount shouldBe "15"
                        results shouldHaveSize 1
                        results.first().providerTrackId shouldBe "s-42"
                        results.first().uri shouldBe "opensubsonic://acct-1/song/s-42"
                        results.first().artworkUri shouldBe
                            OpenSubsonicArtworkUri.encode("acct-1", "mf-42")
                    }
                }
            }
        }

        context("resolveStreams") {
            test("returns single raw stream for LOSSLESS and AUTO preserving FLAC metadata") {
                runTest {
                    val handler: MockRequestHandler = { okJson(hiResFlacSongEnvelope()) }

                    withMockClient(handler) { httpClient ->
                        val source = fixedSaltMusicSource(httpClient)

                        listOf(SourceAudioQuality.LOSSLESS, SourceAudioQuality.AUTO).forEach {
                            quality ->
                            val candidates =
                                source.resolveStreams("flac-1", quality).shouldBeRight()
                            candidates shouldHaveSize 1
                            val raw = candidates.single()
                            val url = Url(raw.url)
                            url.parameters["id"] shouldBe "flac-1"
                            url.parameters["format"] shouldBe "raw"
                            url.parameters["maxBitRate"] shouldBe null
                            url.parameters["estimateContentLength"] shouldBe null
                            raw.codec shouldBe "FLAC"
                            raw.mimeType shouldBe "audio/flac"
                            raw.sampleRateHz shouldBe 96_000
                            raw.bitDepth shouldBe 24
                            raw.bitrateKbps shouldBe 3_100
                            raw.channelCount shouldBe 2
                            raw.containerFormat shouldBe "FLAC"
                            raw.fileSizeBytes shouldBe 88_000_000L
                            raw.quality shouldBe SourceAudioQuality.HI_RES_LOSSLESS
                        }
                    }
                }
            }

            test("returns transcoded+raw fallback for HIGH and MEDIUM on FLAC") {
                runTest {
                    val handler: MockRequestHandler = { okJson(cdFlacSongEnvelope()) }

                    withMockClient(handler) { httpClient ->
                        val source = fixedSaltMusicSource(httpClient)

                        val high =
                            source.resolveStreams("flac-2", SourceAudioQuality.HIGH).shouldBeRight()
                        high shouldHaveSize 2
                        val highUrl = Url(high[0].url)
                        highUrl.parameters["maxBitRate"] shouldBe "320"
                        highUrl.parameters["format"] shouldBe "mp3"
                        highUrl.parameters["estimateContentLength"] shouldBe "true"
                        high[0].codec shouldBe "MP3"
                        high[0].mimeType shouldBe "audio/mpeg"
                        high[0].bitrateKbps shouldBe 320
                        high[0].bitDepth shouldBe null
                        high[0].quality shouldBe SourceAudioQuality.HIGH
                        Url(high[1].url).parameters["format"] shouldBe "raw"
                        high[1].codec shouldBe "FLAC"
                        high[1].quality shouldBe SourceAudioQuality.LOSSLESS

                        val medium =
                            source
                                .resolveStreams("flac-2", SourceAudioQuality.MEDIUM)
                                .shouldBeRight()
                        medium shouldHaveSize 2
                        val mediumUrl = Url(medium[0].url)
                        mediumUrl.parameters["maxBitRate"] shouldBe "192"
                        mediumUrl.parameters["format"] shouldBe "mp3"
                        mediumUrl.parameters["estimateContentLength"] shouldBe "true"
                        medium[0].bitrateKbps shouldBe 192
                        medium[0].quality shouldBe SourceAudioQuality.MEDIUM
                        Url(medium[1].url).parameters["format"] shouldBe "raw"
                    }
                }
            }

            test("skips re-encode for 128kbps MP3 at LOW but transcodes 320kbps MP3 at LOW") {
                runTest {
                    val handler: MockRequestHandler = { request ->
                        if (request.url.parameters["id"] == "mp3-128") {
                            okJson(mp3SongEnvelope(id = "mp3-128", bitRate = 128))
                        } else {
                            okJson(mp3SongEnvelope(id = "mp3-320", bitRate = 320))
                        }
                    }

                    withMockClient(handler) { httpClient ->
                        val source = fixedSaltMusicSource(httpClient)

                        val low128 =
                            source.resolveStreams("mp3-128", SourceAudioQuality.LOW).shouldBeRight()
                        low128 shouldHaveSize 1
                        val raw128Url = Url(low128.single().url)
                        raw128Url.parameters["format"] shouldBe "raw"
                        raw128Url.parameters["maxBitRate"] shouldBe null
                        raw128Url.parameters["estimateContentLength"] shouldBe null
                        low128.single().bitrateKbps shouldBe 128

                        val low320 =
                            source.resolveStreams("mp3-320", SourceAudioQuality.LOW).shouldBeRight()
                        low320 shouldHaveSize 2
                        val transcodedUrl = Url(low320[0].url)
                        transcodedUrl.parameters["maxBitRate"] shouldBe "128"
                        transcodedUrl.parameters["format"] shouldBe "mp3"
                        transcodedUrl.parameters["estimateContentLength"] shouldBe "true"
                        low320[0].bitrateKbps shouldBe 128
                        low320[0].quality shouldBe SourceAudioQuality.LOW
                        Url(low320[1].url).parameters["format"] shouldBe "raw"
                        low320[1].bitrateKbps shouldBe 320
                    }
                }
            }

            test("strips MIME parameters when inferring codec and mimeType") {
                OpenSubsonicStreamPlanner.inferCodec(
                    suffix = null,
                    contentType = "audio/flac; codecs=flac",
                ) shouldBe "FLAC"
                OpenSubsonicStreamPlanner.inferMimeType(
                    contentType = "audio/flac; codecs=flac",
                    codec = "FLAC",
                ) shouldBe "audio/flac"
            }
        }
    })

private inline fun <T> withMockClient(
    noinline handler: MockRequestHandler,
    block: (HttpClient) -> T,
): T = createTimbreHttpClient(MockEngine) { addHandler(handler) }.use(block)

private fun sourceTestConfig(
    accountId: String = "acct-1",
    displayName: String = "Home Navidrome",
): OpenSubsonicServerConfig =
    OpenSubsonicServerConfig(
        accountId = accountId,
        displayName = displayName,
        baseUrl = "https://music.example.com",
        username = "alice",
        passwordProvider = { "sesame" },
    )

private fun fixedSaltMusicSource(httpClient: HttpClient): OpenSubsonicMusicSource {
    val config = sourceTestConfig()
    val apiClient =
        OpenSubsonicApiClient(
            httpClient = httpClient,
            config = config,
            saltGenerator = { "c19b2d" },
        )
    return OpenSubsonicMusicSource(config = config, apiClient = apiClient)
}

private fun MockRequestHandleScope.okJson(body: String) =
    respond(
        content = body,
        status = HttpStatusCode.OK,
        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
    )

private fun albumList2Envelope(albumsJson: String): String =
    """
    {
      "subsonic-response": {
        "status": "ok",
        "version": "1.16.1",
        "albumList2": {"album": [$albumsJson]}
      }
    }
    """
        .trimIndent()

private fun albumDetailEnvelope(albumId: String): String {
    val songsJson =
        when (albumId) {
            "alb-1" -> album1SongsJson()
            "alb-501" -> album501SongsJson()
            else -> "[]"
        }
    return """
        {
          "subsonic-response": {
            "status": "ok",
            "version": "1.16.1",
            "album": {
              "id": "$albumId",
              "name": "Album $albumId",
              "artist": "Album Artist",
              "coverArt": "alb-cover-$albumId",
              "year": 2022,
              "genre": "Synthwave",
              "song": $songsJson
            }
          }
        }
        """
        .trimIndent()
}

private fun album1SongsJson(): String =
    """
    [
      {
        "id": "song-1",
        "title": "Horizon",
        "album": "First Light",
        "artist": "Solaris",
        "displayArtist": "Solaris feat. Luna",
        "albumArtist": "Solaris",
        "track": 1,
        "discNumber": 1,
        "duration": 215,
        "year": 2024,
        "genre": "Electronic",
        "genres": [
          {"name": "Electronic"},
          {"name": "Ambient"},
          {"name": "electronic"}
        ],
        "coverArt": "al-1/cover",
        "contentType": "audio/flac",
        "suffix": "flac",
        "samplingRate": 96000,
        "bitDepth": 24,
        "bitRate": 2800,
        "size": 54321000,
        "musicBrainzId": "189002e7-3285-4e2e-92a3-7f6c30d407a2",
        "isrc": ["", "GBABC2600001", "GBABC2600002"]
      },
      {
        "id": "song-dup",
        "title": "Shared Track",
        "artist": "Solaris",
        "duration": 180
      }
    ]
    """
        .trimIndent()

private fun album501SongsJson(): String =
    """
    [
      {
        "id": "song-dup",
        "title": "Shared Track Duplicate",
        "artist": "Solaris",
        "duration": 180
      },
      {
        "id": "song-501",
        "title": "Finale",
        "artist": "Aurora",
        "duration": 300,
        "year": 0,
        "contentType": "audio/mpeg",
        "suffix": "mp3",
        "bitRate": 320
      }
    ]
    """
        .trimIndent()

private fun search3Envelope(): String =
    """
    {
      "subsonic-response": {
        "status": "ok",
        "version": "1.16.1",
        "searchResult3": {
          "song": [
            {
              "id": "s-42",
              "title": "Midnight Drive",
              "artist": "Synth Club",
              "album": "Neon Nights",
              "duration": 200,
              "coverArt": "mf-42",
              "genre": "Retrowave",
              "contentType": "audio/flac",
              "suffix": "flac"
            }
          ]
        }
      }
    }
    """
        .trimIndent()

private fun hiResFlacSongEnvelope(): String =
    """
    {
      "subsonic-response": {
        "status": "ok",
        "version": "1.16.1",
        "song": {
          "id": "flac-1",
          "title": "Studio Master",
          "artist": "Ensemble",
          "duration": 240,
          "contentType": "audio/flac",
          "suffix": "flac",
          "samplingRate": 96000,
          "bitDepth": 24,
          "bitRate": 3100,
          "channelCount": 2,
          "size": 88000000
        }
      }
    }
    """
        .trimIndent()

private fun cdFlacSongEnvelope(): String =
    """
    {
      "subsonic-response": {
        "status": "ok",
        "version": "1.16.1",
        "song": {
          "id": "flac-2",
          "title": "Lossless Track",
          "artist": "Ensemble",
          "duration": 240,
          "contentType": "audio/flac",
          "suffix": "flac",
          "samplingRate": 44100,
          "bitDepth": 16,
          "bitRate": 1000
        }
      }
    }
    """
        .trimIndent()

private fun mp3SongEnvelope(id: String, bitRate: Int): String =
    """
    {
      "subsonic-response": {
        "status": "ok",
        "version": "1.16.1",
        "song": {
          "id": "$id",
          "title": "Track $id",
          "artist": "DJ",
          "duration": 180,
          "contentType": "audio/mpeg",
          "suffix": "mp3",
          "samplingRate": 44100,
          "bitRate": $bitRate
        }
      }
    }
    """
        .trimIndent()
