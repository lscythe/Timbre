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

package dev.lscythe.app.timbre.feature.player

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.model.AudioCodecCatalog
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.ui.model.AudioStreamUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

private const val LOCAL_SOURCE_ID = "builtin.local"
private const val STANDARD_MIXER_RATE_HZ = 48_000
private const val BYTES_PER_KB = 1_024L
private const val BYTES_PER_MB = BYTES_PER_KB * BYTES_PER_KB
private const val TENTHS_MULTIPLIER = 10
private const val DEFAULT_BIT_DEPTH = 16
private const val MONO_CHANNELS = 1
private const val STEREO_CHANNELS = 2
private const val UNKNOWN_VALUE = "-"

private val DecoderDisplayLabels: Map<DecoderKind, String> =
    mapOf(
        DecoderKind.PLATFORM_NATIVE to "Platform decoder",
        DecoderKind.BUILTIN_FFMPEG to "FFmpeg decoder",
        DecoderKind.THIRD_PARTY_MODULE to "External decoder",
    )

enum class SignalNodeShape {
    CIRCLE,
    SQUARE,
    ACCENT_CIRCLE,
}

@Immutable
data class SignalPathStageUi(
    val title: String,
    val subtitle: String,
    val trailingValue: String,
    val shape: SignalNodeShape,
    val isTrailingAccented: Boolean = false,
)

@Immutable
data class AudioSpecRowUi(
    val label: String,
    val value: String,
)

@Immutable
data class AudioGuideItemUi(
    val token: String,
    val title: String,
    val explanation: String,
)

@Immutable
data class AudioDetailsUi(
    val heroStatus: String,
    val heroHeadline: String,
    val heroDescription: String,
    val signalPath: ImmutableList<SignalPathStageUi>,
    val bitrateTitle: String,
    val bitrateValue: String,
    val bitrateCaption: String,
    val deliveryValue: String,
    val deliveryCaption: String,
    val fileSpecs: ImmutableList<AudioSpecRowUi>,
    val guideItems: ImmutableList<AudioGuideItemUi>,
    val copyableSummary: String,
)

/**
 * Formats stable [TrackUi] and [AudioStreamUi] models into an [AudioDetailsUi] snapshot for the
 * Audio Details bottom sheet.
 */
internal object AudioDetailsFormatter {
    fun buildUiModel(
        track: TrackUi,
        stream: AudioStreamUi?,
        isBitPerfectEnabled: Boolean,
    ): AudioDetailsUi {
        val isLossless = isLosslessStream(stream)
        val sourceRateHz = stream?.sampleRateHz
        val isResamplingRequired =
            !isBitPerfectEnabled && sourceRateHz != null && sourceRateHz > STANDARD_MIXER_RATE_HZ
        val sourceId = stream?.sourceId?.value ?: track.primarySourceId?.value
        val isLocal = sourceId == null || sourceId == LOCAL_SOURCE_ID

        val [heroStatus, heroHeadline, heroDescription] =
            buildHeroCopy(stream, isLossless, isBitPerfectEnabled, isResamplingRequired)
        val [bitrateTitle, bitrateValue, bitrateCaption] = buildBitrateMeta(stream)
        val signalPath =
            buildSignalPath(
                stream = stream,
                isLocal = isLocal,
                isBitPerfectEnabled = isBitPerfectEnabled,
                isResamplingRequired = isResamplingRequired,
            )
        val fileSpecs = buildFileSpecs(track = track, stream = stream, isLocal = isLocal)

        return AudioDetailsUi(
            heroStatus = heroStatus,
            heroHeadline = heroHeadline,
            heroDescription = heroDescription,
            signalPath = signalPath,
            bitrateTitle = bitrateTitle,
            bitrateValue = bitrateValue,
            bitrateCaption = bitrateCaption,
            deliveryValue = if (isLocal) "LOCAL" else "STREAM",
            deliveryCaption = if (isLocal) "DIRECT FILE" else "NETWORK",
            fileSpecs = fileSpecs,
            guideItems = buildGuideItems(stream),
            copyableSummary = buildCopyableSummary(track, heroHeadline, fileSpecs),
        )
    }

    private fun buildHeroCopy(
        stream: AudioStreamUi?,
        isLossless: Boolean,
        isBitPerfectEnabled: Boolean,
        isResamplingRequired: Boolean,
    ): Triple<String, String, String> {
        val headline = (stream?.quality?.displayLabel ?: "AUDIO STREAM").uppercase()
        return when {
            stream == null ->
                Triple(
                    "STREAM DETAILS",
                    headline,
                    "Playback stream metadata will appear as soon as the audio engine " +
                        "prepares this track.",
                )

            isLossless && isBitPerfectEnabled ->
                Triple(
                    "BIT-PERFECT · BYPASS",
                    headline,
                    "EQ, effects, and resampling are bypassed to keep the lossless " +
                        "signal untouched.",
                )

            isLossless && isResamplingRequired ->
                Triple(
                    "PROCESSED · NOT BIT-PERFECT",
                    headline,
                    "The file is lossless, but the device's 48 kHz mixer resamples it " +
                        "on the way out.",
                )

            isLossless ->
                Triple(
                    "PROCESSED · SYSTEM MIXER",
                    headline,
                    "The file is lossless and plays through the device's standard audio " +
                        "output mixer.",
                )

            else ->
                Triple(
                    "LOSSY · DECODED TO PCM",
                    headline,
                    "Compressed ${stream.codec} stream decoded cleanly to PCM for playback.",
                )
        }
    }

