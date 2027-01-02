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

package dev.lscythe.app.timbre.feature.search

import androidx.compose.runtime.snapshots.Snapshot
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.search_snackbar_retrying_source
import dev.lscythe.app.timbre.core.model.Album
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.ArtistId
import dev.lscythe.app.timbre.core.model.CredentialId
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.PlaybackState
import dev.lscythe.app.timbre.core.model.PlaybackStatus
import dev.lscythe.app.timbre.core.model.Playlist
import dev.lscythe.app.timbre.core.model.PlaylistId
import dev.lscythe.app.timbre.core.model.RepeatMode
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.core.ui.state.createInMemoryTimbreStateStore
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.LocalScanController
import dev.lscythe.app.timbre.domain.library.LocalScanOutcome
import dev.lscythe.app.timbre.domain.library.LocalScanState
import dev.lscythe.app.timbre.domain.library.LocalScanTrigger
import dev.lscythe.app.timbre.domain.library.ScopableSource
import dev.lscythe.app.timbre.domain.library.SourceScope
import dev.lscythe.app.timbre.domain.library.SyncSummary
import dev.lscythe.app.timbre.domain.library.search.SearchCategory
import dev.lscythe.app.timbre.domain.playback.AutoplayContinuation
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.radio.RadioCity
import dev.lscythe.app.timbre.domain.radio.RadioRepository
import dev.lscythe.app.timbre.domain.radio.RadioSourceId
import dev.lscythe.app.timbre.domain.radio.RadioStation
import dev.lscythe.app.timbre.domain.radio.radioTrackId
import dev.lscythe.app.timbre.domain.server.ServerAccount
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerAccountRepository
import dev.lscythe.app.timbre.domain.server.ServerSyncCoordinator
import dev.lscythe.app.timbre.domain.server.ServerType
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest :
    BehaviorSpec({
        Given("a populated search library with an offline remote server") {
            When("the search screen opens") {
                Then("suggests filters taken from the songs in the library") {
                    runTest {
                        val harness = createHarness(this)
                        awaitSettled(this) {
                            harness.viewModel.uiState.value.smartChips.isNotEmpty()
                        }

                        val state = harness.viewModel.uiState.value
                        state.smartChips.map { chip -> chip.prefix.orEmpty() + chip.value } shouldBe
                            listOf("artist:Marlowe Fen", "year:2024", "flac", "liked")
                        state.smartChips.first().queryToApply shouldBe "artist:\"Marlowe Fen\""
                        state.smartMix shouldBe "artist:\"Marlowe Fen\" year:2024 flac"
                    }
                }
            }

            When("the user types a query") {
                Then("transitions from IDLE to SUGGESTING with completions and instant matches") {
                    runTest {
                        val harness = createHarness(this)
                        awaitSettled(this) {
                            harness.viewModel.uiState.value.phase == SearchPhase.IDLE
                        }

                        harness.viewModel.onQueryChanged("har")
                        awaitSettled(this) {
                            harness.viewModel.uiState.value.phase == SearchPhase.SUGGESTING &&
                                harness.viewModel.uiState.value.instantMatches.isNotEmpty()
                        }

                        val state = harness.viewModel.uiState.value
                        state.phase shouldBe SearchPhase.SUGGESTING
                        state.instantMatches
                            .first()
                            .shouldBeInstanceOf<SearchSuggestionMatchUi.Track>()
                    }
                }
            }

            When("the user submits an artist query") {
                Then("shows RESULTS with artist top result and persists recent query") {
                    runTest {
                        val harness = createHarness(this)
                        harness.viewModel.onSubmitSearch("marlowe")
                        awaitSettled(this) {
                            harness.viewModel.uiState.value.phase == SearchPhase.RESULTS &&
                                harness.viewModel.uiState.value.topResult != null
                        }

                        val state = harness.viewModel.uiState.value
                        state.topResult.shouldBeInstanceOf<SearchTopResultUi.Artist>()
                        state.recentQueries.shouldContainExactly("marlowe")

                        harness.viewModel.onRemoveRecentQuery("marlowe")
                        awaitSettled(this) {
                            harness.viewModel.uiState.value.recentQueries.isEmpty()
                        }
                        harness.viewModel.uiState.value.recentQueries.shouldBeEmpty()
                    }
                }
            }

            When("the user submits a filtered query") {
                Then("sets hasActiveFilters and excludes artists") {
                    runTest {
                        val harness = createHarness(this)
                        harness.viewModel.onSubmitSearch("year:2024 flac")
                        awaitSettled(this) {
                            harness.viewModel.uiState.value.phase == SearchPhase.RESULTS &&
                                harness.viewModel.uiState.value.hasActiveFilters
                        }

                        val state = harness.viewModel.uiState.value
                        state.hasActiveFilters shouldBe true
                        state.counts.artists shouldBe 0
                        state.counts.songs shouldBe 1
                    }
                }
            }

            When("the user selects an empty category tab") {
                Then("stays in RESULTS with zero items in that category") {
                    runTest {
                        val harness = createHarness(this)
                        harness.viewModel.onSubmitSearch("year:2024 flac")
                        awaitSettled(this) {
                            harness.viewModel.uiState.value.phase == SearchPhase.RESULTS
                        }

                        harness.viewModel.onSelectCategory(SearchCategory.ARTISTS)
                        awaitSettled(this) {
                            harness.viewModel.uiState.value.selectedCategory ==
                                SearchCategory.ARTISTS
                        }

                        harness.viewModel.uiState.value.phase shouldBe SearchPhase.RESULTS
                        harness.viewModel.uiState.value.counts.all shouldBe 2
                    }
                }
            }

            When("the user submits a typo query with zero results") {
                Then("shows EMPTY_RESULTS with a didYouMean suggestion") {
                    runTest {
                        val harness = createHarness(this)
                        harness.viewModel.onSubmitSearch("harbr lites")
                        awaitSettled(this) {
                            harness.viewModel.uiState.value.phase == SearchPhase.EMPTY_RESULTS &&
                                harness.viewModel.uiState.value.didYouMean != null
                        }

                        harness.viewModel.uiState.value.didYouMean
                            .shouldNotBeNull()
                            .queryText shouldBe "Harbour Lights"
                    }
                }
            }

            When("an offline source is present and retried") {
                Then("exposes offlineSources and calls syncSource on retry") {
                    runTest {
                        val harness = createHarness(this)
                        awaitSettled(this) {
                            harness.viewModel.uiState.value.offlineSources.isNotEmpty()
                        }

                        val offline = harness.viewModel.uiState.value.offlineSources
                        offline.shouldHaveSize(1)
                        harness.viewModel.onRetryOfflineSource(offline.first().sourceId)
                        awaitSettled(this) { harness.library.syncedSourceIds.isNotEmpty() }

                        harness.library.syncedSourceIds.shouldContainExactly(SourceId("nas"))
                    }
                }
            }

            When("a shown song starts and pauses") {
                Then("marks its row as playing only while it plays") {
                    runTest {
                        val harness = createHarness(this)
                        harness.viewModel.onSubmitSearch("year:2024 flac")
                        harness.viewModel.onSelectCategory(SearchCategory.SONGS)
                        val rowPlayingFlags = {
                            harness.viewModel.uiState.value.tracks.map { row -> row.isPlaying }
                        }
                        awaitSettled(this) { rowPlayingFlags() == listOf(false) }
                        rowPlayingFlags() shouldBe listOf(false)

                        val song = harness.library.harbourLights
                        harness.playback.state.value =
                            PlaybackState(currentTrack = song, status = PlaybackStatus.PLAYING)
                        awaitSettled(this) { rowPlayingFlags() == listOf(true) }
                        rowPlayingFlags() shouldBe listOf(true)

                        harness.playback.state.value =
                            PlaybackState(currentTrack = song, status = PlaybackStatus.PAUSED)
                        awaitSettled(this) { rowPlayingFlags() == listOf(false) }
                        rowPlayingFlags() shouldBe listOf(false)
                    }
                }
            }

            When("an offline source is retried") {
                Then("the message names the server, not its internal ID") {
                    runTest {
                        val harness = createHarness(this)
                        val effects = mutableListOf<SearchEffect>()
                        backgroundScope.launch {
                            harness.viewModel.effects.collect { effect -> effects += effect }
                        }
                        awaitSettled(this) {
                            harness.viewModel.uiState.value.offlineSources.isNotEmpty()
                        }

                        harness.viewModel.onRetryOfflineSource(SourceId("nas"))
                        awaitSettled(this) { effects.isNotEmpty() }

                        effects.shouldContainExactly(
                            SearchEffect.ShowMessage(
                                UiText.Resource(
                                    I18nRes.string.search_snackbar_retrying_source,
                                    UiText.Dynamic("home-nas"),
                                ),
                            ),
                        )
                    }
                }
            }

            When("rescan music is clicked") {
                Then("triggers a manual local scan") {
                    runTest {
                        val harness = createHarness(this)
                        harness.viewModel.onRescanMusicClick()
                        advanceUntilIdle()

                        harness.scanController.triggers.shouldContainExactly(
                            LocalScanTrigger.MANUAL,
                        )
                    }
                }
            }
        }

        Given("live radio stations") {
            When("the user types a name that a loaded station has") {
                Then("suggests the station without asking the network") {
                    runTest {
                        val radio = FakeRadioRepository(cached = listOf(harbourFm, jazzRadio))
                        val harness = createHarness(this, radio)

                        harness.viewModel.onQueryChanged("har")
                        awaitSettled(this) { harness.suggestedStationIds().isNotEmpty() }

                        harness.suggestedStationIds() shouldBe listOf(harbourFm.id)
                        radio.queries.shouldBeEmpty()
                    }
                }
            }

            When("the user submits free text") {
                Then("shows library results first and adds stations when they arrive") {
                    runTest {
                        val answer = CompletableDeferred<Either<AppError, List<RadioStation>>>()
                        val radio = FakeRadioRepository(search = { answer.await() })
                        val harness = createHarness(this, radio)

                        harness.viewModel.onSubmitSearch("harbour")
                        awaitSettled(this) { harness.state.phase == SearchPhase.RESULTS }
                        harness.state.stations.shouldBeEmpty()
                        harness.radioStatus().isCompleted shouldBe false
                        val libraryCount = harness.state.counts.all

                        answer.complete(listOf(harbourFm).right())
                        awaitSettled(this) { harness.state.stations.isNotEmpty() }

                        radio.queries.shouldContainExactly("harbour")
                        harness.state.stations.map { it.id } shouldBe listOf(harbourFm.id)
                        harness.state.counts.radio shouldBe 1
                        harness.state.counts.all shouldBe libraryCount + 1
                        harness.radioStatus().isCompleted shouldBe true
                    }
                }
            }

            When("only the radio search can still find something") {
                Then("keeps loading until the stations arrive") {
                    runTest {
                        val answer = CompletableDeferred<Either<AppError, List<RadioStation>>>()
                        val radio = FakeRadioRepository(search = { answer.await() })
                        val harness = createHarness(this, radio)

                        harness.viewModel.onSubmitSearch("jazz")
                        awaitSettled(this) { harness.state.sourceStatuses.size == 3 }
                        harness.state.phase shouldBe SearchPhase.LOADING

                        answer.complete(listOf(jazzRadio).right())
                        awaitSettled(this) { harness.state.phase == SearchPhase.RESULTS }
                        harness.state.phase shouldBe SearchPhase.RESULTS
                        harness.state.counts.all shouldBe 1
                    }
                }
            }

            When("the query uses filters, which stations cannot match") {
                Then("does not search radio") {
                    runTest {
                        val radio = FakeRadioRepository()
                        val harness = createHarness(this, radio)

                        harness.viewModel.onSubmitSearch("harbour year:2024")
                        awaitSettled(this) { harness.state.phase == SearchPhase.RESULTS }

                        radio.queries.shouldBeEmpty()
                        harness.state.sourceStatuses.shouldHaveSize(2)
                    }
                }
            }

            When("the radio search fails and is retried") {
                Then("lists radio as offline, then shows its stations") {
                    runTest {
                        var isOnline = false
                        val radio =
                            FakeRadioRepository(
                                search = {
                                    if (isOnline) {
                                        listOf(harbourFm).right()
                                    } else {
                                        AppError.Unexpected("no network").left()
                                    }
                                },
                            )
                        val harness = createHarness(this, radio)

                        harness.viewModel.onSubmitSearch("harbour")
                        awaitSettled(this) { harness.state.offlineSources.size == 2 }
                        harness.radioStatus().isOffline shouldBe true

                        isOnline = true
                        harness.viewModel.onRetryOfflineSource(RadioSourceId)
                        awaitSettled(this) { harness.state.stations.isNotEmpty() }

                        harness.state.stations.shouldHaveSize(1)
                        harness.radioStatus().isOffline shouldBe false
                        harness.library.syncedSourceIds.shouldBeEmpty()
                    }
                }
            }

            When("the query changes before the stations arrive") {
                Then("drops the late answer") {
                    runTest {
                        val answer = CompletableDeferred<Either<AppError, List<RadioStation>>>()
                        val radio =
                            FakeRadioRepository(
                                search = { query ->
                                    if (query == "harbour") {
                                        answer.await()
                                    } else {
                                        emptyList<RadioStation>().right()
                                    }
                                },
                            )
                        val harness = createHarness(this, radio)

                        harness.viewModel.onSubmitSearch("harbour")
                        awaitSettled(this) { harness.state.phase == SearchPhase.RESULTS }
                        harness.viewModel.onSubmitSearch("marlowe")
                        answer.complete(listOf(harbourFm).right())
                        awaitSettled(this) {
                            harness.state.submittedQuery == "marlowe" &&
                                harness.state.phase == SearchPhase.RESULTS
                        }

                        harness.state.stations.shouldBeEmpty()
                    }
                }
            }

            When("a found station is tapped") {
                Then("plays the found stations from that one and marks its row") {
                    runTest {
                        val found = listOf(jazzRadio, harbourFm)
                        val harness =
                            createHarness(this, FakeRadioRepository(search = { found.right() }))
                        harness.viewModel.onSubmitSearch("radio")
                        awaitSettled(this) { harness.state.stations.size == 2 }

                        harness.viewModel.onPlayStation(harbourFm.id)

                        val call = harness.playback.queueCalls.single()
                        call.startIndex shouldBe 1
                        call.tracks.map { it.id.value } shouldBe
                            found.map { station -> radioTrackId(station.id) }

                        harness.playback.state.value =
                            PlaybackState(
                                currentTrack = call.tracks[1],
                                status = PlaybackStatus.PLAYING,
                            )
                        val playing = { harness.state.stations.map { it.isPlaying } }
                        awaitSettled(this) { playing() == listOf(false, true) }
                        playing() shouldBe listOf(false, true)
                    }
                }
            }
        }
    })

