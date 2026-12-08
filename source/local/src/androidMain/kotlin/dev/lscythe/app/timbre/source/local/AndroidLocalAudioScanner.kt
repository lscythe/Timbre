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

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ScanCoverage
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class AndroidLocalAudioScanner(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : LocalAudioScanner {
    override suspend fun scan(
        configuredFolders: List<String>,
    ): Either<ExtensionError, CatalogScan> {
        if (!hasAudioPermission()) {
            return ExtensionError.Unauthorized(PERMISSION_DENIED_MESSAGE).left()
        }
        return withContext(ioDispatcher) { queryAudioCatalog() }
    }

    override suspend fun resolveStream(
        providerTrackId: String,
    ): Either<ExtensionError, StreamCandidate> {
        if (!hasAudioPermission()) {
            return ExtensionError.Unauthorized(PERMISSION_DENIED_MESSAGE).left()
        }
        val mediaId =
            providerTrackId.toLongOrNull()
                ?: return ExtensionError.NotFound("Local track '$providerTrackId' not found.")
                    .left()
        return withContext(ioDispatcher) { queryStreamCandidate(mediaId, providerTrackId) }
    }

    private fun hasAudioPermission(): Boolean {
        val permission =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
        return context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun queryAudioCatalog(): Either<ExtensionError, CatalogScan> =
        Either.catch {
                val coverage = mountedVolumesCoverage()
                val tracks = mutableListOf<SourceTrack>()
                context.contentResolver
                    .query(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        buildScanProjection(),
                        MUSIC_SELECTION,
                        null,
                        DEFAULT_SORT_ORDER,
                    )
                    ?.use { cursor ->
                        val columns = ScanColumns.from(cursor)
                        while (cursor.moveToNext()) {
                            tracks += readTrack(cursor, columns)
                        }
                    }
                CatalogScan(tracks = tracks.toList(), coverage = coverage)
            }
            .mapLeft(::mapQueryError)

    private fun mountedVolumesCoverage(): ScanCoverage =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ScanCoverage.Only(
                MediaStore.getExternalVolumeNames(context).mapTo(HashSet()) { volumeName ->
                    "${MediaStore.Audio.Media.getContentUri(volumeName)}/"
                },
            )
        } else {
            ScanCoverage.Complete
        }

    private fun audioCollectionUri(volumeName: String?): Uri =
        if (volumeName != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(volumeName)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

    private fun queryStreamCandidate(
        mediaId: Long,
        providerTrackId: String,
    ): Either<ExtensionError, StreamCandidate> {
        val projection =
            buildList {
                    add(MediaStore.Audio.Media._ID)
                    add(MediaStore.Audio.Media.MIME_TYPE)
                    add(MediaStore.Audio.Media.SIZE)
                    add(MediaStore.Audio.Media.DURATION)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        add(MediaStore.Audio.Media.BITRATE)
                    }
                }
                .toTypedArray()
        return Either.catch {
                context.contentResolver
                    .query(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        projection,
                        TRACK_BY_ID_SELECTION,
                        arrayOf(mediaId.toString()),
                        null,
                    )
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) readStreamCandidate(cursor, mediaId) else null
                    }
            }
            .mapLeft(::mapQueryError)
            .fold(
                ifLeft = { error -> error.left() },
                ifRight = { candidate ->
                    candidate?.right()
                        ?: ExtensionError.NotFound("Local track '$providerTrackId' not found.")
                            .left()
                },
            )
    }

    private fun readStreamCandidate(cursor: Cursor, mediaId: Long): StreamCandidate {
        val mimeType =
            readString(cursor, cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE))
                ?.takeIf(String::isNotBlank) ?: DEFAULT_MIME_TYPE
        val fileSizeBytes =
            readLong(cursor, cursor.getColumnIndex(MediaStore.Audio.Media.SIZE))
                ?.takeIf { size -> size > 0L }
        val durationMs =
            readLong(cursor, cursor.getColumnIndex(MediaStore.Audio.Media.DURATION))
                ?.takeIf { duration -> duration > 0L }
        val codec = inferCodecFromMimeType(mimeType)
        val contentUri =
            ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId)
        val probed =
            AndroidAudioStreamProber.probe(
                context = context,
                request =
                    StreamProbeRequest(
                        uri = contentUri,
                        codec = codec,
                        mimeType = mimeType,
                        fileSizeBytes = fileSizeBytes,
                        durationMs = durationMs,
                        fallbackBitrateKbps = cursor.readMediaStoreBitrateKbps(),
                    ),
            )
        return StreamCandidate(
            url = contentUri.toString(),
            codec = codec,
            mimeType = mimeType,
            sampleRateHz = probed.sampleRateHz,
            bitrateKbps = probed.bitrateKbps,
            bitDepth = probed.bitDepth,
            channelCount = probed.channelCount,
            containerFormat = probed.containerFormat,
            fileSizeBytes = fileSizeBytes,
            quality =
                AudioQualityInferrer.infer(
                    codec = codec,
                    sampleRateHz = probed.sampleRateHz,
                    bitDepth = probed.bitDepth,
                    bitrateKbps = probed.bitrateKbps,
                ),
        )
    }

    private fun readTrack(cursor: Cursor, columns: ScanColumns): SourceTrack {
        val id = cursor.getLong(columns.id)
        val rawTitle = readString(cursor, columns.title)?.trim()
        val rawArtist = readString(cursor, columns.artist)?.trim()
        val rawAlbum = readString(cursor, columns.album)?.trim()
        val albumId = readLong(cursor, columns.albumId) ?: 0L
        val rawTrack = readInt(cursor, columns.track) ?: 0
        val discNumber = (rawTrack / TRACK_DISC_DIVISOR).takeIf { disc -> disc > 0 }
        val trackNumber = (rawTrack % TRACK_DISC_DIVISOR).takeIf { track -> track > 0 }
        val durationMs = readLong(cursor, columns.duration) ?: 0L
        val releaseYear = readInt(cursor, columns.year)?.takeIf { year -> year > 0 }
        val mimeType = readString(cursor, columns.mimeType)?.takeIf(String::isNotBlank)
        val fileSizeBytes = readLong(cursor, columns.size)?.takeIf { size -> size > 0L }
        val bitrateKbps =
            readInt(cursor, columns.bitrate)
                ?.let { bps -> bps / BITS_PER_KILOBIT }
                ?.takeIf { kbps -> kbps > 0 }
        val genre = readString(cursor, columns.genre)?.trim()?.takeIf(String::isNotBlank)
        val artistName =
            rawArtist?.takeIf { text -> text.isNotBlank() && text != MediaStore.UNKNOWN_STRING }
                ?: UNKNOWN_ARTIST
        val albumTitle =
            rawAlbum?.takeIf { text -> text.isNotBlank() && text != MediaStore.UNKNOWN_STRING }
        val albumArtistName =
            readString(cursor, columns.albumArtist)?.trim()?.takeIf { text ->
                text.isNotBlank() && text != MediaStore.UNKNOWN_STRING
            }

        return SourceTrack(
            providerTrackId = id.toString(),
            title = rawTitle?.takeIf(String::isNotBlank) ?: UNKNOWN_TITLE,
            artistName = artistName,
            albumTitle = albumTitle,
            albumArtistName = albumArtistName,
            trackNumber = trackNumber,
            discNumber = discNumber,
            durationMs = durationMs,
            releaseYear = releaseYear,
            artworkUri = if (albumId > 0L) "$ALBUM_ART_URI_PREFIX$albumId" else null,
            genres = genre?.let(::listOf).orEmpty(),
            uri =
                ContentUris.withAppendedId(
                        audioCollectionUri(readString(cursor, columns.volumeName)),
                        id,
                    )
                    .toString(),
            mimeType = mimeType,
            bitrateKbps = bitrateKbps,
            fileSizeBytes = fileSizeBytes,
        )
    }

    private fun buildScanProjection(): Array<String> =
        buildList {
                add(MediaStore.Audio.Media._ID)
                add(MediaStore.Audio.Media.TITLE)
                add(MediaStore.Audio.Media.ARTIST)
                add(MediaStore.Audio.Media.ALBUM)
                add(MediaStore.Audio.Media.ALBUM_ID)
                add(MediaStore.Audio.Media.TRACK)
                add(MediaStore.Audio.Media.DURATION)
                add(MediaStore.Audio.Media.YEAR)
                add(MediaStore.Audio.Media.MIME_TYPE)
                add(MediaStore.Audio.Media.SIZE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.Audio.Media.VOLUME_NAME)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    add(MediaStore.Audio.Media.BITRATE)
                    add(MediaStore.Audio.Media.GENRE)
                    add(MediaStore.Audio.Media.ALBUM_ARTIST)
                }
            }
            .toTypedArray()

    private fun mapQueryError(throwable: Throwable): ExtensionError =
        if (throwable is SecurityException) {
            ExtensionError.Unauthorized(message = PERMISSION_DENIED_MESSAGE, cause = throwable)
        } else {
            ExtensionError.Unknown(
                message = "Failed to query Android MediaStore audio catalog.",
                cause = throwable,
            )
        }

    private fun inferCodecFromMimeType(mimeType: String): String {
        val normalized = mimeType.trim().lowercase()
        return MimeToCodec[normalized]
            ?: normalized.removePrefix(AUDIO_MIME_PREFIX).uppercase().ifBlank { UNKNOWN_CODEC }
    }

    private data class ScanColumns(
        val id: Int,
        val title: Int,
        val artist: Int,
        val album: Int,
        val albumId: Int,
        val track: Int,
        val duration: Int,
        val year: Int,
        val mimeType: Int,
        val size: Int,
        val bitrate: Int,
        val genre: Int,
        val albumArtist: Int,
        val volumeName: Int,
    ) {
        companion object {
            fun from(cursor: Cursor): ScanColumns =
                ScanColumns(
                    id = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID),
                    title = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE),
                    artist = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST),
                    album = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM),
                    albumId = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID),
                    track = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK),
                    duration = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION),
                    year = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR),
                    mimeType = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE),
                    size = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE),
                    bitrate =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
                        } else {
                            MISSING_COLUMN_INDEX
                        },
                    genre =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                        } else {
                            MISSING_COLUMN_INDEX
                        },
                    albumArtist =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ARTIST)
                        } else {
                            MISSING_COLUMN_INDEX
                        },
                    volumeName =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            cursor.getColumnIndex(MediaStore.Audio.Media.VOLUME_NAME)
                        } else {
                            MISSING_COLUMN_INDEX
                        },
                )
        }
    }

    private companion object {
        const val PERMISSION_DENIED_MESSAGE =
            "Audio storage permission is required to scan local music."
        const val MUSIC_SELECTION =
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 0"
        const val TRACK_BY_ID_SELECTION = "${MediaStore.Audio.Media._ID} = ?"
        const val DEFAULT_SORT_ORDER = "${MediaStore.Audio.Media.TITLE} ASC"
        const val ALBUM_ART_URI_PREFIX = "content://media/external/audio/albumart/"
        const val UNKNOWN_TITLE = "Unknown Title"
        const val UNKNOWN_ARTIST = "Unknown Artist"
        const val DEFAULT_MIME_TYPE = "audio/mpeg"
        const val AUDIO_MIME_PREFIX = "audio/"
        const val UNKNOWN_CODEC = "UNKNOWN"
        const val TRACK_DISC_DIVISOR = 1_000
        const val BITS_PER_KILOBIT = 1_000
        const val MISSING_COLUMN_INDEX = -1

        val MimeToCodec =
            mapOf(
                "audio/flac" to "FLAC",
                "audio/x-flac" to "FLAC",
                "audio/alac" to "ALAC",
                "audio/wav" to "WAV",
                "audio/x-wav" to "WAV",
                "audio/vnd.wave" to "WAV",
                "audio/aiff" to "AIFF",
                "audio/x-aiff" to "AIFF",
                "audio/l16" to "PCM",
                "audio/pcm" to "PCM",
                "audio/mpeg" to "MP3",
                "audio/mp3" to "MP3",
                "audio/mp4" to "AAC",
                "audio/m4a" to "AAC",
                "audio/aac" to "AAC",
                "audio/aacp" to "AAC",
                "audio/ogg" to "VORBIS",
                "application/ogg" to "VORBIS",
                "audio/vorbis" to "VORBIS",
                "audio/opus" to "OPUS",
            )

        fun readString(cursor: Cursor, columnIndex: Int): String? =
            if (columnIndex >= 0 && !cursor.isNull(columnIndex)) {
                cursor.getString(columnIndex)
            } else {
                null
            }

        fun readLong(cursor: Cursor, columnIndex: Int): Long? =
            if (columnIndex >= 0 && !cursor.isNull(columnIndex)) {
                cursor.getLong(columnIndex)
            } else {
                null
            }

        fun readInt(cursor: Cursor, columnIndex: Int): Int? =
            if (columnIndex >= 0 && !cursor.isNull(columnIndex)) {
                cursor.getInt(columnIndex)
            } else {
                null
            }
    }
}

private const val MEDIA_STORE_BITS_PER_KILOBIT = 1_000

private fun Cursor.readMediaStoreBitrateKbps(): Int? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
    val index = getColumnIndex(MediaStore.Audio.Media.BITRATE)
    if (index < 0 || isNull(index)) return null
    return (getInt(index) / MEDIA_STORE_BITS_PER_KILOBIT).takeIf { kbps -> kbps > 0 }
}
