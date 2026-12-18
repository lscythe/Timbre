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

package dev.lscythe.app.timbre.feature.detail.playlist

import androidx.compose.runtime.snapshots.Snapshot
import androidx.datastore.core.DataStore
import arrow.core.Either
import arrow.core.getOrElse
import arrow.core.right
import dev.lscythe.app.timbre.core.audio.AudioEngineEvent
import dev.lscythe.app.timbre.core.audio.PlatformAudioEngine
import dev.lscythe.app.timbre.core.audio.ResolvedAudioStream
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.common.LocalTimeProvider
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_song_count_upper
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.data.library.DefaultLibraryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlayHistoryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlaylistRepository
import dev.lscythe.app.timbre.data.playback.DefaultPlaybackController
import dev.lscythe.app.timbre.data.playback.DefaultQueueRepository
import dev.lscythe.app.timbre.data.playback.PlaybackStores
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.PlaylistRepository
import dev.lscythe.app.timbre.domain.library.SourceScope
import dev.lscythe.app.timbre.domain.library.curation.DailyMix
import dev.lscythe.app.timbre.domain.library.curation.HomeCurationEngine
import dev.lscythe.app.timbre.domain.library.curation.HomeCurationInput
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistDetailViewModelTest :
    BehaviorSpec({
        Given("a local playlist with library songs") {
            When("adding songs, filtering by subgenre, sorting, and editing metadata") {
                Then("playlist hydrates, filters, sorts, and persists edits") {
                    runTest {
                        val harness = createPlaylistHarness()
                        harness.syncSampleCatalog()
                        val playlistId =
                            harness.libraryRepository
                                .createPlaylist(
                                    name = "Wall of Fuzz",
                                    primaryGenre = "Rock",
                                    subgenre = "Shoegaze",
                                )
                                .getOrElse { error("Failed to create test playlist") }

                        val allTracks = harness.libraryRepository.observeTracks().first()
                        val undertow = allTracks.first { it.title == "Undertow" }
                        val slowBloom = allTracks.first { it.title == "Slow Bloom" }
                        val lanterns = allTracks.first { it.title == "Lanterns" }

                        harness.viewModel.bindPlaylist(playlistId)
                        harness.settle { it.isFound }

                        harness.viewModel.onAction(
                            PlaylistDetailAction.AddTracks(
                                listOf(undertow.id, slowBloom.id, lanterns.id),
                            ),
                        )
                        harness.settle { it.totalTrackCount == 3 }

                        val state = harness.viewModel.uiState.value
                        state.name shouldBe "Wall of Fuzz"
                        val heroMetaParts =
                            state.heroMetaLine.shouldBeInstanceOf<UiText.Joined>().parts
                        heroMetaParts shouldContain UiText.Dynamic("ROCK › SHOEGAZE")
                        heroMetaParts[1].shouldBeInstanceOf<UiText.Joined>().parts shouldContain
                            UiText.Plural(I18nRes.plurals.detail_song_count_upper, 3, 3)
                        state.tracks.map { it.track.title } shouldContainExactly
                            listOf("Undertow", "Slow Bloom", "Lanterns")
                        state.availableSubgenres shouldContain "SHOEGAZE"

                        harness.viewModel.onAction(PlaylistDetailAction.SelectSubgenre("SHOEGAZE"))
                        harness.settle { it.tracks.size == 2 }
                        harness.viewModel.uiState.value.tracks.map {
                            it.track.title
                        } shouldContainExactly listOf("Undertow", "Slow Bloom")

                        harness.viewModel.onAction(PlaylistDetailAction.SelectSubgenre(null))
                        harness.settle { it.tracks.size == 3 }
                        harness.viewModel.onAction(
                            PlaylistDetailAction.MoveTrack(fromIndex = 2, toIndex = 0),
                        )
                        harness.settle { state ->
                            state.tracks.map { row -> row.track.title } ==
                                listOf("Lanterns", "Undertow", "Slow Bloom")
                        }

                        harness.viewModel.onAction(
                            PlaylistDetailAction.SelectSortOrder(PlaylistSortOrder.TITLE_AZ),
                        )
                        harness.settle { state ->
                            state.sortOrder == PlaylistSortOrder.TITLE_AZ &&
                                state.tracks.map { row -> row.track.title } ==
                                    listOf("Lanterns", "Slow Bloom", "Undertow")
                        }

                        harness.viewModel.onAction(
                            PlaylistDetailAction.SelectSortOrder(PlaylistSortOrder.CUSTOM_ORDER),
                        )
                        harness.settle { state ->
                            state.sortOrder == PlaylistSortOrder.CUSTOM_ORDER &&
                                state.tracks.map { row -> row.track.title } ==
                                    listOf("Lanterns", "Undertow", "Slow Bloom")
                        }

                        harness.viewModel.onAction(PlaylistDetailAction.RemoveTrack(slowBloom.id))
                        harness.settle { it.totalTrackCount == 2 }
                        harness.viewModel.uiState.value.tracks.map {
                            it.track.title
                        } shouldContainExactly listOf("Lanterns", "Undertow")

                        harness.viewModel.onAction(
                            PlaylistDetailAction.EditPlaylist(
                                name = "Wall of Fuzz II",
                                primaryGenre = "Indie",
                                subgenre = "Dream Pop",
                            ),
                        )
                        harness.settle { it.name == "Wall of Fuzz II" }
                        harness.viewModel.uiState.value.heroMetaLine
                            .shouldBeInstanceOf<UiText.Joined>()
                            .parts shouldContain UiText.Dynamic("INDIE › DREAM POP")
                    }
                }
            }

            When("playing, enqueuing play next / add to queue, and deleting the playlist") {
                Then("queue operations succeed and deletion removes the playlist") {
                    runTest {
                        val harness = createPlaylistHarness()
                        harness.syncSampleCatalog()
                        val playlistId =
                            harness.libraryRepository
                                .createPlaylist(name = "Wall of Fuzz")
                                .getOrElse { error("Failed to create test playlist") }

                        val allTracks = harness.libraryRepository.observeTracks().first()
                        val undertow = allTracks.first { it.title == "Undertow" }
                        val slowBloom = allTracks.first { it.title == "Slow Bloom" }
                        val lanterns = allTracks.first { it.title == "Lanterns" }
                        harness.playlistRepository.addTracksToPlaylist(
                            playlistId = playlistId,
                            trackIds = listOf(undertow.id, slowBloom.id),
                        )

                        harness.viewModel.bindPlaylist(playlistId)
                        harness.settle { it.isFound && it.tracks.size == 2 }

                        harness.viewModel.onAction(PlaylistDetailAction.PlayAll)
                        advanceUntilIdle()
                        val queue = harness.playbackController.state.value.queue
                        queue.items shouldHaveSize 2
                        queue.origin shouldBe
                            PlaybackOrigin.Playlist(
                                playlistId = playlistId,
                                name = "Wall of Fuzz",
                            )

                        harness.playbackController.playQueue(tracks = listOf(lanterns))
                        advanceUntilIdle()
                        harness.viewModel.onAction(PlaylistDetailAction.PlayNext)
                        advanceUntilIdle()
                        val tracksById = allTracks.associateBy { it.id }
                        harness.playbackController.state.value.queue.items.map { item ->
                            tracksById.getValue(item.trackId).title
                        } shouldContainExactly listOf("Lanterns", "Undertow", "Slow Bloom")

                        harness.viewModel.onAction(PlaylistDetailAction.AddToQueue)
                        advanceUntilIdle()
                        harness.playbackController.state.value.queue.items shouldHaveSize 5

                        harness.viewModel.onAction(PlaylistDetailAction.DeletePlaylist)
                        harness.settle { !it.isFound }
                        harness.libraryRepository.observePlaylists().first() shouldHaveSize 0
                    }
                }
            }

            When("the selected subgenre's last songs are removed") {
                Then("Play all plays the songs the screen falls back to") {
                    runTest {
                        val harness = createPlaylistHarness()
                        harness.syncSampleCatalog()
                        val playlistId =
                            harness.libraryRepository
                                .createPlaylist(name = "Wall of Fuzz")
                                .getOrElse { error("Failed to create test playlist") }
                        val allTracks = harness.libraryRepository.observeTracks().first()
                        val undertow = allTracks.first { it.title == "Undertow" }
                        val slowBloom = allTracks.first { it.title == "Slow Bloom" }
                        val lanterns = allTracks.first { it.title == "Lanterns" }
                        harness.playlistRepository.addTracksToPlaylist(
                            playlistId = playlistId,
                            trackIds = listOf(undertow.id, slowBloom.id, lanterns.id),
                        )
                        harness.viewModel.bindPlaylist(playlistId)
                        harness.settle { it.tracks.size == 3 }

                        harness.viewModel.onAction(PlaylistDetailAction.SelectSubgenre("SHOEGAZE"))
                        harness.settle { it.tracks.size == 2 }
                        harness.viewModel.onAction(PlaylistDetailAction.RemoveTrack(undertow.id))
                        harness.viewModel.onAction(PlaylistDetailAction.RemoveTrack(slowBloom.id))
                        harness.settle { it.totalTrackCount == 1 && it.selectedSubgenre == null }

                        harness.viewModel.onAction(PlaylistDetailAction.PlayAll)
                        advanceUntilIdle()

                        harness.playbackController.state.value.currentTrack?.id shouldBe lanterns.id
                    }
                }
            }
        }

        Given("persisted playlists") {
            When("binding a smart playlist and a regular playlist") {
                Then("only the regular playlist is editable") {
                    runTest {
                        val database = createInMemoryDatabase()
                        val harness = createPlaylistHarness(database = database)
                        harness.syncSampleCatalog()
                        val smartPlaylistId = PlaylistId("smart_late_night")
                        database.insertSmartPlaylist(smartPlaylistId, "Late Night Smart")
                        val regularPlaylistId =
                            harness.libraryRepository.createPlaylist(name = "Regular").getOrElse {
                                error("Failed to create test playlist")
                            }

                        harness.viewModel.bindPlaylist(smartPlaylistId)
                        harness.settle { it.isFound }
                        harness.viewModel.uiState.value.isEditable shouldBe false

                        harness.viewModel.bindPlaylist(regularPlaylistId)
                        harness.settle { it.isFound && it.name == "Regular" }
                        harness.viewModel.uiState.value.isEditable shouldBe true
                    }
                }
            }
        }

        Given("a Daily Mix destination opened from Home before the catalog has emitted") {
            When("binding the Daily Mix ID") {
                Then("never reports not found while the catalog is still loading") {
                    runTest {
                        val harness = createPlaylistHarness(catalogEmitDelayMs = 100L)
                        harness.syncSampleCatalog()
                        val homeMixId = harness.firstHomeDailyMixId()

                        harness.viewModel.bindPlaylist(PlaylistId(homeMixId))
                        val states = harness.statesUntil { it.isFound && it.totalTrackCount > 0 }

                        states.last().isFound shouldBe true
                        states.filter { !it.isLoading && !it.isFound } shouldHaveSize 0
                    }
                }
            }
        }

        Given("a generated Daily Mix playlist destination") {
            When("binding a Home Daily Mix ID against a synced catalog") {
                Then(
                    "matches HomeCurationEngine tracks, stays stable on same-day plays, and plays",
                ) {
                    runTest {
                        val harness = createPlaylistHarness()
                        harness.syncSampleCatalog()
                        val allTracks = harness.libraryRepository.observeTracks().first()
                        val now = PlaylistTestTimeProvider.nowEpochMs()
                        val homeMix =
                            HomeCurationEngine.buildHomeFeed(
                                    HomeCurationInput(
                                        tracks = allTracks,
                                        nowEpochMs = now,
                                        localHour = PlaylistTestTimeProvider.localHour(),
                                        localDayKey = PlaylistTestTimeProvider.localDayKey(now),
                                        startOfLocalDayEpochMs =
                                            PlaylistTestTimeProvider.startOfLocalDayEpochMs(now),
                                        localHourOf = PlaylistTestTimeProvider::localHourAt,
                                    ),
                                )
                                .dailyMixes
                                .first()

                        harness.viewModel.bindPlaylist(PlaylistId(homeMix.id))
                        harness.settle { it.isFound && it.totalTrackCount > 0 }

                        val state = harness.viewModel.uiState.value
                        state.isFound shouldBe true
                        state.isEditable shouldBe false
                        state.name shouldBe "MIX 01"
                        state.tracks.map { it.track.id } shouldContainExactly homeMix.trackIds

                        harness.playHistoryRepository.recordPlayEvent(
                            PlayEvent(
                                trackId = state.tracks.last().track.id,
                                sourceId = DetailDefaultLocalSourceId,
                                startedAtEpochMs = now + 60_000L,
                                playedDurationMs = 120_000L,
                                isCompleted = true,
                                isSkipped = false,
                            ),
                        )
                        advanceUntilIdle()
                        harness.viewModel.uiState.value.tracks.map {
                            it.track.id
                        } shouldContainExactly homeMix.trackIds

                        harness.viewModel.onAction(PlaylistDetailAction.PlayAll)
                        advanceUntilIdle()

                        harness.playbackController.state.value.currentTrack?.id shouldBe
                            state.tracks.first().track.id
                    }
                }
            }

            When("the clock crosses local midnight while the Daily Mix is open") {
                Then("the mix is rebuilt for the new day") {
                    runTest {
                        val dayOneStart = PlaylistTestTimeProvider.nowEpochMs()
                        val timeProvider = MutablePlaylistTimeProvider(dayOneStart)
                        val ticks = MutableStateFlow(dayOneStart)
                        val harness =
                            createPlaylistHarness(timeProvider = timeProvider, clockTicks = ticks)
                        harness.syncSampleCatalog()
                        val allTracks = harness.libraryRepository.observeTracks().first()
                        val dayOneMix = dailyMixAt(allTracks, timeProvider, dayOneStart)
                        val nextDayNow =
                            (1..30)
                                .map { dayOffset -> dayOneStart + dayOffset * PLAYLIST_TEST_DAY_MS }
                                .first { candidate ->
                                    dailyMixAt(allTracks, timeProvider, candidate).trackIds !=
                                        dayOneMix.trackIds
                                }
                        val dayTwoMix = dailyMixAt(allTracks, timeProvider, nextDayNow)

                        harness.viewModel.bindPlaylist(PlaylistId(dayOneMix.id))
                        harness.settle { state ->
                            state.tracks.map { it.track.id } == dayOneMix.trackIds
                        }
                        harness.viewModel.uiState.value.tracks.map {
                            it.track.id
                        } shouldContainExactly dayOneMix.trackIds

                        timeProvider.currentEpochMs = nextDayNow
                        ticks.value = nextDayNow
                        harness.settle { state ->
                            state.tracks.map { it.track.id } == dayTwoMix.trackIds
                        }

                        harness.viewModel.uiState.value.tracks.map {
                            it.track.id
                        } shouldContainExactly dayTwoMix.trackIds
                    }
                }
            }

            When("binding a legacy numeric Daily Mix ID") {
                Then("it resolves to the mix at that one-based position") {
                    runTest {
                        val harness = createPlaylistHarness()
                        harness.syncSampleCatalog()

                        harness.viewModel.bindPlaylist(PlaylistId("daily-mix-1"))
                        harness.settle { it.isFound && it.totalTrackCount > 0 }

                        harness.viewModel.uiState.value.isFound shouldBe true
                        harness.viewModel.uiState.value.name shouldBe "MIX 01"
                    }
                }
            }
        }
    })