private val harbourFm = station(id = "s-harbour", name = "Harbour FM")
private val jazzRadio = station(id = "s-jazz", name = "Jazz Radio")

private fun station(id: String, name: String): RadioStation =
    RadioStation(
        id = id,
        name = name,
        streamUrl = "https://radio.example.com/$id",
        cityName = "Lisbon",
        country = "Portugal",
        genre = "Jazz",
        frequencyMhz = null,
        subtitle = "Portugal",
        monogram = "HF",
    )

private val TestHarness.state: SearchUiState
    get() = viewModel.uiState.value

private fun TestHarness.radioStatus(): SearchSourceStatusUi =
    state.sourceStatuses.single { it.sourceId == RadioSourceId }

private fun TestHarness.suggestedStationIds(): List<String> =
    state.instantMatches.filterIsInstance<SearchSuggestionMatchUi.Station>().map { it.station.id }

private class FakeRadioRepository(
    cached: List<RadioStation> = emptyList(),
    private val search: suspend (String) -> Either<AppError, List<RadioStation>> = {
        emptyList<RadioStation>().right()
    },
) : RadioRepository {
    val queries = mutableListOf<String>()
    private val cachedById = cached.associateBy(RadioStation::id)

    override suspend fun cities(): List<RadioCity> = emptyList()

    override suspend fun stationsForCity(city: RadioCity): Either<AppError, List<RadioStation>> =
        emptyList<RadioStation>().right()

    override suspend fun forYouStations(): Either<AppError, List<RadioStation>> =
        emptyList<RadioStation>().right()

    override suspend fun searchStations(query: String): Either<AppError, List<RadioStation>> {
        queries += query
        return search(query)
    }

    override fun observeCachedStations(): Flow<Map<String, RadioStation>> = flowOf(cachedById)

    override fun observeHomeCity(): Flow<RadioCity?> = flowOf(null)

    override suspend fun setHomeCityId(cityId: String?): Either<AppError.Storage, Unit> =
        Unit.right()

    override fun observeFavoriteStationIds(): Flow<Set<String>> = flowOf(emptySet())

    override suspend fun toggleFavoriteStation(
        stationId: String,
    ): Either<AppError.Storage, Unit> = Unit.right()
}

