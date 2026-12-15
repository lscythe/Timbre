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

import arrow.core.Either
import arrow.core.getOrElse
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import java.io.File
import java.io.IOException
import java.net.URI
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Pure-JDK Desktop [PlatformAudioEngine] using `javax.sound.sampled` for native uncompressed audio
 * playback without legacy third-party decoder dependencies.
 */
class JvmAudioEngine(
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

    private val sessionMutex = Mutex()
    private val pausedState = MutableStateFlow(false)
    private val releasedState = AtomicBoolean(false)
    private val loadGeneration = AtomicLong(INITIAL_GENERATION)
    private val pendingSeekMs = AtomicLong(NO_PENDING_SEEK)

    private val activeLine = AtomicReference<SourceDataLine?>(null)
    @Volatile private var playbackJob: Job? = null
    @Volatile private var loadedStream: ResolvedAudioStream? = null
    @Volatile private var hasReachedEnd: Boolean = false

    override suspend fun loadAndPlay(stream: ResolvedAudioStream): Either<AppError.Playback, Unit> =
        withContext(dispatchers.io) {
            if (releasedState.get()) {
                return@withContext AppError.Playback.UnsupportedCodec(
                        codec = stream.streamInfo.codec,
                        sampleRateHz = stream.streamInfo.sampleRateHz,
                        message = RELEASED_ERROR_MESSAGE,
                    )
                    .left()
            }
            val file =
                when {
                    stream.url.startsWith(FILE_URI_PREFIX, ignoreCase = true) ->
                        runCatching { File(URI(stream.url)) }.getOrNull()
                    URI_SCHEME_DELIMITER in stream.url -> null
                    else -> File(stream.url)
                }
            if (file == null || !file.exists() || !file.isFile) {
                return@withContext AppError.Playback.UnsupportedCodec(
                        codec = stream.streamInfo.codec,
                        sampleRateHz = stream.streamInfo.sampleRateHz,
                        message = "Audio file not found or unsupported URI: ${stream.url}",
                    )
                    .left()
            }
            val requestedGen = loadGeneration.incrementAndGet()
            sessionMutex.withLock {
                startPlaybackForGeneration(
                        file = file,
                        stream = stream,
                        requestedGen = requestedGen,
                    )
                    .mapLeft { throwable ->
                        AppError.Playback.UnsupportedCodec(
                            codec = stream.streamInfo.codec,
                            sampleRateHz = stream.streamInfo.sampleRateHz,
                            message = throwable.message ?: DEFAULT_ERROR_MESSAGE,
                        )
                    }
            }
        }

    override fun play() {
        if (releasedState.get()) {
            return
        }
        if (playbackJob?.isActive == true && !hasReachedEnd) {
            if (pausedState.compareAndSet(expect = true, update = false)) {
                eventFlow.tryEmit(AudioEngineEvent.Playing)
            }
            return
        }
        val streamToReplay = loadedStream ?: return
        scope.launch(dispatchers.io) { loadAndPlay(streamToReplay) }
    }

    override fun pause() {
        if (playbackJob?.isActive != true) {
            return
        }
        if (pausedState.compareAndSet(expect = false, update = true)) {
            eventFlow.tryEmit(AudioEngineEvent.Paused)
        }
    }

    override fun seekTo(positionMs: Long) {
        pendingSeekMs.set(positionMs.coerceAtLeast(MIN_POSITION_MS))
    }

    override fun stop() {
        loadGeneration.incrementAndGet()
        loadedStream = null
        playbackJob?.cancel()
        playbackJob = null
        pausedState.value = false
        pendingSeekMs.set(NO_PENDING_SEEK)
        activeLine.get()?.let { line ->
            try {
                line.stop()
                line.flush()
            } catch (_: SecurityException) {
                // Ignore mixer security errors during stop.
            }
        }
    }

    override fun release() {
        releasedState.set(true)
        stop()
    }

    private suspend fun startPlaybackForGeneration(
        file: File,
        stream: ResolvedAudioStream,
        requestedGen: Long,
    ): Either<Throwable, Unit> {
        if (releasedState.get() || loadGeneration.get() != requestedGen) {
            return Unit.right()
        }
        val previousJob = playbackJob
        stop()
        previousJob?.join()
        val activeGen = requestedGen + GENERATION_STEP
        if (releasedState.get() || loadGeneration.get() != activeGen) {
            return Unit.right()
        }
        return Either.catch {
            val opened = openPcmStream(file, stream.track.durationMs)
            val lineInfo = DataLine.Info(SourceDataLine::class.java, opened.format)
            val line =
                Either.catch {
                        require(AudioSystem.isLineSupported(lineInfo)) {
                            "No audio output line supports format: ${opened.format}"
                        }
                        (AudioSystem.getLine(lineInfo) as SourceDataLine).apply {
                            open(opened.format)
                        }
                    }
                    .onLeft { closeResources(opened) }
                    .getOrElse { throw it }
            if (releasedState.get() || loadGeneration.get() != activeGen) {
                closeResources(opened, line)
                return@catch
            }
            val streamRef = AtomicReference(opened)
            val resourcesClosed = AtomicBoolean(false)
            val cleanup: () -> Unit = {
                if (resourcesClosed.compareAndSet(false, true)) {
                    activeLine.compareAndSet(line, null)
                    closeResources(streamRef.get(), line)
                }
            }
            loadedStream = stream
            hasReachedEnd = false
            activeLine.set(line)
            eventFlow.tryEmit(opened.sourceFormat.toSourceTelemetryEvent())
            val job =
                scope.launch(dispatchers.io) { streamPcmAudio(file, streamRef, line, cleanup) }
            job.invokeOnCompletion { cleanup() }
            playbackJob = job
            if (releasedState.get() || loadGeneration.get() != activeGen) {
                stop()
            }
        }
    }

    private suspend fun streamPcmAudio(
        file: File,
        streamRef: AtomicReference<OpenedPcmStream>,
        line: SourceDataLine,
        onCleanup: () -> Unit,
    ) {
        try {
            Either.catch {
                    if (runPcmLoop(file, streamRef, line)) {
                        hasReachedEnd = true
                        val durationMs = streamRef.get().durationMs
                        eventFlow.tryEmit(AudioEngineEvent.PositionUpdated(durationMs, durationMs))
                        eventFlow.tryEmit(AudioEngineEvent.Ended)
                    }
                }
                .onLeft { throwable ->
                    val current = loadedStream
                    eventFlow.tryEmit(
                        AudioEngineEvent.Error(
                            AppError.Playback.UnsupportedCodec(
                                codec = current?.streamInfo?.codec ?: UNKNOWN_CODEC,
                                sampleRateHz = current?.streamInfo?.sampleRateHz,
                                message = throwable.message ?: DEFAULT_ERROR_MESSAGE,
                            ),
                        ),
                    )
                }
        } finally {
            onCleanup()
        }
    }

    private suspend fun runPcmLoop(
        file: File,
        streamRef: AtomicReference<OpenedPcmStream>,
        line: SourceDataLine,
    ): Boolean {
        val initialFrameSize = streamRef.get().format.frameSize.coerceAtLeast(MIN_FRAME_SIZE_BYTES)
        val bufferSize =
            (PCM_BUFFER_SIZE_BYTES / initialFrameSize).coerceAtLeast(MIN_FRAMES_PER_BUFFER) *
                initialFrameSize
        val buffer = ByteArray(bufferSize)
        var framesWritten = INITIAL_FRAMES_WRITTEN
        var lastEmitNanos = System.nanoTime()
        var isCompleted = false

        line.start()
        eventFlow.tryEmit(AudioEngineEvent.Playing)
        while (currentCoroutineContext().isActive && !isCompleted) {
            if (pausedState.value) {
                line.stop()
                pausedState.first { paused -> !paused }
                line.start()
            }
            val seekTargetMs = pendingSeekMs.getAndSet(NO_PENDING_SEEK)
            if (seekTargetMs != NO_PENDING_SEEK) {
                framesWritten = reopenAtSeekTarget(file, streamRef, line, seekTargetMs)
                lastEmitNanos = System.nanoTime()
            }
            val activeStream = streamRef.get()
            val frameSize = activeStream.format.frameSize.coerceAtLeast(MIN_FRAME_SIZE_BYTES)
            val bytesRead =
                withContext(dispatchers.io) {
                    activeStream.pcmStream.read(buffer, BUFFER_OFFSET, buffer.size)
                }
            if (bytesRead == EOF) {
                line.drain()
                isCompleted = true
            } else if (bytesRead >= frameSize) {
                val alignedBytes = bytesRead - bytesRead % frameSize
                line.write(buffer, BUFFER_OFFSET, alignedBytes)
                framesWritten += alignedBytes / frameSize
            }
            val now = System.nanoTime()
            if (!isCompleted && now - lastEmitNanos >= POSITION_INTERVAL_NANOS) {
                emitPcmPosition(
                    eventFlow = eventFlow,
                    frameRate = activeStream.format.frameRate,
                    durationMs = activeStream.durationMs,
                    framesWritten = framesWritten,
                )
                lastEmitNanos = now
            }
        }
        return isCompleted
    }

    private fun reopenAtSeekTarget(
        file: File,
        streamRef: AtomicReference<OpenedPcmStream>,
        line: SourceDataLine,
        seekTargetMs: Long,
    ): Long {
        line.flush()
        val current = streamRef.get()
        val reopened = openPcmStream(file, current.durationMs)
        streamRef.set(reopened)
        closeResources(current)
        val clampedMs =
            if (reopened.durationMs > MIN_POSITION_MS) {
                seekTargetMs.coerceIn(MIN_POSITION_MS, reopened.durationMs)
            } else {
                seekTargetMs.coerceAtLeast(MIN_POSITION_MS)
            }
        val frameRate = reopened.format.frameRate
        val frameSize = reopened.format.frameSize.coerceAtLeast(MIN_FRAME_SIZE_BYTES)
        val targetFrame =
            if (frameRate > ZERO_FRAME_RATE) {
                (clampedMs.toDouble() / MILLIS_PER_SECOND * frameRate.toDouble()).toLong()
            } else {
                INITIAL_FRAMES_WRITTEN
            }
        var remainingBytes = targetFrame * frameSize
        val discardSize =
            (PCM_BUFFER_SIZE_BYTES / frameSize).coerceAtLeast(MIN_FRAMES_PER_BUFFER) * frameSize
        val discardBuffer = ByteArray(discardSize)
        while (remainingBytes > INITIAL_FRAMES_WRITTEN) {
            val toRead = minOf(remainingBytes, discardBuffer.size.toLong()).toInt()
            val skipped = reopened.pcmStream.read(discardBuffer, BUFFER_OFFSET, toRead)
            if (skipped == EOF) {
                break
            }
            remainingBytes -= skipped
        }
        eventFlow.tryEmit(AudioEngineEvent.PositionUpdated(clampedMs, reopened.durationMs))
        return targetFrame
    }

    private fun openPcmStream(file: File, fallbackDurationMs: Long): OpenedPcmStream {
        val rawStream = AudioSystem.getAudioInputStream(file)
        val baseFormat = rawStream.format
        val durationMs =
            if (
                rawStream.frameLength != AudioSystem.NOT_SPECIFIED.toLong() &&
                    baseFormat.frameRate > ZERO_FRAME_RATE
            ) {
                (rawStream.frameLength.toDouble() / baseFormat.frameRate.toDouble() *
                        MILLIS_PER_SECOND)
                    .toLong()
            } else {
                fallbackDurationMs.coerceAtLeast(MIN_POSITION_MS)
            }
        val isStandardPcm =
            baseFormat.encoding == AudioFormat.Encoding.PCM_SIGNED &&
                baseFormat.sampleSizeInBits == PCM_SAMPLE_SIZE_BITS &&
                !baseFormat.isBigEndian
        if (isStandardPcm) {
            return OpenedPcmStream(null, rawStream, baseFormat, baseFormat, durationMs)
        }
        val targetFormat =
            AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                baseFormat.sampleRate,
                PCM_SAMPLE_SIZE_BITS,
                baseFormat.channels,
                baseFormat.channels * PCM_BYTES_PER_SAMPLE,
                baseFormat.sampleRate,
                false,
            )
        val decodedStream =
            Either.catch { AudioSystem.getAudioInputStream(targetFormat, rawStream) }
                .onLeft {
                    try {
                        rawStream.close()
                    } catch (_: IOException) {
                        // Ignore stream close errors during rollback.
                    }
                }
                .getOrElse { throw it }
        return OpenedPcmStream(rawStream, decodedStream, targetFormat, baseFormat, durationMs)
    }

    private fun closeResources(opened: OpenedPcmStream, line: SourceDataLine? = null) {
        line?.let { outputLine ->
            try {
                outputLine.stop()
                outputLine.flush()
                outputLine.close()
            } catch (_: SecurityException) {
                // Ignore mixer security errors during cleanup.
            }
        }
        try {
            opened.pcmStream.close()
        } catch (_: IOException) {
            // Ignore stream close errors during cleanup.
        }
        opened.sourceStream?.let { raw ->
            try {
                raw.close()
            } catch (_: IOException) {
                // Ignore underlying stream close errors during cleanup.
            }
        }
    }

    private data class OpenedPcmStream(
        val sourceStream: AudioInputStream?,
        val pcmStream: AudioInputStream,
        val format: AudioFormat,
        val sourceFormat: AudioFormat,
        val durationMs: Long,
    )

    companion object {
        private val NATIVE_CODECS: Set<String> =
            setOf("audio/wav", "audio/x-wav", "audio/aiff", "audio/x-aiff")
        private const val MAX_NATIVE_SAMPLE_RATE_HZ: Int = 192_000
        private const val EVENT_BUFFER_CAPACITY: Int = 64
        private const val PCM_SAMPLE_SIZE_BITS: Int = 16
        private const val PCM_BYTES_PER_SAMPLE: Int = 2
        private const val PCM_BUFFER_SIZE_BYTES: Int = 4_096
        private const val MIN_FRAME_SIZE_BYTES: Int = 1
        private const val MIN_FRAMES_PER_BUFFER: Int = 1
        private const val BUFFER_OFFSET: Int = 0
        private const val EOF: Int = -1
        private const val MIN_POSITION_MS: Long = 0L
        private const val INITIAL_FRAMES_WRITTEN: Long = 0L
        private const val INITIAL_GENERATION: Long = 0L
        private const val GENERATION_STEP: Long = 1L
        private const val NO_PENDING_SEEK: Long = -1L
        private const val ZERO_FRAME_RATE: Float = 0f
        private const val MILLIS_PER_SECOND: Double = 1_000.0
        private const val POSITION_INTERVAL_NANOS: Long = 250_000_000L
        private const val FILE_URI_PREFIX: String = "file:"
        private const val URI_SCHEME_DELIMITER: String = "://"
        private const val UNKNOWN_CODEC: String = "unknown"
        private const val DEFAULT_ERROR_MESSAGE: String =
            "Unsupported or unreadable JVM audio stream"
        private const val RELEASED_ERROR_MESSAGE: String = "JvmAudioEngine has been released"
    }
}

