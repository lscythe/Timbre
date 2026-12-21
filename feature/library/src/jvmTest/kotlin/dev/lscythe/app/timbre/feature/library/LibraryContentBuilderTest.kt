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

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class LibraryContentBuilderTest :
    FunSpec({
        test("marks state as loading while snapshot is missing or for another chip") {
            val missing =
                buildLibraryContent(
                    LibraryInputs(
                        chipName = "",
                        subChipName = "",
                        sorts = emptyMap(),
                        layoutName = LibraryLayout.LIST.name,
                        searchQuery = "",
                        snapshot = null,
                        hasTracksInAnySource = true,
                        playingTrackId = null,
                        isPlaybackActive = false,
                    ),
                )
            val mismatched =
                buildLibraryContent(
                    LibraryInputs(
                        chipName = LibraryChip.ALBUMS.name,
                        subChipName = "",
                        sorts = emptyMap(),
                        layoutName = LibraryLayout.LIST.name,
                        searchQuery = "",
                        snapshot = CollectionSnapshot(chip = null, entries = savedCollection()),
                        hasTracksInAnySource = true,
                        playingTrackId = null,
                        isPlaybackActive = false,
                    ),
                )

            missing.uiState.isLoading shouldBe true
            mismatched.uiState.isLoading shouldBe true
        }

        test("clears loading once snapshot matches the active chip") {
            val loaded =
                buildLibraryContent(
                    LibraryInputs(
                        chipName = LibraryChip.ALBUMS.name,
                        subChipName = "",
                        sorts = emptyMap(),
                        layoutName = LibraryLayout.LIST.name,
                        searchQuery = "",
                        snapshot =
                            CollectionSnapshot(
                                chip = LibraryChip.ALBUMS,
                                entries = savedCollection(),
                            ),
                        hasTracksInAnySource = true,
                        playingTrackId = null,
                        isPlaybackActive = false,
                    ),
                )

            loaded.uiState.isLoading shouldBe false
        }
    })
