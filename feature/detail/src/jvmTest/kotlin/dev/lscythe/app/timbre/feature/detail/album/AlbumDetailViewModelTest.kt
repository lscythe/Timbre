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

package dev.lscythe.app.timbre.feature.detail.album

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
import dev.lscythe.app.timbre.core.i18n.detail_release_kind_ep
import dev.lscythe.app.timbre.core.i18n.detail_song_count_upper
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.data.library.DefaultLibraryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlayHistoryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlaylistRepository
import dev.lscythe.app.timbre.data.library.DefaultSavedItemsRepository
import dev.lscythe.app.timbre.data.playback.DefaultPlaybackController
import dev.lscythe.app.timbre.data.playback.DefaultQueueRepository
import dev.lscythe.app.timbre.data.playback.PlaybackStores
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.SavedItemsRepository
import dev.lscythe.app.timbre.domain.library.SourceScope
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
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumDetailViewModelTest :
    BehaviorSpec({
        Given("an album in the local library alongside other releases by the same artist") {
            When("binding the album") {
                Then("tracks sort by disc and track number and More by artist hydrates") {
                    runTest {
                        val harness = createAlbumHarness()
                        harness.syncSampleCatalog()

                        val album =
                            harness.libraryRepository.observeAlbums().first().first {
                                it.title == "Low Tide Radio"
                            }

                        harness.viewModel.bindAlbum(album.id)
                        harness.settle { state -> state.isFound && state.tracks.size == 3 }

                        val state = harness.viewModel.uiState.value
                        state.title shouldBe "Low Tide Radio"
                        state.artistName shouldBe "Marlowe Fen"
                        state.releaseEyebrow shouldBe
                            UiText.Joined(
                                UiText.Resource(I18nRes.string.detail_release_kind_ep),
                                UiText.Dynamic("2024"),
                            )
                        state.heroMetaLine.shouldBeInstanceOf<UiText.Joined>().parts shouldContain
                            UiText.Plural(I18nRes.plurals.detail_song_count_upper, 3, 3)
                        state.tracks.map { it.track.title } shouldContainExactly
                            listOf("Harbour Lights", "Night Ferry", "Last Bus Home")
                        state.tracks.map { it.displayNumber } shouldContainExactly listOf(1, 2, 1)
                        state.moreByArtist.map { it.title } shouldContainExactly
                            listOf("Low Season")
                        DetailDefaultLocalSourceId.value shouldBe "builtin.local"
                        state.isLocalAlbum shouldBe true
                    }
                }
            }

            When("playing, bookmarking, and starting a mix from the album") {
                Then(
                    "queue origin is Album, bookmark toggles, and album mix includes extra tracks",
                ) {
                    runTest {
                        val harness = createAlbumHarness()
                        harness.syncSampleCatalog()

                        val album =
                            harness.libraryRepository.observeAlbums().first().first {
                                it.title == "Low Tide Radio"
                            }
                        harness.viewModel.bindAlbum(album.id)
                        harness.settle { state -> state.isFound && state.tracks.size == 3 }

                        harness.viewModel.onAction(AlbumDetailAction.PlayAll)
                        advanceUntilIdle()

                        val queue = harness.playbackController.state.value.queue
                        queue.items shouldHaveSize 3
                        queue.origin shouldBe
                            PlaybackOrigin.Album(albumId = album.id, title = "Low Tide Radio")

                        harness.viewModel.onAction(AlbumDetailAction.ToggleBookmark)
                        harness.settle { state -> state.isBookmarked }
                        harness.viewModel.uiState.value.isBookmarked shouldBe true
                        harness.savedItemsRepository.observeSavedAlbumIds().first() shouldContain
                            harness.viewModel.uiState.value.albumId

                        harness.viewModel.onAction(AlbumDetailAction.StartAlbumMix)
                        advanceUntilIdle()

                        val mixQueue = harness.playbackController.state.value.queue
                        mixQueue.items shouldHaveSize 5
                        mixQueue.origin shouldBe
                            PlaybackOrigin.Autoplay(reason = "Low Tide Radio mix")
                    }
                }
            }

            When("another track is playing and Play next or Add to queue is selected") {
                Then("Play next inserts directly after current track and Add to queue appends") {
                    runTest {
                        val harness = createAlbumHarness()
                        harness.syncSampleCatalog()

                        val tracks = harness.libraryRepository.observeTracks().first()
                        val lanterns = tracks.first { it.title == "Lanterns" }
                        val lowSeason = tracks.first { it.title == "Low Season" }
                        harness.playbackController.playQueue(
                            tracks = listOf(lanterns, lowSeason),
                            startIndex = 0,
                        )
                        advanceUntilIdle()

                        val album =
                            harness.libraryRepository.observeAlbums().first().first {
                                it.title == "Low Tide Radio"
                            }
                        harness.viewModel.bindAlbum(album.id)
                        harness.settle { state -> state.isFound && state.tracks.size == 3 }

                        harness.viewModel.onAction(AlbumDetailAction.PlayNext)
                        advanceUntilIdle()

                        val tracksById = tracks.associateBy { it.id }
                        val afterPlayNext =
                            harness.playbackController.state.value.queue.items.map { item ->
                                tracksById.getValue(item.trackId).title
                            }
                        afterPlayNext shouldContainExactly
                            listOf(
                                "Lanterns",
                                "Harbour Lights",
                                "Night Ferry",
                                "Last Bus Home",
                                "Low Season",
                            )

                        harness.viewModel.onAction(AlbumDetailAction.AddToQueue)
                        advanceUntilIdle()

                        val afterAddToQueue =
                            harness.playbackController.state.value.queue.items.map { item ->
                                tracksById.getValue(item.trackId).title
                            }
                        afterAddToQueue.takeLast(3) shouldContainExactly
                            listOf("Harbour Lights", "Night Ferry", "Last Bus Home")
                    }
                }
            }

            When("binding an album before catalog flows emit") {
                Then("uiState remains loading instead of flashing not found") {
                    runTest {
                        val harness = createAlbumHarness(isCatalogDelayed = true)

                        harness.viewModel.bindAlbum(AlbumId("album_pending"))
                        advanceUntilIdle()
                        Snapshot.sendApplyNotifications()

                        harness.viewModel.uiState.value.isLoading shouldBe true
                        harness.viewModel.uiState.value.isFound shouldBe false
                    }
                }
            }
        }
    })

