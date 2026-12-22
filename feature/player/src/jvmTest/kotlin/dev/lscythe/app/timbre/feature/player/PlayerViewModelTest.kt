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

package dev.lscythe.app.timbre.feature.player

import androidx.compose.runtime.snapshots.Snapshot
import app.cash.sqldelight.db.SqlDriver
import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.audio.AudioEngineEvent
import dev.lscythe.app.timbre.core.audio.PlatformAudioEngine
import dev.lscythe.app.timbre.core.audio.ResolvedAudioStream
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.common.NoOpCrashReporter
import dev.lscythe.app.timbre.core.database.DatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_origin_album
import dev.lscythe.app.timbre.core.i18n.common_origin_autoplay
import dev.lscythe.app.timbre.core.i18n.common_origin_autoplay_same_mood
import dev.lscythe.app.timbre.core.i18n.common_origin_library_songs
import dev.lscythe.app.timbre.core.i18n.common_origin_search
import dev.lscythe.app.timbre.core.i18n.player_queue_next_from
import dev.lscythe.app.timbre.core.i18n.player_queue_origin_library
import dev.lscythe.app.timbre.core.i18n.player_queue_origin_search
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.preferences.createTimbreSettingsDataStore
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.core.ui.model.PlaybackOriginAction
import dev.lscythe.app.timbre.core.ui.state.createInMemoryTimbreStateStore
import dev.lscythe.app.timbre.data.library.DefaultLibraryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlayHistoryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlaylistRepository
import dev.lscythe.app.timbre.data.playback.DefaultPlaybackController
import dev.lscythe.app.timbre.data.playback.DefaultQueueRepository
import dev.lscythe.app.timbre.data.playback.PlaybackStores
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.extension.api.CatalogMusicSource
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import dev.lscythe.app.timbre.feature.player.queue.AutoplayMood
import dev.lscythe.app.timbre.feature.player.queue.QueueSheetAction
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.nio.file.Files
import java.nio.file.Path as JvmPath
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import okio.FileSystem
import okio.Path.Companion.toOkioPath

