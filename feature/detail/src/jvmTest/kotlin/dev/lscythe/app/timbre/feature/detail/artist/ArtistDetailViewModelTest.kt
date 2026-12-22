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

package dev.lscythe.app.timbre.feature.detail.artist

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
import dev.lscythe.app.timbre.core.i18n.detail_artist_bio_intro_releases_genres
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.data.library.DefaultLibraryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlayHistoryRepository
import dev.lscythe.app.timbre.data.library.DefaultSavedItemsRepository
import dev.lscythe.app.timbre.data.playback.DefaultPlaybackController
import dev.lscythe.app.timbre.data.playback.DefaultQueueRepository
import dev.lscythe.app.timbre.data.playback.PlaybackStores
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlayHistoryRepository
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
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseKind
import dev.lscythe.app.timbre.feature.detail.common.DetailDefaultLocalSourceId
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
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
class ArtistDetailViewModelTest :
    BehaviorSpec({
        Given("an artist in the local library with multiple releases and play history") {
            When("binding the artist and filtering discography") {
                Then(
                    "popular tracks, latest release, discography, related artists, and bio hydrate",
                ) {
                    runTest {
                        val harness = createArtistHarness()
                        harness.syncSampleCatalog()

                        val marlowe =
                            harness.libraryRepository.observeArtists().first().first {
                                it.name == "Marlowe Fen"
                            }
                        val tracks = harness.libraryRepository.observeTracks().first()
                        val nightFerry = tracks.first { it.title == "Night Ferry" }
                        repeat(3) { index ->
                            harness.playHistoryRepository.recordPlayEvent(
                                PlayEvent(
                                    trackId = nightFerry.id,
                                    sourceId = DetailDefaultLocalSourceId,
                                    startedAtEpochMs = 1_000L + index,
                                    playedDurationMs = 200_000L,
                                    isCompleted = true,
                                    isSkipped = false,
                                ),
                            )
                        }

                        harness.viewModel.bindArtist(marlowe.id)
                        harness.settle { state ->
                            state.isFound &&
                                state.popularTracks.firstOrNull()?.track?.title == "Night Ferry"
                        }

                        val state = harness.viewModel.uiState.value
                        state.artistName shouldBe "Marlowe Fen"
                        state.popularTracks.first().track.title shouldBe "Night Ferry"
                        state.popularTracks.first().formattedPlayCount shouldBe "3"
                        state.latestRelease.shouldNotBeNull().title shouldBe "Low Season"
                        state.latestRelease.kind shouldBe ArtistReleaseKind.SINGLE
                        state.discography shouldHaveSize 2
                        state.relatedArtists.map { it.name } shouldContainExactly
                            listOf("Ivy Calder")
                        val introSentence =
                            state.biography.summaryText
                                .shouldBeInstanceOf<UiText.Joined>()
                                .parts
                                .first()
                                .shouldBeInstanceOf<UiText.Resource>()
                        introSentence.res shouldBe
                            I18nRes.string.detail_artist_bio_intro_releases_genres
                        introSentence.args.first() shouldBe "Marlowe Fen"
                        state.biography.songCount shouldBe 7
                        state.biography.albumCount shouldBe 2

                        harness.viewModel.onAction(
                            ArtistDetailAction.SelectDiscographyFilter(DiscographyFilter.ALBUMS),
                        )
                        harness.settle { s -> s.discography.size == 1 }
                        harness.viewModel.uiState.value.discography.first().title shouldBe
                            "Low Tide Radio"

                        harness.viewModel.onAction(
                            ArtistDetailAction.SelectDiscographyFilter(
                                DiscographyFilter.SINGLES_AND_EPS,
                            ),
                        )
                        harness.settle { s ->
                            s.discography.size == 1 && s.discography.first().title == "Low Season"
                        }
                    }
                }
            }

            When("tapping Play and Follow on the Artist Detail hero") {
                Then("playback starts with Artist origin and Follow toggles state") {
                    runTest {
                        val harness = createArtistHarness()
                        harness.syncSampleCatalog()
                        val marlowe =
                            harness.libraryRepository.observeArtists().first().first {
                                it.name == "Marlowe Fen"
                            }

                        harness.viewModel.bindArtist(marlowe.id)
                        harness.settle { state ->
                            state.isFound && state.popularTracks.isNotEmpty()
                        }

                        harness.viewModel.onAction(ArtistDetailAction.PlayAll)
                        advanceUntilIdle()

                        val queue = harness.playbackController.state.value.queue
                        queue.items shouldHaveSize 7
                        queue.origin shouldBe
                            PlaybackOrigin.Artist(artistId = marlowe.id, name = "Marlowe Fen")

                        harness.viewModel.onAction(ArtistDetailAction.ToggleFollow)
                        harness.settle { state -> state.isFollowing }
                        harness.viewModel.uiState.value.isFollowing shouldBe true
                        harness.savedItemsRepository
                            .observeFollowedArtistIds()
                            .first() shouldContain harness.viewModel.uiState.value.artistId

                        harness.viewModel.onAction(ArtistDetailAction.StartArtistMix)
                        advanceUntilIdle()

                        val mixQueue = harness.playbackController.state.value.queue
                        mixQueue.items shouldHaveSize 8
                        mixQueue.origin shouldBe PlaybackOrigin.Autoplay(reason = "Marlowe Fen mix")
                    }
                }
            }

            When("binding an artist before catalog flows emit") {
                Then("uiState remains loading instead of flashing not found") {
                    runTest {
                        val harness = createArtistHarness(isCatalogDelayed = true)

                        harness.viewModel.bindArtist(ArtistId("artist_pending"))
                        advanceUntilIdle()
                        Snapshot.sendApplyNotifications()

                        harness.viewModel.uiState.value.isLoading shouldBe true
                        harness.viewModel.uiState.value.isFound shouldBe false
                    }
                }
            }

            When("play history never emits") {
                Then("artist detail still hydrates from local catalog") {
                    runTest {
                        val harness = createArtistHarness(isPlayHistorySilent = true)
                        harness.syncSampleCatalog()
                        val marlowe =
                            harness.libraryRepository.observeArtists().first().first {
                                it.name == "Marlowe Fen"
                            }

                        harness.viewModel.bindArtist(marlowe.id)
                        harness.settle { state -> !state.isLoading && state.isFound }

                        val state = harness.viewModel.uiState.value
                        state.isLoading shouldBe false
                        state.isFound shouldBe true
                        state.artistName shouldBe "Marlowe Fen"
                    }
                }
            }
        }
    })