private fun TestScope.createAlbumHarness(
    isCatalogDelayed: Boolean = false,
): AlbumDetailTestHarness {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers = AlbumTestDispatchers(dispatcher)
    val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
    val source = AlbumFakeCatalogSource(AlbumSampleTracks)
    val registry =
        SourceRegistry(
            builtInSources = setOf(source),
            externalExtensionLoader = NoOpExternalExtensionLoader,
            scope = backgroundScope,
        )
    val realLibraryRepository = DefaultLibraryRepository(database, registry, dispatchers)
    val playlistRepository = DefaultPlaylistRepository(database, dispatchers)
    val queueRepository = DefaultQueueRepository(database, dispatchers)
    val playHistoryRepository = DefaultPlayHistoryRepository(database, dispatchers)
    val settingsRepository = TimbreSettingsRepository(AlbumInMemorySettingsStore(TimbreSettings()))
    val playbackController =
        DefaultPlaybackController(
            engine = AlbumFakeAudioEngine(),
            sourceRegistry = registry,
            settingsRepository = settingsRepository,
            stores = PlaybackStores(realLibraryRepository, queueRepository, playHistoryRepository),
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    val savedItemsRepository = DefaultSavedItemsRepository(database, dispatchers)
    val viewModel =
        AlbumDetailViewModel(
            libraryRepository = resolveAlbumRepo(realLibraryRepository, isCatalogDelayed),
            playlistRepository = playlistRepository,
            savedItemsRepository = savedItemsRepository,
            playbackController = playbackController,
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    return AlbumDetailTestHarness(
        this,
        realLibraryRepository,
        savedItemsRepository,
        playbackController,
        viewModel,
    )
}

private fun resolveAlbumRepo(
    real: LibraryRepository,
    isCatalogDelayed: Boolean,
): LibraryRepository = if (isCatalogDelayed) DelayedAlbumLibraryRepository(real) else real

private class DelayedAlbumLibraryRepository(
    delegate: LibraryRepository,
) : LibraryRepository by delegate {
    override fun observeAlbums(scope: SourceScope): Flow<List<Album>> = emptyFlow()

    override fun observeArtists(scope: SourceScope): Flow<List<Artist>> = emptyFlow()

    override fun observeTracks(scope: SourceScope): Flow<List<Track>> = emptyFlow()

    override fun observePlaylists(): Flow<List<Playlist>> = emptyFlow()
}

@OptIn(ExperimentalCoroutinesApi::class)
private class AlbumDetailTestHarness(
    private val testScope: TestScope,
    val libraryRepository: LibraryRepository,
    val savedItemsRepository: SavedItemsRepository,
    val playbackController: PlaybackController,
    val viewModel: AlbumDetailViewModel,
) {
    suspend fun syncSampleCatalog() {
        libraryRepository.syncSource(DetailDefaultLocalSourceId)
        testScope.advanceUntilIdle()
    }

    suspend fun settle(predicate: (AlbumDetailUiState) -> Boolean) {
        repeat(60) {
            testScope.advanceUntilIdle()
            Snapshot.sendApplyNotifications()
            yield()
            if (predicate(viewModel.uiState.value)) return
        }
    }
}

private class AlbumTestDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}

private class AlbumInMemorySettingsStore(initial: TimbreSettings) : DataStore<TimbreSettings> {
    private val state = MutableStateFlow(initial)
    override val data: Flow<TimbreSettings> = state

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}

private class AlbumFakeAudioEngine : PlatformAudioEngine {
    private val mutableEvents = MutableSharedFlow<AudioEngineEvent>(extraBufferCapacity = 32)
    override val events: Flow<AudioEngineEvent> = mutableEvents.asSharedFlow()
    override val capabilities: AudioDeviceCapabilities =
        AudioDeviceCapabilities(
            nativeCodecs = setOf("audio/flac", "audio/mpeg"),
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

private class AlbumFakeCatalogSource(private val tracks: List<SourceTrack>) : CatalogMusicSource {
    override val manifest: ExtensionManifest =
        ExtensionManifest(
            id = DetailDefaultLocalSourceId.value,
            name = "Fake Local",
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

    override suspend fun search(
        query: String,
        limit: Int,
    ): Either<ExtensionError, List<SourceTrack>> = tracks.take(limit).right()

    override suspend fun resolveStreams(
        providerTrackId: String,
        requestedQuality: SourceAudioQuality,
    ): Either<ExtensionError, List<StreamCandidate>> =
        listOf(
                StreamCandidate(
                    url = "file:///music/$providerTrackId.flac",
                    codec = "FLAC",
                    mimeType = "audio/flac",
                    sampleRateHz = 44_100,
                    bitrateKbps = 900,
                    bitDepth = 16,
                    fileSizeBytes = 25_000_000L,
                    quality = SourceAudioQuality.LOSSLESS,
                ),
            )
            .right()

    override suspend fun scanCatalog(): Either<ExtensionError, CatalogScan> =
        CatalogScan(tracks = tracks).right()
}

private val AlbumSampleTracks: List<SourceTrack> =
    listOf(
        SourceTrack(
            providerTrackId = "alb-3",
            title = "Last Bus Home",
            artistName = "Marlowe Fen",
            albumTitle = "Low Tide Radio",
            discNumber = 2,
            trackNumber = 1,
            durationMs = 358_000L,
            releaseYear = 2024,
            genres = listOf("Dream Pop"),
            uri = "file:///music/last-bus.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "alb-2",
            title = "Night Ferry",
            artistName = "Marlowe Fen",
            albumTitle = "Low Tide Radio",
            discNumber = 1,
            trackNumber = 2,
            durationMs = 310_000L,
            releaseYear = 2024,
            genres = listOf("Dream Pop"),
            uri = "file:///music/ferry.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "alb-1",
            title = "Harbour Lights",
            artistName = "Marlowe Fen",
            albumTitle = "Low Tide Radio",
            discNumber = 1,
            trackNumber = 1,
            durationMs = 271_000L,
            releaseYear = 2024,
            genres = listOf("Dream Pop"),
            uri = "file:///music/harbour.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "alb-4",
            title = "Low Season",
            artistName = "Marlowe Fen",
            albumTitle = "Low Season",
            discNumber = 1,
            trackNumber = 1,
            durationMs = 233_000L,
            releaseYear = 2025,
            genres = listOf("Dream Pop"),
            uri = "file:///music/low-season.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "alb-5",
            title = "Lanterns",
            artistName = "Ivy Calder",
            albumTitle = "Lanterns",
            discNumber = 1,
            trackNumber = 1,
            durationMs = 245_000L,
            releaseYear = 2024,
            genres = listOf("Dream Pop"),
            uri = "file:///music/lanterns.flac",
            mimeType = "audio/flac",
        ),
    )
