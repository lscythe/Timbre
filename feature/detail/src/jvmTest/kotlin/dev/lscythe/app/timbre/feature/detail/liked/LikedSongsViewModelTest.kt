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

package dev.lscythe.app.timbre.feature.detail.liked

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
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.data.library.DefaultLibraryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlayHistoryRepository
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
import dev.lscythe.app.timbre.feature.detail.common.DetailDefaultLocalSourceId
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

@OptIn(ExperimentalCoroutinesApi::class)
class LikedSongsViewModelTest :
    BehaviorSpec({
        Given("a library with favorited and non-favorited songs") {
            When("hydrating, sorting, searching, and playing liked songs") {
                Then("only favorited songs show and playback uses LikedSongs origin") {
                    runTest {
                        val harness = createLikedHarness()
                        harness.libraryRepository.syncSource(DetailDefaultLocalSourceId)

                        val tracks = harness.libraryRepository.observeTracks().first()
                        harness.libraryRepository.toggleFavorite(
                            tracks.first { it.title == "Zeta Pulse" }.id,
                        )
                        harness.libraryRepository.toggleFavorite(
                            tracks.first { it.title == "Alpha Glow" }.id,
                        )

                        harness.settle { it.totalSongCount == 2 }
                        harness.viewModel.uiState.value.isAllLocal shouldBe true

                        harness.viewModel.onAction(
                            LikedSongsAction.SelectSort(LikedSongSortOrder.TITLE_AZ),
                        )
                        harness.settle { it.sortOrder == LikedSongSortOrder.TITLE_AZ }
                        harness.viewModel.uiState.value.songs.map {
                            it.track.title
                        } shouldContainExactly listOf("Alpha Glow", "Zeta Pulse")

                        harness.viewModel.onAction(LikedSongsAction.UpdateSearchQuery("zeta"))
                        harness.settle { it.songs.size == 1 }
                        harness.viewModel.uiState.value.songs.first().track.title shouldBe
                            "Zeta Pulse"

                        harness.viewModel.onAction(LikedSongsAction.PlayAll)
                        advanceUntilIdle()
                        harness.playbackController.state.value.queue.origin shouldBe
                            PlaybackOrigin.LikedSongs
                    }
                }
            }
        }
    })

@OptIn(ExperimentalCoroutinesApi::class)
private class LikedSongsTestHarness(
    private val testScope: TestScope,
    val libraryRepository: LibraryRepository,
    val playbackController: PlaybackController,
    val viewModel: LikedSongsViewModel,
) {
    suspend fun settle(predicate: (LikedSongsUiState) -> Boolean) {
        repeat(60) {
            testScope.advanceUntilIdle()
            Snapshot.sendApplyNotifications()
            yield()
            if (predicate(viewModel.uiState.value)) return
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun TestScope.createLikedHarness(): LikedSongsTestHarness {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers = LikedTestDispatchers(dispatcher)
    val db = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
    val registry =
        SourceRegistry(
            builtInSources = setOf(LikedFakeSource()),
            externalExtensionLoader = NoOpExternalExtensionLoader,
            scope = backgroundScope,
        )
    val libraryRepo = DefaultLibraryRepository(db, registry, dispatchers)
    val historyRepo = DefaultPlayHistoryRepository(db, dispatchers)
    val controller =
        DefaultPlaybackController(
            engine = LikedStubAudioEngine(),
            sourceRegistry = registry,
            settingsRepository = TimbreSettingsRepository(LikedSettingsStore()),
            stores =
                PlaybackStores(
                    trackLookup = libraryRepo,
                    queueRepository = DefaultQueueRepository(db, dispatchers),
                    playHistoryStore = historyRepo,
                ),
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    val vm =
        LikedSongsViewModel(
            libraryRepository = libraryRepo,
            playHistoryRepository = historyRepo,
            playbackController = controller,
            dispatchers = dispatchers,
            localSourceId = DetailDefaultLocalSourceId,
            scope = backgroundScope,
        )
    return LikedSongsTestHarness(this, libraryRepo, controller, vm)
}

private class LikedTestDispatchers(d: CoroutineDispatcher) : AppDispatchers {
    override val main: CoroutineDispatcher = d
    override val io: CoroutineDispatcher = d
    override val default: CoroutineDispatcher = d
}

private class LikedSettingsStore : DataStore<TimbreSettings> {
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

private class LikedStubAudioEngine : PlatformAudioEngine {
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

private class LikedFakeSource : CatalogMusicSource {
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
                            providerTrackId = "l1",
                            title = "Zeta Pulse",
                            artistName = "Artist A",
                            albumTitle = "Album A",
                            durationMs = 120_000L,
                        ),
                        SourceTrack(
                            providerTrackId = "l2",
                            title = "Alpha Glow",
                            artistName = "Artist B",
                            albumTitle = "Album B",
                            durationMs = 150_000L,
                        ),
                        SourceTrack(
                            providerTrackId = "l3",
                            title = "Unliked Song",
                            artistName = "Artist C",
                            albumTitle = "Album C",
                            durationMs = 180_000L,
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
