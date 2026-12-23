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

package dev.lscythe.app.timbre.core.designsystem.shape

import androidx.compose.ui.graphics.Color
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreBrandAccent
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class PlaylistArtworkUriCodecTest :
    FunSpec({
        test("round-trips shape, pattern, color, and pinned flag") {
            val spec =
                PlaylistArtworkSpec(
                    shape = PlaylistCoverShape.GHOSTISH,
                    pattern = PlaylistCoverPattern.EQ,
                    color = PlaylistCoverColor.CRIMSON,
                    isPinnedToHome = true,
                )

            val encoded = PlaylistArtworkUriCodec.encode(spec)

            PlaylistArtworkUriCodec.isEncodedArtworkUri(encoded) shouldBe true
            PlaylistArtworkUriCodec.decode(encoded) shouldBe spec
        }

        test("returns null for non-encoded or blank URIs") {
            PlaylistArtworkUriCodec.decode(null).shouldBeNull()
            PlaylistArtworkUriCodec.decode("https://example.com/cover.jpg").shouldBeNull()
            PlaylistArtworkUriCodec.isEncodedArtworkUri("file:///cover.png") shouldBe false
        }

        test("falls back to defaults for unknown query parameter tokens") {
            val decoded =
                PlaylistArtworkUriCodec.decode(
                    "timbre://playlist-art?shape=unknown&pattern=bogus&color=neon&pinned=0",
                )

            decoded shouldBe
                PlaylistArtworkSpec(
                    shape = PlaylistCoverShape.COOKIE_6,
                    pattern = PlaylistCoverPattern.RINGS,
                    color = PlaylistCoverColor.NAVY,
                    isPinnedToHome = false,
                )
        }

        test("swatches follow the brand accent and never paint red on PURPLE") {
            val red = Color(0xFFD62828)
            val violet = Color(0xFF8B3CE0)

            PlaylistCoverColor.entries.flatMap { swatch ->
                listOf(
                    swatch.containerColor(TimbreBrandAccent.PURPLE),
                    swatch.accentColor(TimbreBrandAccent.PURPLE),
                )
            } shouldNotContain red
            PlaylistCoverColor.CRIMSON.containerColor(TimbreBrandAccent.RED) shouldBe red
            PlaylistCoverColor.CRIMSON.containerColor(TimbreBrandAccent.PURPLE) shouldBe violet
            PlaylistCoverColor.NAVY.accentColor(TimbreBrandAccent.RED) shouldBe red
            PlaylistCoverColor.NAVY.accentColor(TimbreBrandAccent.PURPLE) shouldBe violet
        }

        test("defaultFor returns identical spec for normalized playlist names") {
            val first = PlaylistArtworkSpec.defaultFor("Wall of Fuzz")
            val second = PlaylistArtworkSpec.defaultFor("  wall of fuzz  ")

            first shouldBe second
            first.isPinnedToHome shouldBe false
        }
    })
