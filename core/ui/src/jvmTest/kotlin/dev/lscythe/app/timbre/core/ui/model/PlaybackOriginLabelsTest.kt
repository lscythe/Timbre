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

package dev.lscythe.app.timbre.core.ui.model

import dev.lscythe.app.timbre.core.i18n.resolve
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest

class PlaybackOriginLabelsTest :
    FunSpec({
        test("resolves PlaybackOrigin search and autoplay UiText without literal backslashes") {
            runTest {
                PlaybackOrigin.Search("Harbour").toUi().headerLabelText.resolve() shouldBe
                    "SEARCH · \"HARBOUR\""
                PlaybackOrigin.Autoplay("Same mood").toUi().headerLabelText.resolve() shouldBe
                    "AUTOPLAY · SAME MOOD"
                PlaybackOrigin.Autoplay("   ").toUi().headerLabelText.resolve() shouldBe
                    "AUTOPLAY · SAME MOOD"
                PlaybackOrigin.Autoplay("Late night").toUi().headerLabelText.resolve() shouldBe
                    "AUTOPLAY · LATE NIGHT"
            }
        }
    })
