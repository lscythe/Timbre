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

import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.longs.shouldBeInRange
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class JvmLocalAudioScannerTest :
    FunSpec({
        lateinit var tempDir: File
        lateinit var musicDir: File
        lateinit var artworkCacheDir: File

        beforeTest {
            tempDir = Files.createTempDirectory("timbre-jvm-scanner-test").toFile()
            musicDir = File(tempDir, "music").apply { mkdirs() }
            artworkCacheDir = File(tempDir, "artwork-cache")
        }

        afterTest { tempDir.deleteRecursively() }

        test("scans synthetic 44.1 kHz 16-bit stereo WAV and resolves LOSSLESS stream") {
            runTest {
                val wavFile = File(musicDir, "Studio Session.wav")
                wavFile.writeBytes(
                    buildSyntheticPcmWav(
                        sampleRateHz = 44_100,
                        bitsPerSample = 16,
                        channels = 2,
                        durationSeconds = 1,
                    ),
                )

                val scanner =
                    JvmLocalAudioScanner(
                        artworkCacheDir = artworkCacheDir,
                        ioDispatcher = StandardTestDispatcher(testScheduler),
                        defaultMusicDir = null,
                    )

                val tracks =
                    scanner.scan(listOf(musicDir.absolutePath), emptyList()).shouldBeRight().tracks
                tracks.shouldHaveSize(1)

                val expectedUri = wavFile.canonicalFile.toURI().toString()
                val track = tracks.single()
                track.providerTrackId shouldBe wavFile.canonicalPath
                track.uri shouldBe expectedUri
                track.title shouldBe "Studio Session"
                track.artistName shouldBe "Unknown Artist"
                track.mimeType shouldBe "audio/wav"
                track.sampleRateHz shouldBe 44_100
                track.bitDepth shouldBe 16
                track.durationMs.shouldBeInRange(990L..1_010L)
                track.bitrateKbps shouldBe 1_411
                track.fileSizeBytes shouldBe wavFile.length()

                val stream = scanner.resolveStream(track.providerTrackId).shouldBeRight()
                stream.url shouldBe expectedUri
                stream.codec shouldBe "WAV"
                stream.mimeType shouldBe "audio/wav"
                stream.sampleRateHz shouldBe 44_100
                stream.bitDepth shouldBe 16
                stream.quality shouldBe SourceAudioQuality.LOSSLESS
            }
        }

        test("parses synthetic 96 kHz 24-bit FLAC STREAMINFO, VORBIS_COMMENT, and PICTURE") {
            runTest {
                val nestedDir = File(musicDir, "Album").apply { mkdirs() }
                val flacFile = File(nestedDir, "03-track.flac")
                val embeddedArtwork = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A)
                flacFile.writeBytes(
                    buildSyntheticFlac(
                        sampleRateHz = 96_000,
                        bitDepth = 24,
                        channels = 2,
                        totalSamples = 288_000L,
                        comments =
                            listOf(
                                "TITLE=Digital Love",
                                "ARTIST=Daft Punk",
                                "ALBUM=Discovery",
                                "TRACKNUMBER=3/14",
                                "DISCNUMBER=1/1",
                                "DATE=2001-03-12",
                                "GENRE=Electronic",
                                "ISRC=GBABC2600001",
                                "MUSICBRAINZ_TRACKID=189002e7-3285-4e2e-92a3-7f6c30d407a2",
                            ),
                        pictureBytes = embeddedArtwork,
                    ),
                )

                val scanner =
                    JvmLocalAudioScanner(
                        artworkCacheDir = artworkCacheDir,
                        ioDispatcher = StandardTestDispatcher(testScheduler),
                        defaultMusicDir = null,
                    )

                val tracks =
                    scanner.scan(listOf(musicDir.absolutePath), emptyList()).shouldBeRight().tracks
                tracks.shouldHaveSize(1)

                val track = tracks.single()
                track.providerTrackId shouldBe flacFile.canonicalPath
                track.title shouldBe "Digital Love"
                track.artistName shouldBe "Daft Punk"
                track.albumTitle shouldBe "Discovery"
                track.trackNumber shouldBe 3
                track.discNumber shouldBe 1
                track.releaseYear shouldBe 2001
                track.genres.shouldContainExactly("Electronic")
                track.sampleRateHz shouldBe 96_000
                track.bitDepth shouldBe 24
                track.durationMs shouldBe 3_000L
                track.mimeType shouldBe "audio/flac"
                track.isrc shouldBe "GBABC2600001"
                track.recordingMbid shouldBe "189002e7-3285-4e2e-92a3-7f6c30d407a2"

                val cachedArtworkUri = track.artworkUri.shouldNotBeNull()
                val cachedArtworkFile = File(URI(cachedArtworkUri))
                cachedArtworkFile.exists() shouldBe true
                cachedArtworkFile.readBytes() shouldBe embeddedArtwork

                val stream = scanner.resolveStream(track.providerTrackId).shouldBeRight()
                stream.codec shouldBe "FLAC"
                stream.mimeType shouldBe "audio/flac"
                stream.sampleRateHz shouldBe 96_000
                stream.bitDepth shouldBe 24
                stream.quality shouldBe SourceAudioQuality.HI_RES_LOSSLESS
            }
        }

        test("parses ID3v2.3 MP3 tags and gracefully falls back for untagged or corrupt files") {
            runTest {
                val mp3File = File(musicDir, "tagged.mp3")
                mp3File.writeBytes(
                    buildSyntheticId3v23Mp3(
                        frames =
                            listOf(
                                "TIT2" to "Time",
                                "TPE1" to "Pink Floyd",
                                "TALB" to "The Dark Side of the Moon",
                                "TRCK" to "4/10",
                                "TPOS" to "1",
                                "TYER" to "1973",
                                "TCON" to "(17)Progressive Rock",
                                "TSRC" to "GBEMI7300012",
                            ),
                        rawFrames =
                            listOf(
                                "UFID" to
                                    "http://musicbrainz.org".toByteArray(Charsets.ISO_8859_1) +
                                        byteArrayOf(0) +
                                        "5e5a4d5f-1a2b-4c3d-8e9f-0a1b2c3d4e5f"
                                            .toByteArray(Charsets.ISO_8859_1),
                                "UFID" to
                                    "http://other.example".toByteArray(Charsets.ISO_8859_1) +
                                        byteArrayOf(0) +
                                        "ignored".toByteArray(Charsets.ISO_8859_1),
                            ),
                    ),
                )
                val corruptFlac = File(musicDir, "Broken Header.flac")
                corruptFlac.writeBytes(byteArrayOf(0x66, 0x4C, 0x61, 0x43, 0x00, 0x01))
                val oggFile = File(musicDir, "Ambient Rain.ogg")
                oggFile.writeBytes(byteArrayOf(0x4F, 0x67, 0x67, 0x53))
                File(musicDir, "notes.txt").writeText("ignored")

                val scanner =
                    JvmLocalAudioScanner(
                        artworkCacheDir = artworkCacheDir,
                        ioDispatcher = StandardTestDispatcher(testScheduler),
                        defaultMusicDir = null,
                    )

                val tracks =
                    scanner.scan(listOf(musicDir.absolutePath), emptyList()).shouldBeRight().tracks
                tracks.shouldHaveSize(3)

                val mp3Track = tracks.first { track ->
                    track.providerTrackId == mp3File.canonicalPath
                }
                mp3Track.title shouldBe "Time"
                mp3Track.artistName shouldBe "Pink Floyd"
                mp3Track.albumTitle shouldBe "The Dark Side of the Moon"
                mp3Track.trackNumber shouldBe 4
                mp3Track.discNumber shouldBe 1
                mp3Track.releaseYear shouldBe 1973
                mp3Track.genres.shouldContainExactly("Progressive Rock")
                mp3Track.isrc shouldBe "GBEMI7300012"
                mp3Track.recordingMbid shouldBe "5e5a4d5f-1a2b-4c3d-8e9f-0a1b2c3d4e5f"

                val corruptTrack = tracks.first { track ->
                    track.providerTrackId == corruptFlac.canonicalPath
                }
                corruptTrack.title shouldBe "Broken Header"
                corruptTrack.artistName shouldBe "Unknown Artist"
                corruptTrack.isrc shouldBe null
                corruptTrack.recordingMbid shouldBe null

                val oggTrack = tracks.first { track ->
                    track.providerTrackId == oggFile.canonicalPath
                }
                oggTrack.title shouldBe "Ambient Rain"
                oggTrack.artistName shouldBe "Unknown Artist"
                oggTrack.mimeType shouldBe "audio/ogg"
            }
        }

        test("returns empty list when no folders exist and NotFound on missing stream") {
            runTest {
                val scanner =
                    JvmLocalAudioScanner(
                        artworkCacheDir = artworkCacheDir,
                        ioDispatcher = StandardTestDispatcher(testScheduler),
                        defaultMusicDir = File(tempDir, "does-not-exist"),
                    )

                scanner.scan(emptyList(), emptyList()).shouldBeRight().tracks.shouldBeEmpty()
                scanner
                    .resolveStream(File(tempDir, "missing.flac").absolutePath)
                    .shouldBeLeft()
                    .shouldBeInstanceOf<ExtensionError.NotFound>()
            }
        }

        test("scans reachable folders and leaves a missing folder outside the scan's coverage") {
            runTest {
                val presentFile = File(musicDir, "present.wav")
                presentFile.writeBytes(
                    buildSyntheticPcmWav(
                        sampleRateHz = 44_100,
                        bitsPerSample = 16,
                        channels = 2,
                        durationSeconds = 1,
                    ),
                )
                val unpluggedDrive = File(tempDir, "unplugged-drive")
                val scanner =
                    JvmLocalAudioScanner(
                        artworkCacheDir = artworkCacheDir,
                        ioDispatcher = StandardTestDispatcher(testScheduler),
                        defaultMusicDir = null,
                    )

                val scan =
                    scanner
                        .scan(
                            listOf(musicDir.absolutePath, unpluggedDrive.absolutePath),
                            emptyList(),
                        )
                        .shouldBeRight()

                val presentUri = presentFile.canonicalFile.toURI().toString()
                scan.tracks.map { it.uri }.shouldContainExactly(presentUri)
                scan.coverage.covers(presentUri) shouldBe true
                scan.coverage.covers(
                    File(unpluggedDrive, "album/01.flac").canonicalFile.toURI().toString(),
                ) shouldBe false
            }
        }

        test("safely handles overflowing ID3v2.3 frame and extended header length fields") {
            runTest {
                val frameOverflowMp3 = File(musicDir, "id3-frame-overflow.mp3")
                frameOverflowMp3.writeBytes(
                    buildId3v23WithOverflowFrame(
                        validTitle = "Surviving Title",
                        malformedFrameSize = 0x7FFF_FFFE,
                    ),
                )
                val extHeaderOverflowMp3 = File(musicDir, "id3-ext-overflow.mp3")
                extHeaderOverflowMp3.writeBytes(
                    buildId3v23WithOverflowExtendedHeader(extendedHeaderSize = 0x7FFF_FFFF),
                )

                val scanner =
                    JvmLocalAudioScanner(
                        artworkCacheDir = artworkCacheDir,
                        ioDispatcher = StandardTestDispatcher(testScheduler),
                        defaultMusicDir = null,
                    )

                val tracks =
                    scanner.scan(listOf(musicDir.absolutePath), emptyList()).shouldBeRight().tracks
                tracks.shouldHaveSize(2)

                val frameOverflowTrack = tracks.first { track ->
                    track.providerTrackId == frameOverflowMp3.canonicalPath
                }
                frameOverflowTrack.title shouldBe "Surviving Title"
                frameOverflowTrack.artistName shouldBe "Unknown Artist"

                val extOverflowTrack = tracks.first { track ->
                    track.providerTrackId == extHeaderOverflowMp3.canonicalPath
                }
                extOverflowTrack.title shouldBe "id3-ext-overflow"
                extOverflowTrack.artistName shouldBe "Unknown Artist"
            }
        }

        test("safely handles overflowing FLAC VORBIS_COMMENT and PICTURE length fields") {
            runTest {
                val overflowFlac = File(musicDir, "flac-overflow.flac")
                overflowFlac.writeBytes(
                    buildFlacWithOverflowLengths(
                        vendorLength = 0x7FFF_FFFE,
                        pictureDescriptionLength = 0x7FFF_FFFF,
                    ),
                )

                val scanner =
                    JvmLocalAudioScanner(
                        artworkCacheDir = artworkCacheDir,
                        ioDispatcher = StandardTestDispatcher(testScheduler),
                        defaultMusicDir = null,
                    )

                val tracks =
                    scanner.scan(listOf(musicDir.absolutePath), emptyList()).shouldBeRight().tracks
                tracks.shouldHaveSize(1)

                val track = tracks.single()
                track.title shouldBe "flac-overflow"
                track.artistName shouldBe "Unknown Artist"
                track.sampleRateHz shouldBe 44_100
                track.bitDepth shouldBe 16
                track.durationMs shouldBe 2_000L
                track.artworkUri shouldBe null
            }
        }

        test("discovers and resolves m3u8 playlists referencing scanned audio files") {
            runTest {
                val trackFile = File(musicDir, "Road Song.wav")
                trackFile.writeBytes(
                    buildSyntheticPcmWav(
                        sampleRateHz = 44_100,
                        bitsPerSample = 16,
                        channels = 2,
                        durationSeconds = 1,
                    ),
                )
                val playlistFile = File(musicDir, "mix.m3u8")
                playlistFile.writeText(
                    """
                    #EXTM3U
                    #PLAYLIST:Weekend Mix
                    Road%20Song.wav
                    missing.mp3
                    """
                        .trimIndent(),
                )
                val scanner =
                    JvmLocalAudioScanner(
                        artworkCacheDir = artworkCacheDir,
                        ioDispatcher = StandardTestDispatcher(testScheduler),
                        defaultMusicDir = null,
                    )

                val scan = scanner.scan(listOf(musicDir.absolutePath), emptyList()).shouldBeRight()

                scan.playlists.shouldHaveSize(1)
                val playlist = scan.playlists.single()
                playlist.name shouldBe "Weekend Mix"
                playlist.trackProviderIds.shouldContainExactly(trackFile.canonicalPath)
            }
        }

        context("skipped folders") {
            fun writeWav(dir: File, name: String): File {
                dir.mkdirs()
                return File(dir, name).also { file ->
                    file.writeBytes(
                        buildSyntheticPcmWav(
                            sampleRateHz = 44_100,
                            bitsPerSample = 16,
                            channels = 2,
                            durationSeconds = 1,
                        ),
                    )
                }
            }

            test("skips a named folder below the root but not the root or the file name") {
                runTest {
                    val recordingsRoot = File(tempDir, "Recordings")
                    val kept = writeWav(File(recordingsRoot, "Album"), "keep.wav")
                    writeWav(File(recordingsRoot, "WhatsApp Audio"), "voice.wav")
                    writeWav(File(recordingsRoot, "Album/Recordings"), "nested.wav")
                    val named = writeWav(File(recordingsRoot, "Album"), "Recordings.wav")
                    val scanner =
                        JvmLocalAudioScanner(
                            artworkCacheDir = artworkCacheDir,
                            ioDispatcher = StandardTestDispatcher(testScheduler),
                            defaultMusicDir = null,
                        )

                    val tracks =
                        scanner
                            .scan(
                                listOf(recordingsRoot.absolutePath),
                                listOf("Recordings", "whatsapp audio"),
                            )
                            .shouldBeRight()
                            .tracks

                    tracks
                        .map { it.providerTrackId }
                        .shouldContainExactly(
                            listOf(kept.canonicalPath, named.canonicalPath).sorted(),
                        )
                }
            }

            test("skips an absolute path rule by whole segments only") {
                runTest {
                    writeWav(File(musicDir, "Pod"), "a.wav")
                    val similar = writeWav(File(musicDir, "Podcasts"), "b.wav")
                    val scanner =
                        JvmLocalAudioScanner(
                            artworkCacheDir = artworkCacheDir,
                            ioDispatcher = StandardTestDispatcher(testScheduler),
                            defaultMusicDir = null,
                        )

                    val tracks =
                        scanner
                            .scan(
                                listOf(musicDir.absolutePath),
                                listOf(File(musicDir, "Pod").absolutePath),
                            )
                            .shouldBeRight()
                            .tracks

                    tracks.map { it.providerTrackId }.shouldContainExactly(similar.canonicalPath)
                }
            }
        }
    })

