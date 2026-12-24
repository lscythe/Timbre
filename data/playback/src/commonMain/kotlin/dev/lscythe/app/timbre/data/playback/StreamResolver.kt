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

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.audio.PlatformAudioEngine
import dev.lscythe.app.timbre.core.audio.ResolvedAudioStream
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.AudioCodecCatalog
import dev.lscythe.app.timbre.core.model.AudioStreamInfo
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.model.DecoderSelectionResolver
import dev.lscythe.app.timbre.core.model.EffectiveQualityResolver
import dev.lscythe.app.timbre.core.model.SongPreference
import dev.lscythe.app.timbre.core.model.StreamFormat
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.core.model.UnsupportedStreamFormat
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.core.source.toAppError
import dev.lscythe.app.timbre.core.source.toDomainQuality
import dev.lscythe.app.timbre.core.source.toSourceQuality
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull

private typealias Resolution = Either<AppError, List<StreamCandidate>>

private val RankingTimeout = 3.seconds

/** Resolves playable audio streams across ordered track sources with automatic failover. */
class StreamResolver(
    private val sourceRegistry: SourceRegistry,
) {
    suspend fun resolveAndPlay(
        track: Track,
        settings: TimbreSettings,
        engine: PlatformAudioEngine,
        isMeteredNetwork: Boolean = false,
        onBeforeLoad: (ResolvedAudioStream) -> Unit = {},
        onLoadFailed: () -> Unit = {},
    ): Either<AppError.Playback.AllProvidersExhausted, ResolvedAudioStream> {
        val orderedSources =
            sourceRegistry.orderTrackSources(
                candidates = track.sources,
                providerOrder = settings.audioQuality.providerOrder,
                songPreference = settings.audioQuality.songPreference,
            )
        if (orderedSources.isEmpty()) {
            return AppError.Playback.AllProvidersExhausted(
                    trackTitle = track.title,
                    attemptedSourceIds = emptyList(),
                    failures = emptyList(),
                    message = "No audio sources configured for track '${track.title}'",
                )
                .left()
        }

        val effectiveQuality =
            EffectiveQualityResolver.resolve(
                settings = settings.audioQuality,
                capabilities = engine.capabilities,
                isMeteredNetwork = isMeteredNetwork,
            )
        val context =
            AttemptContext(
                track = track,
                requestedQuality = effectiveQuality.toSourceQuality(),
                engine = engine,
                onBeforeLoad = onBeforeLoad,
                onLoadFailed = onLoadFailed,
            )
        val copies = copiesInPlayOrder(orderedSources, settings, context)
        val attemptedSourceIds = mutableListOf<String>()

        for (copy in copies) {
            val sourceIdValue = copy.trackSource.sourceId.value
            if (sourceIdValue !in attemptedSourceIds) {
                attemptedSourceIds += sourceIdValue
            }
            val resolved = tryCopy(copy = copy, context = context)
            if (resolved != null) {
                return resolved.right()
            }
        }

        return AppError.Playback.AllProvidersExhausted(
                trackTitle = track.title,
                attemptedSourceIds = attemptedSourceIds.toList(),
                failures = context.failures.toList(),
                message = buildFailureMessage(track, context.failures),
            )
            .left()
    }

    private suspend fun copiesInPlayOrder(
        trackSources: List<TrackSource>,
        settings: TimbreSettings,
        context: AttemptContext,
    ): List<Copy> {
        val isRankedByQuality =
            settings.audioQuality.songPreference == SongPreference.BEST_QUALITY &&
                trackSources.size > 1
        return if (isRankedByQuality) {
            rankByQuality(trackSources, context)
        } else {
            trackSources.map(::Copy)
        }
    }

    private suspend fun rankByQuality(
        trackSources: List<TrackSource>,
        context: AttemptContext,
    ): List<Copy> = coroutineScope {
        trackSources
            .map { trackSource ->
                async {
                    val resolution =
                        withTimeoutOrNull(RankingTimeout) { resolve(trackSource, context) }
                    Copy(trackSource, resolution, bestQuality(resolution, context.engine))
                }
            }
            .awaitAll()
    }
        .sortedWith(
            compareBy<Copy> { it.resolution == null }
                .thenBy(nullsLast(reverseOrder())) { it.quality },
        )

    private fun bestQuality(resolution: Resolution?, engine: PlatformAudioEngine): CopyQuality? =
        resolution
            ?.getOrNull()
            ?.firstOrNull { candidate ->
                !candidate.isDrmProtected && selectDecoder(candidate, engine).isRight()
            }
            ?.toCopyQuality()

    private suspend fun resolve(trackSource: TrackSource, context: AttemptContext): Resolution =
        sourceRegistry.findById(trackSource.sourceId).flatMap { musicSource ->
            musicSource
                .resolveStreams(
                    providerTrackId = trackSource.providerTrackId,
                    requestedQuality = context.requestedQuality,
                )
                .mapLeft { extError -> extError.toAppError(trackSource.sourceId) }
        }

    private suspend fun tryCopy(copy: Copy, context: AttemptContext): ResolvedAudioStream? {
        val trackSource = copy.trackSource
        val candidates =
            (copy.resolution ?: resolve(trackSource, context))
                .onLeft { error -> context.failures += error }
                .getOrNull() ?: return null

        val playableCandidates = candidates.filterNot(StreamCandidate::isDrmProtected)
        if (playableCandidates.isEmpty()) {
            context.failures +=
                AppError.Playback.StreamUnavailable(
                    "Source '${trackSource.sourceId.value}' returned no non-DRM stream candidates",
                )
            return null
        }

        return playableCandidates.firstNotNullOfOrNull { candidate ->
            tryCandidate(trackSource = trackSource, candidate = candidate, context = context)
        }
    }

    private suspend fun tryCandidate(
        trackSource: TrackSource,
        candidate: StreamCandidate,
        context: AttemptContext,
    ): ResolvedAudioStream? {
        val decoderKind =
            selectDecoder(candidate, context.engine)
                .onLeft { unsupported -> context.failures += unsupported.toAppError() }
                .getOrNull() ?: return null

        val resolvedStream =
            ResolvedAudioStream(
                track = context.track,
                url = candidate.url,
                headers = candidate.headers,
                streamInfo = candidate.toAudioStreamInfo(decoderKind, trackSource),
            )

        currentCoroutineContext().ensureActive()
        sourceRegistry.findById(trackSource.sourceId).onLeft { removed ->
            context.failures += removed
            return null
        }
        context.onBeforeLoad(resolvedStream)
        return context.engine
            .loadAndPlay(resolvedStream)
            .fold(
                ifLeft = { playbackError ->
                    context.onLoadFailed()
                    context.failures += playbackError
                    null
                },
                ifRight = { resolvedStream },
            )
    }

    private fun selectDecoder(
        candidate: StreamCandidate,
        engine: PlatformAudioEngine,
    ): Either<UnsupportedStreamFormat, DecoderKind> =
        DecoderSelectionResolver.selectDecoder(
            format =
                StreamFormat(
                    codec = candidate.codec,
                    mimeType = candidate.mimeType,
                    sampleRateHz = candidate.sampleRateHz,
                    isDolbyAtmos = candidate.quality == SourceAudioQuality.DOLBY_ATMOS,
                ),
            capabilities = engine.capabilities,
        )

    private fun StreamCandidate.toAudioStreamInfo(
        decoderKind: DecoderKind,
        trackSource: TrackSource,
    ): AudioStreamInfo =
        AudioStreamInfo(
            codec = codec,
            sampleRateHz = sampleRateHz,
            bitrateKbps = bitrateKbps,
            isVariableBitrate = AudioCodecCatalog.isVariableBitrateCodec(codec),
            bitDepth = AudioCodecCatalog.effectiveBitDepth(codec, bitDepth),
            fileSizeBytes = fileSizeBytes,
            quality = quality.toDomainQuality(),
            decoderKind = decoderKind,
            sourceId = trackSource.sourceId,
            containerFormat = containerFormat,
            channelCount = channelCount,
        )

    private fun buildFailureMessage(track: Track, failures: List<AppError>): String =
        if (failures.isEmpty()) {
            "All providers failed to play track '${track.title}'"
        } else {
            "All providers failed to play track '${track.title}': " +
                failures.joinToString("; ", transform = AppError::message)
        }

    private class Copy(
        val trackSource: TrackSource,
        val resolution: Resolution? = null,
        val quality: CopyQuality? = null,
    )

    private class AttemptContext(
        val track: Track,
        val requestedQuality: SourceAudioQuality,
        val engine: PlatformAudioEngine,
        val onBeforeLoad: (ResolvedAudioStream) -> Unit,
        val onLoadFailed: () -> Unit,
        val failures: MutableList<AppError> = mutableListOf(),
    )
}
