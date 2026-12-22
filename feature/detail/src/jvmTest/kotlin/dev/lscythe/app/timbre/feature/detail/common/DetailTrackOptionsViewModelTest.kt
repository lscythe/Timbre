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

package dev.lscythe.app.timbre.feature.detail.common

import androidx.compose.runtime.snapshots.Snapshot
import androidx.datastore.core.DataStore
import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.audio.AudioEngineEvent
import dev.lscythe.app.timbre.core.audio.PlatformAudioEngine
import dev.lscythe.app.timbre.core.audio.ResolvedAudioStream
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_message_added_to_queue_track
import dev.lscythe.app.timbre.core.i18n.detail_message_already_in_playlists
import dev.lscythe.app.timbre.core.i18n.detail_message_pinned_to_speed_dial
import dev.lscythe.app.timbre.core.i18n.detail_message_playing_next_track
import dev.lscythe.app.timbre.core.i18n.detail_message_playing_track
import dev.lscythe.app.timbre.core.i18n.detail_message_saved_to_liked
import dev.lscythe.app.timbre.core.i18n.detail_message_saved_to_playlists
import dev.lscythe.app.timbre.core.i18n.detail_message_unpinned_from_speed_dial
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.core.ui.model.toUi
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackMergeMessages
import dev.lscythe.app.timbre.core.ui.trackoptions.TrackOptionAction
import dev.lscythe.app.timbre.data.library.DefaultLibraryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlayHistoryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlaylistRepository
import dev.lscythe.app.timbre.data.library.DefaultSavedItemsRepository
import dev.lscythe.app.timbre.data.playback.DefaultPlaybackController
import dev.lscythe.app.timbre.data.playback.DefaultQueueRepository
import dev.lscythe.app.timbre.data.playback.PlaybackStores
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import dev.lscythe.app.timbre.domain.library.TrackMergeResult
import dev.lscythe.app.timbre.domain.playback.QueueTrackUseCase
import dev.lscythe.app.timbre.domain.playback.StartTrackMixUseCase
import dev.lscythe.app.timbre.domain.playback.TrackPlaybackActions
import dev.lscythe.app.timbre.extension.api.CatalogMusicSource
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