private fun buildSyntheticPcmWav(
    sampleRateHz: Int,
    bitsPerSample: Int,
    channels: Int,
    durationSeconds: Int,
): ByteArray {
    val bytesPerSample = bitsPerSample / 8
    val blockAlign = channels * bytesPerSample
    val byteRate = sampleRateHz * blockAlign
    val dataSize = byteRate * durationSeconds
    val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)

    buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
    buffer.putInt(36 + dataSize)
    buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
    buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
    buffer.putInt(16)
    buffer.putShort(1)
    buffer.putShort(channels.toShort())
    buffer.putInt(sampleRateHz)
    buffer.putInt(byteRate)
    buffer.putShort(blockAlign.toShort())
    buffer.putShort(bitsPerSample.toShort())
    buffer.put("data".toByteArray(Charsets.US_ASCII))
    buffer.putInt(dataSize)
    return buffer.array()
}

private fun buildSyntheticFlac(
    sampleRateHz: Int,
    bitDepth: Int,
    channels: Int,
    totalSamples: Long,
    comments: List<String>,
    pictureBytes: ByteArray? = null,
): ByteArray {
    val output = ByteArrayOutputStream()
    output.write("fLaC".toByteArray(Charsets.US_ASCII))
    writeFlacBlock(
        output = output,
        isLast = false,
        blockType = 0,
        payload = buildFlacStreamInfoPayload(sampleRateHz, bitDepth, channels, totalSamples),
    )
    writeFlacBlock(
        output = output,
        isLast = pictureBytes == null,
        blockType = 4,
        payload = buildVorbisCommentPayload(comments),
    )
    if (pictureBytes != null) {
        writeFlacBlock(
            output = output,
            isLast = true,
            blockType = 6,
            payload = buildFlacPicturePayload(pictureBytes),
        )
    }
    return output.toByteArray()
}