    private fun buildSignalPath(
        stream: AudioStreamUi?,
        isLocal: Boolean,
        isBitPerfectEnabled: Boolean,
        isResamplingRequired: Boolean,
    ): ImmutableList<SignalPathStageUi> {
        val codec = stream?.codec?.ifBlank { UNKNOWN_VALUE } ?: UNKNOWN_VALUE
        val sourceRateHz = stream?.sampleRateHz
        val fallbackRateHz = sourceRateHz ?: STANDARD_MIXER_RATE_HZ
        val outputRateHz = if (isResamplingRequired) STANDARD_MIXER_RATE_HZ else fallbackRateHz
        val outputBitDepth = stream?.bitDepth ?: DEFAULT_BIT_DEPTH
        val resampleSubtitle =
            if (isResamplingRequired && sourceRateHz != null) {
                "${AudioCodecCatalog.formatKhzNumber(sourceRateHz)} → " +
                    "${AudioCodecCatalog.formatKhzNumber(outputRateHz)} kHz"
            } else {
                "Native sample rate"
            }
        val sourceLabel = formatSourceLabel(stream?.sourceId?.value, isLocal)
        val decoderLabel = stream?.decoderKind?.let(DecoderDisplayLabels::get) ?: "Audio decoder"
        val eqSubtitle = if (isBitPerfectEnabled) "Audio lab · Skipped" else "Audio lab · Flat"
        val outputSpec =
            "$outputBitDepth-bit / ${AudioCodecCatalog.formatKhzNumber(outputRateHz)} kHz"

        return persistentListOf(
            SignalPathStageUi(
                "FILE",
                "$codec · $sourceLabel",
                stream?.compactLabel?.ifBlank { codec } ?: codec,
                SignalNodeShape.CIRCLE,
            ),
            SignalPathStageUi("DECODE", decoderLabel, "32-bit float", SignalNodeShape.SQUARE),
            SignalPathStageUi(
                "EQ + EFFECTS",
                eqSubtitle,
                if (isBitPerfectEnabled) "BYPASS" else "OFF",
                SignalNodeShape.CIRCLE,
                isTrailingAccented = isBitPerfectEnabled,
            ),
            SignalPathStageUi(
                "RESAMPLE",
                resampleSubtitle,
                if (isResamplingRequired) "SYSTEM" else "NONE",
                SignalNodeShape.SQUARE,
            ),
            SignalPathStageUi(
                "OUTPUT",
                "Device audio mixer",
                outputSpec,
                SignalNodeShape.ACCENT_CIRCLE,
            ),
        )
    }

    private fun buildFileSpecs(
        track: TrackUi,
        stream: AudioStreamUi?,
        isLocal: Boolean,
    ): ImmutableList<AudioSpecRowUi> {
        val sampleRate =
            stream?.sampleRateHz?.let { "${AudioCodecCatalog.formatKhzNumber(it)} kHz" }
        val fileSize = stream?.fileSizeBytes?.let(::formatFileSize)
        val baseRows =
            listOf(
                AudioSpecRowUi("Codec", stream?.codec?.ifBlank { UNKNOWN_VALUE } ?: UNKNOWN_VALUE),
                AudioSpecRowUi(
                    "Container",
                    resolveContainerFormat(stream, track.primaryMimeType, track.primaryUri),
                ),
                AudioSpecRowUi("Sample rate", sampleRate ?: UNKNOWN_VALUE),
                AudioSpecRowUi("Bit depth", formatBitDepthSpec(stream)),
                AudioSpecRowUi("Channels", formatChannelsLabel(stream?.channelCount)),
                AudioSpecRowUi("Bitrate", formatBitrateSpec(stream)),
                AudioSpecRowUi("File size", fileSize ?: UNKNOWN_VALUE),
                AudioSpecRowUi("Source", formatSourceLabel(stream?.sourceId?.value, isLocal)),
                AudioSpecRowUi("Delivery", if (isLocal) "Direct file" else "Direct stream"),
            )
        val path = track.primaryUri?.takeIf(String::isNotBlank)
        return if (path != null) {
            (baseRows + AudioSpecRowUi("Path", path)).toImmutableList()
        } else {
            baseRows.toImmutableList()
        }
    }