private fun dailyMixAt(
    tracks: List<Track>,
    timeProvider: LocalTimeProvider,
    nowEpochMs: Long,
): DailyMix =
    HomeCurationEngine.buildHomeFeed(
            HomeCurationInput(
                tracks = tracks,
                nowEpochMs = nowEpochMs,
                localHour = timeProvider.localHourAt(nowEpochMs),
                localDayKey = timeProvider.localDayKey(nowEpochMs),
                startOfLocalDayEpochMs = timeProvider.startOfLocalDayEpochMs(nowEpochMs),
                localHourOf = timeProvider::localHourAt,
            ),
        )
        .dailyMixes
        .first()

private fun createInMemoryDatabase(): TimbreDatabase =
    createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())

private fun TimbreDatabase.insertSmartPlaylist(id: PlaylistId, name: String) {
    timbreDatabaseQueries.upsertPlaylist(
        id = id.value,
        name = name,
        description = null,
        artwork_uri = null,
        primary_genre = null,
        subgenre = null,
        is_smart = 1L,
        created_at = 0L,
        updated_at = 0L,
    )
}

private class SlowCatalogLibraryRepository(
    private val delegate: LibraryRepository,
    private val emitDelayMs: Long,
) : LibraryRepository by delegate {
    override fun observeTracks(scope: SourceScope): Flow<List<Track>> =
        delegate.observeTracks(scope).onStart { delay(emitDelayMs) }

    override fun observePlaylists(): Flow<List<Playlist>> =
        delegate.observePlaylists().onStart { delay(emitDelayMs) }
}