@OptIn(ExperimentalCoroutinesApi::class)
private suspend fun awaitSettled(scope: TestScope, predicate: () -> Boolean) {
    repeat(30) {
        Snapshot.sendApplyNotifications()
        scope.advanceUntilIdle()
        if (predicate()) return
        yield()
    }
    Snapshot.sendApplyNotifications()
    scope.advanceUntilIdle()
}

private class TestHarness(
    val viewModel: SearchViewModel,
    val library: FakeSearchLibraryRepository,
    val scanController: FakeScanController,
    val playback: FakePlaybackController,
)

@OptIn(ExperimentalCoroutinesApi::class)
private fun createHarness(
    testScope: TestScope,
    radio: RadioRepository = FakeRadioRepository(),
): TestHarness {
    val dispatcher = StandardTestDispatcher(testScope.testScheduler)
    val dispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }
    val library = FakeSearchLibraryRepository()
    val scanController = FakeScanController()
    val playback = FakePlaybackController()
    val viewModel =
        SearchViewModel(
            stateStore = createInMemoryTimbreStateStore(),
            repositories =
                SearchRepositories(
                    library = library,
                    serverAccounts = FakeServerAccountRepository(),
                    serverSyncCoordinator = ServerSyncCoordinator(),
                    localScanController = scanController,
                    radio = radio,
                ),
            playbackController = playback,
            dispatchers = dispatchers,
            scope = testScope.backgroundScope,
        )
    return TestHarness(
        viewModel = viewModel,
        library = library,
        scanController = scanController,
        playback = playback,
    )
}

