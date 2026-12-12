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

package dev.lscythe.app.timbre.feature.detail.artist.catalog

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
import dev.lscythe.app.timbre.extension.api.CatalogMusicSource
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import dev.lscythe.app.timbre.feature.detail.artist.DiscographyFilter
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
class ArtistCatalogViewModelTest :
    BehaviorSpec({
        Given("an artist with multiple songs and releases in the local library") {
            When("sorting, filtering liked songs, searching, and filtering discography") {
                Then("songs and releases update deterministically and detect local source") {
                    runTest {
                        val harness = createCatalogHarness()
                        harness.syncCatalog()

                        val artist =
                            harness.libraryRepository.observeArtists().first().first {
                                it.name == "Marlowe Fen"
                            }
                        val favourite =
                            harness.libraryRepository.observeTracks().first().first {
                                it.title == "Harbour Lights"
                            }
                        harness.libraryRepository.toggleFavorite(favourite.id)

                        harness.viewModel.bindArtist(artist.id)
                        harness.settle { it.isFound && it.totalSongCount == 4 }

                        val initial = harness.viewModel.uiState.value
                        initial.isAllLocal shouldBe true
                        initial.totalReleaseCount shouldBe 2
                        initial.likedSongCount shouldBe 1

                        harness.viewModel.onAction(
                            ArtistCatalogAction.SelectSongSort(ArtistSongSortOrder.TITLE_AZ),
                        )
                        harness.settle { it.songSortOrder == ArtistSongSortOrder.TITLE_AZ }
                        harness.viewModel.uiState.value.songs.map {
                            it.track.title
                        } shouldContainExactly
                            listOf("Afterglow", "Harbour Lights", "Low Season", "Night Ferry")

                        harness.viewModel.onAction(ArtistCatalogAction.ToggleLikedOnly)
                        harness.settle { it.isLikedOnly && it.songs.size == 1 }
                        harness.viewModel.uiState.value.songs.map {
                            it.track.title
                        } shouldContainExactly listOf("Harbour Lights")

                        harness.viewModel.onAction(
                            ArtistCatalogAction.SelectDiscographyFilter(
                                DiscographyFilter.SINGLES_AND_EPS,
                            ),
                        )
                        harness.settle { it.discographyFilter == DiscographyFilter.SINGLES_AND_EPS }
                        harness.viewModel.uiState.value.releases.size shouldBe 2
                    }
                }
            }
        }
    })

@OptIn(ExperimentalCoroutinesApi::class)
private class ArtistCatalogTestHarness(
    private val testScope: TestScope,
    val libraryRepository: LibraryRepository,
    val viewModel: ArtistCatalogViewModel,
) {
    suspend fun syncCatalog() {
        libraryRepository.syncSource(DetailDefaultLocalSourceId)
    }

    suspend fun settle(predicate: (ArtistCatalogUiState) -> Boolean) {
        repeat(60) {
            testScope.advanceUntilIdle()
            Snapshot.sendApplyNotifications()
            yield()
            if (predicate(viewModel.uiState.value)) return
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun TestScope.createCatalogHarness(): ArtistCatalogTestHarness {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers = CatalogTestDispatchers(dispatcher)
    val db = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
    val registry =
        SourceRegistry(
            builtInSources = setOf(CatalogFakeSource()),
            externalExtensionLoader = NoOpExternalExtensionLoader,
            scope = backgroundScope,
        )
    val libraryRepo = DefaultLibraryRepository(db, registry, dispatchers)
    val historyRepo = DefaultPlayHistoryRepository(db, dispatchers)
    val controller =
        DefaultPlaybackController(
            engine = CatalogStubAudioEngine(),
            sourceRegistry = registry,
            settingsRepository = TimbreSettingsRepository(CatalogInMemorySettingsStore()),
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
        ArtistCatalogViewModel(
            libraryRepository = libraryRepo,
            playHistoryRepository = historyRepo,
            playbackController = controller,
            dispatchers = dispatchers,
            localSourceId = DetailDefaultLocalSourceId,
            scope = backgroundScope,
        )
    return ArtistCatalogTestHarness(this, libraryRepo, vm)
}

private class CatalogTestDispatchers(d: CoroutineDispatcher) : AppDispatchers {
    override val main: CoroutineDispatcher = d
    override val io: CoroutineDispatcher = d
    override val default: CoroutineDispatcher = d
}

private class CatalogInMemorySettingsStore : DataStore<TimbreSettings> {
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

private class CatalogStubAudioEngine : PlatformAudioEngine {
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

private class CatalogFakeSource : CatalogMusicSource {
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
                        sampleSourceTrack("t1", "Harbour Lights", "Low Tide Radio", 2024, 1),
                        sampleSourceTrack("t2", "Night Ferry", "Low Tide Radio", 2024, 2),
                        sampleSourceTrack("t3", "Afterglow", "Low Tide Radio", 2024, 3),
                        sampleSourceTrack("t4", "Low Season", "Low Season", 2025, 1),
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

private fun sampleSourceTrack(
    id: String,
    title: String,
    album: String,
    year: Int,
    number: Int,
): SourceTrack =
    SourceTrack(
        providerTrackId = id,
        title = title,
        artistName = "Marlowe Fen",
        albumTitle = album,
        durationMs = 180_000L,
        trackNumber = number,
        releaseYear = year,
        genres = listOf("Indie"),
    )