private fun buildFlacStreamInfoPayload(
    sampleRateHz: Int,
    bitDepth: Int,
    channels: Int,
    totalSamples: Long,
): ByteArray {
    val streamInfo = ByteBuffer.allocate(34).order(ByteOrder.BIG_ENDIAN)
    streamInfo.putShort(4096)
    streamInfo.putShort(4096)
    streamInfo.put(byteArrayOf(0, 0, 0))
    streamInfo.put(byteArrayOf(0, 0, 0))
    val ratePart = sampleRateHz.toLong() and 0xF_FFFFL shl 44
    val channelsPart = (channels - 1).toLong() and 0x7L shl 41
    val depthPart = (bitDepth - 1).toLong() and 0x1FL shl 36
    val samplesPart = totalSamples and 0xF_FFFF_FFFFL
    streamInfo.putLong(ratePart or channelsPart or depthPart or samplesPart)
    streamInfo.put(ByteArray(16))
    return streamInfo.array()
}

private fun buildVorbisCommentPayload(comments: List<String>): ByteArray {
    val vorbisStream = ByteArrayOutputStream()
    val vendor = "TimbreTest".toByteArray(Charsets.UTF_8)
    vorbisStream.write(int32Le(vendor.size))
    vorbisStream.write(vendor)
    vorbisStream.write(int32Le(comments.size))
    comments.forEach { comment ->
        val bytes = comment.toByteArray(Charsets.UTF_8)
        vorbisStream.write(int32Le(bytes.size))
        vorbisStream.write(bytes)
    }
    return vorbisStream.toByteArray()
}