class DetailTrackOptionsViewModelTest :
    BehaviorSpec({
        Given("a synced library with nothing playing") {
            When("queueing tracks next and last") {
                Then("the first starts playback and later ones report their queue position") {
                    runTest {
                        val harness = createTrackOptionsHarness()
                        val (first, second) = harness.syncedTracks()

                        harness.select(TrackOptionAction.PLAY_NEXT, first)
                        harness.select(TrackOptionAction.ADD_TO_QUEUE, second)
                        harness.select(TrackOptionAction.PLAY_NEXT, second)

                        harness.messages shouldContainExactly
                            listOf(
                                UiText.Resource(
                                    I18nRes.string.detail_message_playing_track,
                                    "Harbour Lights",
                                ),
                                UiText.Resource(
                                    I18nRes.string.detail_message_added_to_queue_track,
                                    "Night Ferry",
                                ),
                                UiText.Resource(
                                    I18nRes.string.detail_message_playing_next_track,
                                    "Night Ferry",
                                ),
                            )
                    }
                }
            }

            When("pinning a track twice") {
                Then("the pinned ids follow the toggle and each toggle reports its result") {
                    runTest {
                        val harness = createTrackOptionsHarness()
                        val (first, _) = harness.syncedTracks()

                        harness.select(TrackOptionAction.PIN_TO_SPEED_DIAL, first)
                        harness.viewModel.uiState.value.pinnedTrackIds shouldBe setOf(first.id)

                        harness.select(TrackOptionAction.PIN_TO_SPEED_DIAL, first)
                        harness.viewModel.uiState.value.pinnedTrackIds shouldBe emptySet()

                        harness.messages shouldContainExactly
                            listOf(
                                UiText.Resource(
                                    I18nRes.string.detail_message_pinned_to_speed_dial,
                                    "Harbour Lights",
                                ),
                                UiText.Resource(
                                    I18nRes.string.detail_message_unpinned_from_speed_dial,
                                    "Harbour Lights",
                                ),
                            )
                    }
                }
            }

            When("saving a track to playlists it is already partly in") {
                Then("only new additions are counted") {
                    runTest {
                        val harness = createTrackOptionsHarness()
                        val (first, _) = harness.syncedTracks()
                        val morning = harness.createPlaylist("Morning")
                        val evening = harness.createPlaylist("Evening")

                        harness.save(first, listOf(morning, evening))
                        harness.save(first, listOf(morning, evening))

                        harness.messages shouldContainExactly
                            listOf(
                                UiText.Plural(
                                    res = I18nRes.plurals.detail_message_saved_to_playlists,
                                    quantity = 2,
                                    2,
                                ),
                                UiText.Resource(
                                    I18nRes.string.detail_message_already_in_playlists,
                                ),
                            )
                    }
                }
            }

            When("merging two tracks") {
                Then("it merges them and confirms, or explains a shared source") {
                    runTest {
                        val harness = createTrackOptionsHarness()
                        val (first, second) = harness.syncedTracks()

                        harness.merge(first, second)
                        harness.mergeRepository.mergeResult = TrackMergeResult.SharesSource.right()
                        harness.merge(first, second)
                        harness.mergeRepository.mergeResult = TrackMergeResult.Unchanged.right()
                        harness.merge(first, second)

                        harness.mergeRepository.merges shouldContainExactly
                            listOf(
                                first.id to second.id,
                                first.id to second.id,
                                first.id to second.id,
                            )
                        harness.messages shouldContainExactly
                            listOf(TrackMergeMessages.Merged, TrackMergeMessages.SharesSource)
                    }
                }
            }

            When("splitting a source off a track") {
                Then("it unmerges that source and confirms once something was split") {
                    runTest {
                        val harness = createTrackOptionsHarness()
                        val (first, _) = harness.syncedTracks()
                        val sourceId = SourceId("builtin.opensubsonic.x")

                        harness.split(first, sourceId)
                        harness.mergeRepository.unmergeResult = null.right()
                        harness.split(first, sourceId)

                        harness.mergeRepository.unmerges shouldContainExactly
                            listOf(first.id to sourceId, first.id to sourceId)
                        harness.messages shouldContainExactly listOf(TrackMergeMessages.Split)
                    }
                }
            }

            When("liking a track that is not yet a favorite") {
                Then("it reports the track as saved to liked songs") {
                    runTest {
                        val harness = createTrackOptionsHarness()
                        val (first, _) = harness.syncedTracks()

                        harness.select(TrackOptionAction.TOGGLE_SAVE_TO_LIBRARY, first)

                        harness.messages shouldContainExactly
                            listOf(UiText.Resource(I18nRes.string.detail_message_saved_to_liked))
                    }
                }
            }
        }
    })

@OptIn(ExperimentalCoroutinesApi::class)
private class TrackOptionsTestHarness(
    private val testScope: TestScope,
    private val libraryRepository: DefaultLibraryRepository,
    private val playlistRepository: PlaylistRepository,
    val mergeRepository: DetailFakeTrackMergeRepository,
    val viewModel: DetailTrackOptionsViewModel,
) {
    val messages = mutableListOf<UiText>()

    suspend fun merge(first: TrackUi, second: TrackUi) {
        viewModel.onMergeTracks(first.id, second.id) { message -> messages += message }
        settle()
    }

    suspend fun split(track: TrackUi, sourceId: SourceId) {
        viewModel.onSplitSource(track.id, sourceId) { message -> messages += message }
        settle()
    }

    suspend fun syncedTracks(): Pair<TrackUi, TrackUi> {
        libraryRepository.syncSource(DetailDefaultLocalSourceId)
        val tracks =
            libraryRepository
                .observeTracks()
                .first()
                .sortedBy { it.title }
                .map {
                    it.toUi()
                }
        return tracks.first { it.title == "Harbour Lights" } to
            tracks.first { it.title == "Night Ferry" }
    }

    suspend fun createPlaylist(name: String): PlaylistId =
        playlistRepository.createPlaylist(name).shouldBeRight()

    suspend fun select(action: TrackOptionAction, track: TrackUi) {
        viewModel.onTrackOption(action, track) { message -> messages += message }
        settle()
    }

    suspend fun save(track: TrackUi, playlistIds: List<PlaylistId>) {
        viewModel.saveTrackToPlaylists(track.id, playlistIds) { message -> messages += message }
        settle()
    }

    private suspend fun settle() {
        repeat(SETTLE_ROUNDS) {
            testScope.advanceUntilIdle()
            Snapshot.sendApplyNotifications()
            yield()
        }
    }
}

private const val SETTLE_ROUNDS = 5