    private fun buildGuideItems(stream: AudioStreamUi?): ImmutableList<AudioGuideItemUi> {
        val codecToken = stream?.codec?.ifBlank { "FLAC" } ?: "FLAC"
        val depth = stream?.bitDepth
        val rateHz = stream?.sampleRateHz
        val rateToken =
            when {
                depth != null && rateHz != null ->
                    "$depth/${AudioCodecCatalog.formatKhzNumber(rateHz)}"

                rateHz != null -> "${AudioCodecCatalog.formatKhzNumber(rateHz)} kHz"

                else -> "24/96"
            }
        val bitrateToken =
            stream?.activeBitrateKbps?.let { kbps ->
                "${AudioCodecCatalog.formatWithThousands(kbps)} KBPS"
            } ?: "KBPS"

        return persistentListOf(
            AudioGuideItemUi(
                token = codecToken,
                title = "Codec",
                explanation =
                    "The audio file type. FLAC and ALAC are lossless; MP3, AAC and Opus are " +
                        "compressed and lose some quality.",
            ),
            AudioGuideItemUi(
                token = rateToken,
                title = "Bit depth & sample rate",
                explanation =
                    "CD quality is 16/44.1, so anything above counts as hi-res. Lossy files " +
                        "have no real bit depth, so they show only the rate, like \"44.1 kHz\".",
            ),
            AudioGuideItemUi(
                token = bitrateToken,
                title = "Bitrate",
                explanation =
                    "Kilobits of audio data per second. Higher is usually better. For FLAC " +
                        "and Opus it varies with the music, which is why the number moves " +
                        "a little.",
            ),
        )
    }

    private fun buildCopyableSummary(
        track: TrackUi,
        headline: String,
        specs: List<AudioSpecRowUi>,
    ): String = buildString {
        appendLine("${track.title} · ${track.artistDisplayName}")
        appendLine(headline)
        specs.forEach { row -> appendLine("${row.label}: ${row.value}") }
    }
        .trim()

    private fun formatChannelsLabel(channelCount: Int?): String =
        when (channelCount) {
            MONO_CHANNELS -> "1 · mono"
            STEREO_CHANNELS -> "2 · stereo"
            null -> UNKNOWN_VALUE
            else -> "$channelCount ch"
        }

    private fun formatSourceLabel(
        sourceId: String?,
        isLocal: Boolean,
    ): String =
        when {
            isLocal -> "Local library"
            sourceId.isNullOrBlank() -> "Unknown"
            else -> sourceId.removePrefix("builtin.").replaceFirstChar(Char::uppercase)
        }

    private fun resolveContainerFormat(
        stream: AudioStreamUi?,
        mimeType: String?,
        uri: String?,
    ): String {
        val explicit = stream?.containerFormat?.takeIf(String::isNotBlank)?.uppercase()
        val extension =
            uri?.substringAfterLast('.', missingDelimiterValue = "")
                ?.substringBefore('?')
                ?.takeIf { ext -> ext.length in 2..5 && ext.all(Char::isLetterOrDigit) }
                ?.uppercase()
        val subtype =
            mimeType
                ?.substringAfter('/', missingDelimiterValue = "")
                ?.takeIf(String::isNotBlank)
                ?.uppercase()
        return explicit ?: extension ?: subtype ?: stream?.codec?.ifBlank { null } ?: UNKNOWN_VALUE
    }

    private fun formatFileSize(bytes: Long): String =
        when {
            bytes >= BYTES_PER_MB -> {
                val tenthsMb = (bytes.toDouble() * TENTHS_MULTIPLIER / BYTES_PER_MB).roundToInt()
                "${tenthsMb / TENTHS_MULTIPLIER}.${tenthsMb % TENTHS_MULTIPLIER} MB"
            }

            bytes >= BYTES_PER_KB -> {
                "${bytes / BYTES_PER_KB} KB"
            }

            else -> {
                "$bytes B"
            }
        }
}

private fun isLosslessStream(stream: AudioStreamUi?): Boolean =
    stream != null &&
        (stream.isLossless ||
            stream.quality == AudioQuality.LOSSLESS ||
            stream.quality == AudioQuality.HI_RES_LOSSLESS)

private fun buildBitrateMeta(stream: AudioStreamUi?): Triple<String, String, String> {
    val activeBitrate = stream?.activeBitrateKbps
    val title = if (stream?.liveBitrateKbps != null) "BITRATE · LIVE" else "BITRATE"
    val value = activeBitrate?.let(AudioCodecCatalog::formatWithThousands) ?: UNKNOWN_VALUE
    val caption =
        when {
            activeBitrate == null -> "KBPS · UNKNOWN"
            stream.isVariableBitrate -> "KBPS · VARIABLE"
            else -> "KBPS · CONSTANT"
        }
    return Triple(title, value, caption)
}

private fun formatBitDepthSpec(stream: AudioStreamUi?): String {
    if (stream == null) return UNKNOWN_VALUE
    if (!stream.isLossless) return "N/A (lossy)"
    val depth = stream.bitDepth ?: return UNKNOWN_VALUE
    return "$depth-bit"
}

private fun formatBitrateSpec(stream: AudioStreamUi?): String {
    val average = stream?.averageBitrateKbps
    if (average != null) {
        val formatted = AudioCodecCatalog.formatWithThousands(average)
        return if (stream.isVariableBitrate) "$formatted kbps avg · VBR" else "$formatted kbps"
    }
    val live = stream?.liveBitrateKbps ?: return UNKNOWN_VALUE
    return "${AudioCodecCatalog.formatWithThousands(live)} kbps"
}
