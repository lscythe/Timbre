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

package dev.lscythe.app.timbre.feature.library

import androidx.appstate.statestore.StateStore
import androidx.compose.runtime.snapshots.Snapshot
import androidx.datastore.core.DataStore
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.audio.AudioEngineEvent
import dev.lscythe.app.timbre.core.audio.PlatformAudioEngine
import dev.lscythe.app.timbre.core.audio.ResolvedAudioStream
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.library_message_playlist_created
import dev.lscythe.app.timbre.core.i18n.library_message_synced_tracks
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import dev.lscythe.app.timbre.core.model.PlaybackOrigin
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.core.ui.LibraryOriginJump
import dev.lscythe.app.timbre.core.ui.LibraryOriginJumpKey
import dev.lscythe.app.timbre.core.ui.createInMemoryTimbreStateStore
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
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest :
    BehaviorSpec({
        Given("a library with scanned tracks") {
            When("switching tabs") {
                Then("StateStore and uiState reflect the newly selected tab") {
                    runTest {
                        val harness = createHarness()
                        harness.scanAndSettle(expectedTrackCount = SampleTracks.size)

                        harness.viewModel.onTabSelected(LibraryTab.ALBUMS)
                        harness.settleUiState { state -> state.selectedTab == LibraryTab.ALBUMS }

                        harness.stateStore.getState(LibraryTabKey).value shouldBe
                            LibraryTab.ALBUMS.name
                        harness.viewModel.uiState.value.selectedTab shouldBe LibraryTab.ALBUMS

                        harness.viewModel.onTabSelected(LibraryTab.ARTISTS)
                        harness.settleUiState { state -> state.selectedTab == LibraryTab.ARTISTS }

                        harness.stateStore.getState(LibraryTabKey).value shouldBe
                            LibraryTab.ARTISTS.name
                        harness.viewModel.uiState.value.selectedTab shouldBe LibraryTab.ARTISTS
                    }
                }
            }

            When("updating search query") {
                Then("StateStore updates and tracks filter through SQLDelight FTS5") {
                    runTest {
                        val harness = createHarness()
                        harness.scanAndSettle(expectedTrackCount = SampleTracks.size)

                        harness.viewModel.onSearchQueryChanged("Einaudi")
                        harness.settleUiState { state ->
                            state.searchQuery == "Einaudi" && state.tracks.size == 2
                        }

                        harness.stateStore.getState(LibrarySearchQueryKey).value shouldBe "Einaudi"
                        harness.viewModel.uiState.value.searchQuery shouldBe "Einaudi"
                        harness.viewModel.uiState.value.tracks
                            .map { track -> track.title }
                            .shouldContainExactlyInAnyOrder("Nuvole Bianche", "Divenire")

                        harness.viewModel.onSearchQueryChanged("")
                        harness.settleUiState { state ->
                            state.searchQuery.isEmpty() && state.tracks.size == SampleTracks.size
                        }

                        harness.viewModel.uiState.value.tracks.shouldHaveSize(SampleTracks.size)
                    }
                }
            }

            When("tapping a track") {
                Then("PlaybackController plays the queue and updates currentlyPlayingTrackId") {
                    runTest {
                        val harness = createHarness()
                        harness.scanAndSettle(expectedTrackCount = SampleTracks.size)

                        val targetTrack = harness.viewModel.uiState.value.tracks[1]

                        harness.viewModel.onTrackClicked(trackId = targetTrack.id)
                        harness.settleUiState { state ->
                            state.currentlyPlayingTrackId == targetTrack.id
                        }

                        harness.viewModel.uiState.value.currentlyPlayingTrackId shouldBe
                            targetTrack.id
                        harness.playbackController.state.value.currentTrack?.id shouldBe
                            targetTrack.id
                        harness.playbackController.state.value.queue.origin shouldBe
                            PlaybackOrigin.LibrarySongs
                        harness.engine.loadedStreams.shouldHaveSize(1)
                    }
                }

                Then("a track that is no longer listed starts nothing") {
                    runTest {
                        val harness = createHarness()
                        harness.scanAndSettle(expectedTrackCount = SampleTracks.size)

                        harness.viewModel.onTrackClicked(trackId = TrackId("removed-track"))
                        harness.settleUiState { true }

                        harness.playbackController.state.value.currentTrack shouldBe null
                        harness.engine.loadedStreams.shouldBeEmpty()
                    }
                }

                Then("uiState reports whether playback is running for the playing indicator") {
                    runTest {
                        val harness = createHarness()
                        harness.scanAndSettle(expectedTrackCount = SampleTracks.size)

                        harness.viewModel.onTrackClicked(
                            trackId = harness.viewModel.uiState.value.tracks.first().id,
                        )
                        harness.settleUiState { state -> state.isPlaybackActive }
                        harness.viewModel.uiState.value.isPlaybackActive shouldBe true

                        harness.playbackController.pause()
                        harness.settleUiState { state -> !state.isPlaybackActive }
                        harness.viewModel.uiState.value.isPlaybackActive shouldBe false
                    }
                }
            }

            When("starting playback from an album filter or search query") {
                Then("records the matching PlaybackOrigin and applies LibraryOriginJump intents") {
                    runTest {
                        val harness = createHarness()
                        harness.scanAndSettle(expectedTrackCount = SampleTracks.size)

                        val unaMattina =
                            harness.viewModel.uiState.value.albums.first { album ->
                                album.title == "Una Mattina"
                            }
                        harness.viewModel.onAlbumClicked(unaMattina)
                        harness.settleUiState { state ->
                            state.activeFilter is LibraryFilter.ByAlbum && state.tracks.size == 1
                        }
                        harness.viewModel.onTrackClicked(
                            trackId = harness.viewModel.uiState.value.tracks.first().id,
                        )
                        harness.settleUiState { state ->
                            state.currentlyPlayingTrackId == state.tracks.first().id
                        }
                        harness.playbackController.state.value.queue.origin shouldBe
                            PlaybackOrigin.Album(albumId = unaMattina.id, title = unaMattina.title)

                        harness.stateStore.setState(
                            LibraryOriginJumpKey,
                            LibraryOriginJump.Search("Einaudi"),
                        )
                        harness.settleUiState { state ->
                            state.searchQuery == "Einaudi" &&
                                state.activeFilter == LibraryFilter.None &&
                                state.tracks.size == 2
                        }
                        harness.stateStore.getState(LibraryOriginJumpKey).value shouldBe null

                        harness.viewModel.onTrackClicked(
                            trackId = harness.viewModel.uiState.value.tracks.first().id,
                        )
                        harness.settleUiState {
                            harness.playbackController.state.value.queue.origin ==
                                PlaybackOrigin.Search("Einaudi")
                        }
                        harness.playbackController.state.value.queue.origin shouldBe
                            PlaybackOrigin.Search("Einaudi")
                    }
                }
            }

            When("selecting an album and clearing filter") {
                Then("filters tracks to that album and restores the full catalog on clear") {
                    runTest {
                        val harness = createHarness()
                        harness.scanAndSettle(expectedTrackCount = SampleTracks.size)

                        val unaMattina =
                            harness.viewModel.uiState.value.albums.first { album ->
                                album.title == "Una Mattina"
                            }

                        harness.viewModel.onTabSelected(LibraryTab.ALBUMS)
                        harness.settleUiState { state -> state.selectedTab == LibraryTab.ALBUMS }

                        harness.viewModel.onAlbumClicked(unaMattina)
                        harness.settleUiState { state ->
                            state.selectedTab == LibraryTab.TRACKS &&
                                state.activeFilter is LibraryFilter.ByAlbum &&
                                state.tracks.size == 1
                        }

                        harness.viewModel.uiState.value.activeFilter shouldBe
                            LibraryFilter.ByAlbum(
                                albumId = unaMattina.id,
                                title = unaMattina.title,
                            )
                        harness.viewModel.uiState.value.tracks
                            .map { track -> track.title }
                            .shouldContainExactly("Nuvole Bianche")

                        harness.viewModel.onClearFilter()
                        harness.settleUiState { state ->
                            state.activeFilter == LibraryFilter.None &&
                                state.tracks.size == SampleTracks.size
                        }

                        harness.viewModel.uiState.value.tracks.shouldHaveSize(SampleTracks.size)
                    }
                }
            }

            When("selecting an artist and clearing filter") {
                Then("filters tracks to that artist and restores the full catalog on clear") {
                    runTest {
                        val harness = createHarness()
                        harness.scanAndSettle(expectedTrackCount = SampleTracks.size)

                        val maxRichter =
                            harness.viewModel.uiState.value.artists.first { artist ->
                                artist.name == "Max Richter"
                            }

                        harness.viewModel.onArtistClicked(maxRichter)
                        harness.settleUiState { state ->
                            state.activeFilter is LibraryFilter.ByArtist && state.tracks.size == 1
                        }

                        harness.viewModel.uiState.value.tracks
                            .map { track -> track.title }
                            .shouldContainExactly("On the Nature of Daylight")

                        harness.viewModel.onClearFilter()
                        harness.settleUiState { state ->
                            state.activeFilter == LibraryFilter.None &&
                                state.tracks.size == SampleTracks.size
                        }

                        harness.viewModel.uiState.value.tracks.shouldHaveSize(SampleTracks.size)
                    }
                }
            }

            When("adding and removing a local music folder") {
                Then("updates TimbreSettings folders without duplicates and triggers a scan") {
                    runTest {
                        var scanCount = 0
                        val harness =
                            createHarness(
                                scanProvider = {
                                    scanCount++
                                    SampleTracks.right()
                                },
                            )

                        harness.viewModel.onAddFolder("/Users/test/Music")
                        advanceUntilIdle()
                        harness.settingsRepository.settings
                            .first { settings -> "/Users/test/Music" in settings.localMusicFolders }
                            .localMusicFolders
                            .shouldContainExactly("/Users/test/Music")
                        harness.settleUiState { state ->
                            state.localMusicFolders == listOf("/Users/test/Music") &&
                                state.tracks.size == SampleTracks.size
                        }

                        scanCount shouldBe 1

                        harness.viewModel.onAddFolder("/Users/test/Music")
                        advanceUntilIdle()
                        harness.settingsRepository.settings
                            .first()
                            .localMusicFolders
                            .shouldContainExactly("/Users/test/Music")

                        harness.viewModel.onRemoveFolder("/Users/test/Music")
                        advanceUntilIdle()
                        harness.settingsRepository.settings
                            .first { settings -> settings.localMusicFolders.isEmpty() }
                            .localMusicFolders shouldBe emptyList()
                        harness.settleUiState { state -> state.localMusicFolders.isEmpty() }

                        harness.viewModel.uiState.value.localMusicFolders shouldBe emptyList()
                    }
                }
            }

            When("a scan is requested while one is already running") {
                Then("scans again after the running scan instead of dropping the request") {
                    runTest {
                        val firstScanGate = CompletableDeferred<Unit>()
                        var scanCount = 0
                        val harness =
                            createHarness(
                                scanProvider = {
                                    scanCount++
                                    if (scanCount == 1) firstScanGate.await()
                                    SampleTracks.right()
                                },
                            )

                        harness.viewModel.onScanRequested()
                        harness.settleUiState { state -> state.isScanning && scanCount == 1 }
                        scanCount shouldBe 1

                        harness.viewModel.onScanRequested()
                        firstScanGate.complete(Unit)
                        harness.settleUiState { state -> !state.isScanning && scanCount == 2 }

                        scanCount shouldBe 2
                        harness.viewModel.uiState.value.isScanning shouldBe false
                    }
                }
            }
        }

        Given("a local source requiring storage permission") {
            When("scanning") {
                Then("sets isPermissionRequired and emits RequestAudioPermission") {
                    runTest {
                        var isAuthorized = false
                        val harness =
                            createHarness(
                                scanProvider = {
                                    if (isAuthorized) {
                                        SampleTracks.right()
                                    } else {
                                        ExtensionError.Unauthorized(
                                                "Audio storage permission required",
                                            )
                                            .left()
                                    }
                                },
                            )
                        val collectedEffects = mutableListOf<LibraryEffect>()
                        val collector = backgroundScope.launch {
                            harness.viewModel.effects.collect { effect ->
                                collectedEffects += effect
                            }
                        }
                        advanceUntilIdle()

                        harness.viewModel.onScanRequested()
                        harness.settleUiState { state ->
                            state.isPermissionRequired && !state.isScanning
                        }

                        harness.viewModel.uiState.value.isPermissionRequired shouldBe true
                        collectedEffects.shouldContainExactly(LibraryEffect.RequestAudioPermission)

                        isAuthorized = true
                        harness.viewModel.onAudioPermissionResult(isGranted = true)
                        harness.settleUiState { state ->
                            !state.isPermissionRequired &&
                                !state.isScanning &&
                                state.tracks.size == SampleTracks.size
                        }

                        harness.viewModel.uiState.value.isPermissionRequired shouldBe false
                        harness.viewModel.uiState.value.tracks.shouldHaveSize(SampleTracks.size)
                        collectedEffects.shouldContainExactly(
                            LibraryEffect.RequestAudioPermission,
                            LibraryEffect.ShowMessage(
                                UiText.Plural(
                                    res = I18nRes.plurals.library_message_synced_tracks,
                                    quantity = SampleTracks.size,
                                    SampleTracks.size,
                                ),
                            ),
                        )
                        collector.cancel()
                    }
                }
            }

            When("creating genre-grouped playlists and sorting songs") {
                Then("playlist accordions group by genre and artist song counts reflect tracks") {
                    runTest {
                        val harness = createHarness()
                        harness.scanAndSettle(expectedTrackCount = SampleTracks.size)

                        harness.viewModel.uiState.value.artists
                            .first { it.name == "Ludovico Einaudi" }
                            .trackCount shouldBe 2

                        val collectedEffects = mutableListOf<LibraryEffect>()
                        val collector = backgroundScope.launch {
                            harness.viewModel.effects.collect { effect ->
                                collectedEffects += effect
                            }
                        }
                        advanceUntilIdle()

                        harness.viewModel.onCatalogAction(
                            LibraryCatalogAction.CreatePlaylist(
                                name = "Late Bus Home",
                                primaryGenre = "Pop",
                                subgenre = "Dream Pop",
                            ),
                        )
                        harness.settleUiState { state ->
                            state.totalPlaylistCount == 1 && collectedEffects.size == 2
                        }
                        collectedEffects.shouldContainExactly(
                            LibraryEffect.ShowMessage(
                                UiText.Plural(
                                    res = I18nRes.plurals.library_message_synced_tracks,
                                    quantity = SampleTracks.size,
                                    SampleTracks.size,
                                ),
                            ),
                            LibraryEffect.ShowMessage(
                                UiText.Resource(
                                    I18nRes.string.library_message_playlist_created,
                                    "Late Bus Home",
                                ),
                            ),
                        )
                        collector.cancel()

                        val popGroup = harness.viewModel.uiState.value.playlistGroups.single()
                        popGroup.genreName shouldBe "POP"
                        popGroup.subgenres.single().label shouldBe "DREAM POP"
                        ("POP" in harness.viewModel.uiState.value.expandedGenreKeys) shouldBe true

                        harness.viewModel.onCatalogAction(
                            LibraryCatalogAction.ToggleGenreExpanded("POP"),
                        )
                        harness.settleUiState { state -> "POP" !in state.expandedGenreKeys }
                        ("POP" in harness.viewModel.uiState.value.expandedGenreKeys) shouldBe false

                        harness.viewModel.onCatalogAction(
                            LibraryCatalogAction.UpdateFilterConfig { config ->
                                config.copy(songSortOrder = SongSortOrder.TITLE)
                            },
                        )
                        harness.settleUiState { state ->
                            state.songSortOrder == SongSortOrder.TITLE
                        }
                        harness.viewModel.uiState.value.tracks.first().title shouldBe "Divenire"

                        harness.viewModel.onCatalogAction(
                            LibraryCatalogAction.ResetFiltersForTab(LibraryTab.TRACKS),
                        )
                        harness.settleUiState { state ->
                            state.songSortOrder == SongSortOrder.ADDED
                        }
                        harness.viewModel.uiState.value.tracks.shouldHaveSize(SampleTracks.size)
                    }
                }
            }
        }
    })