class PlayerViewModelTest :
    BehaviorSpec({
        val tempDirs = mutableListOf<JvmPath>()
        val drivers = mutableListOf<SqlDriver>()

        afterTest {
            drivers.forEach(SqlDriver::close)
            drivers.clear()
            tempDirs.forEach { dir -> dir.toFile().deleteRecursively() }
            tempDirs.clear()
        }

        Given("an active playback queue") {
            When("toggling play and pause") {
                Then("updates status between PLAYING and PAUSED") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        harness.startSampleQueue()

                        harness.viewModel.uiState.value.status shouldBe PlaybackStatus.PLAYING
                        harness.viewModel.uiState.value.isPlaying shouldBe true

                        harness.viewModel.onTogglePlayPause()
                        harness.settleUiState { state -> state.status == PlaybackStatus.PAUSED }

                        harness.viewModel.uiState.value.status shouldBe PlaybackStatus.PAUSED
                        harness.viewModel.uiState.value.isPlaying shouldBe false

                        harness.viewModel.onTogglePlayPause()
                        harness.settleUiState { state -> state.status == PlaybackStatus.PLAYING }

                        harness.viewModel.uiState.value.status shouldBe PlaybackStatus.PLAYING
                        harness.viewModel.uiState.value.isPlaying shouldBe true
                    }
                }
            }

            When("cycling repeat mode") {
                Then("cycles OFF -> ALL -> ONE -> OFF") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        harness.startSampleQueue()

                        harness.viewModel.uiState.value.repeatMode shouldBe RepeatMode.OFF

                        harness.viewModel.onCycleRepeatMode()
                        harness.settleUiState { state -> state.repeatMode == RepeatMode.ALL }
                        harness.viewModel.uiState.value.repeatMode shouldBe RepeatMode.ALL

                        harness.viewModel.onCycleRepeatMode()
                        harness.settleUiState { state -> state.repeatMode == RepeatMode.ONE }
                        harness.viewModel.uiState.value.repeatMode shouldBe RepeatMode.ONE

                        harness.viewModel.onCycleRepeatMode()
                        harness.settleUiState { state -> state.repeatMode == RepeatMode.OFF }
                        harness.viewModel.uiState.value.repeatMode shouldBe RepeatMode.OFF
                    }
                }
            }

            When("toggling shuffle") {
                Then("toggles isShuffled cleanly") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        harness.startSampleQueue()

                        harness.viewModel.uiState.value.isShuffled shouldBe false

                        harness.viewModel.onToggleShuffle()
                        harness.settleUiState { state -> state.isShuffled }
                        harness.viewModel.uiState.value.isShuffled shouldBe true

                        harness.viewModel.onToggleShuffle()
                        harness.settleUiState { state -> !state.isShuffled }
                        harness.viewModel.uiState.value.isShuffled shouldBe false
                    }
                }
            }

            When("seeking to a position") {
                Then("delegates seekTo to engine and updates positionMs") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        harness.startSampleQueue()

                        val targetPositionMs = 120_000L
                        harness.viewModel.onSeekTo(targetPositionMs)
                        harness.settleUiState { state -> state.positionMs == targetPositionMs }

                        harness.engine.seekPositions.shouldContainExactly(targetPositionMs)
                        harness.viewModel.uiState.value.positionMs shouldBe targetPositionMs
                        val expectedProgress =
                            targetPositionMs.toFloat() /
                                harness.viewModel.uiState.value.durationMs.toFloat()
                        harness.viewModel.uiState.value.progressFraction shouldBe
                            expectedProgress.plusOrMinus(0.001f)
                    }
                }
            }

            When("active stream info is present") {
                Then(
                    "populates AudioStreamUi chip, compact label, audioDetails, and template",
                ) {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        harness.startSampleQueue()

                        val stream = harness.viewModel.uiState.value.activeStream.shouldNotBeNull()
                        stream.chipLabel shouldBe "FLAC · 24/96 · 2,400 KBPS"
                        stream.compactLabel shouldBe "FLAC 24/96"
                        harness.viewModel.uiState.value.audioDetails.shouldNotBeNull()
                        harness.viewModel.uiState.value.formattedStreamBadge shouldBe
                            "FLAC · 24-bit · 96 kHz"

                        harness.settingsRepository.update { current ->
                            current.copy(streamInfoBadgeTemplate = "{codec} ({kbps})")
                        }
                        harness.settleUiState { state ->
                            state.formattedStreamBadge == "FLAC (2,400 kbps)"
                        }

                        harness.viewModel.uiState.value.formattedStreamBadge shouldBe
                            "FLAC (2,400 kbps)"
                    }
                }
            }

            When("selecting or removing a queue item") {
                Then("jumps to index and removes items from queueItems") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        val tracks = harness.startSampleQueue()

                        harness.viewModel.uiState.value.queueItems.shouldHaveSize(tracks.size)
                        harness.viewModel.uiState.value.currentQueueIndex shouldBe 0
                        harness.viewModel.uiState.value.queueItems[0].isCurrent shouldBe true
                        harness.viewModel.uiState.value.queueItems[0].title shouldBe tracks[0].title

                        harness.viewModel.onQueueAction(QueueSheetAction.Select(index = 2))
                        harness.settleUiState { state ->
                            state.currentQueueIndex == 2 && state.currentTrack?.id == tracks[2].id
                        }

                        harness.viewModel.uiState.value.currentQueueIndex shouldBe 2
                        harness.viewModel.uiState.value.currentTrack?.id shouldBe tracks[2].id
                        harness.viewModel.uiState.value.queueItems[2].isCurrent shouldBe true
                        harness.viewModel.uiState.value.queueItems[0].isCurrent shouldBe false

                        harness.viewModel.onQueueAction(QueueSheetAction.Remove(index = 0))
                        harness.settleUiState { state ->
                            state.queueItems.size == tracks.size - 1 && state.currentQueueIndex == 1
                        }

                        harness.viewModel.uiState.value.queueItems
                            .map { item -> item.trackId }
                            .shouldContainExactly(tracks[1].id, tracks[2].id)
                        harness.viewModel.uiState.value.currentQueueIndex shouldBe 1
                        harness.viewModel.uiState.value.queueItems[1].isCurrent shouldBe true
                    }
                }
            }

            When("reordering queue items and switching autoplay moods") {
                Then("moves upcoming tracks, updates mood chips, and adds autoplay tracks") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        val tracks = harness.startSampleQueue()

                        harness.viewModel.uiState.value.upcomingQueueItems
                            .map { it.trackId }
                            .shouldContainExactly(tracks[1].id, tracks[2].id)

                        harness.viewModel.onQueueAction(
                            QueueSheetAction.Move(fromIndex = 1, toIndex = 2),
                        )
                        harness.settleUiState { state ->
                            state.upcomingQueueItems.firstOrNull()?.trackId == tracks[2].id
                        }
                        harness.viewModel.uiState.value.upcomingQueueItems
                            .map { it.trackId }
                            .shouldContainExactly(tracks[2].id, tracks[1].id)

                        harness.viewModel.onQueueAction(
                            QueueSheetAction.SelectMood(AutoplayMood.SAME_MOOD),
                        )
                        harness.settleUiState { state ->
                            state.selectedAutoplayMood == AutoplayMood.SAME_MOOD
                        }
                        harness.viewModel.uiState.value.selectedAutoplayMood shouldBe
                            AutoplayMood.SAME_MOOD

                        harness.viewModel.onQueueAction(QueueSheetAction.Remove(index = 2))
                        harness.settleUiState { state ->
                            state.autoplayTracks.any { it.trackId == tracks[1].id }
                        }
                        harness.viewModel.onQueueAction(QueueSheetAction.AddAutoplay(tracks[1].id))
                        harness.settleUiState { state ->
                            state.upcomingQueueItems.any { it.trackId == tracks[1].id }
                        }
                        harness.viewModel.uiState.value.upcomingQueueItems
                            .map { it.trackId }
                            .shouldContainExactly(tracks[2].id, tracks[1].id)
                    }
                }

                Then("moving on to the next track keeps the previous track as played history") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        val tracks = harness.startSampleQueue()

                        harness.viewModel.uiState.value.playedQueueItems.size shouldBe 0

                        harness.viewModel.onQueueAction(QueueSheetAction.Select(index = 1))
                        harness.settleUiState { state -> state.currentTrack?.id == tracks[1].id }

                        harness.viewModel.uiState.value.playedQueueItems
                            .map { it.trackId }
                            .shouldContainExactly(tracks[0].id)
                        harness.viewModel.uiState.value.upcomingQueueItems
                            .map { it.trackId }
                            .shouldContainExactly(tracks[2].id)
                    }
                }

                Then("playing an autoplay suggestion keeps the upcoming queue") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        val tracks = harness.startSampleQueue()

                        harness.viewModel.onQueueAction(QueueSheetAction.Remove(index = 2))
                        harness.settleUiState { state ->
                            state.autoplayTracks.any { it.trackId == tracks[2].id }
                        }
                        harness.viewModel.onQueueAction(QueueSheetAction.PlayAutoplay(tracks[2].id))
                        harness.settleUiState { state -> state.currentTrack?.id == tracks[2].id }

                        harness.viewModel.uiState.value.currentTrack?.id shouldBe tracks[2].id
                        harness.viewModel.uiState.value.upcomingQueueItems
                            .map { it.trackId }
                            .shouldContainExactly(tracks[1].id)
                    }
                }
            }

            When("autoplay is turned off in the queue sheet") {
                Then("hides suggestions and stops at the end of the queue") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        val tracks = harness.startSampleQueue()
                        harness.viewModel.onQueueAction(QueueSheetAction.Remove(index = 2))
                        harness.settleUiState { state -> state.autoplayTracks.isNotEmpty() }

                        harness.viewModel.onQueueAction(QueueSheetAction.SetAutoplayEnabled(false))
                        harness.settingsRepository.settings.first { !it.isAutoplayEnabled }
                        harness.settleUiState { state -> !state.isAutoplayEnabled }
                        harness.viewModel.uiState.value.autoplayTracks shouldHaveSize 0

                        harness.viewModel.onQueueAction(QueueSheetAction.Select(index = 1))
                        harness.settleUiState { state -> state.currentTrack?.id == tracks[1].id }
                        harness.engine.emitEvent(AudioEngineEvent.Ended)
                        harness.settleUiState { state -> state.status == PlaybackStatus.ENDED }

                        harness.viewModel.uiState.value.status shouldBe PlaybackStatus.ENDED
                        harness.viewModel.uiState.value.queueItems shouldHaveSize 2
                    }
                }
            }

            When("skipping next repeatedly from a single-track queue with autoplay enabled") {
                Then("advances through distinct catalog tracks without looping between two songs") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        val tracks = harness.startSampleQueue()
                        harness.playbackController.playQueue(listOf(tracks[0]), startIndex = 0)
                        harness.settleUiState { state ->
                            state.currentTrack?.id == tracks[0].id &&
                                state.autoplayTracks.isNotEmpty()
                        }

                        harness.viewModel.onSkipNext()
                        harness.settleUiState { state ->
                            state.currentTrack?.id != tracks[0].id && state.queueItems.size == 2
                        }
                        val secondTrackId = harness.viewModel.uiState.value.currentTrack?.id

                        harness.viewModel.onSkipNext()
                        harness.settleUiState { state -> state.queueItems.size == 3 }
                        val thirdTrackId = harness.viewModel.uiState.value.currentTrack?.id

                        listOf(tracks[0].id, secondTrackId, thirdTrackId).distinct() shouldHaveSize
                            3
                    }
                }
            }

            When("every catalog track is already in the queue and skip next triggers autoplay") {
                Then("falls back to cooldown exclusion and cycles without repeating current") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        val tracks = harness.startSampleQueue()
                        harness.playbackController.playQueue(tracks, startIndex = tracks.lastIndex)
                        val lastTrackId = tracks.last().id
                        harness.settleUiState { state ->
                            state.currentTrack?.id == lastTrackId &&
                                state.autoplayTracks.isNotEmpty()
                        }

                        harness.viewModel.onSkipNext()
                        harness.settleUiState { state -> state.queueItems.size == tracks.size + 1 }

                        harness.viewModel.uiState.value.currentTrack?.id shouldBe tracks.first().id
                    }
                }
            }
        }

        Given("Now Playing artwork presentation mode") {
            When("switching between DOTS, COVER, and deferred VISUAL") {
                Then("persists DOTS and COVER while ignoring VISUAL") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        harness.settleUiState { it.artworkMode == NowPlayingArtworkMode.DOTS }
                        harness.viewModel.uiState.value.artworkMode shouldBe
                            NowPlayingArtworkMode.DOTS

                        harness.viewModel.onSelectArtworkMode(NowPlayingArtworkMode.COVER)
                        harness.settleUiState { it.artworkMode == NowPlayingArtworkMode.COVER }
                        harness.viewModel.uiState.value.artworkMode shouldBe
                            NowPlayingArtworkMode.COVER

                        harness.viewModel.onSelectArtworkMode(NowPlayingArtworkMode.VISUAL)
                        harness.settleUiState { it.artworkMode == NowPlayingArtworkMode.COVER }
                        harness.viewModel.uiState.value.artworkMode shouldBe
                            NowPlayingArtworkMode.COVER

                        harness.viewModel.onSelectArtworkMode(NowPlayingArtworkMode.DOTS)
                        harness.settleUiState { it.artworkMode == NowPlayingArtworkMode.DOTS }
                        harness.viewModel.uiState.value.artworkMode shouldBe
                            NowPlayingArtworkMode.DOTS
                    }
                }
            }

            When("toggling favorite on the current track") {
                Then("persists and reflects the favorite flag in PlayerUiState") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        harness.startSampleQueue()

                        harness.viewModel.uiState.value.isCurrentTrackFavorite shouldBe false

                        harness.viewModel.onToggleFavorite()
                        harness.settleUiState { state -> state.isCurrentTrackFavorite }
                        harness.viewModel.uiState.value.isCurrentTrackFavorite shouldBe true

                        harness.viewModel.onToggleFavorite()
                        harness.settleUiState { state -> !state.isCurrentTrackFavorite }
                        harness.viewModel.uiState.value.isCurrentTrackFavorite shouldBe false
                    }
                }
            }

            When("playback starts from album, search, or autoplay origins") {
                Then("exposes matching PlaybackOriginUi header labels and actions") {
                    runTest {
                        val harness = createHarness(tempDirs = tempDirs, drivers = drivers)
                        val tracks = harness.startSampleQueue()

                        harness.viewModel.uiState.value.playbackOrigin.headerLabelText shouldBe
                            UiText.Resource(I18nRes.string.common_origin_library_songs)
                        harness.viewModel.uiState.value.nextFromHeaderLabel shouldBe
                            UiText.Resource(
                                I18nRes.string.player_queue_next_from,
                                UiText.Resource(I18nRes.string.player_queue_origin_library),
                                tracks.size - 1,
                            )

                        harness.playbackController.playQueue(
                            tracks = tracks,
                            startIndex = 0,
                            origin = PlaybackOrigin.Album(AlbumId("al-1"), "Low Tide Radio"),
                        )
                        val expectedAlbumHeader =
                            UiText.Resource(I18nRes.string.common_origin_album, "LOW TIDE RADIO")
                        harness.settleUiState { state ->
                            state.playbackOrigin.headerLabelText == expectedAlbumHeader
                        }
                        harness.viewModel.uiState.value.playbackOrigin.headerLabelText shouldBe
                            expectedAlbumHeader
                        harness.viewModel.uiState.value.nextFromHeaderLabel shouldBe
                            UiText.Resource(
                                I18nRes.string.player_queue_next_from,
                                "LOW TIDE RADIO",
                                tracks.size - 1,
                            )
                        harness.viewModel.uiState.value.playbackOrigin.action shouldBe
                            PlaybackOriginAction.OpenAlbum(AlbumId("al-1"), "Low Tide Radio")

                        harness.playbackController.playQueue(
                            tracks = tracks,
                            startIndex = 0,
                            origin = PlaybackOrigin.Search("Harbour"),
                        )
                        val expectedSearchHeader =
                            UiText.Resource(I18nRes.string.common_origin_search, "HARBOUR")
                        harness.settleUiState { state ->
                            state.playbackOrigin.headerLabelText == expectedSearchHeader
                        }
                        harness.viewModel.uiState.value.playbackOrigin.headerLabelText shouldBe
                            expectedSearchHeader
                        harness.viewModel.uiState.value.nextFromHeaderLabel shouldBe
                            UiText.Resource(
                                I18nRes.string.player_queue_next_from,
                                UiText.Resource(
                                    I18nRes.string.player_queue_origin_search,
                                    "HARBOUR",
                                ),
                                tracks.size - 1,
                            )
                        harness.viewModel.uiState.value.playbackOrigin.action shouldBe
                            PlaybackOriginAction.OpenSearch("Harbour")

                        harness.playbackController.playQueue(
                            tracks = tracks,
                            startIndex = 0,
                            origin = PlaybackOrigin.Autoplay("Same mood"),
                        )
                        val expectedAutoplayHeader =
                            UiText.Resource(
                                I18nRes.string.common_origin_autoplay,
                                UiText.Resource(I18nRes.string.common_origin_autoplay_same_mood),
                            )
                        harness.settleUiState { state ->
                            state.playbackOrigin.headerLabelText == expectedAutoplayHeader
                        }
                        harness.viewModel.uiState.value.playbackOrigin.headerLabelText shouldBe
                            expectedAutoplayHeader
                        harness.viewModel.uiState.value.nextFromHeaderLabel shouldBe
                            UiText.Resource(
                                I18nRes.string.player_queue_next_from,
                                UiText.Resource(I18nRes.string.common_origin_autoplay_same_mood),
                                tracks.size - 1,
                            )
                        harness.viewModel.uiState.value.playbackOrigin.action shouldBe
                            PlaybackOriginAction.OpenUpNext
                    }
                }
            }
        }
    })

