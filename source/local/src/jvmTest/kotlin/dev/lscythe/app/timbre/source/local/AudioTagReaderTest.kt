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

import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempfile
import io.kotest.matchers.longs.shouldBeLessThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import java.io.ByteArrayOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer

private const val RECORDING_MBID = "189002e7-3285-4e2e-92a3-7f6c30d407a2"
private const val ISRC = "GBABC2600001"

class AudioTagReaderTest :
    FunSpec({
        fun tagsOf(content: ByteArray): MutableAudioTags {
            val file = tempfile().apply { writeBytes(content) }
            return RandomAccessFile(file, "r").use { opened -> readAudioTags(opened.channel) }
        }

        test("reads the recording ids of an MP3 file") {
            val tags =
                tagsOf(
                    buildSyntheticId3v23Mp3(
                        frames = listOf("TSRC" to ISRC),
                        rawFrames = listOf("UFID" to musicBrainzUfid(RECORDING_MBID)),
                    ),
                )

            tags.recordingMbid shouldBe RECORDING_MBID
            tags.isrc shouldBe ISRC
        }

        test("reads the recording ids stored after an MP3 cover larger than 4 MB") {
            val tags =
                tagsOf(
                    buildSyntheticId3v23Mp3(
                        frames = listOf("TSRC" to ISRC),
                        rawFrames =
                            listOf(
                                "APIC" to ByteArray(5 * 1_024 * 1_024),
                                "UFID" to musicBrainzUfid(RECORDING_MBID),
                            ),
                    ),
                )

            tags.recordingMbid shouldBe RECORDING_MBID
            tags.isrc shouldBe ISRC
        }

        test("reads the recording ids of a FLAC file") {
            val tags =
                tagsOf(
                    buildSyntheticFlac(
                        sampleRateHz = 44_100,
                        bitDepth = 16,
                        channels = 2,
                        totalSamples = 44_100L,
                        comments = listOf("ISRC=$ISRC", "MUSICBRAINZ_TRACKID=$RECORDING_MBID"),
                        pictureBytes = byteArrayOf(1, 2, 3),
                    ),
                )

            tags.recordingMbid shouldBe RECORDING_MBID
            tags.isrc shouldBe ISRC
        }

        test("reads the recording ids of Ogg Vorbis and Opus files") {
            listOf(buildSyntheticVorbis(IdComments), buildSyntheticOpus(IdComments)).forEach { file
                ->
                val tags = tagsOf(file)

                tags.recordingMbid shouldBe RECORDING_MBID
                tags.isrc shouldBe ISRC
            }
        }

        test("reads the recording ids stored after an Opus cover that spans many Ogg pages") {
            val cover = "METADATA_BLOCK_PICTURE=" + "A".repeat(1_024 * 1_024)

            val tags = tagsOf(buildSyntheticOpus(listOf(cover) + IdComments))

            tags.recordingMbid shouldBe RECORDING_MBID
            tags.isrc shouldBe ISRC
        }

        test("reads the recording ids of an Ogg file that also holds another stream") {
            val otherStream =
                oggPage(serial = 9, flags = 2, listOf(8), "fishead\u0000".toByteArray())

            val tags = tagsOf(otherStream + buildSyntheticVorbis(IdComments))

            tags.recordingMbid shouldBe RECORDING_MBID
            tags.isrc shouldBe ISRC
        }

        test("reads the recording ids of an M4A file before or after the audio") {
            val audio = mp4Atom("mdat", ByteArray(100))
            val largeAudio =
                int32(1) + "mdat".toByteArray() + int32(0) + int32(116) + ByteArray(100)

            listOf(
                    Mp4FileType + mp4Tags(IdAtoms) + audio,
                    Mp4FileType + audio + mp4Tags(IdAtoms),
                    Mp4FileType + largeAudio + mp4Tags(IdAtoms),
                )
                .forEach { file ->
                    val tags = tagsOf(file)

                    tags.recordingMbid shouldBe RECORDING_MBID
                    tags.isrc shouldBe ISRC
                }
        }

        test("ignores other M4A fields that share a recording id name or value") {
            val others =
                mp4FreeForm("MusicBrainz Release Track Id", RECORDING_MBID) +
                    mp4FreeForm("ISRC", ISRC, mean = "org.example")

            val tags = tagsOf(Mp4FileType + mp4Tags(others))

            tags.recordingMbid.shouldBeNull()
            tags.isrc.shouldBeNull()
        }

        fun lyricsOf(content: ByteArray): String? {
            val file = tempfile().apply { writeBytes(content) }
            return RandomAccessFile(file, "r").use { opened -> readEmbeddedLyrics(opened.channel) }
        }

        test("reads MP3 lyrics in every text encoding") {
            listOf(
                    Triple(0, Charsets.ISO_8859_1, byteArrayOf(0)),
                    Triple(1, Charsets.UTF_16, byteArrayOf(0, 0)),
                    Triple(2, Charsets.UTF_16BE, byteArrayOf(0, 0)),
                    Triple(3, Charsets.UTF_8, byteArrayOf(0)),
                )
                .forEach { (encoding, charset, terminator) ->
                    val frame =
                        byteArrayOf(encoding.toByte()) +
                            "eng".toByteArray() +
                            "Āa".toByteArray(charset) +
                            terminator +
                            "[00:01.00]Paper boats".toByteArray(charset)

                    val file = buildSyntheticId3v23Mp3(emptyList(), listOf("USLT" to frame))

                    lyricsOf(file) shouldBe "[00:01.00]Paper boats"
                }
        }

        test("prefers synced Vorbis lyrics in FLAC and Ogg files") {
            val comments = listOf("UNSYNCEDLYRICS=unsynced", "lyrics=plain", "SYNCEDLYRICS=synced")
            val flac =
                buildSyntheticFlac(
                    sampleRateHz = 44_100,
                    bitDepth = 16,
                    channels = 2,
                    totalSamples = 44_100L,
                    comments = comments,
                    pictureBytes = byteArrayOf(1, 2, 3),
                )

            listOf(flac, buildSyntheticVorbis(comments), buildSyntheticOpus(comments)).forEach {
                lyricsOf(it) shouldBe "synced"
            }
            lyricsOf(buildSyntheticOpus(comments.dropLast(1))) shouldBe "plain"
        }

        test("reads M4A lyrics longer than other text fields") {
            val lyrics = "Paper boats\n".repeat(500).trim()
            val atom =
                mp4Atom(
                    "\u00a9lyr",
                    mp4Atom("data", int32(1) + int32(0) + lyrics.toByteArray()),
                )

            lyricsOf(Mp4FileType + mp4Tags(IdAtoms + atom)) shouldBe lyrics
        }

        test("finds no lyrics in files without them or with more than 1 MiB") {
            val huge = "LYRICS=" + "a".repeat(1_024 * 1_024 + 1)

            lyricsOf(Mp4FileType + mp4Tags(IdAtoms)).shouldBeNull()
            lyricsOf(buildSyntheticOpus(IdComments)).shouldBeNull()
            lyricsOf(buildSyntheticOpus(listOf(huge))).shouldBeNull()
            lyricsOf("ID3".toByteArray()).shouldBeNull()
        }

        test("finds no ids in empty, cut off or unknown files") {
            listOf("", "ID3", "fLaC", "OggS and more bytes", "\u0000\u0000\u0000\u0008ftyp")
                .forEach { content ->
                    val tags = tagsOf(content.toByteArray())

                    tags.recordingMbid.shouldBeNull()
                    tags.isrc.shouldBeNull()
                }
        }

        test("finds no ids in Ogg, Opus and M4A files cut off before the tags end") {
            listOf(
                    buildSyntheticVorbis(IdComments),
                    buildSyntheticOpus(IdComments),
                    Mp4FileType + mp4Tags(IdAtoms),
                )
                .forEach { file ->
                    file.indices.forEach { length ->
                        val tags = tagsOf(file.copyOf(length))

                        tags.recordingMbid.shouldBeNull()
                        tags.isrc.shouldBeNull()
                    }
                }
        }

        test("survives any damaged byte in Ogg, Opus and M4A files") {
            listOf(
                    buildSyntheticVorbis(IdComments),
                    buildSyntheticOpus(IdComments),
                    Mp4FileType + mp4Tags(IdAtoms),
                )
                .forEach { file ->
                    file.indices.forEach { index ->
                        listOf(0, 1, 0x7F, 0xFF).forEach { damage ->
                            tagsOf(file.copyOf().also { it[index] = damage.toByte() })
                        }
                    }
                }
        }

        test("gives up on an Ogg comment header that never ends") {
            val identification = oggPage(serial = 7, flags = 2, listOf(8), "OpusHead".toByteArray())
            val endless = oggPage(serial = 7, flags = 1, List(255) { 255 }, ByteArray(255 * 255))
            val file = tempfile()
            file.outputStream().use { output ->
                output.write(identification)
                repeat(1_000) { output.write(endless) }
            }

            RandomAccessFile(file, "r").use { opened ->
                readAudioTags(opened.channel).recordingMbid.shouldBeNull()
                opened.channel.position() shouldBeLessThan 20L * 1_024 * 1_024
            }
        }
    })

