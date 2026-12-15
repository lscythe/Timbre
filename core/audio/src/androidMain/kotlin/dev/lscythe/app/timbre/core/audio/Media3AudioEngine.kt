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

package dev.lscythe.app.timbre.core.audio

import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import arrow.core.Either
import arrow.core.flatMap
import arrow.core.getOrElse
import arrow.core.left
import arrow.core.right
import com.google.common.util.concurrent.ListenableFuture
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.AudioCodecCatalog
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Android [PlatformAudioEngine] backed by Media3 [MediaController] and [TimbrePlaybackService]. */
class Media3AudioEngine(
    private val context: Context,
    private val dispatchers: AppDispatchers,
    private val scope: CoroutineScope,
) : PlatformAudioEngine {
    override val capabilities: AudioDeviceCapabilities =
        AudioDeviceCapabilities(
            nativeCodecs = NATIVE_CODECS,
            maxNativeSampleRateHz = MAX_NATIVE_SAMPLE_RATE_HZ,
            isDolbyAtmosSupported = false,
            isBuiltinFfmpegAvailable = false,
        )

    private val eventFlow =
        MutableSharedFlow<AudioEngineEvent>(extraBufferCapacity = EVENT_BUFFER_CAPACITY)
    override val events: Flow<AudioEngineEvent> = eventFlow.asSharedFlow()
    override val skipRequests: Flow<SkipDirection> = SessionSkipRequests.requests

    private val connectionMutex = Mutex()
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var positionTickerJob: Job? = null
    private var liveBitrateJob: Job? = null
    private var activeCodec: String = UNKNOWN_CODEC
    private var activeStreamUrl: String? = null
    private var activeSampleRateHz: Int? = null
    private var pendingStart: CompletableDeferred<AppError.Playback?>? = null
    @Volatile private var isReleased: Boolean = false

    private val playerListener =
        object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    pendingStart?.complete(null)
                    val tracks = controller?.currentTracks
                    if (tracks != null) {
                        Media3StreamTelemetry.extractFromTracks(tracks, activeCodec)
                            ?.let(eventFlow::tryEmit)
                    }
                }
                val isPlayRequested = controller?.playWhenReady == true
                if (playbackState == Player.STATE_BUFFERING && isPlayRequested) {
                    eventFlow.tryEmit(AudioEngineEvent.Buffering)
                } else if (playbackState == Player.STATE_ENDED) {
                    stopPositionTicker()
                    eventFlow.tryEmit(AudioEngineEvent.Ended)
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                Media3StreamTelemetry.extractFromTracks(tracks, activeCodec)
                    ?.let(eventFlow::tryEmit)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) {
                    stopPositionTicker()
                    eventFlow.tryEmit(AudioEngineEvent.Paused)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    eventFlow.tryEmit(AudioEngineEvent.Playing)
                    startPositionTicker()
                } else if (controller?.playbackState == Player.STATE_READY) {
                    stopPositionTicker()
                    eventFlow.tryEmit(AudioEngineEvent.Paused)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                stopPositionTicker()
                val playbackError = error.toPlaybackError()
                val start = pendingStart
                if (start != null && start.isActive) {
                    start.complete(playbackError)
                } else {
                    eventFlow.tryEmit(AudioEngineEvent.Error(playbackError))
                }
            }
        }

    override suspend fun loadAndPlay(stream: ResolvedAudioStream): Either<AppError.Playback, Unit> =
        withContext(dispatchers.main) {
            if (isReleased) {
                return@withContext AppError.Playback.StreamUnavailable(RELEASED_ERROR_MESSAGE)
                    .left()
            }
            stopPositionTicker()
            activeCodec = stream.streamInfo.codec
            activeStreamUrl = stream.url
            activeSampleRateHz = stream.streamInfo.sampleRateHz
            val start = CompletableDeferred<AppError.Playback?>()
            pendingStart = start
            try {
                Either.catch {
                        val activeController = getOrConnectController()
                        activeController.setMediaItem(stream.toMediaItem())
                        activeController.prepare()
                        activeController.play()
                    }
                    .mapLeft { throwable ->
                        AppError.Playback.StreamUnavailable(
                            throwable.message ?: DEFAULT_PLAYBACK_ERROR_MESSAGE,
                        )
                    }
                    .flatMap { start.await()?.left() ?: Unit.right() }
                    .onRight { startPositionTicker() }
            } finally {
                if (pendingStart === start) {
                    pendingStart = null
                }
            }
        }

    override fun play() {
        scope.launch(dispatchers.main) {
            val activeController = controller ?: return@launch
            activeController.play()
            startPositionTicker()
        }
    }

    override fun pause() {
        scope.launch(dispatchers.main) {
            stopPositionTicker()
            controller?.pause()
        }
    }

    override fun seekTo(positionMs: Long) {
        scope.launch(dispatchers.main) {
            val activeController = controller ?: return@launch
            val clamped = positionMs.coerceAtLeast(MIN_POSITION_MS)
            activeController.seekTo(clamped)
            eventFlow.tryEmit(
                AudioEngineEvent.PositionUpdated(
                    positionMs = clamped,
                    durationMs = activeController.duration.coerceAtLeast(MIN_POSITION_MS),
                ),
            )
        }
    }

    override fun stop() {
        scope.launch(dispatchers.main) {
            stopPositionTicker()
            controller?.stop()
        }
    }

    override fun clear() {
        scope.launch(dispatchers.main) {
            stopPositionTicker()
            controller?.let { activeController ->
                activeController.stop()
                activeController.clearMediaItems()
            }
        }
    }

    override fun release() {
        isReleased = true
        val releaseAction = Runnable {
            pendingStart?.complete(AppError.Playback.StreamUnavailable(RELEASED_ERROR_MESSAGE))
            stopPositionTicker()
            controller?.removeListener(playerListener)
            controller = null
            controllerFuture?.let { future -> MediaController.releaseFuture(future) }
            controllerFuture = null
        }
        val mainLooper = Looper.getMainLooper()
        if (Looper.myLooper() == mainLooper) {
            releaseAction.run()
        } else {
            Handler(mainLooper).post(releaseAction)
        }
    }

    private suspend fun getOrConnectController(): MediaController =
        connectionMutex.withLock {
            val existing = controller
            if (existing != null && existing.isConnected) {
                return@withLock existing
            }
            if (existing != null) {
                existing.removeListener(playerListener)
                controller = null
                controllerFuture?.let { oldFuture -> MediaController.releaseFuture(oldFuture) }
                controllerFuture = null
            }

            val token =
                SessionToken(context, ComponentName(context, TimbrePlaybackService::class.java))
            val future =
                controllerFuture
                    ?: MediaController.Builder(context, token).buildAsync().also {
                        controllerFuture = it
                    }
            val connected =
                try {
                    Either.catch { awaitFuture(future) }
                        .onLeft {
                            MediaController.releaseFuture(future)
                            controllerFuture = null
                        }
                        .getOrElse { throw it }
                } catch (e: CancellationException) {
                    if (controller == null) {
                        MediaController.releaseFuture(future)
                        controllerFuture = null
                    }
                    throw e
                }

            if (isReleased) {
                MediaController.releaseFuture(future)
                controllerFuture = null
                error(RELEASED_ERROR_MESSAGE)
            }

            connected.addListener(playerListener)
            controller = connected
            connected
        }

    private suspend fun <T> awaitFuture(future: ListenableFuture<T>): T =
        suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { future.cancel(false) }
            future.addListener(
                {
                    if (!continuation.isActive) {
                        return@addListener
                    }
                    try {
                        continuation.resume(future.get())
                    } catch (e: ExecutionException) {
                        continuation.resumeWithException(e.cause ?: e)
                    } catch (e: InterruptedException) {
                        Thread.currentThread().interrupt()
                        continuation.resumeWithException(e)
                    } catch (e: CancellationException) {
                        continuation.cancel(e)
                    }
                },
                DIRECT_EXECUTOR,
            )
        }

    private fun PlaybackException.toPlaybackError(): AppError.Playback {
        val message = message ?: DEFAULT_PLAYBACK_ERROR_MESSAGE
        return if (errorCode in UNSUPPORTED_FORMAT_ERROR_CODES) {
            AppError.Playback.UnsupportedCodec(
                codec = activeCodec,
                sampleRateHz = activeSampleRateHz,
                message = message,
            )
        } else {
            AppError.Playback.StreamUnavailable(message)
        }
    }

    private fun startPositionTicker() {
        if (positionTickerJob?.isActive != true) {
            positionTickerJob =
                launchMedia3PositionTicker(
                    scope = scope,
                    dispatchers = dispatchers,
                    controllerProvider = { controller },
                    eventFlow = eventFlow,
                )
        }
        val streamUrl = activeStreamUrl
        if (
            liveBitrateJob?.isActive != true &&
                streamUrl != null &&
                AudioCodecCatalog.shouldSampleLiveBitrate(activeCodec)
        ) {
            liveBitrateJob =
                Media3StreamTelemetry.launchLiveBitrateSampler(
                    context = context,
                    config =
                        LiveBitrateSamplerConfig(
                            streamUrl = streamUrl,
                            scope = scope,
                            dispatchers = dispatchers,
                            intervalMs = LIVE_BITRATE_SAMPLE_INTERVAL_MS,
                            readPositionIfActive = {
                                controller
                                    ?.takeIf { it.isPlaying && activeStreamUrl == streamUrl }
                                    ?.currentPosition
                            },
                            onSampled = { sampledKbps ->
                                if (activeStreamUrl == streamUrl) {
                                    eventFlow.tryEmit(
                                        AudioEngineEvent.StreamTelemetryUpdated(
                                            liveBitrateKbps = sampledKbps,
                                        ),
                                    )
                                }
                            },
                        ),
                )
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
        liveBitrateJob?.cancel()
        liveBitrateJob = null
    }

    companion object {
        private val NATIVE_CODECS: Set<String> =
            setOf(
                "audio/flac",
                "audio/mpeg",
                "audio/mp4",
                "audio/mp4a-latm",
                "audio/aac",
                "audio/ogg",
                "audio/opus",
                "audio/wav",
                "audio/x-matroska",
                "audio/webm",
                "audio/amr",
                "audio/amr-wb",
                "audio/3gpp",
            )
        private val UNSUPPORTED_FORMAT_ERROR_CODES: Set<Int> =
            setOf(
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            )
        private const val MAX_NATIVE_SAMPLE_RATE_HZ: Int = 192_000
        private const val EVENT_BUFFER_CAPACITY: Int = 64
        private const val LIVE_BITRATE_SAMPLE_INTERVAL_MS: Long = 1_500L
        private const val MIN_POSITION_MS: Long = 0L
        private const val UNKNOWN_CODEC: String = "unknown"
        private const val DEFAULT_PLAYBACK_ERROR_MESSAGE: String = "Media3 playback error"
        private const val RELEASED_ERROR_MESSAGE: String = "Media3AudioEngine has been released"
        private val DIRECT_EXECUTOR: Executor = Executor(Runnable::run)
    }
}

