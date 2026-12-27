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

package dev.lscythe.app.timbre.feature.radio

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import java.io.File
import java.util.zip.GZIPInputStream

private const val MASK_FILE =
    "../../core/resources/src/commonMain/composeResources/files/radio_land_mask.gzip"

class LandDotsTest :
    FunSpec({
        val land =
            File(MASK_FILE).inputStream().use { file ->
                GZIPInputStream(file).use { mask -> LandMask(mask.readBytes()) }
            }

        test("tells land from sea and lakes") {
            land.isLand(latitude = 48.85, longitude = 2.35) shouldBe true
            land.isLand(latitude = -6.6, longitude = 106.8) shouldBe true
            land.isLand(latitude = 0.0, longitude = -30.0) shouldBe false
            land.isLand(latitude = 47.7, longitude = -87.5) shouldBe false
        }

        test("accepts the far edges of the world") {
            land.isLand(latitude = -90.0, longitude = 180.0) shouldBe true
            land.isLand(latitude = 90.0, longitude = -180.0) shouldBe false
        }

        test("keeps every dot in place when zooming in to the next tiles") {
            val parent = land.dotsIn(zoom = 5, x = 16, y = 11)
            val children =
                listOf(32L to 22L, 33L to 22L, 32L to 23L, 33L to 23L).map { (x, y) ->
                    land.dotsIn(zoom = 6, x = x, y = y)
                }

            parent.growing.shouldNotBeEmpty()
            children.flatMap(LandDotTile::settled) shouldContainExactlyInAnyOrder
                parent.settled + parent.growing
        }

        test("draws nothing over open sea") {
            val tile = land.dotsIn(zoom = 5, x = 13, y = 16)

            (tile.settled + tile.growing).shouldBeEmpty()
        }
    })
