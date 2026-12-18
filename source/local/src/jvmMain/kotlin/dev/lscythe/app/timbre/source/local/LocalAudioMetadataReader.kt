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

package dev.lscythe.app.timbre.source.local

import java.io.File
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem

internal data class LocalAudioMetadata(
    val title: String,
    val artistName: String,
    val albumTitle: String? = null,
    val albumArtistName: String? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val durationMs: Long = 0L,
    val releaseYear: Int? = null,
    val artworkUri: String? = null,
    val genres: List<String> = emptyList(),
    val mimeType: String,
    val codec: String,
    val sampleRateHz: Int? = null,
    val bitrateKbps: Int? = null,
    val bitDepth: Int? = null,
    val fileSizeBytes: Long,
    val recordingMbid: String? = null,
    val isrc: String? = null,
)

internal data class TechnicalAudioInfo(
    val durationMs: Long = 0L,
    val sampleRateHz: Int? = null,
    val bitDepth: Int? = null,
    val bitrateKbps: Int? = null,
)

internal class MutableAudioTags {
    var title: String? = null
    var artistName: String? = null
    var albumTitle: String? = null
    var albumArtistName: String? = null
    var trackNumber: Int? = null
    var discNumber: Int? = null
    var releaseYear: Int? = null
    var recordingMbid: String? = null
    var isrc: String? = null
    val genres: MutableList<String> = mutableListOf()

    fun applyField(key: String, rawValue: String) {
        val value = rawValue.trim()
        if (value.isEmpty()) {
            return
        }
        when (key) {
            TAG_TITLE -> title = value
            TAG_ARTIST -> artistName = value
            TAG_ALBUM -> albumTitle = value
            TAG_ALBUM_ARTIST -> albumArtistName = value
            TAG_TRACK_NUMBER ->
                trackNumber = value.substringBefore('/').trim().toIntOrNull()?.takeIf { n -> n > 0 }
            TAG_DISC_NUMBER ->
                discNumber = value.substringBefore('/').trim().toIntOrNull()?.takeIf { n -> n > 0 }
            TAG_DATE,
            TAG_YEAR -> releaseYear = value.take(YEAR_DIGITS).toIntOrNull()?.takeIf { y -> y > 0 }
            TAG_RECORDING_MBID -> recordingMbid = value
            TAG_ISRC -> isrc = value
            TAG_GENRE ->
                value
                    .replace(Id3GenrePrefixRegex, "")
                    .trim()
                    .takeIf(String::isNotEmpty)
                    ?.let(genres::add)
        }
    }

    companion object {
        const val TAG_TITLE = "TITLE"
        const val TAG_ARTIST = "ARTIST"
        const val TAG_ALBUM = "ALBUM"
        const val TAG_ALBUM_ARTIST = "ALBUMARTIST"
        const val TAG_TRACK_NUMBER = "TRACKNUMBER"
        const val TAG_DISC_NUMBER = "DISCNUMBER"
        const val TAG_DATE = "DATE"
        const val TAG_YEAR = "YEAR"
        const val TAG_GENRE = "GENRE"
        const val TAG_RECORDING_MBID = "MUSICBRAINZ_TRACKID"
        const val TAG_ISRC = "ISRC"
        private const val YEAR_DIGITS = 4
        private val Id3GenrePrefixRegex = Regex("""^\(\d+\)""")
    }
}