private fun buildFlacPicturePayload(pictureBytes: ByteArray): ByteArray {
    val mime = "image/png".toByteArray(Charsets.US_ASCII)
    val desc = "cover".toByteArray(Charsets.UTF_8)
    val picBuffer =
        ByteBuffer.allocate(4 + 4 + mime.size + 4 + desc.size + 16 + 4 + pictureBytes.size)
            .order(ByteOrder.BIG_ENDIAN)
    picBuffer.putInt(3)
    picBuffer.putInt(mime.size)
    picBuffer.put(mime)
    picBuffer.putInt(desc.size)
    picBuffer.put(desc)
    picBuffer.putInt(1)
    picBuffer.putInt(1)
    picBuffer.putInt(24)
    picBuffer.putInt(0)
    picBuffer.putInt(pictureBytes.size)
    picBuffer.put(pictureBytes)
    return picBuffer.array()
}

private fun writeFlacBlock(
    output: ByteArrayOutputStream,
    isLast: Boolean,
    blockType: Int,
    payload: ByteArray,
) {
    val firstByte = (if (isLast) 0x80 else 0x00) or (blockType and 0x7F)
    val size = payload.size
    output.write(firstByte)
    output.write(size ushr 16 and 0xFF)
    output.write(size ushr 8 and 0xFF)
    output.write(size and 0xFF)
    output.write(payload)
}

