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

package dev.lscythe.app.timbre.core.ui.trackoptions

import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.TrackOptionsConfig
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap

private val Phone = SourceId("builtin.local")
private val Server = SourceId("server")

class TrackMergeVisibilityTest :
    FunSpec({
        test("merge and split stay hidden with a single source") {
            val state = stateWithSources(listOf(Phone))

            val config =
                TrackOptionsConfig().withMergeVisibility(state, trackIn(listOf(Phone, Server)))

            config.isMergeVisible shouldBe false
            config.isSplitVisible shouldBe false
        }

        test("merge shows with several sources while split needs a multi source track") {
            val state = stateWithSources(listOf(Phone, Server))

            val singleSourceTrack =
                TrackOptionsConfig().withMergeVisibility(state, trackIn(listOf(Phone)))
            val multiSourceTrack =
                TrackOptionsConfig().withMergeVisibility(state, trackIn(listOf(Phone, Server)))

            singleSourceTrack.isMergeVisible shouldBe true
            singleSourceTrack.isSplitVisible shouldBe false
            multiSourceTrack.isMergeVisible shouldBe true
            multiSourceTrack.isSplitVisible shouldBe true
        }

        test("merge results exclude the selected track") {
            val selected = trackIn(listOf(Phone), id = "selected")
            val other = trackIn(listOf(Server), id = "other")
            val state =
                stateWithSources(listOf(Phone, Server))
                    .copy(mergeResults = persistentListOf(selected, other))

            state.mergeCandidatesFor(selected) shouldBe listOf(other)
        }
    })

private fun stateWithSources(sources: List<SourceId>): TrackOptionsUiState =
    TrackOptionsUiState(
        sourceLabels =
            sources.associateWith { source -> UiText.Dynamic(source.value) }.toImmutableMap(),
    )

private fun trackIn(sources: List<SourceId>, id: String = "track"): TrackUi =
    TrackUi(
        id = TrackId(id),
        title = "Title",
        artistDisplayName = "Artist",
        subtitle = "Artist",
        durationMs = 1_000L,
        formattedDuration = "0:01",
        glyphSeed = "Title",
        sourceIds = sources.toImmutableList(),
    )
