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

package dev.lscythe.app.timbre.core.ui.i18n

import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverColor
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverPattern
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverShape
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreBrandAccent
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_artwork_style_cover
import dev.lscythe.app.timbre.core.i18n.common_artwork_style_dots
import dev.lscythe.app.timbre.core.i18n.common_playlist_color_crimson
import dev.lscythe.app.timbre.core.i18n.common_playlist_color_navy
import dev.lscythe.app.timbre.core.i18n.common_playlist_color_violet
import dev.lscythe.app.timbre.core.i18n.common_playlist_pattern_rings
import dev.lscythe.app.timbre.core.i18n.common_playlist_shape_cookie_6
import dev.lscythe.app.timbre.core.i18n.common_quality_lossless
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.model.AudioQuality
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

class UiModelLabelsTest :
    FunSpec({
        test("maps every AudioQuality entry to a distinct StringResource") {
            val mapped = AudioQuality.entries.map { it.labelRes() }
            mapped.distinct() shouldHaveSize AudioQuality.entries.size
            AudioQuality.LOSSLESS.labelRes() shouldBe I18nRes.string.common_quality_lossless
        }

        test("maps every ArtworkDisplayStyle entry to its StringResource") {
            ArtworkDisplayStyle.COVER.labelRes() shouldBe I18nRes.string.common_artwork_style_cover
            ArtworkDisplayStyle.DOTS.labelRes() shouldBe I18nRes.string.common_artwork_style_dots
        }

        test("maps every playlist cover shape, pattern, and color to distinct StringResources") {
            PlaylistCoverShape.entries.map { it.labelRes() }.distinct() shouldHaveSize
                PlaylistCoverShape.entries.size
            PlaylistCoverPattern.entries.map { it.labelRes() }.distinct() shouldHaveSize
                PlaylistCoverPattern.entries.size
            TimbreBrandAccent.entries.forEach { brand ->
                PlaylistCoverColor.entries.map { it.labelRes(brand) }.distinct() shouldHaveSize
                    PlaylistCoverColor.entries.size
            }

            PlaylistCoverShape.COOKIE_6.labelRes() shouldBe
                I18nRes.string.common_playlist_shape_cookie_6
            PlaylistCoverPattern.RINGS.labelRes() shouldBe
                I18nRes.string.common_playlist_pattern_rings
            PlaylistCoverColor.NAVY.labelRes(TimbreBrandAccent.RED) shouldBe
                I18nRes.string.common_playlist_color_navy
        }

        test("names the CRIMSON swatch after the colour the brand paints it") {
            PlaylistCoverColor.CRIMSON.labelRes(TimbreBrandAccent.RED) shouldBe
                I18nRes.string.common_playlist_color_crimson
            PlaylistCoverColor.CRIMSON.labelRes(TimbreBrandAccent.PURPLE) shouldBe
                I18nRes.string.common_playlist_color_violet
        }
    })