private const val MAX_SETTLE_ITERATIONS = 50
private val TestLocalSourceId = SourceId("builtin.local")

private val SamplePlayerTracks =
    listOf(
        SourceTrack(
            providerTrackId = "player-track-1",
            title = "Nuvole Bianche",
            artistName = "Ludovico Einaudi",
            albumTitle = "Una Mattina",
            trackNumber = 12,
            discNumber = 1,
            durationMs = 360_000L,
            releaseYear = 2004,
            artworkUri = "file:///art/una.jpg",
            genres = listOf("Classical"),
            uri = "file:///music/nuvole.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "player-track-2",
            title = "Divenire",
            artistName = "Ludovico Einaudi",
            albumTitle = "Divenire",
            trackNumber = 2,
            discNumber = 1,
            durationMs = 402_000L,
            releaseYear = 2006,
            artworkUri = "file:///art/divenire.jpg",
            genres = listOf("Classical"),
            uri = "file:///music/divenire.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "player-track-3",
            title = "On the Nature of Daylight",
            artistName = "Max Richter",
            albumTitle = "The Blue Notebooks",
            trackNumber = 2,
            discNumber = 1,
            durationMs = 371_000L,
            releaseYear = 2004,
            artworkUri = "file:///art/blue.jpg",
            genres = listOf("Neo-Classical"),
            uri = "file:///music/daylight.flac",
            mimeType = "audio/flac",
        ),
    )

