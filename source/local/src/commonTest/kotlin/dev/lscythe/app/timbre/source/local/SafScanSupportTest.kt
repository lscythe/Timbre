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

import dev.lscythe.app.timbre.extension.api.ScanCoverage
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

private const val TREE = "content://com.android.externalstorage.documents/tree/primary%3AMusic"
private const val DOCUMENT_PREFIX = "$TREE/document/"

private fun document(
    name: String = "song.flac",
    mimeType: String = "audio/flac",
    sizeBytes: Long? = 1_000L,
    uri: String = "$DOCUMENT_PREFIX$name",
) = SafAudioDocument(uri, name, mimeType, sizeBytes)

private fun sampleTags(
    title: String? = "Title",
    artist: String? = "Artist",
    album: String? = "Album",
    albumArtist: String? = "Album Artist",
    trackNumber: String? = "3/12",
    discNumber: String? = "2/2",
    year: String? = "2020",
    durationMs: String? = "180000",
    genre: String? = "Rock",
    bitrateBps: String? = "320000",
) =
    SafTagMetadata(
        title,
        artist,
        album,
        albumArtist,
        trackNumber,
        discNumber,
        year,
        durationMs,
        genre,
        bitrateBps,
    )

class SafScanSupportTest :
    FunSpec({
        context("provider ids") {
            test(
                "encodes a document uri behind the doc prefix so it cannot collide with media ids",
            ) {
                SafProviderId.encode("content://a/b") shouldBe "doc:content://a/b"
                SafProviderId.encode("content://a/b").toLongOrNull().shouldBeNull()
            }

            test("decodes what it encoded") {
                SafProviderId.decode(SafProviderId.encode("content://a/b")) shouldBe "content://a/b"
            }

            test("rejects numeric media ids and empty payloads") {
                SafProviderId.decode("42").shouldBeNull()
                SafProviderId.decode("doc:").shouldBeNull()
            }
        }

        context("audio detection") {
            test("accepts audio mime types") {
                isAudioDocument("audio/mpeg", "a.bin") shouldBe true
            }

            test("accepts generic mime types with a known audio extension") {
                isAudioDocument("application/octet-stream", "a.FLAC") shouldBe true
                isAudioDocument(null, "a.opus") shouldBe true
            }

            test("rejects other documents") {
                isAudioDocument("image/jpeg", "cover.jpg") shouldBe false
                isAudioDocument("application/octet-stream", "notes.txt") shouldBe false
            }
        }

        context("deduplication") {
            test("drops documents MediaStore already lists by name and size") {
                val kept = document("keep.flac", sizeBytes = 5L)
                val sameNameOtherSize = document("dup.flac", sizeBytes = 6L)
                val duplicate = document("dup.flac", sizeBytes = 7L)
                val known = setOf(FileFingerprint("dup.flac", 7L))

                listOf(kept, sameNameOtherSize, duplicate)
                    .withoutKnownFiles(known) shouldContainExactly listOf(kept, sameNameOtherSize)
            }

            test("keeps documents without a size because they cannot be matched") {
                val unknownSize = document("dup.flac", sizeBytes = null)

                listOf(unknownSize)
                    .withoutKnownFiles(setOf(FileFingerprint("dup.flac", 7L))) shouldContainExactly
                    listOf(unknownSize)
            }

            test("lists a document once when two granted trees overlap") {
                val first = document("a.flac")

                listOf(first, first.copy()).withoutKnownFiles(emptySet()) shouldContainExactly
                    listOf(first)
            }
        }

        context("track mapping") {
            test("maps tags into a source track with a doc provider id") {
                val doc = document()

                val track = doc.toSourceTrack(sampleTags()).shouldNotBeNull()

                track.providerTrackId shouldBe SafProviderId.encode(doc.documentUri)
                track.uri shouldBe doc.documentUri
                track.title shouldBe "Title"
                track.artistName shouldBe "Artist"
                track.albumTitle shouldBe "Album"
                track.albumArtistName shouldBe "Album Artist"
                track.trackNumber shouldBe 3
                track.discNumber shouldBe 2
                track.releaseYear shouldBe 2020
                track.durationMs shouldBe 180_000L
                track.genres shouldContainExactly listOf("Rock")
                track.mimeType shouldBe "audio/flac"
                track.bitrateKbps shouldBe 320
                track.fileSizeBytes shouldBe 1_000L
            }

            test("falls back to the file name and unknown artist") {
                val track =
                    document("My Song.mp3", "audio/mpeg")
                        .toSourceTrack(
                            sampleTags(
                                title = " ",
                                artist = "<unknown>",
                                album = null,
                                albumArtist = null,
                            ),
                        )
                        .shouldNotBeNull()

                track.title shouldBe "My Song"
                track.artistName shouldBe "Unknown Artist"
                track.albumTitle.shouldBeNull()
                track.albumArtistName.shouldBeNull()
            }

            test("parses a year from a full date and ignores zero track numbers") {
                val track =
                    document()
                        .toSourceTrack(sampleTags(year = "2019-05-02", trackNumber = "0"))
                        .shouldNotBeNull()

                track.releaseYear shouldBe 2019
                track.trackNumber.shouldBeNull()
            }

            test("skips documents without a readable duration") {
                document().toSourceTrack(sampleTags(durationMs = null)).shouldBeNull()
                document().toSourceTrack(sampleTags(durationMs = "0")).shouldBeNull()
                document().toSourceTrack(null).shouldBeNull()
            }
        }

        context("folder planning") {
            val revoked = "content://com.android.externalstorage.documents/tree/1234-5678%3AAlbums"

            test("splits tree folders into readable and skipped ones and ignores plain paths") {
                val plan =
                    planSafFolders(listOf(TREE, revoked, "/storage/emulated/0/Music"), setOf(TREE))

                plan.readable shouldContainExactly listOf(TREE)
                plan.skipped shouldContainExactly listOf(revoked)
            }

            test("reports the document prefix of a tree") {
                treeDocumentPrefix(TREE) shouldBe DOCUMENT_PREFIX
            }

            test("is unauthorized only without media access and without readable folders") {
                isScanUnauthorized(hasMediaAccess = false, readableFolderCount = 0) shouldBe true
                isScanUnauthorized(hasMediaAccess = false, readableFolderCount = 1) shouldBe false
                isScanUnauthorized(hasMediaAccess = true, readableFolderCount = 0) shouldBe false
            }
        }

        context("tree walk outcomes") {
            val reachableTree = "content://a/tree/one"
            val emptyTree = "content://a/tree/two"
            val unmountedTree = "content://a/tree/three"

            test("keeps documents of reachable trees and flags unreachable ones") {
                val song = document("a.flac")

                val outcome =
                    combineTreeWalks(
                        mapOf(
                            reachableTree to SafTreeWalk.Reachable(listOf(song)),
                            unmountedTree to SafTreeWalk.Unreachable,
                        ),
                    )

                outcome.documents shouldContainExactly listOf(song)
                outcome.unreachableTrees shouldContainExactly listOf(unmountedTree)
            }

            test("treats an empty but accessible tree as readable") {
                val outcome =
                    combineTreeWalks(mapOf(emptyTree to SafTreeWalk.Reachable(emptyList())))

                outcome.documents shouldContainExactly emptyList()
                outcome.unreachableTrees shouldContainExactly emptyList()
            }
        }

        context("coverage") {
            val mediaVolume = "content://media/external_primary/"
            val mediaTrack = "${mediaVolume}audio/media/7"
            val unmountedMediaTrack = "content://media/1234-5678/audio/media/9"
            val readableDocument = "${DOCUMENT_PREFIX}primary%3AMusic%2Fa.flac"
            val removedDocument =
                "content://com.android.externalstorage.documents/tree/1234-5678%3AAlbums" +
                    "/document/1234-5678%3AAlbums%2Fb.flac"
            val unreadablePrefix = treeDocumentPrefix("content://other/tree/gone")
            val unreadableDocument = "${unreadablePrefix}gone%3Ac.flac"

            test("covers documents of removed and readable folders when media is scanned") {
                val coverage =
                    safCoverage(ScanCoverage.Only(setOf(mediaVolume)), setOf(unreadablePrefix))

                coverage.covers(mediaTrack) shouldBe true
                coverage.covers(readableDocument) shouldBe true
                coverage.covers(removedDocument) shouldBe true
            }

            test("keeps documents of configured but unreadable folders") {
                val coverage =
                    safCoverage(ScanCoverage.Only(setOf(mediaVolume)), setOf(unreadablePrefix))

                coverage.covers(unreadableDocument) shouldBe false
            }

            test("keeps tracks on volumes that were not scanned") {
                safCoverage(ScanCoverage.Only(setOf(mediaVolume)), emptySet())
                    .covers(unmountedMediaTrack) shouldBe false
            }

            test("without media access covers documents but never media tracks") {
                val coverage = safCoverage(null, setOf(unreadablePrefix))

                coverage.covers(mediaTrack) shouldBe false
                coverage.covers(readableDocument) shouldBe true
                coverage.covers(removedDocument) shouldBe true
                coverage.covers(unreadableDocument) shouldBe false
            }

            test("keeps complete coverage when no folder is unreadable") {
                safCoverage(ScanCoverage.Complete, emptySet()) shouldBe ScanCoverage.Complete
            }

            test("excludes unreadable folders from complete coverage") {
                val coverage = safCoverage(ScanCoverage.Complete, setOf(unreadablePrefix))

                coverage.covers(removedDocument) shouldBe true
                coverage.covers(unreadableDocument) shouldBe false
            }
        }
    })
