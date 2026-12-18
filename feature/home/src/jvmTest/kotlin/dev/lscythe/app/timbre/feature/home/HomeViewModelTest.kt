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

package dev.lscythe.app.timbre.feature.home

import androidx.appstate.statestore.StateStore
import androidx.compose.runtime.snapshots.Snapshot
import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.home_snackbar_no_playable_tracks
import dev.lscythe.app.timbre.core.i18n.home_snackbar_radio_upcoming
import dev.lscythe.app.timbre.core.i18n.home_snackbar_search_upcoming
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackQueue
import dev.lscythe.app.timbre.core.model.PlaybackState
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.core.ui.createInMemoryTimbreStateStore
import dev.lscythe.app.timbre.data.library.DefaultLibraryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlayHistoryRepository
import dev.lscythe.app.timbre.data.library.DefaultSavedItemsRepository
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlayHistoryRepository
import dev.lscythe.app.timbre.domain.library.SavedItemsRepository
import dev.lscythe.app.timbre.domain.library.curation.HomeAlbumFilter
import dev.lscythe.app.timbre.domain.library.curation.ListeningMood
import dev.lscythe.app.timbre.domain.library.curation.QuickPickReason
import dev.lscythe.app.timbre.domain.library.curation.TimeOfDayBucket
import dev.lscythe.app.timbre.domain.playback.AutoplayContinuation
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.extension.api.CatalogMusicSource
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest :
    BehaviorSpec({
        Given("a populated catalog at 20:00") {
            When("collecting uiState") {
                Then(
                    "resolves EVENING bucket, Liked Songs first in Speed Dial, Quick Picks, " +
                        "Daily Mixes, WIND_DOWN mood hero, Your Artists, and NEW Albums",
                ) {
                    runTest {
                        val harness = createPopulatedHarness(this)

                        val state = harness.viewModel.uiState.value
                        state.isLoading shouldBe false
                        state.isCatalogEmpty shouldBe false
                        state.timeOfDayBucket shouldBe TimeOfDayBucket.EVENING
                        state.speedDial.first() shouldBe SpeedDialTileUi.LikedSongs(trackCount = 1)
                        state.quickPicks.shouldNotBeEmpty()
                        state.quickPicks.first().reason shouldBe QuickPickReason.ON_REPEAT
                        state.dailyMixes.shouldNotBeEmpty()
                        val mood = state.suggestedMood.shouldNotBeNull()
                        mood.bucket shouldBe TimeOfDayBucket.EVENING
                        mood.mood shouldBe ListeningMood.WIND_DOWN
                        state.yourArtists.shouldNotBeEmpty()
                        state.selectedAlbumFilter shouldBe HomeAlbumFilter.NEW
                        state.albums.shouldNotBeEmpty()
                    }
                }
            }

            When("onSelectAlbumFilter(HomeAlbumFilter.SAVED) is called") {
                Then("persists to HomeAlbumFilterKey in StateStore and filters albums to saved") {
                    runTest {
                        val harness = createPopulatedHarness(this)
                        val targetAlbum =
                            harness.viewModel.uiState.value.albums.first {
                                it.title == "Dusk Sessions"
                            }
                        harness.savedItemsRepository.toggleSavedAlbum(targetAlbum.id)
                        harness.settleUiState { true }

                        harness.viewModel.onSelectAlbumFilter(HomeAlbumFilter.SAVED)
                        harness.settleUiState { state ->
                            state.selectedAlbumFilter == HomeAlbumFilter.SAVED &&
                                state.albums.size == 1 &&
                                state.albums.single().id == targetAlbum.id
                        }

                        harness.stateStore.getState(HomeAlbumFilterKey).value shouldBe
                            HomeAlbumFilter.SAVED.name
                        harness.viewModel.uiState.value.selectedAlbumFilter shouldBe
                            HomeAlbumFilter.SAVED
                        harness.viewModel.uiState.value.albums
                            .map { it.id }
                            .shouldContainExactly(targetAlbum.id)
                    }
                }
            }

            When("onCycleMood() is called") {
                Then(
                    "increments HomeMoodOffsetKey and rotates suggestedMood from WIND_DOWN to CALM",
                ) {
                    runTest {
                        val harness = createPopulatedHarness(this)
                        harness.viewModel.uiState.value.suggestedMood?.mood shouldBe
                            ListeningMood.WIND_DOWN

                        harness.viewModel.onCycleMood()
                        harness.settleUiState { state ->
                            state.suggestedMood?.mood == ListeningMood.CALM
                        }

                        harness.stateStore.getState(HomeMoodOffsetKey).value shouldBe 1
                        harness.viewModel.uiState.value.suggestedMood?.mood shouldBe
                            ListeningMood.CALM
                    }
                }
            }

            When("playback actions are invoked from Home shelves") {
                Then(
                    "invokes playbackController.playQueue with expected tracks, startIndex, " +
                        "and PlaybackOrigin",
                ) {
                    runTest {
                        val harness = createPopulatedHarness(this)
                        val state = harness.viewModel.uiState.value

                        val secondQuickPick = state.quickPicks[1]
                        harness.viewModel.onPlayQuickPick(secondQuickPick.track.id)
                        val quickPickCall = harness.playbackController.recordedCalls.last()
                        quickPickCall.tracks.map { it.id } shouldBe
                            state.quickPicks.map { it.track.id }
                        quickPickCall.startIndex shouldBe 1
                        quickPickCall.origin shouldBe PlaybackOrigin.QuickPicks

                        harness.settleUiState { ui ->
                            ui.currentlyPlayingTrackId == secondQuickPick.track.id &&
                                ui.isPlaybackActive
                        }
                        harness.viewModel.uiState.value.currentlyPlayingTrackId shouldBe
                            secondQuickPick.track.id
                        harness.viewModel.uiState.value.isPlaybackActive shouldBe true

                        harness.viewModel.onPlayAllQuickPicks()
                        val playAllCall = harness.playbackController.recordedCalls.last()
                        playAllCall.tracks.map { it.id } shouldBe
                            state.quickPicks.map { it.track.id }
                        playAllCall.startIndex shouldBe 0
                        playAllCall.origin shouldBe PlaybackOrigin.QuickPicks

                        val firstMix = state.dailyMixes.first()
                        harness.viewModel.onPlayDailyMix(firstMix.id)
                        val mixCall = harness.playbackController.recordedCalls.last()
                        mixCall.tracks.size shouldBe firstMix.trackCount
                        mixCall.startIndex shouldBe 0
                        mixCall.origin shouldBe
                            PlaybackOrigin.Playlist(
                                playlistId = PlaylistId(firstMix.id),
                                name = firstMix.indexLabel,
                            )

                        harness.viewModel.onPlaySuggestedMood()
                        val moodCall = harness.playbackController.recordedCalls.last()
                        moodCall.tracks.size shouldBe
                            state.suggestedMood.shouldNotBeNull().trackCount
                        moodCall.startIndex shouldBe 0
                        moodCall.origin.shouldBeInstanceOf<PlaybackOrigin.Autoplay>()

                        val album = state.albums.first { it.title == "Dusk Sessions" }
                        harness.viewModel.onPlayAlbum(album)
                        val albumCall = harness.playbackController.recordedCalls.last()
                        albumCall.tracks.shouldNotBeEmpty()
                        albumCall.tracks.all { it.albumId == album.id } shouldBe true
                        albumCall.startIndex shouldBe 0
                        albumCall.origin shouldBe
                            PlaybackOrigin.Album(albumId = album.id, title = album.title)
                    }
                }
            }

            When("onSearchClick and onLiveRadioClick are called") {
                Then("emits HomeEffect.ShowMessage with matching upcoming string resources") {
                    runTest {
                        val harness = createPopulatedHarness(this)
                        val collected = mutableListOf<HomeEffect>()
                        val job =
                            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                                harness.viewModel.effects.collect { effect -> collected += effect }
                            }

                        harness.viewModel.onSearchClick()
                        harness.viewModel.onLiveRadioClick()
                        advanceUntilIdle()

                        collected.shouldContainExactly(
                            HomeEffect.ShowMessage(
                                UiText.Resource(I18nRes.string.home_snackbar_search_upcoming),
                            ),
                            HomeEffect.ShowMessage(
                                UiText.Resource(I18nRes.string.home_snackbar_radio_upcoming),
                            ),
                        )
                        job.cancel()
                    }
                }
            }
        }

        Given("an empty catalog") {
            When("invoking play all quick picks") {
                Then("marks catalog empty and emits no playable tracks snackbar") {
                    runTest {
                        val harness = createHarness(tracks = emptyList())
                        harness.settleUiState { state -> !state.isLoading && state.isCatalogEmpty }

                        val collected = mutableListOf<HomeEffect>()
                        val job =
                            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                                harness.viewModel.effects.collect { effect -> collected += effect }
                            }

                        harness.viewModel.onPlayAllQuickPicks()
                        advanceUntilIdle()

                        harness.viewModel.uiState.value.isCatalogEmpty shouldBe true
                        collected.shouldContainExactly(
                            HomeEffect.ShowMessage(
                                UiText.Resource(I18nRes.string.home_snackbar_no_playable_tracks),
                            ),
                        )
                        job.cancel()
                    }
                }
            }
        }
    })

