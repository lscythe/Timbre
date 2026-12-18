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

package dev.lscythe.app.timbre.domain.library.identity

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

private fun fingerprint(
    title: String = "Harbour Lights",
    artist: String = "Marlowe Fen",
    album: String? = "Night Ferry",
    durationMs: Long = 215_000,
    recordingMbid: String? = null,
    isrc: String? = null,
) = TrackFingerprint(title, artist, album, durationMs, recordingMbid, isrc)

class TrackIdentityMatcherTest :
    FunSpec({
        context("hard keys") {
            test("equal recording MBIDs are the same track even when text differs") {
                val local = fingerprint(title = "Harbour Lights", recordingMbid = "mbid-1")
                val server =
                    fingerprint(
                        title = "Harbor Lights (Remaster)",
                        artist = "M. Fen",
                        album = null,
                        durationMs = 230_000,
                        recordingMbid = "mbid-1",
                    )

                TrackIdentityMatcher.match(local, server) shouldBe TrackMatch.Same
            }

            test("equal ISRCs are the same track regardless of case and dashes") {
                val local = fingerprint(isrc = "GB-ABC-26-00001")
                val server = fingerprint(title = "Other Title", isrc = "gbabc2600001")

                TrackIdentityMatcher.match(local, server) shouldBe TrackMatch.Same
            }

            test("different recording MBIDs are different tracks even with identical text") {
                val studio = fingerprint(recordingMbid = "mbid-studio")
                val live = fingerprint(recordingMbid = "mbid-live")

                TrackIdentityMatcher.match(studio, live) shouldBe TrackMatch.Different
            }

            test("different ISRCs alone do not block a text match") {
                val original = fingerprint(isrc = "GBABC2600001")
                val reissue = fingerprint(isrc = "GBABC2600002")

                TrackIdentityMatcher.match(original, reissue) shouldBe TrackMatch.Same
            }
        }

        context("text matching") {
            test("identical title, artist, album and duration are the same track") {
                TrackIdentityMatcher.match(fingerprint(), fingerprint()) shouldBe TrackMatch.Same
            }

            test("case, punctuation and surrounding whitespace are ignored") {
                val a = fingerprint(title = "  harbour lights! ", artist = "MARLOWE FEN")
                val b = fingerprint(title = "Harbour Lights", artist = "Marlowe  Fen")

                TrackIdentityMatcher.match(a, b) shouldBe TrackMatch.Same
            }

            test("diacritics are folded") {
                val a = fingerprint(title = "Café del Mar", artist = "Beyoncé")
                val b = fingerprint(title = "Cafe del Mar", artist = "Beyonce")

                TrackIdentityMatcher.match(a, b) shouldBe TrackMatch.Same
            }

            test("a leading The on the artist is ignored") {
                val a = fingerprint(artist = "The Lowfields")
                val b = fingerprint(artist = "Lowfields")

                TrackIdentityMatcher.match(a, b) shouldBe TrackMatch.Same
            }

            test("featured artists in the title or artist field do not change the match") {
                val a = fingerprint(title = "Harbour Lights (feat. Ivo Arden)")
                val b =
                    fingerprint(title = "Harbour Lights", artist = "Marlowe Fen feat. Ivo Arden")

                TrackIdentityMatcher.match(a, b) shouldBe TrackMatch.Same
            }

            test("remaster tags are ignored") {
                val original = fingerprint(title = "Harbour Lights")
                val remaster = fingerprint(title = "Harbour Lights - 2011 Remaster")
                val bracketed = fingerprint(title = "Harbour Lights (Remastered)")

                TrackIdentityMatcher.match(original, remaster) shouldBe TrackMatch.Same
                TrackIdentityMatcher.match(original, bracketed) shouldBe TrackMatch.Same
            }

            test("version markers keep tracks apart") {
                val studio = fingerprint(title = "Harbour Lights")

                listOf(
                        "Harbour Lights (Live)",
                        "Harbour Lights (Acoustic)",
                        "Harbour Lights (Instrumental)",
                        "Harbour Lights - Radio Edit",
                        "Harbour Lights (Night Ferry Remix)",
                        "Harbour Lights (Demo)",
                    )
                    .forEach { title ->
                        TrackIdentityMatcher.match(studio, fingerprint(title = title)) shouldBe
                            TrackMatch.Different
                    }
            }

            test("different titles or different primary artists are different tracks") {
                TrackIdentityMatcher.match(
                    fingerprint(),
                    fingerprint(title = "Night Ferry"),
                ) shouldBe TrackMatch.Different
                TrackIdentityMatcher.match(
                    fingerprint(),
                    fingerprint(artist = "Sola Weiss"),
                ) shouldBe TrackMatch.Different
            }

            test("empty titles never match") {
                TrackIdentityMatcher.match(
                    fingerprint(title = ""),
                    fingerprint(title = "  "),
                ) shouldBe TrackMatch.Different
            }
        }

        context("duration") {
            test("a difference within two seconds still matches") {
                val a = fingerprint(durationMs = 215_000)
                val b = fingerprint(durationMs = 216_900)

                TrackIdentityMatcher.match(a, b) shouldBe TrackMatch.Same
            }

            test("a difference between two and five seconds is only a possible duplicate") {
                val a = fingerprint(durationMs = 215_000)
                val b = fingerprint(durationMs = 218_500)

                val match = TrackIdentityMatcher.match(a, b)

                match
                    .shouldBeInstanceOf<TrackMatch.PossibleDuplicate>()
                    .confidence shouldBeGreaterThan 0.0
            }

            test("a difference over five seconds is a different track") {
                val a = fingerprint(durationMs = 215_000)
                val b = fingerprint(durationMs = 221_000)

                TrackIdentityMatcher.match(a, b) shouldBe TrackMatch.Different
            }

            test("a zero duration is treated as unknown and cannot auto-merge") {
                val known = fingerprint(durationMs = 215_000)
                val unknown = fingerprint(durationMs = 0)

                TrackIdentityMatcher.match(known, unknown)
                    .shouldBeInstanceOf<TrackMatch.PossibleDuplicate>()
            }
        }

        context("album") {
            test("a missing album on either side is only a possible duplicate") {
                val withAlbum = fingerprint(album = "Night Ferry")
                val withoutAlbum = fingerprint(album = null)

                TrackIdentityMatcher.match(withAlbum, withoutAlbum)
                    .shouldBeInstanceOf<TrackMatch.PossibleDuplicate>()
            }

            test("a different album is only a possible duplicate") {
                val album = fingerprint(album = "Night Ferry")
                val compilation = fingerprint(album = "Now That Is Music 42")

                TrackIdentityMatcher.match(album, compilation)
                    .shouldBeInstanceOf<TrackMatch.PossibleDuplicate>()
            }

            test("album titles are normalized like track titles") {
                val a = fingerprint(album = "Night Ferry (Deluxe Edition)")
                val b = fingerprint(album = "night ferry")

                TrackIdentityMatcher.match(a, b) shouldBe TrackMatch.Same
            }

            test("a matching album ranks above a missing album") {
                val matching =
                    TrackIdentityMatcher.match(fingerprint(), fingerprint(durationMs = 218_500))
                val missing =
                    TrackIdentityMatcher.match(
                        fingerprint(),
                        fingerprint(album = null, durationMs = 218_500),
                    )

                matching
                    .shouldBeInstanceOf<TrackMatch.PossibleDuplicate>()
                    .confidence shouldBeGreaterThan
                    missing.shouldBeInstanceOf<TrackMatch.PossibleDuplicate>().confidence
            }
        }

        context("match key") {
            test("tracks that normalize alike share a match key") {
                val a =
                    fingerprint(title = "Harbour Lights (Remastered)", artist = "THE Marlowe Fen")
                val b =
                    fingerprint(title = "harbour lights!", artist = "marlowe fen feat. Ivo Arden")

                TrackIdentityMatcher.matchKey(a) shouldBe TrackIdentityMatcher.matchKey(b)
            }

            test("version markers produce a different match key") {
                val studio = TrackIdentityMatcher.matchKey(fingerprint())
                val live =
                    TrackIdentityMatcher.matchKey(fingerprint(title = "Harbour Lights (Live)"))

                (studio == live) shouldBe false
            }

            test("a missing title or artist has no match key") {
                TrackIdentityMatcher.matchKey(fingerprint(title = " ")) shouldBe null
                TrackIdentityMatcher.matchKey(fingerprint(artist = "")) shouldBe null
            }

            test("tracks the matcher calls the same text always share a match key") {
                val a = fingerprint(album = null, durationMs = 216_000)
                val b = fingerprint(album = "Night Ferry", durationMs = 215_000)

                TrackIdentityMatcher.match(a, b).shouldBeInstanceOf<TrackMatch.PossibleDuplicate>()
                TrackIdentityMatcher.matchKey(a) shouldBe TrackIdentityMatcher.matchKey(b)
            }
        }

        context("hard key normalization") {
            test("ISRCs lose separators and gain upper case") {
                TrackIdentityMatcher.normalizedIsrc(" gb-abc-26-00001 ") shouldBe "GBABC2600001"
            }

            test("recording MBIDs are trimmed and lower cased") {
                TrackIdentityMatcher.normalizedRecordingMbid(" ABC-123 ") shouldBe "abc-123"
            }

            test("blank hard keys normalize to null") {
                TrackIdentityMatcher.normalizedIsrc(" - ") shouldBe null
                TrackIdentityMatcher.normalizedIsrc(null) shouldBe null
                TrackIdentityMatcher.normalizedRecordingMbid("  ") shouldBe null
                TrackIdentityMatcher.normalizedRecordingMbid(null) shouldBe null
            }
        }

        context("listing possible duplicates") {
            test("a different album with a loose duration gap is not listed") {
                val match =
                    TrackIdentityMatcher.match(
                        fingerprint(),
                        fingerprint(album = "Other Album", durationMs = 218_000),
                    )

                TrackIdentityMatcher.isPossibleDuplicate(match) shouldBe false
            }

            test("a missing album with a loose duration gap is listed") {
                val match =
                    TrackIdentityMatcher.match(
                        fingerprint(),
                        fingerprint(album = null, durationMs = 218_000),
                    )

                TrackIdentityMatcher.isPossibleDuplicate(match) shouldBe true
            }

            test("same and different tracks are not listed") {
                TrackIdentityMatcher.isPossibleDuplicate(TrackMatch.Same) shouldBe false
                TrackIdentityMatcher.isPossibleDuplicate(TrackMatch.Different) shouldBe false
            }
        }

        test("matching is symmetric") {
            val a = fingerprint(title = "Harbour Lights (feat. Ivo Arden)", durationMs = 217_000)
            val b = fingerprint(album = null, durationMs = 215_000)

            TrackIdentityMatcher.match(a, b) shouldBe TrackIdentityMatcher.match(b, a)
        }
    })
