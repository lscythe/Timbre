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
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import java.io.RandomAccessFile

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

        test("finds no ids in empty, cut off or unknown files") {
            listOf("", "ID3", "fLaC", "OggS and more bytes").forEach { content ->
                val tags = tagsOf(content.toByteArray())

                tags.recordingMbid.shouldBeNull()
                tags.isrc.shouldBeNull()
            }
        }
    })
