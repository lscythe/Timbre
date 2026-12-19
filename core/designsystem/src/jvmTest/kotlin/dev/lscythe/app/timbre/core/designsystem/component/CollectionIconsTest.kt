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

package dev.lscythe.app.timbre.core.designsystem.component

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.resources.icons.Mix
import dev.lscythe.app.timbre.core.resources.icons.Playlist
import dev.lscythe.app.timbre.core.resources.icons.PlaylistAdd
import dev.lscythe.app.timbre.core.resources.icons.TasteMatch
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe

class CollectionIconsTest :
    FunSpec({
        val icons: Map<String, ImageVector> =
            mapOf(
                "Playlist" to TimbreIcons.Playlist,
                "PlaylistAdd" to TimbreIcons.PlaylistAdd,
                "TasteMatch" to TimbreIcons.TasteMatch,
                "Mix" to TimbreIcons.Mix,
            )

        icons.forEach { (expectedName, icon) ->
            test("$expectedName is a 24dp pixel icon on a 24 unit viewport") {
                icon.name shouldBe expectedName
                icon.defaultWidth shouldBe 24.dp
                icon.defaultHeight shouldBe 24.dp
                icon.viewportWidth shouldBe 24f
                icon.viewportHeight shouldBe 24f
            }

            test("$expectedName draws at least one path") {
                icon.root.toList().filterIsInstance<VectorPath>().shouldNotBeEmpty()
            }
        }
    })
