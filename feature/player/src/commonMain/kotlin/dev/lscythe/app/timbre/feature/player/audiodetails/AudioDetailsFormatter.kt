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

package dev.lscythe.app.timbre.feature.player.audiodetails

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bit_depth_lossy
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bit_depth_value
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bitrate
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bitrate_avg_vbr
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bitrate_caption_constant
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bitrate_caption_unknown
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bitrate_caption_variable
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bitrate_live
import dev.lscythe.app.timbre.core.i18n.player_audio_details_channels_mono
import dev.lscythe.app.timbre.core.i18n.player_audio_details_channels_other
import dev.lscythe.app.timbre.core.i18n.player_audio_details_channels_stereo
import dev.lscythe.app.timbre.core.i18n.player_audio_details_decode_float
import dev.lscythe.app.timbre.core.i18n.player_audio_details_decoder_external
import dev.lscythe.app.timbre.core.i18n.player_audio_details_decoder_ffmpeg
import dev.lscythe.app.timbre.core.i18n.player_audio_details_decoder_generic
import dev.lscythe.app.timbre.core.i18n.player_audio_details_decoder_platform
import dev.lscythe.app.timbre.core.i18n.player_audio_details_delivery_direct_file
import dev.lscythe.app.timbre.core.i18n.player_audio_details_delivery_local
import dev.lscythe.app.timbre.core.i18n.player_audio_details_delivery_network
import dev.lscythe.app.timbre.core.i18n.player_audio_details_delivery_spec_file
import dev.lscythe.app.timbre.core.i18n.player_audio_details_delivery_spec_stream
import dev.lscythe.app.timbre.core.i18n.player_audio_details_delivery_stream
import dev.lscythe.app.timbre.core.i18n.player_audio_details_desc_bit_perfect
import dev.lscythe.app.timbre.core.i18n.player_audio_details_desc_lossy
import dev.lscythe.app.timbre.core.i18n.player_audio_details_desc_pending
import dev.lscythe.app.timbre.core.i18n.player_audio_details_desc_resampled
import dev.lscythe.app.timbre.core.i18n.player_audio_details_desc_system_mixer
import dev.lscythe.app.timbre.core.i18n.player_audio_details_device_audio_mixer
import dev.lscythe.app.timbre.core.i18n.player_audio_details_eq_flat
import dev.lscythe.app.timbre.core.i18n.player_audio_details_eq_skipped
import dev.lscythe.app.timbre.core.i18n.player_audio_details_file
import dev.lscythe.app.timbre.core.i18n.player_audio_details_guide_bitrate_desc
import dev.lscythe.app.timbre.core.i18n.player_audio_details_guide_codec_desc
import dev.lscythe.app.timbre.core.i18n.player_audio_details_guide_rate_desc
import dev.lscythe.app.timbre.core.i18n.player_audio_details_guide_rate_title
import dev.lscythe.app.timbre.core.i18n.player_audio_details_headline_stream
import dev.lscythe.app.timbre.core.i18n.player_audio_details_native_sample_rate
import dev.lscythe.app.timbre.core.i18n.player_audio_details_source_local
import dev.lscythe.app.timbre.core.i18n.player_audio_details_source_unknown
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_bit_depth
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_bitrate
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_channels
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_codec
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_container
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_delivery
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_file_size
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_line
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_path
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_sample_rate
import dev.lscythe.app.timbre.core.i18n.player_audio_details_spec_source
import dev.lscythe.app.timbre.core.i18n.player_audio_details_stage_decode
import dev.lscythe.app.timbre.core.i18n.player_audio_details_stage_eq_effects
import dev.lscythe.app.timbre.core.i18n.player_audio_details_stage_output
import dev.lscythe.app.timbre.core.i18n.player_audio_details_stage_resample
import dev.lscythe.app.timbre.core.i18n.player_audio_details_state_bypass
import dev.lscythe.app.timbre.core.i18n.player_audio_details_state_none
import dev.lscythe.app.timbre.core.i18n.player_audio_details_state_off
import dev.lscythe.app.timbre.core.i18n.player_audio_details_state_system
import dev.lscythe.app.timbre.core.i18n.player_audio_details_status_bit_perfect
import dev.lscythe.app.timbre.core.i18n.player_audio_details_status_lossy
import dev.lscythe.app.timbre.core.i18n.player_audio_details_status_pending
import dev.lscythe.app.timbre.core.i18n.player_audio_details_status_resampled
import dev.lscythe.app.timbre.core.i18n.player_audio_details_status_system_mixer
import dev.lscythe.app.timbre.core.model.AudioCodecCatalog
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.ui.i18n.labelRes
import dev.lscythe.app.timbre.core.ui.model.AudioStreamUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.StringResource

