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

package dev.lscythe.app.timbre.feature.player.queue

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.home_daily_mix_card_title
import dev.lscythe.app.timbre.core.i18n.player_queue_next_from
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaylistId
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class QueueSheetModelsTest :
    FunSpec({
        test("Daily Mix origin renders a localized mix title in the next-from header") {
            val origin = PlaybackOrigin.Playlist(PlaylistId("daily-mix-genre-jazz"), "01")

            formatNextFromHeader(origin, upcomingCount = 4) shouldBe
                UiText.Resource(
                    I18nRes.string.player_queue_next_from,
                    UiText.Resource(I18nRes.string.home_daily_mix_card_title, "01"),
                    4,
                )
        }

        test("regular playlist origin keeps its uppercase name in the next-from header") {
            val origin = PlaybackOrigin.Playlist(PlaylistId("pl-1"), "Late Bus")

            formatNextFromHeader(origin, upcomingCount = 2) shouldBe
                UiText.Resource(I18nRes.string.player_queue_next_from, "LATE BUS", 2)
        }
    })
