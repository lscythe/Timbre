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

package dev.lscythe.app.timbre.data.playback

import androidx.datastore.core.DataStore
import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.audio.AudioEngineEvent
import dev.lscythe.app.timbre.core.audio.PlatformAudioEngine
import dev.lscythe.app.timbre.core.audio.ResolvedAudioStream
import dev.lscythe.app.timbre.core.audio.SkipDirection
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import dev.lscythe.app.timbre.core.model.PlayEvent
import dev.lscythe.app.timbre.core.model.QueueItem
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.domain.library.PlayHistoryStore
import dev.lscythe.app.timbre.domain.library.TrackLookup
import dev.lscythe.app.timbre.domain.playback.PlaybackController
import dev.lscythe.app.timbre.domain.playback.QueueRepository
import dev.lscythe.app.timbre.domain.playback.SavedQueue
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import kotlin.random.Random
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

internal val LocalSourceId: SourceId = SourceId("builtin.local")

internal val SampleTrack1: Track = sampleTrack(index = 1, durationMs = 180_000L)
internal val SampleTrack2: Track = sampleTrack(index = 2, durationMs = 210_000L)
internal val SampleTrack3: Track = sampleTrack(index = 3, durationMs = 240_000L)
internal val SampleTrack4: Track = sampleTrack(index = 4, durationMs = 195_000L)

internal fun sampleTrack(index: Int, durationMs: Long): Track =
    Track(
        id = TrackId("track-$index"),
        title = "Track $index",
        artistDisplayName = "Artist $index",
        durationMs = durationMs,
        sources =
            listOf(
                TrackSource(
                    sourceId = LocalSourceId,
                    providerTrackId = "provider-$index",
                    uri = "file:///music/track-$index.flac",
                    mimeType = "audio/flac",
                ),
            ),
    )

internal fun defaultFlacCandidate(url: String): StreamCandidate =
    StreamCandidate(
        url = url,
        codec = "FLAC",
        mimeType = "audio/flac",
        sampleRateHz = 44_100,
        bitrateKbps = 900,
        bitDepth = 16,
        fileSizeBytes = 25_000_000L,
        quality = SourceAudioQuality.LOSSLESS,
    )

internal fun fakeMusicSource(
    id: String,
    resolve: suspend (String, SourceAudioQuality) -> Either<ExtensionError, List<StreamCandidate>>,
): MusicSource =
    object : MusicSource {
        override val manifest: ExtensionManifest =
            ExtensionManifest(
                id = id,
                name = id,
                version = "1.0.0",
                author = "Test",
                capabilities = setOf(ExtensionCapability.STREAM_AUDIO),
                isBuiltIn = true,
            )

        override suspend fun search(
            query: String,
            limit: Int,
        ): Either<ExtensionError, List<SourceTrack>> = emptyList<SourceTrack>().right()

        override suspend fun resolveStreams(
            providerTrackId: String,
            requestedQuality: SourceAudioQuality,
        ): Either<ExtensionError, List<StreamCandidate>> =
            resolve(providerTrackId, requestedQuality)
    }

internal class PlaybackTestFixture(
    val controller: PlaybackController,
    val engine: FakePlatformAudioEngine,
    val queueStore: InMemoryQueueStore,
    val historyStore: InMemoryPlayHistoryStore,
)

internal fun TestScope.createPlaybackFixture(
    tracks: List<Track>,
    sources: Set<MusicSource> =
        setOf(
            fakeMusicSource(id = LocalSourceId.value) { providerTrackId, _ ->
                listOf(defaultFlacCandidate(url = "file:///$providerTrackId.flac")).right()
            },
        ),
    initialSettings: TimbreSettings = TimbreSettings(),
    isMeteredNetwork: () -> Boolean = { false },
    clockEpochMs: () -> Long = { 1_000L },
    random: Random = Random(seed = 0),
    dynamicSources: StateFlow<List<MusicSource>> = MutableStateFlow(emptyList()),
): PlaybackTestFixture {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }
    val engine = FakePlatformAudioEngine()
    val sourceRegistry =
        SourceRegistry(
            builtInSources = sources,
            externalExtensionLoader = NoOpExternalExtensionLoader,
            scope = backgroundScope,
            dynamicSources = dynamicSources,
        )
    val settingsRepository = TimbreSettingsRepository(InMemorySettingsDataStore(initialSettings))
    val trackLookup = InMemoryTrackLookup(tracks)
    val queueStore = InMemoryQueueStore()
    val historyStore = InMemoryPlayHistoryStore()
    val controller =
        DefaultPlaybackController(
            engine = engine,
            sourceRegistry = sourceRegistry,
            settingsRepository = settingsRepository,
            stores =
                PlaybackStores(
                    trackLookup = trackLookup,
                    queueRepository = queueStore,
                    playHistoryStore = historyStore,
                ),
            dispatchers = dispatchers,
            scope = backgroundScope,
            isMeteredNetwork = isMeteredNetwork,
            clockEpochMs = clockEpochMs,
            random = random,
        )
    return PlaybackTestFixture(
        controller = controller,
        engine = engine,
        queueStore = queueStore,
        historyStore = historyStore,
    )
}