private const val MEDIA3_POSITION_TICK_INTERVAL_MS: Long = 250L

private fun launchMedia3PositionTicker(
    scope: CoroutineScope,
    dispatchers: AppDispatchers,
    controllerProvider: () -> MediaController?,
    eventFlow: MutableSharedFlow<AudioEngineEvent>,
): Job =
    scope.launch(dispatchers.main) {
        while (isActive) {
            val activeController = controllerProvider() ?: break
            if (activeController.isPlaying) {
                eventFlow.tryEmit(
                    AudioEngineEvent.PositionUpdated(
                        positionMs = activeController.currentPosition.coerceAtLeast(0L),
                        durationMs = activeController.duration.coerceAtLeast(0L),
                    ),
                )
            }
            delay(MEDIA3_POSITION_TICK_INTERVAL_MS.milliseconds)
        }
    }

private fun ResolvedAudioStream.toMediaItem(): MediaItem {
    val metadataBuilder =
        MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artistDisplayName)
            .setAlbumTitle(track.albumTitle)
    track.artworkUri?.takeIf(String::isNotBlank)?.let { artworkUri ->
        metadataBuilder.setArtworkUri(artworkUri.toUri())
    }
    return MediaItem.Builder()
        .setMediaId(track.id.value)
        .setUri(url.toUri())
        .setMediaMetadata(metadataBuilder.build())
        .build()
}