private fun buildSyntheticId3v23Mp3(
    frames: List<Pair<String, String>>,
    rawFrames: List<Pair<String, ByteArray>> = emptyList(),
): ByteArray {
    val body = ByteArrayOutputStream()
    rawFrames.forEach { [id, payload] ->
        body.write(id.toByteArray(Charsets.ISO_8859_1))
        body.write(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(payload.size).array())
        body.write(byteArrayOf(0, 0))
        body.write(payload)
    }
    frames.forEach { [id, value] ->
        val textBytes = value.toByteArray(Charsets.UTF_8)
        val payloadSize = 1 + textBytes.size
        body.write(id.toByteArray(Charsets.ISO_8859_1))
        body.write(ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(payloadSize).array())
        body.write(byteArrayOf(0, 0))
        body.write(3)
        body.write(textBytes)
    }
    val bodyBytes = body.toByteArray()
    val size = bodyBytes.size
    val output = ByteArrayOutputStream()
    output.write("ID3".toByteArray(Charsets.US_ASCII))
    output.write(3)
    output.write(0)
    output.write(0)
    output.write(size ushr 21 and 0x7F)
    output.write(size ushr 14 and 0x7F)
    output.write(size ushr 7 and 0x7F)
    output.write(size and 0x7F)
    output.write(bodyBytes)
    return output.toByteArray()
}

