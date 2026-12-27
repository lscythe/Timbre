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

package dev.lscythe.app.timbre.trackoptions

import androidx.compose.runtime.snapshots.Snapshot
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_message_merge_same_source
import dev.lscythe.app.timbre.core.i18n.common_message_track_split
import dev.lscythe.app.timbre.core.i18n.common_message_tracks_merged
import dev.lscythe.app.timbre.core.i18n.library_message_added_to_queue_track
import dev.lscythe.app.timbre.core.i18n.library_message_already_in_playlists
import dev.lscythe.app.timbre.core.i18n.library_message_pinned_to_speed_dial
import dev.lscythe.app.timbre.core.i18n.library_message_playing_next_track
import dev.lscythe.app.timbre.core.i18n.library_message_playing_track
import dev.lscythe.app.timbre.core.i18n.library_message_saved_to_liked
import dev.lscythe.app.timbre.core.i18n.library_message_saved_to_playlists
import dev.lscythe.app.timbre.core.i18n.library_message_unpinned_from_speed_dial
import dev.lscythe.app.timbre.core.i18n.settings_sources_local_files_name
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionAction
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionsUiState
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import dev.lscythe.app.timbre.domain.library.TrackMergeResult
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

private const val SETTLE_ROUNDS = 20

class TrackOptionsViewModelTest :
    BehaviorSpec({
        Given("a library with tracks from the phone only") {
            When("reading the track options state") {
                Then("multi source actions are not offered") {
                    runTest {
                        val options = createOptions()
                        options.library.syncLocal()

                        options.settle { state -> state.sourceLabels.isNotEmpty() }

                        options.state().hasMultipleSources.shouldBeFalse()
                    }
                }
            }

            When("queueing tracks next and last") {
                Then("the first starts playback and later ones report their queue position") {
                    runTest {
                        val options = createOptions()
                        val (first, second) = options.localTracks()

                        options.select(TrackOptionAction.PLAY_NEXT, first)
                        options.select(TrackOptionAction.ADD_TO_QUEUE, second)
                        options.select(TrackOptionAction.PLAY_NEXT, second)

                        options.messages shouldContainExactly
                            listOf(
                                UiText.Resource(
                                    I18nRes.string.library_message_playing_track,
                                    "Harbour Lights",
                                ),
                                UiText.Resource(
                                    I18nRes.string.library_message_added_to_queue_track,
                                    "Night Ferry",
                                ),
                                UiText.Resource(
                                    I18nRes.string.library_message_playing_next_track,
                                    "Night Ferry",
                                ),
                            )
                    }
                }
            }

            When("pinning a track twice") {
                Then("the pinned ids follow the toggle and each toggle reports its result") {
                    runTest {
                        val options = createOptions()
                        val (first, _) = options.localTracks()

                        options.select(TrackOptionAction.PIN_TO_SPEED_DIAL, first)
                        options.state().pinnedTrackIds shouldBe setOf(first.id)

                        options.select(TrackOptionAction.PIN_TO_SPEED_DIAL, first)
                        options.state().pinnedTrackIds shouldBe emptySet()

                        options.messages shouldContainExactly
                            listOf(
                                UiText.Resource(
                                    I18nRes.string.library_message_pinned_to_speed_dial,
                                    "Harbour Lights",
                                ),
                                UiText.Resource(
                                    I18nRes.string.library_message_unpinned_from_speed_dial,
                                    "Harbour Lights",
                                ),
                            )
                    }
                }
            }

            When("saving a track to playlists it is already partly in") {
                Then("only new additions are counted") {
                    runTest {
                        val options = createOptions()
                        val (first, _) = options.localTracks()
                        val morning = options.createPlaylist("Morning")
                        val evening = options.createPlaylist("Evening")

                        options.save(first.id, listOf(morning, evening))
                        options.save(first.id, listOf(morning, evening))

                        options.messages shouldContainExactly
                            listOf(
                                UiText.Plural(
                                    res = I18nRes.plurals.library_message_saved_to_playlists,
                                    quantity = 2,
                                    2,
                                ),
                                UiText.Resource(
                                    I18nRes.string.library_message_already_in_playlists,
                                ),
                            )
                    }
                }
            }

            When("adding to a playlist fails") {
                Then("the storage error is reported") {
                    runTest {
                        val options =
                            createOptions(
                                playlists = { real ->
                                    object : PlaylistRepository by real {
                                        override suspend fun addTracksToPlaylist(
                                            playlistId: PlaylistId,
                                            trackIds: List<TrackId>,
                                        ) = AppError.Storage.DatabaseFailure("disk full").left()
                                    }
                                },
                            )

                        options.save(TrackId("a"), listOf(PlaylistId("p")))

                        options.messages shouldContainExactly listOf(UiText.Dynamic("disk full"))
                    }
                }
            }

            When("liking a track that is not yet a favorite") {
                Then("it reports the track as saved to liked songs") {
                    runTest {
                        val options = createOptions()
                        val (first, _) = options.localTracks()

                        options.select(TrackOptionAction.TOGGLE_SAVE_TO_LIBRARY, first)

                        options.messages shouldContainExactly
                            listOf(UiText.Resource(I18nRes.string.library_message_saved_to_liked))
                    }
                }
            }
        }

        Given("a library synced from a phone and a server") {
            When("reading the track options state") {
                Then("multi source actions are offered with a label per source") {
                    runTest {
                        val options = createOptions()
                        options.library.syncBothSources()

                        options.settle { state -> state.hasMultipleSources }

                        options.state().sourceLabels.values.toList() shouldContainExactly
                            listOf(
                                UiText.Resource(I18nRes.string.settings_sources_local_files_name),
                                UiText.Dynamic(TEST_SERVER_NAME),
                            )
                    }
                }
            }

            When("searching for a track to merge with") {
                Then("the results follow the query across every source") {
                    runTest {
                        val options = createOptions()
                        options.library.syncBothSources()

                        options.viewModel.onMergeQueryChange("Salt")
                        options.settle { state -> state.mergeResults.isNotEmpty() }

                        options.state().mergeQuery shouldBe "Salt"
                        options.state().mergeResults.map { it.title } shouldBe listOf("Salt Road")

                        options.viewModel.onMergeQueryChange("")
                        options.settle { state -> state.mergeResults.isEmpty() }

                        options.state().mergeResults.shouldBeEmpty()
                    }
                }
            }

            When("picking a track to merge with") {
                Then("the repository merges the pair and confirms it") {
                    runTest {
                        val options = createOptions()

                        options.merge(TrackId("a"), TrackId("b"))

                        options.mergeRepository.merges shouldContainExactly
                            listOf(TrackId("a") to TrackId("b"))
                        options.messages shouldContainExactly
                            listOf(UiText.Resource(I18nRes.string.common_message_tracks_merged))
                    }
                }

                Then("tracks that share a source explain why they cannot merge") {
                    runTest {
                        val options = createOptions()
                        options.mergeRepository.mergeResult = TrackMergeResult.SharesSource.right()

                        options.merge(TrackId("a"), TrackId("b"))

                        options.messages shouldContainExactly
                            listOf(UiText.Resource(I18nRes.string.common_message_merge_same_source))
                    }
                }

                Then("an unchanged result stays silent") {
                    runTest {
                        val options = createOptions()
                        options.mergeRepository.mergeResult = TrackMergeResult.Unchanged.right()

                        options.merge(TrackId("a"), TrackId("b"))

                        options.messages.shouldBeEmpty()
                    }
                }

                Then("a storage failure shows its message") {
                    runTest {
                        val options = createOptions()
                        options.mergeRepository.mergeResult =
                            AppError.Storage.DatabaseFailure("disk full").left()

                        options.merge(TrackId("a"), TrackId("b"))

                        options.messages shouldContainExactly listOf(UiText.Dynamic("disk full"))
                    }
                }
            }

            When("splitting a source off a track") {
                Then("the repository unmerges that source and confirms it") {
                    runTest {
                        val options = createOptions()

                        options.split(TrackId("a"))

                        options.mergeRepository.unmerges shouldContainExactly
                            listOf(TrackId("a") to TestServerSourceId)
                        options.messages shouldContainExactly
                            listOf(UiText.Resource(I18nRes.string.common_message_track_split))
                    }
                }

                Then("a split that changes nothing stays silent") {
                    runTest {
                        val options = createOptions()
                        options.mergeRepository.unmergeResult = null.right()

                        options.split(TrackId("a"))

                        options.messages.shouldBeEmpty()
                    }
                }
            }
        }
    })

