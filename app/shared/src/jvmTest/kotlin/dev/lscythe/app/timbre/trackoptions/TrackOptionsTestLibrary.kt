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

package dev.lscythe.app.timbre.trackoptions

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
import dev.lscythe.app.timbre.core.model.TrackId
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
import dev.lscythe.app.timbre.domain.library.PossibleDuplicate
import dev.lscythe.app.timbre.domain.library.TrackMergeRepository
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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

internal val TestLocalSourceId = SourceId("builtin.local")
internal val TestServerSourceId = SourceId("builtin.opensubsonic.test")
internal const val TEST_SERVER_NAME = "Home Navidrome"

private val LocalTracks =
    listOf(
        sourceTrack("t1", "Harbour Lights", "Marlowe Fen", "Low Tide Radio"),
        sourceTrack("t2", "Night Ferry", "Marlowe Fen", "Low Tide Radio"),
    )

private val ServerTracks = listOf(sourceTrack("server-1", "Salt Road", "Other Band", "Salt Flats"))

private fun sourceTrack(id: String, title: String, artist: String, album: String) =
    SourceTrack(
        providerTrackId = id,
        title = title,
        artistName = artist,
        albumTitle = album,
        durationMs = 200_000L,
    )

internal class TrackOptionsTestLibrary(
    private val testScope: TestScope,
    private val database: TimbreDatabase,
    val dispatchers: AppDispatchers,
    val libraryRepository: DefaultLibraryRepository,
    val playbackActions: TrackPlaybackActions,
) {
    val playlistRepository = DefaultPlaylistRepository(database, dispatchers)
    val savedItemsRepository = DefaultSavedItemsRepository(database, dispatchers)

    suspend fun syncLocal() {
        libraryRepository.syncSource(TestLocalSourceId)
    }

    suspend fun syncBothSources() {
        syncLocal()
        libraryRepository.syncSource(TestServerSourceId)
        database.timbreDatabaseQueries.upsertServerAccount(
            id = "account-test",
            source_id = TestServerSourceId.value,
            display_name = TEST_SERVER_NAME,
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
        testScope.advanceUntilIdle()
    }
}

internal fun TestScope.createTrackOptionsTestLibrary(): TrackOptionsTestLibrary {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }
    val database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory())
    val registry =
        SourceRegistry(
            builtInSources =
                setOf(
                    FakeCatalogSource(TestLocalSourceId, LocalTracks),
                    FakeCatalogSource(TestServerSourceId, ServerTracks),
                ),
            externalExtensionLoader = NoOpExternalExtensionLoader,
            scope = backgroundScope,
        )
    val libraryRepository = DefaultLibraryRepository(database, registry, dispatchers)
    val playbackController =
        DefaultPlaybackController(
            engine = StubAudioEngine(),
            sourceRegistry = registry,
            settingsRepository = TimbreSettingsRepository(InMemorySettingsStore()),
            stores =
                PlaybackStores(
                    trackLookup = libraryRepository,
                    queueRepository = DefaultQueueRepository(database, dispatchers),
                    playHistoryStore = DefaultPlayHistoryRepository(database, dispatchers),
                ),
            dispatchers = dispatchers,
            scope = backgroundScope,
        )
    return TrackOptionsTestLibrary(
        testScope = this,
        database = database,
        dispatchers = dispatchers,
        libraryRepository = libraryRepository,
        playbackActions =
            TrackPlaybackActions(
                queueTrack = QueueTrackUseCase(libraryRepository, playbackController),
                startTrackMix = StartTrackMixUseCase(libraryRepository, playbackController),
            ),
    )
}

internal class FakeTrackMergeRepository(
    var mergeResult: Either<AppError.Storage, TrackMergeResult> =
        TrackMergeResult.Merged(TrackId("survivor")).right(),
    var unmergeResult: Either<AppError.Storage, TrackId?> = TrackId("split-off").right(),
) : TrackMergeRepository {
    val merges = mutableListOf<Pair<TrackId, TrackId>>()
    val unmerges = mutableListOf<Pair<TrackId, SourceId>>()

    override fun observePossibleDuplicates(): Flow<List<PossibleDuplicate>> =
        MutableStateFlow(emptyList())

    override suspend fun mergeTracks(
        first: TrackId,
        second: TrackId,
    ): Either<AppError.Storage, TrackMergeResult> {
        merges += first to second
        return mergeResult
    }

    override suspend fun unmergeSource(
        trackId: TrackId,
        sourceId: SourceId,
    ): Either<AppError.Storage, TrackId?> {
        unmerges += trackId to sourceId
        return unmergeResult
    }

    override suspend fun dismissPossibleDuplicate(
        first: TrackId,
        second: TrackId,
    ): Either<AppError.Storage, Unit> = Unit.right()
}

private class InMemorySettingsStore : DataStore<TimbreSettings> {
    private val state = MutableStateFlow(TimbreSettings())
    override val data: Flow<TimbreSettings> = state

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings = transform(state.value).also { updated -> state.value = updated }
}

private class StubAudioEngine : PlatformAudioEngine {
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

private class FakeCatalogSource(
    sourceId: SourceId,
    private val tracks: List<SourceTrack>,
) : CatalogMusicSource {
    override val manifest: ExtensionManifest =
        ExtensionManifest(
            id = sourceId.value,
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
