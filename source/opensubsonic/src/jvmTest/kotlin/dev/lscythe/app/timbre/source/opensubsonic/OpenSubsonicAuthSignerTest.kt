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

import dev.lscythe.app.timbre.extension.api.ExtensionError
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class OpenSubsonicAuthSignerTest :
    FunSpec({
        context("OpenSubsonicUrlNormalizer") {
            test("normalizes trailing slashes and /rest suffix") {
                OpenSubsonicUrlNormalizer.normalize("https://music.example.com/")
                    .shouldBeRight() shouldBe "https://music.example.com"

                OpenSubsonicUrlNormalizer.normalize("http://192.168.1.5:4533/rest/")
                    .shouldBeRight() shouldBe "http://192.168.1.5:4533"

                OpenSubsonicUrlNormalizer.normalize("https://host/sub/rest")
                    .shouldBeRight() shouldBe "https://host/sub"

                OpenSubsonicUrlNormalizer.normalize("  https://host/sub/rest///  ")
                    .shouldBeRight() shouldBe "https://host/sub"

                OpenSubsonicUrlNormalizer.normalize("https://host/myrest/").shouldBeRight() shouldBe
                    "https://host/myrest"
            }

            test("rejects unsupported schemes, missing hosts, and blank URLs") {
                OpenSubsonicUrlNormalizer.normalize("ftp://host")
                    .shouldBeLeft()
                    .shouldBeInstanceOf<ExtensionError.ConfigurationRequired>()

                OpenSubsonicUrlNormalizer.normalize("")
                    .shouldBeLeft()
                    .shouldBeInstanceOf<ExtensionError.ConfigurationRequired>()

                OpenSubsonicUrlNormalizer.normalize("music.example.com")
                    .shouldBeLeft()
                    .shouldBeInstanceOf<ExtensionError.ConfigurationRequired>()

                OpenSubsonicUrlNormalizer.normalize("https://")
                    .shouldBeLeft()
                    .shouldBeInstanceOf<ExtensionError.ConfigurationRequired>()
            }
        }

        context("OpenSubsonicAuthSigner") {
            test("builds salted MD5 token authentication parameters") {
                val params =
                    OpenSubsonicAuthSigner.sign(
                        username = "alice",
                        password = "sesame",
                        isLegacyAuthEnabled = false,
                        saltGenerator = { "c19b2d" },
                    )

                params shouldBe
                    mapOf(
                        "u" to "alice",
                        "s" to "c19b2d",
                        "t" to "26719a1196d2a940705a59634eb18eab",
                        "v" to "1.16.1",
                        "c" to "Timbre",
                        "f" to "json",
                    )
            }

            test("builds legacy hex-encoded password authentication parameters") {
                val params =
                    OpenSubsonicAuthSigner.sign(
                        username = "alice",
                        password = "sesame",
                        isLegacyAuthEnabled = true,
                    )

                params shouldBe
                    mapOf(
                        "u" to "alice",
                        "p" to "enc:736573616d65",
                        "v" to "1.16.1",
                        "c" to "Timbre",
                        "f" to "json",
                    )
            }
        }

        context("OpenSubsonicArtworkUri") {
            test("exposes timbre-subsonic scheme constant and round-trips special characters") {
                OpenSubsonicArtworkUri.SCHEME shouldBe "timbre-subsonic"

                val encoded = OpenSubsonicArtworkUri.encode("acct-1", "al-123/45")
                encoded shouldBe "timbre-subsonic://acct-1/cover/al-123%2F45"
                OpenSubsonicArtworkUri.parse(encoded) shouldBe
                    ParsedCoverArtUri(accountId = "acct-1", coverArtId = "al-123/45")

                val complexId = "mf-100?size=200#frag+plus space"
                val complexEncoded = OpenSubsonicArtworkUri.encode("acct/2", complexId)
                complexEncoded shouldBe
                    "timbre-subsonic://acct%2F2/cover/mf-100%3Fsize%3D200%23frag%2Bplus%20space"
                OpenSubsonicArtworkUri.parse(complexEncoded) shouldBe
                    ParsedCoverArtUri(accountId = "acct/2", coverArtId = complexId)
            }

            test("returns null for non-matching or malformed artwork URIs") {
                OpenSubsonicArtworkUri.parse("https://example.com/art.jpg") shouldBe null
                OpenSubsonicArtworkUri.parse("timbre-subsonic://acct-only") shouldBe null
                OpenSubsonicArtworkUri.parse("timbre-subsonic://acct/al-123") shouldBe null
                OpenSubsonicArtworkUri.parse("timbre-subsonic://acct/other/al-123") shouldBe null
                OpenSubsonicArtworkUri.parse("timbre-subsonic:///cover/al-123") shouldBe null
                OpenSubsonicArtworkUri.parse("timbre-subsonic://acct/cover/") shouldBe null
                OpenSubsonicArtworkUri.parse("timbre-subsonic://acct/cover/a/b") shouldBe null
                OpenSubsonicArtworkUri.parse("timbre-subsonic://acct/cover/%ZZ") shouldBe null
            }
        }

        context("OpenSubsonicSourceIds") {
            test("formats canonical built-in source ID for account") {
                OpenSubsonicSourceIds.forAccount("navidrome-home") shouldBe
                    "builtin.opensubsonic.navidrome-home"
            }
        }
    })
