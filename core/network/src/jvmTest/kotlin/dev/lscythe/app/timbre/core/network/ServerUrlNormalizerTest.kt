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

package dev.lscythe.app.timbre.core.network

import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec

class ServerUrlNormalizerTest :
    FunSpec({
        test("keeps the sub path and drops trailing slashes, query and fragment") {
            normalizeServerUrl(" https://music.example.com/base//?a=1#top ") shouldBeRight
                "https://music.example.com/base"
        }

        test("applies the path transform to the path only") {
            normalizeServerUrl(
                "https://rest",
                transformPath = { path ->
                    path.removeSuffix("/rest")
                },
            ) shouldBeRight "https://rest"
        }

        test("rejects blank, unsupported and incomplete addresses") {
            listOf("  ", "ftp://music.example.com", "music.example.com").forEach { rawUrl ->
                normalizeServerUrl(rawUrl).shouldBeLeft()
            }
        }
    })
