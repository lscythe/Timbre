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

package dev.lscythe.app.timbre.feature.home

import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.domain.library.curation.ListeningMood
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class AutoplayMoodLabelsTest :
    FunSpec({
        ListeningMood.entries.forEach { mood ->
            test("autoplay origin for $mood resolves to its localized mood title") {
                val headerLabel =
                    PlaybackOrigin.Autoplay(mood.autoplayReason()).toUi().headerLabelText
                        as UiText.Resource

                headerLabel.args.single() shouldBe mood.titleText()
            }
        }
    })