private class FakeSearchLibraryRepository : LibraryRepository {
    val syncedSourceIds = mutableListOf<SourceId>()

    private val marlowe = Artist(id = ArtistId("a1"), name = "Marlowe Fen")
    private val lowTide =
        Album(
            id = AlbumId("al1"),
            title = "Low Tide Radio",
            artistId = marlowe.id,
            artistName = marlowe.name,
            releaseYear = 2024,
        )
    val harbourLights =
        Track(
            id = TrackId("t1"),
            title = "Harbour Lights",
            artistIds = listOf(marlowe.id),
            artistDisplayName = marlowe.name,
            albumId = lowTide.id,
            albumTitle = lowTide.title,
            durationMs = 271_000L,
            releaseYear = 2024,
            isFavorite = true,
            sources =
                listOf(
                    TrackSource(
                        sourceId = SourceId("nas"),
                        providerTrackId = "1",
                        uri = "https://nas/harbour.flac",
                        mimeType = "audio/flac",
                    ),
                ),
        )

    override fun observeTracks(scope: SourceScope): Flow<List<Track>> =
        flowOf(listOf(harbourLights))

    override fun observeAlbums(scope: SourceScope): Flow<List<Album>> = flowOf(listOf(lowTide))

    override fun observeArtists(scope: SourceScope): Flow<List<Artist>> = flowOf(listOf(marlowe))