@OptIn(ExperimentalCoroutinesApi::class)
private class Options(
    private val testScope: TestScope,
    val library: TrackOptionsTestLibrary,
    private val playlistRepository: PlaylistRepository,
    val mergeRepository: FakeTrackMergeRepository,
    val viewModel: TrackOptionsViewModel,
) {
    val messages = mutableListOf<UiText>()
    private val collect: (UiText) -> Unit = { message -> messages += message }

    fun state(): TrackOptionsUiState = viewModel.uiState.value

    suspend fun settle(predicate: (TrackOptionsUiState) -> Boolean = { false }) {
        repeat(SETTLE_ROUNDS) {
            Snapshot.sendApplyNotifications()
            testScope.advanceUntilIdle()
            if (predicate(state())) return
            yield()
        }
    }

    suspend fun localTracks(): Pair<TrackUi, TrackUi> {
        library.syncLocal()
        val tracks = library.libraryRepository.observeTracks().first().map { it.toUi() }
        return tracks.first { it.title == "Harbour Lights" } to
            tracks.first { it.title == "Night Ferry" }
    }

    suspend fun createPlaylist(name: String): PlaylistId =
        playlistRepository.createPlaylist(name).shouldBeRight()

    suspend fun select(action: TrackOptionAction, track: TrackUi) {
        viewModel.onTrackOption(action, track, collect)
        settle()
    }

    suspend fun save(trackId: TrackId, playlistIds: List<PlaylistId>) {
        viewModel.saveTrackToPlaylists(trackId, playlistIds, collect)
        settle()
    }

    suspend fun merge(first: TrackId, second: TrackId) {
        viewModel.onMergeTracks(first, second, collect)
        settle()
    }

    suspend fun split(trackId: TrackId) {
        viewModel.onSplitSource(trackId, TestServerSourceId, collect)
        settle()
    }
}

private fun TestScope.createOptions(
    playlists: (PlaylistRepository) -> PlaylistRepository = { it },
): Options {
    val library = createTrackOptionsTestLibrary()
    val playlistRepository = playlists(library.playlistRepository)
    val mergeRepository = FakeTrackMergeRepository()
    val viewModel =
        TrackOptionsViewModel(
            libraryRepository = library.libraryRepository,
            playlistRepository = playlistRepository,
            savedItemsRepository = library.savedItemsRepository,
            trackMergeRepository = mergeRepository,
            playbackActions = library.playbackActions,
            dispatchers = library.dispatchers,
            scope = backgroundScope,
        )
    return Options(this, library, playlistRepository, mergeRepository, viewModel)
}