private const val PCM_BITS_PER_KILOBIT: Long = 1_000L
private const val PCM_ZERO_FRAME_RATE: Float = 0f
private const val PCM_MILLIS_PER_SECOND: Double = 1_000.0
private const val PCM_MIN_POSITION_MS: Long = 0L

private fun emitPcmPosition(
    eventFlow: MutableSharedFlow<AudioEngineEvent>,
    frameRate: Float,
    durationMs: Long,
    framesWritten: Long,
) {
    val posMs =
        frameRate
            .takeIf { rate -> rate > PCM_ZERO_FRAME_RATE }
            ?.let { rate ->
                (framesWritten.toDouble() / rate.toDouble() * PCM_MILLIS_PER_SECOND).toLong()
            } ?: PCM_MIN_POSITION_MS
    eventFlow.tryEmit(AudioEngineEvent.PositionUpdated(posMs, durationMs))
}

private val UncompressedEncodings =
    setOf(
        AudioFormat.Encoding.PCM_SIGNED,
        AudioFormat.Encoding.PCM_UNSIGNED,
        AudioFormat.Encoding.PCM_FLOAT,
    )

internal fun AudioFormat.toSourceTelemetryEvent(): AudioEngineEvent.StreamTelemetryUpdated {
    val sampleRateHz = sampleRate.toInt().takeIf { it > 0 }
    val bitDepth = sampleSizeInBits.takeIf { it > 0 }
    val channels = channels.takeIf { it > 0 }
    val bitrateKbps =
        if (encoding in UncompressedEncodings) {
            pcmBitrateKbps(sampleRateHz, bitDepth, channels)
        } else {
            null
        }
    return AudioEngineEvent.StreamTelemetryUpdated(
        sampleRateHz = sampleRateHz,
        bitDepth = bitDepth,
        channelCount = channels,
        bitrateKbps = bitrateKbps,
    )
}

private fun pcmBitrateKbps(sampleRateHz: Int?, bitDepth: Int?, channels: Int?): Int? {
    if (sampleRateHz == null || bitDepth == null || channels == null) {
        return null
    }
    return (sampleRateHz.toLong() * bitDepth * channels / PCM_BITS_PER_KILOBIT).toInt()
}
