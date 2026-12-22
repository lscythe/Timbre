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
import arrow.core.right
import dev.lscythe.app.timbre.core.audio.AudioEngineEvent
import dev.lscythe.app.timbre.core.audio.PlatformAudioEngine
import dev.lscythe.app.timbre.core.audio.ResolvedAudioStream
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.core.ui.state.createInMemoryTimbreStateStore
import dev.lscythe.app.timbre.data.library.DefaultLibraryRepository
import dev.lscythe.app.timbre.data.library.DefaultPlayHistoryRepository
import dev.lscythe.app.timbre.data.playback.DefaultPlaybackController
import dev.lscythe.app.timbre.data.playback.DefaultQueueRepository
import dev.lscythe.app.timbre.data.playback.PlaybackStores
import dev.lscythe.app.timbre.domain.library.LibraryRepository
import dev.lscythe.app.timbre.domain.library.LocalScanController
import dev.lscythe.app.timbre.domain.library.LocalScanOutcome
import dev.lscythe.app.timbre.domain.library.LocalScanState
import dev.lscythe.app.timbre.domain.library.LocalScanTrigger
import dev.lscythe.app.timbre.domain.library.collection.LibraryCollectionRepository
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.extension.api.CatalogMusicSource
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import kotlin.random.Random
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.yield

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
    val database: TimbreDatabase,
    val dispatchers: AppDispatchers,
    val viewModelScope: CoroutineScope,
    val localScanController: FakeLocalScanController = FakeLocalScanController(),
) {
    fun newViewModel(
        collectionRepository: LibraryCollectionRepository,
        random: Random = Random(SHUFFLE_SEED),
    ): LibraryViewModel =
        LibraryViewModel(
            stateStore = stateStore,
            collectionRepository = collectionRepository,
            libraryRepository = libraryRepository,
            localScanController = localScanController,
            playbackController = playbackController,
            dispatchers = dispatchers,
            random = random,
            scope = viewModelScope,
        )

    suspend fun syncLocal() {
        libraryRepository.syncSource(TestLocalSourceId)
    }

    suspend fun syncBothSources() {
        libraryRepository.syncSource(TestLocalSourceId)
        libraryRepository.syncSource(TestServerSourceId)
        addServerAccount()
        testScope.advanceUntilIdle()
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

    suspend fun settle(viewModel: LibraryViewModel, predicate: (LibraryUiState) -> Boolean) {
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

private const val SHUFFLE_SEED = 7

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

private fun TestScope.createSourceRegistry(): SourceRegistry =
    SourceRegistry(
        builtInSources =
            setOf(
                fakeCatalogSource(sourceId = TestLocalSourceId, tracks = SampleTracks),
                fakeCatalogSource(sourceId = TestServerSourceId, tracks = ServerTracks),
            ),
        externalExtensionLoader = NoOpExternalExtensionLoader,
        scope = backgroundScope,
    )

internal class FakeLocalScanController : LocalScanController {
    val mutableState = MutableStateFlow(LocalScanState())
    val requestedTriggers = mutableListOf<LocalScanTrigger>()

    override val state: StateFlow<LocalScanState> = mutableState.asStateFlow()
    override val outcomes: Flow<LocalScanOutcome> = emptyFlow()

    override fun requestScan(trigger: LocalScanTrigger) {
        requestedTriggers += trigger
    }

    override suspend fun removeLocalLibrary(): Either<AppError, Int> = 0.right()
}

internal fun TestScope.createHarness(): LibraryTestHarness {
    val dispatchers = createTestDispatchers()
    val settingsRepository = TimbreSettingsRepository(InMemorySettingsDataStore())
    val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
    val sourceRegistry = createSourceRegistry()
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
    return LibraryTestHarness(
        testScope = this,
        stateStore = createInMemoryTimbreStateStore(),
        libraryRepository = libraryRepository,
        playbackController = playbackController,
        settingsRepository = settingsRepository,
        engine = engine,
        database = database,
        dispatchers = dispatchers,
        viewModelScope = backgroundScope,
    )
}

private fun fakeCatalogSource(sourceId: SourceId, tracks: List<SourceTrack>): CatalogMusicSource =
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
            CatalogScan(tracks).right()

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