private val IdComments = listOf("ISRC=$ISRC", "musicbrainz_trackid=$RECORDING_MBID")

private val Mp4FileType = mp4Atom("ftyp", "M4A ".toByteArray() + int32(0))

private val IdAtoms =
    mp4Atom("covr", ByteArray(100)) +
        mp4FreeForm("MusicBrainz Track Id", RECORDING_MBID) +
        mp4FreeForm("ISRC", ISRC)

private fun buildSyntheticVorbis(comments: List<String>): ByteArray =
    oggFile(
        identification = "\u0001vorbis".toByteArray() + ByteArray(23),
        comments = "\u0003vorbis".toByteArray() + buildVorbisCommentPayload(comments) + 1,
    )

private fun buildSyntheticOpus(comments: List<String>): ByteArray =
    oggFile(
        identification = "OpusHead".toByteArray() + ByteArray(11),
        comments = "OpusTags".toByteArray() + buildVorbisCommentPayload(comments),
    )

private fun oggFile(identification: ByteArray, comments: ByteArray): ByteArray {
    val output = ByteArrayOutputStream()
    output.write(oggPage(serial = 7, flags = 2, listOf(identification.size), identification))
    val lacings = List(comments.size / 255) { 255 } + comments.size % 255
    var offset = 0
    lacings.chunked(255).forEachIndexed { index, pageLacings ->
        val end = offset + pageLacings.sum()
        val flags = if (index == 0) 0 else 1
        output.write(oggPage(serial = 7, flags, pageLacings, comments.copyOfRange(offset, end)))
        offset = end
    }
    return output.toByteArray()
}