@OptIn(ExperimentalCoroutinesApi::class)
private class PlayerTestHarness(
    private val testScope: TestScope,
    val libraryRepository: LibraryRepository,
    val playbackController: PlaybackController,
    val settingsRepository: TimbreSettingsRepository,
    val engine: FakePlayerAudioEngine,
    val viewModel: PlayerViewModel,
) {
    suspend fun startSampleQueue(): List<Track> {
        libraryRepository.syncSource(TestLocalSourceId)
        val tracks = libraryRepository.observeTracks().first { list -> list.isNotEmpty() }
        playbackController.playQueue(tracks = tracks, startIndex = 0)
        settleUiState { state ->
            state.status == PlaybackStatus.PLAYING &&
                state.currentTrack?.id == tracks.first().id &&
                state.queueItems.size == tracks.size &&
                state.queueItems.first().title == tracks.first().title &&
                state.activeStream != null
        }
        return tracks
    }

    suspend fun settleUiState(predicate: (PlayerUiState) -> Boolean) {
        repeat(MAX_SETTLE_ITERATIONS) {
            Snapshot.sendApplyNotifications()
            testScope.advanceUntilIdle()
            if (predicate(viewModel.uiState.value)) {
                return
            }
            yield()
        }
        Snapshot.sendApplyNotifications()
        testScope.advanceUntilIdle()
    }
}