private fun TestScope.createArtistHarness(
    isCatalogDelayed: Boolean = false,
    isPlayHistorySilent: Boolean = false,
): ArtistDetailTestHarness {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers = ArtistTestDispatchers(dispatcher)
    val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
    val source = ArtistFakeCatalogSource(ArtistSampleTracks)
    val registry =
        SourceRegistry(
            builtInSources = setOf(source),
            externalExtensionLoader = NoOpExternalExtensionLoader,
            scope = backgroundScope,
        )
    val realLibraryRepository = DefaultLibraryRepository(database, registry, dispatchers)
    val queueRepository = DefaultQueueRepository(database, dispatchers)
    val playHistoryRepository = DefaultPlayHistoryRepository(database, dispatchers)
    val settingsRepository = TimbreSettingsRepository(ArtistInMemorySettingsStore(TimbreSettings()))
    val playbackController =
        DefaultPlaybackController(
            engine = ArtistFakeAudioEngine(),
            sourceRegistry = registry,
            settingsRepository = settingsRepository,
            stores = PlaybackStores(realLibraryRepository, queueRepository, playHistoryRepository),
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    val savedItemsRepository = DefaultSavedItemsRepository(database, dispatchers)
    val viewModel =
        ArtistDetailViewModel(
            libraryRepository = resolveArtistRepo(realLibraryRepository, isCatalogDelayed),
            playHistoryRepository =
                if (isPlayHistorySilent) {
                    SilentPlayHistoryRepository(playHistoryRepository)
                } else {
                    playHistoryRepository
                },
            savedItemsRepository = savedItemsRepository,
            playbackController = playbackController,
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    return ArtistDetailTestHarness(
        this,
        realLibraryRepository,
        playHistoryRepository,
        savedItemsRepository,
        playbackController,
        viewModel,
    )
}

private class SilentPlayHistoryRepository(
    delegate: PlayHistoryRepository,
) : PlayHistoryRepository by delegate {
    override fun observeRecentPlayEvents(limit: Long): Flow<List<PlayEvent>> = emptyFlow()
}

private fun resolveArtistRepo(
    real: LibraryRepository,
    isCatalogDelayed: Boolean,
): LibraryRepository = if (isCatalogDelayed) DelayedArtistLibraryRepository(real) else real

private class DelayedArtistLibraryRepository(
    delegate: LibraryRepository,
) : LibraryRepository by delegate {
    override fun observeArtists(scope: SourceScope): Flow<List<Artist>> = emptyFlow()

    override fun observeTracks(scope: SourceScope): Flow<List<Track>> = emptyFlow()

    override fun observeAlbums(scope: SourceScope): Flow<List<Album>> = emptyFlow()
}

@OptIn(ExperimentalCoroutinesApi::class)
private class ArtistDetailTestHarness(
    private val testScope: TestScope,
    val libraryRepository: LibraryRepository,
    val playHistoryRepository: PlayHistoryRepository,
    val savedItemsRepository: SavedItemsRepository,
    val playbackController: PlaybackController,
    val viewModel: ArtistDetailViewModel,
) {
    suspend fun syncSampleCatalog() {
        libraryRepository.syncSource(DetailDefaultLocalSourceId)
        testScope.advanceUntilIdle()
    }

    suspend fun settle(predicate: (ArtistDetailUiState) -> Boolean) {
        repeat(60) {
            testScope.advanceUntilIdle()
            Snapshot.sendApplyNotifications()
            yield()
            if (predicate(viewModel.uiState.value)) return
        }
    }
}

private class ArtistTestDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}

private class ArtistInMemorySettingsStore(initial: TimbreSettings) : DataStore<TimbreSettings> {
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

private class ArtistFakeAudioEngine : PlatformAudioEngine {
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

private class ArtistFakeCatalogSource(private val tracks: List<SourceTrack>) : CatalogMusicSource {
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

private val ArtistSampleTracks: List<SourceTrack> =
    listOf(
        SourceTrack(
            providerTrackId = "mf-1",
            title = "Harbour Lights",
            artistName = "Marlowe Fen",
            albumTitle = "Low Tide Radio",
            trackNumber = 1,
            durationMs = 271_000L,
            releaseYear = 2024,
            genres = listOf("Dream Pop", "Shoegaze"),
            uri = "file:///music/harbour.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "mf-2",
            title = "Night Ferry",
            artistName = "Marlowe Fen",
            albumTitle = "Low Tide Radio",
            trackNumber = 2,
            durationMs = 310_000L,
            releaseYear = 2024,
            genres = listOf("Dream Pop"),
            uri = "file:///music/ferry.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "mf-3",
            title = "Static Bloom",
            artistName = "Marlowe Fen",
            albumTitle = "Low Tide Radio",
            trackNumber = 3,
            durationMs = 240_000L,
            releaseYear = 2024,
            genres = listOf("Shoegaze"),
            uri = "file:///music/bloom.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "mf-4",
            title = "Paper Boats",
            artistName = "Marlowe Fen",
            albumTitle = "Low Tide Radio",
            trackNumber = 4,
            durationMs = 202_000L,
            releaseYear = 2024,
            genres = listOf("Dream Pop"),
            uri = "file:///music/boats.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "mf-5",
            title = "Fog Signal",
            artistName = "Marlowe Fen",
            albumTitle = "Low Tide Radio",
            trackNumber = 5,
            durationMs = 215_000L,
            releaseYear = 2024,
            genres = listOf("Dream Pop"),
            uri = "file:///music/fog.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "mf-6",
            title = "Salt & Tape",
            artistName = "Marlowe Fen",
            albumTitle = "Low Tide Radio",
            trackNumber = 6,
            durationMs = 228_000L,
            releaseYear = 2024,
            genres = listOf("Dream Pop"),
            uri = "file:///music/salt.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "mf-7",
            title = "Low Season",
            artistName = "Marlowe Fen",
            albumTitle = "Low Season",
            trackNumber = 1,
            durationMs = 233_000L,
            releaseYear = 2025,
            genres = listOf("Dream Pop"),
            uri = "file:///music/low-season.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "ic-1",
            title = "Lanterns",
            artistName = "Ivy Calder",
            albumTitle = "Lanterns",
            trackNumber = 1,
            durationMs = 245_000L,
            releaseYear = 2024,
            genres = listOf("Dream Pop"),
            uri = "file:///music/lanterns.flac",
            mimeType = "audio/flac",
        ),
    )