    override fun observePlaylists(): Flow<List<Playlist>> = flowOf(emptyList())

    override fun observeTracksByPlaylist(playlistId: PlaylistId): Flow<List<Track>> =
        flowOf(emptyList())

    override fun observeTracksByAlbum(albumId: AlbumId, scope: SourceScope): Flow<List<Track>> =
        flowOf(listOf(harbourLights))

    override fun observeTracksByArtist(artistId: ArtistId, scope: SourceScope): Flow<List<Track>> =
        flowOf(listOf(harbourLights))

    override fun searchTracks(query: String, scope: SourceScope): Flow<List<Track>> =
        flowOf(listOf(harbourLights))

    override suspend fun createPlaylist(
        name: String,
        primaryGenre: String?,
        subgenre: String?,
        description: String?,
        artworkUri: String?,
    ): Either<AppError.Storage, PlaylistId> = PlaylistId("p1").right()

    override suspend fun syncSource(sourceId: SourceId): Either<AppError, SyncSummary> {
        syncedSourceIds.add(sourceId)
        return SyncSummary(scannedCount = 1, addedCount = 1, removedCount = 0).right()
    }

    override suspend fun removeSourceCatalog(sourceId: SourceId): Either<AppError.Storage, Int> =
        0.right()

    override suspend fun toggleFavorite(trackId: TrackId): Either<AppError.Storage, Unit> =
        Unit.right()