private const val MAX_SETTLE_ITERATIONS = 50
private const val FIXED_EVENING_HOUR = 20
private const val FIXED_NOW_EPOCH_MS = 1_760_000_000_000L
private const val ONE_DAY_MS = 86_400_000L
private val TestLocalSourceId = SourceId("builtin.local")

private val SampleHomeTracks =
    listOf(
        SourceTrack(
            providerTrackId = "home-1",
            title = "Quiet Harbor",
            artistName = "Kiasmos",
            albumTitle = "Dusk Sessions",
            trackNumber = 1,
            discNumber = 1,
            durationMs = 240_000L,
            releaseYear = 2024,
            artworkUri = "file:///art/dusk.jpg",
            genres = listOf("Ambient", "Chill"),
            uri = "file:///music/quiet-harbor.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "home-2",
            title = "Soft Static",
            artistName = "Kiasmos",
            albumTitle = "Dusk Sessions",
            trackNumber = 2,
            discNumber = 1,
            durationMs = 215_000L,
            releaseYear = 2024,
            artworkUri = "file:///art/dusk.jpg",
            genres = listOf("Ambient", "Downtempo"),
            uri = "file:///music/soft-static.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "home-3",
            title = "Nocturne in Glass",
            artistName = "Nils Frahm",
            albumTitle = "Spaces",
            trackNumber = 1,
            discNumber = 1,
            durationMs = 310_000L,
            releaseYear = 2023,
            artworkUri = "file:///art/spaces.jpg",
            genres = listOf("Classical", "Piano"),
            uri = "file:///music/nocturne.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "home-4",
            title = "Lantern Walk",
            artistName = "Bonobo",
            albumTitle = "Fragments",
            trackNumber = 3,
            discNumber = 1,
            durationMs = 260_000L,
            releaseYear = 2022,
            artworkUri = "file:///art/fragments.jpg",
            genres = listOf("Ambient", "Electronic"),
            uri = "file:///music/lantern-walk.flac",
            mimeType = "audio/flac",
        ),
    )