private fun LibraryRepository.withEmitDelay(emitDelayMs: Long): LibraryRepository =
    if (emitDelayMs > 0L) SlowCatalogLibraryRepository(this, emitDelayMs) else this

private fun TestScope.createPlaylistHarness(
    timeProvider: LocalTimeProvider = PlaylistTestTimeProvider,
    clockTicks: Flow<Long> = flowOf(timeProvider.nowEpochMs()),
    database: TimbreDatabase = createInMemoryDatabase(),
    catalogEmitDelayMs: Long = 0L,
): PlaylistDetailTestHarness {
    val dispatchers = PlaylistTestDispatchers(StandardTestDispatcher(testScheduler))
    val source = PlaylistFakeCatalogSource(PlaylistSampleTracks)
    val registry =
        SourceRegistry(
            builtInSources = setOf(source),
            externalExtensionLoader = NoOpExternalExtensionLoader,
            scope = backgroundScope,
        )
    val libraryRepository = DefaultLibraryRepository(database, registry, dispatchers)
    val playlistRepository = DefaultPlaylistRepository(database, dispatchers)
    val queueRepository = DefaultQueueRepository(database, dispatchers)
    val playHistoryRepository = DefaultPlayHistoryRepository(database, dispatchers)
    val playbackController =
        DefaultPlaybackController(
            engine = PlaylistFakeAudioEngine(),
            sourceRegistry = registry,
            settingsRepository =
                TimbreSettingsRepository(PlaylistInMemorySettingsStore(TimbreSettings())),
            stores =
                PlaybackStores(
                    trackLookup = libraryRepository,
                    queueRepository = queueRepository,
                    playHistoryStore = playHistoryRepository,
                ),
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    val viewModel =
        PlaylistDetailViewModel(
            libraryRepository = libraryRepository.withEmitDelay(catalogEmitDelayMs),
            playlistRepository = playlistRepository,
            playHistoryRepository = playHistoryRepository,
            playbackController = playbackController,
            dispatchers = dispatchers,
            localTimeProvider = timeProvider,
            clockTicks = clockTicks,
            scope = backgroundScope,
        )
    return PlaylistDetailTestHarness(
        testScope = this,
        libraryRepository = libraryRepository,
        playlistRepository = playlistRepository,
        playHistoryRepository = playHistoryRepository,
        playbackController = playbackController,
        viewModel = viewModel,
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
private class PlaylistDetailTestHarness(
    private val testScope: TestScope,
    val libraryRepository: LibraryRepository,
    val playlistRepository: PlaylistRepository,
    val playHistoryRepository: DefaultPlayHistoryRepository,
    val playbackController: PlaybackController,
    val viewModel: PlaylistDetailViewModel,
) {
    suspend fun syncSampleCatalog() {
        libraryRepository.syncSource(DetailDefaultLocalSourceId)
        testScope.advanceUntilIdle()
    }

    suspend fun firstHomeDailyMixId(): String {
        val now = PlaylistTestTimeProvider.nowEpochMs()
        return HomeCurationEngine.buildHomeFeed(
                HomeCurationInput(
                    tracks = libraryRepository.observeTracks().first(),
                    nowEpochMs = now,
                    localHour = PlaylistTestTimeProvider.localHour(),
                    localDayKey = PlaylistTestTimeProvider.localDayKey(now),
                    startOfLocalDayEpochMs = PlaylistTestTimeProvider.startOfLocalDayEpochMs(now),
                    localHourOf = PlaylistTestTimeProvider::localHourAt,
                ),
            )
            .dailyMixes
            .first()
            .id
    }

    suspend fun statesUntil(
        predicate: (PlaylistDetailUiState) -> Boolean,
    ): List<PlaylistDetailUiState> {
        val states = mutableListOf(viewModel.uiState.value)
        repeat(60) {
            testScope.advanceTimeBy(STATE_SAMPLE_INTERVAL_MS)
            testScope.runCurrent()
            Snapshot.sendApplyNotifications()
            yield()
            states += viewModel.uiState.value
            if (predicate(states.last())) return states
        }
        return states
    }

    suspend fun settle(predicate: (PlaylistDetailUiState) -> Boolean) {
        repeat(60) {
            testScope.advanceUntilIdle()
            Snapshot.sendApplyNotifications()
            yield()
            if (predicate(viewModel.uiState.value)) return
        }
    }
}

private object PlaylistTestTimeProvider : LocalTimeProvider {
    private const val DAY_MS = 86_400_000L

    override fun nowEpochMs(): Long = 1_797_440_000_000L

    override fun localHourAt(epochMs: Long): Int = 20

    override fun localDayKey(epochMs: Long): Long = epochMs / DAY_MS

    override fun startOfLocalDayEpochMs(epochMs: Long): Long = epochMs / DAY_MS * DAY_MS

    override fun millisUntilNextHour(epochMs: Long): Long = 3_600_000L
}

private class MutablePlaylistTimeProvider(var currentEpochMs: Long) : LocalTimeProvider {
    override fun nowEpochMs(): Long = currentEpochMs

    override fun localHourAt(epochMs: Long): Int = 20

    override fun localDayKey(epochMs: Long): Long = epochMs / PLAYLIST_TEST_DAY_MS

    override fun startOfLocalDayEpochMs(epochMs: Long): Long =
        epochMs / PLAYLIST_TEST_DAY_MS * PLAYLIST_TEST_DAY_MS

    override fun millisUntilNextHour(epochMs: Long): Long = 3_600_000L
}

private const val PLAYLIST_TEST_DAY_MS = 86_400_000L
private const val STATE_SAMPLE_INTERVAL_MS = 10L

private class PlaylistTestDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}

private class PlaylistInMemorySettingsStore(initial: TimbreSettings) : DataStore<TimbreSettings> {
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

private class PlaylistFakeAudioEngine : PlatformAudioEngine {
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

private class PlaylistFakeCatalogSource(private val tracks: List<SourceTrack>) :
    CatalogMusicSource {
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

private val PlaylistSampleTracks: List<SourceTrack> =
    listOf(
        SourceTrack(
            providerTrackId = "pl-1",
            title = "Undertow",
            artistName = "The Lowfields",
            albumTitle = "Wall of Fuzz",
            trackNumber = 1,
            durationMs = 262_000L,
            releaseYear = 2024,
            genres = listOf("Shoegaze"),
            uri = "file:///music/undertow.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "pl-2",
            title = "Slow Bloom",
            artistName = "Velvet Static",
            albumTitle = "Slow Bloom",
            trackNumber = 1,
            durationMs = 301_000L,
            releaseYear = 2024,
            genres = listOf("Shoegaze"),
            uri = "file:///music/slow-bloom.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "pl-3",
            title = "Lanterns",
            artistName = "Ivy Calder",
            albumTitle = "Lanterns",
            trackNumber = 1,
            durationMs = 219_000L,
            releaseYear = 2024,
            genres = listOf("Dream Pop"),
            uri = "file:///music/lanterns.flac",
            mimeType = "audio/flac",
        ),
    )