private fun TestScope.createTrackOptionsHarness(): TrackOptionsTestHarness {
    val dispatchers = TrackOptionsTestDispatchers(StandardTestDispatcher(testScheduler))
    val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
    val registry =
        SourceRegistry(
            builtInSources = setOf(TrackOptionsFakeSource()),
            externalExtensionLoader = NoOpExternalExtensionLoader,
            scope = backgroundScope,
        )
    val libraryRepository = DefaultLibraryRepository(database, registry, dispatchers)
    val playlistRepository = DefaultPlaylistRepository(database, dispatchers)
    val playbackController =
        DefaultPlaybackController(
            engine = TrackOptionsStubAudioEngine(),
            sourceRegistry = registry,
            settingsRepository = TimbreSettingsRepository(TrackOptionsSettingsStore()),
            stores =
                PlaybackStores(
                    trackLookup = libraryRepository,
                    queueRepository = DefaultQueueRepository(database, dispatchers),
                    playHistoryStore = DefaultPlayHistoryRepository(database, dispatchers),
                ),
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    val mergeRepository = DetailFakeTrackMergeRepository()
    val viewModel =
        DetailTrackOptionsViewModel(
            libraryRepository = libraryRepository,
            playlistRepository = playlistRepository,
            savedItemsRepository = DefaultSavedItemsRepository(database, dispatchers),
            trackMergeRepository = mergeRepository,
            playbackActions =
                TrackPlaybackActions(
                    queueTrack = QueueTrackUseCase(libraryRepository, playbackController),
                    startTrackMix = StartTrackMixUseCase(libraryRepository, playbackController),
                ),
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    return TrackOptionsTestHarness(
        this,
        libraryRepository,
        playlistRepository,
        mergeRepository,
        viewModel,
    )
}

private class TrackOptionsTestDispatchers(d: CoroutineDispatcher) : AppDispatchers {
    override val main: CoroutineDispatcher = d
    override val io: CoroutineDispatcher = d
    override val default: CoroutineDispatcher = d
}

private class TrackOptionsSettingsStore : DataStore<TimbreSettings> {
    private val state = MutableStateFlow(TimbreSettings())
    override val data: Flow<TimbreSettings> = state

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings {
        val next = transform(state.value)
        state.value = next
        return next
    }
}

private class TrackOptionsStubAudioEngine : PlatformAudioEngine {
    private val mutableEvents = MutableSharedFlow<AudioEngineEvent>(extraBufferCapacity = 8)
    override val events: Flow<AudioEngineEvent> = mutableEvents.asSharedFlow()
    override val capabilities: AudioDeviceCapabilities =
        AudioDeviceCapabilities(
            nativeCodecs = setOf("audio/flac"),
            maxNativeSampleRateHz = 96_000,
            isBuiltinFfmpegAvailable = false,
        )

    override suspend fun loadAndPlay(stream: ResolvedAudioStream): Either<AppError.Playback, Unit> {
        mutableEvents.tryEmit(AudioEngineEvent.Playing)
        return Unit.right()
    }

    override fun play() {
        mutableEvents.tryEmit(AudioEngineEvent.Playing)
    }

    override fun pause() {
        mutableEvents.tryEmit(AudioEngineEvent.Paused)
    }

    override fun seekTo(positionMs: Long) = Unit

    override fun stop() = Unit

    override fun release() = Unit
}

private class TrackOptionsFakeSource : CatalogMusicSource {
    override val manifest: ExtensionManifest =
        ExtensionManifest(
            id = DetailDefaultLocalSourceId.value,
            name = "Local",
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
        CatalogScan(
                tracks =
                    listOf(
                        SourceTrack(
                            providerTrackId = "t1",
                            title = "Harbour Lights",
                            artistName = "Marlowe Fen",
                            albumTitle = "Low Tide Radio",
                            durationMs = 180_000L,
                        ),
                        SourceTrack(
                            providerTrackId = "t2",
                            title = "Night Ferry",
                            artistName = "Marlowe Fen",
                            albumTitle = "Low Tide Radio",
                            durationMs = 200_000L,
                        ),
                    ),
            )
            .right()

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
                    url = "file:///$providerTrackId.flac",
                    codec = "FLAC",
                    mimeType = "audio/flac",
                    sampleRateHz = 44_100,
                    bitrateKbps = 900,
                    bitDepth = 16,
                    fileSizeBytes = 20_000_000L,
                    quality = SourceAudioQuality.LOSSLESS,
                ),
            )
            .right()
}
