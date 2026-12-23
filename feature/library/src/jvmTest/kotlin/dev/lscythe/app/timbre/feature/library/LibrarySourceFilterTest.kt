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

package dev.lscythe.app.timbre.feature.library

import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.ui.i18n.sourceLabel
import dev.lscythe.app.timbre.domain.library.ScopableSource
import dev.lscythe.app.timbre.domain.library.collection.CollectionEntry
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe

private val LocalSource = ScopableSource(TestLocalSourceId, displayName = null)
private val ServerSource = ScopableSource(TestServerSourceId, TestServerDisplayName)
private val LocalLabel = sourceLabel(TestLocalSourceId, displayName = null)
private val ServerLabel = UiText.Dynamic(TestServerDisplayName)

private val SharedLiked = Liked.copy(sourceIds = setOf(TestServerSourceId, TestLocalSourceId))
private val ServerAlbum = DivenireAlbum.copy(sourceIds = setOf(TestServerSourceId))
private val LocalArtist = RichterArtist.copy(sourceIds = setOf(TestLocalSourceId))

private fun inputs(
    entries: List<CollectionEntry> = listOf(SharedLiked, ServerAlbum, LocalArtist, PopPlaylist),
    chip: LibraryChip? = null,
    query: String = "",
    sources: List<ScopableSource>? = listOf(LocalSource, ServerSource),
    sourceName: String = "",
) =
    LibraryInputs(
        chipName = chip?.name.orEmpty(),
        subChipName = "",
        sorts = emptyMap(),
        layoutName = LibraryLayout.LIST.name,
        searchQuery = query,
        snapshot = CollectionSnapshot(chip = chip, entries = entries),
        hasTracksInAnySource = true,
        playingTrackId = null,
        isPlaybackActive = false,
        scopableSources = sources,
        sourceName = sourceName,
    )

private fun LibraryUiState.badges(): Map<String, List<UiText>> = items.associate { item ->
    item.key to item.sourceBadges
}

class LibrarySourceFilterTest :
    FunSpec({
        test("two sources are offered with labels and nothing is filtered at first") {
            val state = buildLibraryContent(inputs()).uiState

            state.sources shouldContainExactly
                listOf(
                    LibrarySourceUi(TestLocalSourceId, LocalLabel),
                    LibrarySourceUi(TestServerSourceId, ServerLabel),
                )
            state.selectedSource shouldBe null
            state.items.size shouldBe 4
        }

        test("a selected source keeps only entries it holds a track of") {
            val state = buildLibraryContent(inputs(sourceName = TestServerSourceId.value)).uiState

            state.selectedSource shouldBe LibrarySourceUi(TestServerSourceId, ServerLabel)
            state.keys() shouldContainExactlyInAnyOrder listOf("liked", "album:divenire")
        }

        test("badges name the sources of each entry in source order") {
            buildLibraryContent(inputs()).uiState.badges() shouldBe
                mapOf(
                    "liked" to listOf(LocalLabel, ServerLabel),
                    "album:divenire" to listOf(ServerLabel),
                    "artist:richter" to listOf(LocalLabel),
                    "playlist:pop" to emptyList(),
                )
        }

        test("a single source hides the filter and badges and ignores a stored choice") {
            val state =
                buildLibraryContent(
                        inputs(
                            sources = listOf(LocalSource),
                            sourceName = TestLocalSourceId.value,
                        ),
                    )
                    .uiState

            state.sources.shouldBeEmpty()
            state.selectedSource shouldBe null
            state.items.size shouldBe 4
            state.badges().values.flatten().shouldBeEmpty()
        }

        test("a stored source that is no longer available falls back to all sources") {
            val state = buildLibraryContent(inputs(sourceName = "builtin.gone")).uiState

            state.selectedSource shouldBe null
            state.items.size shouldBe 4
        }

        test("a stored source stays loading until the sources are known") {
            val content =
                buildLibraryContent(
                    inputs(sources = null, sourceName = TestServerSourceId.value),
                )

            content.uiState.isLoading shouldBe true
            content.uiState.items.shouldBeEmpty()
            buildLibraryContent(inputs(sources = null)).uiState.isLoading shouldBe false
        }

        test("device files offer no source filter or badges") {
            val state =
                buildLibraryContent(
                        inputs(
                            entries = emptyList(),
                            chip = LibraryChip.DEVICE_FILES,
                            sourceName = TestServerSourceId.value,
                        ),
                    )
                    .uiState

            state.sources.shouldBeEmpty()
            state.selectedSource shouldBe null
            state.emptyState shouldBe LibraryEmptyState.NO_DEVICE_FILES
        }

        test("an empty result names the source unless a search caused it") {
            val localOnly = listOf(LocalArtist)
            val server = TestServerSourceId.value

            buildLibraryContent(inputs(localOnly, sourceName = server)).uiState.emptyState shouldBe
                LibraryEmptyState.NOTHING_FROM_SOURCE
            buildLibraryContent(inputs(localOnly, query = "zzz", sourceName = server))
                .uiState
                .emptyState shouldBe LibraryEmptyState.NO_MATCHES
        }
    })