private const val MAX_SETTLE_ITERATIONS = 50
internal val TestLocalSourceId = SourceId("builtin.local")
internal val TestServerSourceId = SourceId("builtin.opensubsonic.test")
internal const val TestServerDisplayName = "Home Navidrome"

private val ServerTracks =
    listOf(
        SourceTrack(
            providerTrackId = "server-1",
            title = "Nuvole Bianche",
            artistName = "Ludovico Einaudi",
            albumTitle = "Una Mattina",
            trackNumber = 12,
            discNumber = 1,
            durationMs = 357_000L,
            uri = "https://example.test/stream/server-1",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "server-2",
            title = "Salt Road",
            artistName = "Other Band",
            albumTitle = "Salt Flats",
            trackNumber = 1,
            discNumber = 1,
            durationMs = 250_000L,
            uri = "https://example.test/stream/server-2",
            mimeType = "audio/flac",
        ),
    )

internal val SampleTracks =
    listOf(
        SourceTrack(
            providerTrackId = "track-1",
            title = "Nuvole Bianche",
            artistName = "Ludovico Einaudi",
            albumTitle = "Una Mattina",
            trackNumber = 12,
            discNumber = 1,
            durationMs = 357_000L,
            releaseYear = 2004,
            artworkUri = "file:///art/una.jpg",
            genres = listOf("Classical", "Piano"),
            uri = "file:///music/nuvole.flac",
            mimeType = "audio/flac",
        ),
        SourceTrack(
            providerTrackId = "track-2",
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
            providerTrackId = "track-3",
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
internal data class LibraryTestHarness(
    private val testScope: TestScope,
    val stateStore: StateStore,
    val libraryRepository: LibraryRepository,
    val playbackController: PlaybackController,
    val settingsRepository: TimbreSettingsRepository,
    val engine: FakeLibraryAudioEngine,
    val viewModel: LibraryViewModel,
    private val database: TimbreDatabase,
    private val dispatchers: AppDispatchers,
    private val viewModelScope: CoroutineScope,
) {
    fun newViewModel(): LibraryViewModel =
        LibraryViewModel(
            stateStore = stateStore,
            libraryRepository = libraryRepository,
            playbackController = playbackController,
            settingsRepository = settingsRepository,
            dispatchers = dispatchers,
            localSourceId = TestLocalSourceId,
            scope = viewModelScope,
        )

    suspend fun syncBothSources() {
        libraryRepository.syncSource(TestLocalSourceId)
        libraryRepository.syncSource(TestServerSourceId)
        addServerAccount()
        settleUiState { state -> state.sourceScopeOptions.size == 3 }
    }

    private fun addServerAccount() {
        database.timbreDatabaseQueries.upsertServerAccount(
            id = "account-test",
            source_id = TestServerSourceId.value,
            display_name = TestServerDisplayName,
            base_url = "https://example.test",
            username = "user",
            credential_id = "credential",
            is_enabled = 1L,
            created_at = 1L,
            server_type = "OPENSUBSONIC",
            use_legacy_auth = 0L,
            last_synced_at = null,
            last_sync_error = null,
            track_count = 0L,
        )
    }

    suspend fun settleUiState(viewModel: LibraryViewModel, predicate: (LibraryUiState) -> Boolean) {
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

    suspend fun scanAndSettle(expectedTrackCount: Int) {
        viewModel.onScanRequested()
        settleUiState { state -> !state.isScanning && state.tracks.size == expectedTrackCount }
    }

    suspend fun settleUiState(predicate: (LibraryUiState) -> Boolean) =
        settleUiState(viewModel, predicate)
}

private fun TestScope.createTestDispatchers(): AppDispatchers {
    val dispatcher = StandardTestDispatcher(testScheduler)
    return object : AppDispatchers {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
    }
}

private class InMemorySettingsDataStore : DataStore<TimbreSettings> {
    private val state = MutableStateFlow(TimbreSettings())

    override val data: Flow<TimbreSettings> = state

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings = transform(state.value).also { updated -> state.value = updated }
}

private fun TestScope.createSourceRegistry(
    scanProvider: suspend () -> Either<ExtensionError, List<SourceTrack>>,
): SourceRegistry =
    SourceRegistry(
        builtInSources =
            setOf(
                fakeLocalCatalogSource(scanBlock = scanProvider),
                fakeLocalCatalogSource(
                    sourceId = TestServerSourceId,
                    scanBlock = { ServerTracks.right() },
                ),
            ),
        externalExtensionLoader = NoOpExternalExtensionLoader,
        scope = backgroundScope,
    )

internal fun TestScope.createHarness(
    scanProvider: suspend () -> Either<ExtensionError, List<SourceTrack>> = {
        SampleTracks.right()
    },
): LibraryTestHarness {
    val dispatchers = createTestDispatchers()
    val settingsRepository = TimbreSettingsRepository(InMemorySettingsDataStore())
    val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
    val sourceRegistry = createSourceRegistry(scanProvider)
    val libraryRepository =
        DefaultLibraryRepository(database, sourceRegistry, dispatchers, clockEpochMs = { 1_000L })
    val engine = FakeLibraryAudioEngine()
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
    val stateStore = createInMemoryTimbreStateStore()
    val viewModel =
        LibraryViewModel(
            stateStore = stateStore,
            libraryRepository = libraryRepository,
            playbackController = playbackController,
            settingsRepository = settingsRepository,
            dispatchers = dispatchers,
            localSourceId = TestLocalSourceId,
            scope = backgroundScope,
        )
    return LibraryTestHarness(
        testScope = this,
        stateStore = stateStore,
        libraryRepository = libraryRepository,
        playbackController = playbackController,
        settingsRepository = settingsRepository,
        engine = engine,
        viewModel = viewModel,
        database = database,
        dispatchers = dispatchers,
        viewModelScope = backgroundScope,
    )
}

private fun fakeLocalCatalogSource(
    sourceId: SourceId = TestLocalSourceId,
    scanBlock: suspend () -> Either<ExtensionError, List<SourceTrack>>,
): CatalogMusicSource =
    object : CatalogMusicSource {
        override val manifest: ExtensionManifest =
            ExtensionManifest(
                id = sourceId.value,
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
            scanBlock().map { tracks -> CatalogScan(tracks) }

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
                        sampleRateHz = 44_100,
                        bitrateKbps = 900,
                        bitDepth = 16,
                        fileSizeBytes = 25_000_000L,
                        quality = SourceAudioQuality.LOSSLESS,
                    ),
                )
                .right()
    }

internal class FakeLibraryAudioEngine : PlatformAudioEngine {
    private val eventFlow = MutableSharedFlow<AudioEngineEvent>(extraBufferCapacity = 32)
    override val events: Flow<AudioEngineEvent> = eventFlow.asSharedFlow()

    override val capabilities: AudioDeviceCapabilities =
        AudioDeviceCapabilities(
            nativeCodecs = setOf("audio/flac", "audio/mpeg"),
            maxNativeSampleRateHz = 96_000,
            isBuiltinFfmpegAvailable = false,
        )

    val loadedStreams: MutableList<ResolvedAudioStream> = mutableListOf()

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

    override fun seekTo(positionMs: Long) = Unit

    override fun stop() = Unit

    override fun release() = Unit
}