private data class RecordedPlayQueueCall(
    val tracks: List<Track>,
    val startIndex: Int,
    val origin: PlaybackOrigin,
)

@OptIn(ExperimentalCoroutinesApi::class)
private data class HomeTestHarness(
    private val testScope: TestScope,
    val stateStore: StateStore,
    val libraryRepository: LibraryRepository,
    val playHistoryRepository: PlayHistoryRepository,
    val savedItemsRepository: SavedItemsRepository,
    val playbackController: RecordingPlaybackController,
    val viewModel: HomeViewModel,
) {
    suspend fun settleUiState(predicate: (HomeUiState) -> Boolean) {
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

@OptIn(ExperimentalCoroutinesApi::class)
private suspend fun createPopulatedHarness(testScope: TestScope): HomeTestHarness {
    val harness = testScope.createHarness(tracks = SampleHomeTracks)
    harness.libraryRepository.syncSource(TestLocalSourceId)
    val tracks =
        harness.libraryRepository.observeTracks().first { it.size == SampleHomeTracks.size }
    val favoriteTrack = tracks.first { it.title == "Quiet Harbor" }
    harness.libraryRepository.toggleFavorite(favoriteTrack.id)
    harness.playHistoryRepository.recordPlayEvent(
        PlayEvent(
            trackId = favoriteTrack.id,
            sourceId = TestLocalSourceId,
            startedAtEpochMs = FIXED_NOW_EPOCH_MS - ONE_DAY_MS,
            playedDurationMs = 240_000L,
            isCompleted = true,
            isSkipped = false,
        ),
    )
    harness.playHistoryRepository.recordPlayEvent(
        PlayEvent(
            trackId = favoriteTrack.id,
            sourceId = TestLocalSourceId,
            startedAtEpochMs = FIXED_NOW_EPOCH_MS - ONE_DAY_MS * 2,
            playedDurationMs = 240_000L,
            isCompleted = true,
            isSkipped = false,
        ),
    )
    harness.settleUiState { state ->
        !state.isLoading &&
            state.speedDial.firstOrNull() is SpeedDialTileUi.LikedSongs &&
            state.quickPicks.firstOrNull()?.reason == QuickPickReason.ON_REPEAT
    }
    return harness
}

private fun fixedTimeProvider(nowEpochMs: Long, localHour: Int) =
    object : LocalTimeProvider {
        override fun nowEpochMs(): Long = nowEpochMs

        override fun localHourAt(epochMs: Long): Int = localHour

        override fun localDayKey(epochMs: Long): Long = epochMs / ONE_DAY_MS

        override fun startOfLocalDayEpochMs(epochMs: Long): Long = epochMs / ONE_DAY_MS * ONE_DAY_MS

        override fun millisUntilNextHour(epochMs: Long): Long = 3_600_000L
    }

@OptIn(ExperimentalCoroutinesApi::class)
private fun TestScope.createHarness(
    tracks: List<SourceTrack>,
    localHour: Int = FIXED_EVENING_HOUR,
    nowEpochMs: Long = FIXED_NOW_EPOCH_MS,
): HomeTestHarness {
    val dispatchers = createTestDispatchers()
    val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
    val sourceRegistry =
        SourceRegistry(
            builtInSources = setOf(fakeCatalogSource(tracks)),
            externalExtensionLoader = NoOpExternalExtensionLoader,
            scope = backgroundScope,
        )
    val libraryRepository =
        DefaultLibraryRepository(
            database = database,
            sourceRegistry = sourceRegistry,
            dispatchers = dispatchers,
            clockEpochMs = { nowEpochMs },
        )
    val playHistoryRepository = DefaultPlayHistoryRepository(database, dispatchers)
    val savedItemsRepository =
        DefaultSavedItemsRepository(database, dispatchers, clockEpochMs = { nowEpochMs })
    val repositories =
        HomeRepositories(
            library = libraryRepository,
            playHistory = playHistoryRepository,
            savedItems = savedItemsRepository,
        )
    val playbackController = RecordingPlaybackController()
    val stateStore = createInMemoryTimbreStateStore()
    val timeProvider = fixedTimeProvider(nowEpochMs, localHour)
    val viewModel =
        HomeViewModel(
            stateStore = stateStore,
            repositories = repositories,
            playbackController = playbackController,
            dispatchers = dispatchers,
            localTimeProvider = timeProvider,
            localSourceId = TestLocalSourceId,
            clockTicks = flowOf(nowEpochMs),
            scope = backgroundScope,
        )
    return HomeTestHarness(
        testScope = this,
        stateStore = stateStore,
        libraryRepository = libraryRepository,
        playHistoryRepository = playHistoryRepository,
        savedItemsRepository = savedItemsRepository,
        playbackController = playbackController,
        viewModel = viewModel,
    )
}

private fun fakeCatalogSource(tracks: List<SourceTrack>): CatalogMusicSource =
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
            CatalogScan(tracks).right()

        override suspend fun search(
            query: String,
            limit: Int,
        ): Either<ExtensionError, List<SourceTrack>> = emptyList<SourceTrack>().right()

        override suspend fun resolveStreams(
            providerTrackId: String,
            requestedQuality: SourceAudioQuality,
        ): Either<ExtensionError, List<StreamCandidate>> = emptyList<StreamCandidate>().right()
    }

private class RecordingPlaybackController : PlaybackController {
    private val mutableState = MutableStateFlow(PlaybackState())
    private val mutableQueuePlayRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 8)

    val recordedCalls: MutableList<RecordedPlayQueueCall> = mutableListOf()

    override val state: StateFlow<PlaybackState> = mutableState.asStateFlow()
    override val errors: Flow<AppError.Playback> = emptyFlow()
    override val queuePlayRequests: SharedFlow<Unit> = mutableQueuePlayRequests.asSharedFlow()
    override var autoplayProvider: (() -> AutoplayContinuation?)? = null

    override fun playQueue(tracks: List<Track>, startIndex: Int, origin: PlaybackOrigin) {
        recordedCalls += RecordedPlayQueueCall(tracks, startIndex, origin)
        val current = tracks.getOrNull(startIndex)
        mutableState.value =
            PlaybackState(
                status = if (current != null) PlaybackStatus.PLAYING else PlaybackStatus.IDLE,
                currentTrack = current,
                queue = PlaybackQueue(currentIndex = startIndex, origin = origin),
            )
    }

    override fun skipNext() = Unit

    override fun skipPrevious() = Unit

    override suspend fun restoreSavedQueue() = Unit

    override fun play() = Unit

    override fun pause() = Unit

    override fun togglePlayPause() = Unit

    override fun seekTo(positionMs: Long) = Unit

    override fun stop() = Unit

    override fun jumpToQueueIndex(index: Int) = Unit

    override fun enqueueTracks(tracks: List<Track>, playNext: Boolean) = Unit

    override fun playNext(track: Track) = Unit

    override fun moveQueueItem(fromIndex: Int, toIndex: Int) = Unit

    override fun removeFromQueue(index: Int) = Unit

    override fun setRepeatMode(mode: RepeatMode) = Unit

    override fun cycleRepeatMode() = Unit

    override fun toggleShuffle() = Unit
}