private fun oggPage(serial: Int, flags: Int, lacings: List<Int>, body: ByteArray): ByteArray =
    "OggS".toByteArray() +
        byteArrayOf(0, flags.toByte()) +
        ByteArray(8) +
        int32(serial) +
        ByteArray(8) +
        lacings.size.toByte() +
        lacings.map(Int::toByte).toByteArray() +
        body

private fun mp4Tags(items: ByteArray): ByteArray {
    val metadata =
        mp4Atom("meta", int32(0) + mp4Atom("hdlr", ByteArray(25)) + mp4Atom("ilst", items))
    return mp4Atom("moov", mp4Atom("mvhd", ByteArray(100)) + mp4Atom("udta", metadata))
}

private fun mp4FreeForm(name: String, value: String, mean: String = "com.apple.iTunes"): ByteArray =
    mp4Atom(
        "----",
        mp4Atom("mean", int32(0) + mean.toByteArray()) +
            mp4Atom("name", int32(0) + name.toByteArray()) +
            mp4Atom("data", int32(1) + int32(0) + value.toByteArray()),
    )

private fun mp4Atom(type: String, content: ByteArray): ByteArray =
    int32(content.size + 8) + type.toByteArray(Charsets.ISO_8859_1) + content

private fun int32(value: Int): ByteArray = ByteBuffer.allocate(4).putInt(value).array()