private fun int32Le(value: Int): ByteArray =
    ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array()

private fun int32Be(value: Int): ByteArray =
    ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(value).array()

private fun buildId3v23WithOverflowFrame(
    validTitle: String,
    malformedFrameSize: Int,
): ByteArray {
    val body = ByteArrayOutputStream()
    val titleBytes = validTitle.toByteArray(Charsets.UTF_8)
    body.write("TIT2".toByteArray(Charsets.ISO_8859_1))
    body.write(int32Be(1 + titleBytes.size))
    body.write(byteArrayOf(0, 0))
    body.write(3)
    body.write(titleBytes)

    body.write("TPE1".toByteArray(Charsets.ISO_8859_1))
    body.write(int32Be(malformedFrameSize))
    body.write(byteArrayOf(0, 0))
    body.write(byteArrayOf(3, 0x41, 0x42))

    return wrapId3v23Tag(flags = 0, bodyBytes = body.toByteArray())
}

private fun buildId3v23WithOverflowExtendedHeader(extendedHeaderSize: Int): ByteArray {
    val body = ByteArrayOutputStream()
    body.write(int32Be(extendedHeaderSize))
    body.write("TIT2".toByteArray(Charsets.ISO_8859_1))
    body.write(int32Be(5))
    body.write(byteArrayOf(0, 0))
    body.write(3)
    body.write("Skip".toByteArray(Charsets.UTF_8))
    return wrapId3v23Tag(flags = 0x40, bodyBytes = body.toByteArray())
}

private fun wrapId3v23Tag(flags: Int, bodyBytes: ByteArray): ByteArray {
    val size = bodyBytes.size
    val output = ByteArrayOutputStream()
    output.write("ID3".toByteArray(Charsets.US_ASCII))
    output.write(3)
    output.write(0)
    output.write(flags)
    output.write(size ushr 21 and 0x7F)
    output.write(size ushr 14 and 0x7F)
    output.write(size ushr 7 and 0x7F)
    output.write(size and 0x7F)
    output.write(bodyBytes)
    return output.toByteArray()
}

private fun buildFlacWithOverflowLengths(
    vendorLength: Int,
    pictureDescriptionLength: Int,
): ByteArray {
    val output = ByteArrayOutputStream()
    output.write("fLaC".toByteArray(Charsets.US_ASCII))
    writeFlacBlock(
        output = output,
        isLast = false,
        blockType = 0,
        payload =
            buildFlacStreamInfoPayload(
                sampleRateHz = 44_100,
                bitDepth = 16,
                channels = 2,
                totalSamples = 88_200L,
            ),
    )
    val malformedVorbis =
        ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(vendorLength).putInt(1).array()
    writeFlacBlock(output = output, isLast = false, blockType = 4, payload = malformedVorbis)

    val malformedPicture =
        ByteBuffer.allocate(32)
            .order(ByteOrder.BIG_ENDIAN)
            .putInt(3)
            .putInt(0)
            .putInt(pictureDescriptionLength)
            .putInt(1)
            .putInt(1)
            .putInt(24)
            .putInt(0)
            .putInt(0)
            .array()
    writeFlacBlock(output = output, isLast = true, blockType = 6, payload = malformedPicture)
    return output.toByteArray()
}