    override suspend fun findTracksByIds(
        ids: List<TrackId>,
    ): Either<AppError.Storage, List<Track>> = listOf(harbourLights).filter { it.id in ids }.right()

    override fun observeScopableSources(): Flow<List<ScopableSource>> =
        flowOf(
            listOf(
                ScopableSource(sourceId = SourceId("builtin.local"), displayName = "Phone"),
                ScopableSource(sourceId = SourceId("nas"), displayName = "home-nas"),
            ),
        )
}

private class FakeServerAccountRepository : ServerAccountRepository {
    private val account =
        ServerAccount(
            id = ServerAccountId("s1"),
            sourceId = SourceId("nas"),
            serverType = ServerType.OPENSUBSONIC,
            displayName = "home-nas",
            baseUrl = "https://nas.example.com",
            username = "user",
            credentialId = CredentialId("c1"),
            isEnabled = true,
            isLegacyAuthEnabled = false,
            createdAtEpochMs = 0L,
            lastSyncedAtEpochMs = null,
            lastSyncError = "Connection refused",
            trackCount = 1,
        )

    override fun observeAccounts(): Flow<List<ServerAccount>> = flowOf(listOf(account))

    override suspend fun listAccounts(): Either<AppError.Storage, List<ServerAccount>> =
        listOf(account).right()

    override suspend fun getAccount(id: ServerAccountId): Either<AppError.Storage, ServerAccount?> =
        account.takeIf { it.id == id }.right()

    override suspend fun saveAccount(draft: ServerAccountDraft): Either<AppError, ServerAccount> =
        account.right()

    override suspend fun setEnabled(
        id: ServerAccountId,
        isEnabled: Boolean,
    ): Either<AppError.Storage, Unit> = Unit.right()

    override suspend fun recordSyncSuccess(
        id: ServerAccountId,
        trackCount: Int,
        syncedAtEpochMs: Long,
    ): Either<AppError.Storage, Unit> = Unit.right()

    override suspend fun recordSyncFailure(
        id: ServerAccountId,
        errorMessage: String,
    ): Either<AppError.Storage, Unit> = Unit.right()

    override suspend fun deleteAccount(id: ServerAccountId): Either<AppError.Storage, Unit> =
        Unit.right()

    override suspend fun readPassword(
        credentialId: CredentialId,
    ): Either<AppError.Storage, String?> = "secret".right()
}

private class FakeScanController : LocalScanController {
    val triggers = mutableListOf<LocalScanTrigger>()
    override val state: StateFlow<LocalScanState> = MutableStateFlow(LocalScanState())
    override val outcomes: Flow<LocalScanOutcome> = emptyFlow()

    override fun requestScan(trigger: LocalScanTrigger) {
        triggers.add(trigger)
    }

    override suspend fun removeLocalLibrary(): Either<AppError, Int> = 0.right()
}

private class QueueCall(val tracks: List<Track>, val startIndex: Int)

private class FakePlaybackController : PlaybackController {
    val queueCalls = mutableListOf<QueueCall>()
    override val state = MutableStateFlow(PlaybackState())
    override val errors: Flow<AppError.Playback> = emptyFlow()
    override val queuePlayRequests: SharedFlow<Unit> = MutableSharedFlow()
    override var autoplayProvider: (() -> AutoplayContinuation?)? = null

    override suspend fun restoreSavedQueue() = Unit

    override fun playQueue(tracks: List<Track>, startIndex: Int, origin: PlaybackOrigin) {
        queueCalls += QueueCall(tracks, startIndex)
    }

    override fun togglePlayPause() = Unit

    override fun play() = Unit

    override fun pause() = Unit

    override fun stop() = Unit

    override fun seekTo(positionMs: Long) = Unit

    override fun skipNext() = Unit

    override fun skipPrevious() = Unit

    override fun jumpToQueueIndex(index: Int) = Unit

    override fun enqueueTracks(tracks: List<Track>, playNext: Boolean) = Unit

    override fun playNext(track: Track) = Unit

    override fun removeFromQueue(index: Int) = Unit

    override fun moveQueueItem(fromIndex: Int, toIndex: Int) = Unit

    override fun toggleShuffle() = Unit

    override fun cycleRepeatMode() = Unit

    override fun setRepeatMode(mode: RepeatMode) = Unit
}