internal class FakePlatformAudioEngine(
    override val capabilities: AudioDeviceCapabilities =
        AudioDeviceCapabilities(
            nativeCodecs = setOf("audio/flac", "audio/mpeg", "audio/mp4a-latm"),
            maxNativeSampleRateHz = 96_000,
            isBuiltinFfmpegAvailable = false,
        ),
) : PlatformAudioEngine {
    private val eventFlow = MutableSharedFlow<AudioEngineEvent>(extraBufferCapacity = 64)
    override val events: Flow<AudioEngineEvent> = eventFlow.asSharedFlow()

    private val skipRequestFlow = MutableSharedFlow<SkipDirection>(extraBufferCapacity = 8)
    override val skipRequests: Flow<SkipDirection> = skipRequestFlow.asSharedFlow()

    val loadedStreams: MutableList<ResolvedAudioStream> = mutableListOf()
    val seekHistory: MutableList<Long> = mutableListOf()
    var stopCount: Int = 0
        private set

    var clearCount: Int = 0
        private set

    var isEmittingPlayingOnLoad: Boolean = true
    var loadResultProvider: (ResolvedAudioStream) -> Either<AppError.Playback, Unit> = {
        Unit.right()
    }

    override suspend fun loadAndPlay(stream: ResolvedAudioStream): Either<AppError.Playback, Unit> {
        val result = loadResultProvider(stream)
        if (result.isRight()) {
            loadedStreams += stream
            if (isEmittingPlayingOnLoad) {
                eventFlow.tryEmit(AudioEngineEvent.Playing)
            }
        }
        return result
    }

    override fun play() {
        eventFlow.tryEmit(AudioEngineEvent.Playing)
    }

    override fun pause() {
        eventFlow.tryEmit(AudioEngineEvent.Paused)
    }

    override fun seekTo(positionMs: Long) {
        seekHistory += positionMs
    }

    override fun stop() {
        stopCount++
    }

    override fun clear() {
        clearCount++
    }

    override fun release() = Unit

    fun emitEvent(event: AudioEngineEvent) {
        eventFlow.tryEmit(event)
    }

    fun requestSkip(direction: SkipDirection) {
        skipRequestFlow.tryEmit(direction)
    }
}

internal class InMemorySettingsDataStore(
    initialValue: TimbreSettings,
) : DataStore<TimbreSettings> {
    private val state = MutableStateFlow(initialValue)
    override val data: Flow<TimbreSettings> = state

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings = state.updateAndGet { current -> transform(current) }
}

internal class InMemoryTrackLookup(
    tracks: List<Track>,
) : TrackLookup {
    private val byId = tracks.associateBy(Track::id)

    override suspend fun findTracksByIds(
        ids: List<TrackId>,
    ): Either<AppError.Storage, List<Track>> = ids.mapNotNull(byId::get).right()
}

internal class InMemoryQueueStore : QueueRepository {
    var saved: SavedQueue = SavedQueue()

    var savedItems: List<QueueItem>
        get() = saved.items
        set(value) {
            saved = SavedQueue(value)
        }

    override suspend fun loadQueue(): Either<AppError.Storage, SavedQueue> = saved.right()

    override suspend fun saveQueue(queue: SavedQueue): Either<AppError.Storage, Unit> {
        saved = queue
        return Unit.right()
    }
}

internal class InMemoryPlayHistoryStore : PlayHistoryStore {
    val events: MutableList<PlayEvent> = mutableListOf()

    override suspend fun recordPlayEvent(event: PlayEvent): Either<AppError.Storage, Unit> {
        events += event
        return Unit.right()
    }
}