private fun TestScope.createTestDispatchers(): AppDispatchers {
    val dispatcher = StandardTestDispatcher(testScheduler)
    return object : AppDispatchers {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
    }
}

private fun createTestSettingsRepository(
    tempDirs: MutableList<JvmPath>,
): TimbreSettingsRepository {
    val tempDir = Files.createTempDirectory("timbre-player-vm-test")
    tempDirs.add(tempDir)
    return TimbreSettingsRepository(
        createTimbreSettingsDataStore(
            fileSystem = FileSystem.SYSTEM,
            producePath = { tempDir.resolve("settings.json").toOkioPath() },
            crashReporter = NoOpCrashReporter,
        ),
    )
}

private fun createRecordingDatabase(drivers: MutableList<SqlDriver>): TimbreDatabase =
    createTimbreDatabase(
        object : DatabaseDriverFactory {
            private val delegate = JvmDatabaseDriverFactory.inMemory()

            override fun createDriver(): SqlDriver = delegate.createDriver().also(drivers::add)
        },
    )

private fun TestScope.createHarness(
    tempDirs: MutableList<JvmPath>,
    drivers: MutableList<SqlDriver>,
): PlayerTestHarness {
    val dispatchers = createTestDispatchers()
    val settingsRepository = createTestSettingsRepository(tempDirs)
    val database = createRecordingDatabase(drivers)
    val sourceRegistry =
        SourceRegistry(
            builtInSources = setOf(fakePlayerCatalogSource()),
            externalExtensionLoader = NoOpExternalExtensionLoader,
            scope = backgroundScope,
        )
    val libraryRepository =
        DefaultLibraryRepository(database, sourceRegistry, dispatchers, clockEpochMs = { 1_000L })
    val playlistRepository =
        DefaultPlaylistRepository(database, dispatchers, clockEpochMs = { 1_000L })
    val engine = FakePlayerAudioEngine()
    val playbackController =
        DefaultPlaybackController(
            engine = engine,
            sourceRegistry = sourceRegistry,
            settingsRepository = settingsRepository,
            stores =
                PlaybackStores(
                    trackLookup = libraryRepository,
                    queueRepository = DefaultQueueRepository(database, dispatchers),
                    playHistoryStore = DefaultPlayHistoryRepository(database, dispatchers),
                ),
            dispatchers = dispatchers,
            scope = backgroundScope,
            clockEpochMs = { 1_000L },
        )
    val viewModel =
        PlayerViewModel(
            stateStore = createInMemoryTimbreStateStore(),
            playbackController = playbackController,
            libraryRepository = libraryRepository,
            playlistRepository = playlistRepository,
            settingsRepository = settingsRepository,
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    return PlayerTestHarness(
        testScope = this,
        libraryRepository = libraryRepository,
        playbackController = playbackController,
        settingsRepository = settingsRepository,
        engine = engine,
        viewModel = viewModel,
    )
}

private fun fakePlayerCatalogSource(): CatalogMusicSource =
    object : CatalogMusicSource {
        override val manifest: ExtensionManifest =
            ExtensionManifest(
                id = TestLocalSourceId.value,
                name = "Local Library",
                version = "1.0.0",
                author = "Timbre",
                capabilities =
                    setOf(
                        ExtensionCapability.BROWSE_LIBRARY,
                        ExtensionCapability.SEARCH,
                        ExtensionCapability.STREAM_AUDIO,
                    ),
                isBuiltIn = true,
            )

        override suspend fun scanCatalog(): Either<ExtensionError, CatalogScan> =
            CatalogScan(SamplePlayerTracks).right()

        override suspend fun search(
            query: String,
            limit: Int,
        ): Either<ExtensionError, List<SourceTrack>> = emptyList<SourceTrack>().right()

        override suspend fun resolveStreams(
            providerTrackId: String,
            requestedQuality: SourceAudioQuality,
        ): Either<ExtensionError, List<StreamCandidate>> =
            listOf(
                    StreamCandidate(
                        url = "file:///music/$providerTrackId.flac",
                        codec = "FLAC",
                        mimeType = "audio/flac",
                        sampleRateHz = 96_000,
                        bitrateKbps = 2_400,
                        bitDepth = 24,
                        fileSizeBytes = 42_000_000L,
                        quality = SourceAudioQuality.HI_RES_LOSSLESS,
                    ),
                )
                .right()
    }

private class FakePlayerAudioEngine : PlatformAudioEngine {
    private val eventFlow = MutableSharedFlow<AudioEngineEvent>(extraBufferCapacity = 32)
    override val events: Flow<AudioEngineEvent> = eventFlow.asSharedFlow()

    override val capabilities: AudioDeviceCapabilities =
        AudioDeviceCapabilities(
            nativeCodecs = setOf("audio/flac", "audio/mpeg"),
            maxNativeSampleRateHz = 192_000,
            isBuiltinFfmpegAvailable = false,
        )

    val loadedStreams: MutableList<ResolvedAudioStream> = mutableListOf()
    val seekPositions: MutableList<Long> = mutableListOf()

    override suspend fun loadAndPlay(stream: ResolvedAudioStream): Either<AppError.Playback, Unit> {
        loadedStreams += stream
        eventFlow.tryEmit(AudioEngineEvent.Playing)
        return Unit.right()
    }

    override fun play() {
        eventFlow.tryEmit(AudioEngineEvent.Playing)
    }

    override fun pause() {
        eventFlow.tryEmit(AudioEngineEvent.Paused)
    }

    override fun seekTo(positionMs: Long) {
        seekPositions += positionMs
    }

    override fun stop() = Unit

    override fun release() = Unit

    fun emitEvent(event: AudioEngineEvent) {
        eventFlow.tryEmit(event)
    }
}