private const val LOCAL_SOURCE_ID = "builtin.local"
private const val STANDARD_MIXER_RATE_HZ = 48_000
private const val BYTES_PER_KB = 1_024L
private const val BYTES_PER_MB = BYTES_PER_KB * BYTES_PER_KB
private const val TENTHS_MULTIPLIER = 10
private const val DEFAULT_BIT_DEPTH = 16
private const val MONO_CHANNELS = 1
private const val STEREO_CHANNELS = 2
private const val UNKNOWN_VALUE = "-"

private val DecoderDisplayLabels: Map<DecoderKind, UiText> =
    mapOf(
        DecoderKind.PLATFORM_NATIVE to
            UiText.Resource(I18nRes.string.player_audio_details_decoder_platform),
        DecoderKind.BUILTIN_FFMPEG to
            UiText.Resource(I18nRes.string.player_audio_details_decoder_ffmpeg),
        DecoderKind.THIRD_PARTY_MODULE to
            UiText.Resource(I18nRes.string.player_audio_details_decoder_external),
    )

enum class SignalNodeShape {
    CIRCLE,
    SQUARE,
    ACCENT_CIRCLE,
}

@Immutable
data class SignalPathStageUi(
    val title: UiText,
    val subtitle: UiText,
    val trailingValue: UiText,
    val shape: SignalNodeShape,
    val isTrailingAccented: Boolean = false,
)

@Immutable
data class AudioSpecRowUi(
    val label: UiText,
    val value: UiText,
)

@Immutable
data class AudioGuideItemUi(
    val token: String,
    val title: UiText,
    val explanation: UiText,
)