internal class LocalAudioMetadataReader(
    private val artworkCacheDir: File,
) {
    fun read(file: File): LocalAudioMetadata {
        val extension = file.extension.lowercase()
        val formatSpec = FormatSpecsByExtension[extension] ?: DefaultFormatSpec
        return when (extension) {
            EXT_WAV,
            EXT_AIFF,
            EXT_AIF ->
                buildMetadata(
                    file = file,
                    formatSpec = formatSpec,
                    technical = readWavOrAiffTechnical(file),
                )
            EXT_FLAC -> readFlacMetadata(file, formatSpec)
            EXT_MP3 ->
                buildMetadata(
                    file = file,
                    formatSpec = formatSpec,
                    tags = Id3v2MetadataParser.parse(file),
                )
            else -> buildMetadata(file = file, formatSpec = formatSpec)
        }
    }

    private fun readFlacMetadata(file: File, formatSpec: AudioFormatSpec): LocalAudioMetadata {
        val parsed = FlacMetadataParser.parse(file = file, artworkCacheDir = artworkCacheDir)
        return buildMetadata(
            file = file,
            formatSpec = formatSpec,
            tags = parsed.tags,
            artworkUri = parsed.artworkUri,
            technical = parsed.technical,
        )
    }

    private fun readWavOrAiffTechnical(file: File): TechnicalAudioInfo = runCatching {
        val audioFileFormat = AudioSystem.getAudioFileFormat(file)
        val audioFormat = audioFileFormat.format
        val sampleRateHz = audioFormat.sampleRate.positiveSpecifiedInt()
        val bitDepth = audioFormat.sampleSizeInBits.positiveSpecifiedInt()
        val channels = audioFormat.channels.positiveSpecifiedInt()
        val durationMs = computeDurationMs(audioFileFormat.frameLength, audioFormat)
        val bitrateKbps =
            computeWavBitrateKbps(
                sampleRateHz = sampleRateHz,
                bitDepth = bitDepth,
                channels = channels,
                durationMs = durationMs,
                fileLengthBytes = file.length(),
            )
        TechnicalAudioInfo(
            durationMs = durationMs,
            sampleRateHz = sampleRateHz,
            bitDepth = bitDepth,
            bitrateKbps = bitrateKbps,
        )
    }
        .getOrDefault(TechnicalAudioInfo())

    private fun computeDurationMs(frameLength: Int, format: AudioFormat): Long {
        val frameRate =
            format.frameRate.takeIf { rate ->
                rate != AudioSystem.NOT_SPECIFIED.toFloat() && rate > 0f
            }
        return if (
            frameLength != AudioSystem.NOT_SPECIFIED && frameLength > 0 && frameRate != null
        ) {
            (frameLength.toDouble() / frameRate.toDouble() * MILLIS_PER_SECOND).toLong()
        } else {
            0L
        }
    }

    private fun computeWavBitrateKbps(
        sampleRateHz: Int?,
        bitDepth: Int?,
        channels: Int?,
        durationMs: Long,
        fileLengthBytes: Long,
    ): Int? {
        val rawKbps =
            if (sampleRateHz != null && bitDepth != null && channels != null) {
                (sampleRateHz.toLong() * bitDepth * channels / BITS_PER_KILOBIT).toInt()
            } else if (durationMs > 0L) {
                (fileLengthBytes * BITS_PER_BYTE / durationMs).toInt()
            } else {
                0
            }
        return rawKbps.takeIf { kbps -> kbps > 0 }
    }

    private fun buildMetadata(
        file: File,
        formatSpec: AudioFormatSpec,
        tags: MutableAudioTags = MutableAudioTags(),
        artworkUri: String? = null,
        technical: TechnicalAudioInfo = TechnicalAudioInfo(),
    ): LocalAudioMetadata =
        LocalAudioMetadata(
            title = tags.title ?: file.nameWithoutExtension.ifBlank { UNKNOWN_TITLE },
            artistName = tags.artistName ?: UNKNOWN_ARTIST,
            albumTitle = tags.albumTitle,
            albumArtistName = tags.albumArtistName,
            trackNumber = tags.trackNumber,
            discNumber = tags.discNumber,
            durationMs = technical.durationMs,
            releaseYear = tags.releaseYear,
            artworkUri = artworkUri,
            genres = tags.genres.distinct(),
            mimeType = formatSpec.mimeType,
            codec = formatSpec.codec,
            sampleRateHz = technical.sampleRateHz,
            bitrateKbps = technical.bitrateKbps,
            bitDepth = technical.bitDepth,
            fileSizeBytes = file.length(),
            recordingMbid = tags.recordingMbid,
            isrc = tags.isrc,
        )

    private fun Float.positiveSpecifiedInt(): Int? = takeIf { value ->
        value != AudioSystem.NOT_SPECIFIED.toFloat() && value > 0f
    }
        ?.toInt()

    private fun Int.positiveSpecifiedInt(): Int? = takeIf { value ->
        value != AudioSystem.NOT_SPECIFIED && value > 0
    }

    private data class AudioFormatSpec(
        val mimeType: String,
        val codec: String,
    )

    companion object {
        private const val UNKNOWN_TITLE = "Unknown Title"
        private const val UNKNOWN_ARTIST = "Unknown Artist"
        private const val MILLIS_PER_SECOND = 1_000L
        private const val BITS_PER_KILOBIT = 1_000L
        private const val BITS_PER_BYTE = 8L

        private const val EXT_WAV = "wav"
        private const val EXT_AIFF = "aiff"
        private const val EXT_AIF = "aif"
        private const val EXT_FLAC = "flac"
        private const val EXT_MP3 = "mp3"
        private const val EXT_OGG = "ogg"
        private const val EXT_OPUS = "opus"
        private const val EXT_M4A = "m4a"

        private val DefaultFormatSpec =
            AudioFormatSpec(mimeType = "application/octet-stream", codec = "UNKNOWN")

        private val FormatSpecsByExtension =
            mapOf(
                EXT_WAV to AudioFormatSpec(mimeType = "audio/wav", codec = "WAV"),
                EXT_AIFF to AudioFormatSpec(mimeType = "audio/aiff", codec = "AIFF"),
                EXT_AIF to AudioFormatSpec(mimeType = "audio/aiff", codec = "AIFF"),
                EXT_FLAC to AudioFormatSpec(mimeType = "audio/flac", codec = "FLAC"),
                EXT_MP3 to AudioFormatSpec(mimeType = "audio/mpeg", codec = "MP3"),
                EXT_OGG to AudioFormatSpec(mimeType = "audio/ogg", codec = "VORBIS"),
                EXT_OPUS to AudioFormatSpec(mimeType = "audio/opus", codec = "OPUS"),
                EXT_M4A to AudioFormatSpec(mimeType = "audio/mp4", codec = "AAC"),
            )

        val SupportedExtensions: Set<String> = FormatSpecsByExtension.keys
    }
}
