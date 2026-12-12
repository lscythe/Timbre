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
import dev.lscythe.app.timbre.core.model.StreamFormat
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.core.source.toAppError
import dev.lscythe.app.timbre.core.source.toDomainQuality
import dev.lscythe.app.timbre.core.source.toSourceQuality
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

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
        val attemptedSourceIds = mutableListOf<String>()

        for (trackSource in orderedSources) {
            val sourceIdValue = trackSource.sourceId.value
            if (sourceIdValue !in attemptedSourceIds) {
                attemptedSourceIds += sourceIdValue
            }
            val resolved = tryTrackSource(trackSource = trackSource, context = context)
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

    private suspend fun tryTrackSource(
        trackSource: TrackSource,
        context: AttemptContext,
    ): ResolvedAudioStream? {
        val musicSource =
            sourceRegistry
                .findById(trackSource.sourceId)
                .onLeft { notFound -> context.failures += notFound }
                .getOrNull() ?: return null

        val candidates =
            musicSource
                .resolveStreams(
                    providerTrackId = trackSource.providerTrackId,
                    requestedQuality = context.requestedQuality,
                )
                .onLeft { extError ->
                    context.failures += extError.toAppError(trackSource.sourceId)
                }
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
        val format =
            StreamFormat(
                codec = candidate.codec,
                mimeType = candidate.mimeType,
                sampleRateHz = candidate.sampleRateHz,
                isDolbyAtmos = candidate.quality == SourceAudioQuality.DOLBY_ATMOS,
            )
        val decoderKind =
            DecoderSelectionResolver.selectDecoder(format, context.engine.capabilities)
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

    private class AttemptContext(
        val track: Track,
        val requestedQuality: SourceAudioQuality,
        val engine: PlatformAudioEngine,
        val onBeforeLoad: (ResolvedAudioStream) -> Unit,
        val onLoadFailed: () -> Unit,
        val failures: MutableList<AppError> = mutableListOf(),
    )
}