@Immutable
data class AudioDetailsUi(
    val heroStatus: UiText,
    val heroHeadline: UiText,
    val heroDescription: UiText,
    val signalPath: ImmutableList<SignalPathStageUi>,
    val bitrateTitle: UiText,
    val bitrateValue: String,
    val bitrateCaption: UiText,
    val deliveryValue: UiText,
    val deliveryCaption: UiText,
    val fileSpecs: ImmutableList<AudioSpecRowUi>,
    val guideItems: ImmutableList<AudioGuideItemUi>,
    val copyableSummary: UiText,
)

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
            deliveryValue =
                UiText.Resource(
                    if (isLocal) {
                        I18nRes.string.player_audio_details_delivery_local
                    } else {
                        I18nRes.string.player_audio_details_delivery_stream
                    },
                ),
            deliveryCaption =
                UiText.Resource(
                    if (isLocal) {
                        I18nRes.string.player_audio_details_delivery_direct_file
                    } else {
                        I18nRes.string.player_audio_details_delivery_network
                    },
                ),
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
    ): Triple<UiText, UiText, UiText> {
        val headline =
            stream?.quality?.let { UiText.Resource(it.labelRes()) }
                ?: UiText.Resource(I18nRes.string.player_audio_details_headline_stream)
        return when {
            stream == null ->
                Triple(
                    UiText.Resource(I18nRes.string.player_audio_details_status_pending),
                    headline,
                    UiText.Resource(I18nRes.string.player_audio_details_desc_pending),
                )

            isLossless && isBitPerfectEnabled ->
                Triple(
                    UiText.Resource(I18nRes.string.player_audio_details_status_bit_perfect),
                    headline,
                    UiText.Resource(I18nRes.string.player_audio_details_desc_bit_perfect),
                )

            isLossless && isResamplingRequired ->
                Triple(
                    UiText.Resource(I18nRes.string.player_audio_details_status_resampled),
                    headline,
                    UiText.Resource(I18nRes.string.player_audio_details_desc_resampled),
                )

            isLossless ->
                Triple(
                    UiText.Resource(I18nRes.string.player_audio_details_status_system_mixer),
                    headline,
                    UiText.Resource(I18nRes.string.player_audio_details_desc_system_mixer),
                )

            else ->
                Triple(
                    UiText.Resource(I18nRes.string.player_audio_details_status_lossy),
                    headline,
                    UiText.Resource(I18nRes.string.player_audio_details_desc_lossy, stream.codec),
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
        val outputRateHz =
            if (isResamplingRequired) {
                STANDARD_MIXER_RATE_HZ
            } else {
                sourceRateHz ?: STANDARD_MIXER_RATE_HZ
            }
        val outputBitDepth = stream?.bitDepth ?: DEFAULT_BIT_DEPTH
        val sourceLabel = formatSourceLabel(stream?.sourceId?.value, isLocal)
        val decoderLabel =
            stream?.decoderKind?.let(DecoderDisplayLabels::get)
                ?: UiText.Resource(I18nRes.string.player_audio_details_decoder_generic)
        val outputSpec =
            UiText.Dynamic(
                "$outputBitDepth-bit / ${AudioCodecCatalog.formatKhzNumber(outputRateHz)} kHz",
            )

        return persistentListOf(
            SignalPathStageUi(
                UiText.Resource(I18nRes.string.player_audio_details_file),
                UiText.Joined(UiText.Dynamic(codec), sourceLabel),
                UiText.Dynamic(stream?.compactLabel?.ifBlank { codec } ?: codec),
                SignalNodeShape.CIRCLE,
            ),
            SignalPathStageUi(
                UiText.Resource(I18nRes.string.player_audio_details_stage_decode),
                decoderLabel,
                UiText.Resource(I18nRes.string.player_audio_details_decode_float),
                SignalNodeShape.SQUARE,
            ),
            buildEqStage(isBitPerfectEnabled),
            buildResampleStage(isResamplingRequired, sourceRateHz, outputRateHz),
            SignalPathStageUi(
                UiText.Resource(I18nRes.string.player_audio_details_stage_output),
                UiText.Resource(I18nRes.string.player_audio_details_device_audio_mixer),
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
        val container = resolveContainerFormat(stream, track.primaryMimeType, track.primaryUri)
        val delivery =
            UiText.Resource(
                if (isLocal) {
                    I18nRes.string.player_audio_details_delivery_spec_file
                } else {
                    I18nRes.string.player_audio_details_delivery_spec_stream
                },
            )
        val source = formatSourceLabel(stream?.sourceId?.value, isLocal)
        val channels = formatChannelsLabel(stream?.channelCount)
        return listOfNotNull(
                specRow(I18nRes.string.player_audio_details_spec_codec, stream?.codec),
                specRow(I18nRes.string.player_audio_details_spec_container, container),
                specRow(I18nRes.string.player_audio_details_spec_sample_rate, sampleRate),
                specRow(
                    I18nRes.string.player_audio_details_spec_bit_depth,
                    formatBitDepthSpec(stream),
                ),
                specRow(I18nRes.string.player_audio_details_spec_channels, channels),
                specRow(
                    I18nRes.string.player_audio_details_spec_bitrate,
                    formatBitrateSpec(stream),
                ),
                specRow(I18nRes.string.player_audio_details_spec_file_size, fileSize),
                specRow(I18nRes.string.player_audio_details_spec_source, source),
                specRow(I18nRes.string.player_audio_details_spec_delivery, delivery),
                track.primaryUri?.takeIf(String::isNotBlank)?.let { path ->
                    specRow(I18nRes.string.player_audio_details_spec_path, path)
                },
            )
            .toImmutableList()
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
                title = UiText.Resource(I18nRes.string.player_audio_details_spec_codec),
                explanation = UiText.Resource(I18nRes.string.player_audio_details_guide_codec_desc),
            ),
            AudioGuideItemUi(
                token = rateToken,
                title = UiText.Resource(I18nRes.string.player_audio_details_guide_rate_title),
                explanation = UiText.Resource(I18nRes.string.player_audio_details_guide_rate_desc),
            ),
            AudioGuideItemUi(
                token = bitrateToken,
                title = UiText.Resource(I18nRes.string.player_audio_details_spec_bitrate),
                explanation =
                    UiText.Resource(I18nRes.string.player_audio_details_guide_bitrate_desc),
            ),
        )
    }

    private fun buildCopyableSummary(
        track: TrackUi,
        headline: UiText,
        specs: List<AudioSpecRowUi>,
    ): UiText =
        UiText.Joined(
            parts = buildList {
                    add(UiText.Dynamic("${track.title} · ${track.artistDisplayName}"))
                    add(headline)
                    specs.forEach { row ->
                        add(
                            UiText.Resource(
                                I18nRes.string.player_audio_details_spec_line,
                                row.label,
                                row.value,
                            ),
                        )
                    }
                }
                    .toImmutableList(),
            separator = "\n",
        )

    private fun formatChannelsLabel(channelCount: Int?): UiText =
        when (channelCount) {
            MONO_CHANNELS -> UiText.Resource(I18nRes.string.player_audio_details_channels_mono)
            STEREO_CHANNELS -> UiText.Resource(I18nRes.string.player_audio_details_channels_stereo)
            null -> UiText.Dynamic(UNKNOWN_VALUE)
            else ->
                UiText.Resource(
                    I18nRes.string.player_audio_details_channels_other,
                    channelCount,
                )
        }

    private fun formatSourceLabel(
        sourceId: String?,
        isLocal: Boolean,
    ): UiText =
        when {
            isLocal -> UiText.Resource(I18nRes.string.player_audio_details_source_local)
            sourceId.isNullOrBlank() ->
                UiText.Resource(I18nRes.string.player_audio_details_source_unknown)
            else ->
                UiText.Dynamic(sourceId.removePrefix("builtin.").replaceFirstChar(Char::uppercase))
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

private fun buildBitrateMeta(stream: AudioStreamUi?): Triple<UiText, String, UiText> {
    val activeBitrate = stream?.activeBitrateKbps
    val title =
        UiText.Resource(
            if (stream?.liveBitrateKbps != null) {
                I18nRes.string.player_audio_details_bitrate_live
            } else {
                I18nRes.string.player_audio_details_bitrate
            },
        )
    val value = activeBitrate?.let(AudioCodecCatalog::formatWithThousands) ?: UNKNOWN_VALUE
    val caption =
        UiText.Resource(
            when {
                activeBitrate == null -> I18nRes.string.player_audio_details_bitrate_caption_unknown
                stream.isVariableBitrate ->
                    I18nRes.string.player_audio_details_bitrate_caption_variable
                else -> I18nRes.string.player_audio_details_bitrate_caption_constant
            },
        )
    return Triple(title, value, caption)
}

private fun specRow(labelRes: StringResource, value: UiText): AudioSpecRowUi =
    AudioSpecRowUi(label = UiText.Resource(labelRes), value = value)

private fun specRow(labelRes: StringResource, rawValue: String?): AudioSpecRowUi =
    specRow(labelRes, UiText.Dynamic(rawValue?.ifBlank { UNKNOWN_VALUE } ?: UNKNOWN_VALUE))

private fun buildEqStage(isBitPerfectEnabled: Boolean): SignalPathStageUi {
    val subtitleRes =
        if (isBitPerfectEnabled) {
            I18nRes.string.player_audio_details_eq_skipped
        } else {
            I18nRes.string.player_audio_details_eq_flat
        }
    val trailingRes =
        if (isBitPerfectEnabled) {
            I18nRes.string.player_audio_details_state_bypass
        } else {
            I18nRes.string.player_audio_details_state_off
        }
    return SignalPathStageUi(
        title = UiText.Resource(I18nRes.string.player_audio_details_stage_eq_effects),
        subtitle = UiText.Resource(subtitleRes),
        trailingValue = UiText.Resource(trailingRes),
        shape = SignalNodeShape.CIRCLE,
        isTrailingAccented = isBitPerfectEnabled,
    )
}

private fun buildResampleStage(
    isResamplingRequired: Boolean,
    sourceRateHz: Int?,
    outputRateHz: Int,
): SignalPathStageUi {
    val subtitle =
        if (isResamplingRequired && sourceRateHz != null) {
            UiText.Dynamic(
                "${AudioCodecCatalog.formatKhzNumber(sourceRateHz)} → " +
                    "${AudioCodecCatalog.formatKhzNumber(outputRateHz)} kHz",
            )
        } else {
            UiText.Resource(I18nRes.string.player_audio_details_native_sample_rate)
        }
    val trailingRes =
        if (isResamplingRequired) {
            I18nRes.string.player_audio_details_state_system
        } else {
            I18nRes.string.player_audio_details_state_none
        }
    return SignalPathStageUi(
        title = UiText.Resource(I18nRes.string.player_audio_details_stage_resample),
        subtitle = subtitle,
        trailingValue = UiText.Resource(trailingRes),
        shape = SignalNodeShape.SQUARE,
    )
}

private fun formatBitDepthSpec(stream: AudioStreamUi?): UiText {
    val depth = stream?.bitDepth
    return when {
        stream == null -> UiText.Dynamic(UNKNOWN_VALUE)
        !stream.isLossless -> UiText.Resource(I18nRes.string.player_audio_details_bit_depth_lossy)
        depth == null -> UiText.Dynamic(UNKNOWN_VALUE)
        else -> UiText.Resource(I18nRes.string.player_audio_details_bit_depth_value, depth)
    }
}

private fun formatBitrateSpec(stream: AudioStreamUi?): UiText {
    val average = stream?.averageBitrateKbps
    if (average != null) {
        val formatted = AudioCodecCatalog.formatWithThousands(average)
        return if (stream.isVariableBitrate) {
            UiText.Resource(I18nRes.string.player_audio_details_bitrate_avg_vbr, formatted)
        } else {
            UiText.Dynamic("$formatted kbps")
        }
    }
    val live = stream?.liveBitrateKbps ?: return UiText.Dynamic(UNKNOWN_VALUE)
    return UiText.Dynamic("${AudioCodecCatalog.formatWithThousands(live)} kbps")
}
