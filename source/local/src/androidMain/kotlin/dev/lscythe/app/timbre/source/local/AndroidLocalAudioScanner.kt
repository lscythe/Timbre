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
import arrow.core.flatMap
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ScanCoverage
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class AndroidLocalAudioScanner(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : LocalAudioScanner {
    private val documentTree = SafDocumentTree(context)

    private val streamFactory = AudioStreamCandidateFactory(context)

    private val lyricsReader = AndroidLyricsReader(context, documentTree)

    override suspend fun scan(
        configuredFolders: List<String>,
        skippedFolders: List<String>,
    ): Either<ExtensionError, CatalogScan> =
        withContext(ioDispatcher) {
            val plan = planSafFolders(configuredFolders, documentTree.persistedReadableTrees())
            val hasMediaAccess = hasAudioPermission()
            val skippedMatcher = SkippedFolderMatcher(skippedFolders)
            if (isScanUnauthorized(hasMediaAccess, plan.readable.size)) {
                ExtensionError.Unauthorized(PERMISSION_DENIED_MESSAGE).left()
            } else {
                val mediaStore =
                    if (hasMediaAccess) {
                        queryAudioCatalog(configuredFolders, skippedMatcher)
                    } else {
                        Either.Right(null)
                    }
                val isMediaDenied = mediaStore.leftOrNull() is ExtensionError.Unauthorized
                val mediaStoreOrNone =
                    if (plan.readable.isNotEmpty() && isMediaDenied) {
                        Either.Right(null)
                    } else {
                        mediaStore
                    }
                mediaStoreOrNone.map { catalog ->
                    mergeWithDocumentTrees(catalog, plan, skippedMatcher)
                }
            }
        }

    private fun CoroutineScope.mergeWithDocumentTrees(
        mediaStore: MediaStoreCatalog?,
        plan: SafFolderPlan,
        skippedMatcher: SkippedFolderMatcher,
    ): CatalogScan {
        val documentScan =
            documentTree.scanTracks(
                plan.readable,
                mediaStore?.knownFiles.orEmpty(),
                skippedMatcher,
                ::ensureActive,
            )
        return CatalogScan(
            tracks = mediaStore?.tracks.orEmpty() + documentScan.tracks,
            coverage =
                safCoverage(
                    mediaStoreCoverage = mediaStore?.coverage,
                    unreadableDocumentPrefixes =
                        (plan.skipped + documentScan.unreachableTrees).mapTo(
                            HashSet(),
                            ::treeDocumentPrefix,
                        ),
                ),
            playlists =
                if (mediaStore != null) {
                    AndroidLocalPlaylistScanner.scanPlaylists(context, mediaStore.trackRefs)
                } else {
                    emptyList()
                },
        )
    }

    override suspend fun readLyrics(uri: String): String? =
        withContext(ioDispatcher) { lyricsReader.read(uri) }

    override suspend fun resolveStream(
        providerTrackId: String,
    ): Either<ExtensionError, StreamCandidate> =
        withContext(ioDispatcher) {
            val documentUri = SafProviderId.decode(providerTrackId)
            val mediaId = providerTrackId.toLongOrNull()
            when {
                documentUri != null -> resolveDocumentStream(documentUri, providerTrackId)
                !hasAudioPermission() ->
                    ExtensionError.Unauthorized(PERMISSION_DENIED_MESSAGE).left()
                mediaId != null -> queryStreamCandidate(mediaId, providerTrackId)
                else -> ExtensionError.NotFound("Local track '$providerTrackId' not found.").left()
            }
        }

    private fun resolveDocumentStream(
        documentUri: String,
        providerTrackId: String,
    ): Either<ExtensionError, StreamCandidate> =
        Either.catch { documentTree.resolveStream(documentUri, streamFactory) }
            .mapLeft(::mapQueryError)
            .flatMap { candidate ->
                candidate?.right()
                    ?: ExtensionError.NotFound("Local track '$providerTrackId' not found.").left()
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

    private fun CoroutineScope.queryAudioCatalog(
        configuredFolders: List<String>,
        skippedMatcher: SkippedFolderMatcher,
    ): Either<ExtensionError, MediaStoreCatalog> =
        Either.catch {
                val pickedFolders = configuredFolders.mapNotNull(::storageFolderFromTreeUri)
                val isRestrictedToPicked = configuredFolders.isNotEmpty()
                val coverage = mountedVolumesCoverage(context)
                val tracks = mutableListOf<SourceTrack>()
                val knownFiles = HashSet<FileFingerprint>()
                val trackRefs = mutableListOf<MediaStoreTrackRef>()
                val recordingIds = RecordingIdCache(File(context.cacheDir, RECORDING_IDS_FILE))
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
                            val isKept =
                                keepMediaStoreTrack(
                                    columns.folder(cursor),
                                    pickedFolders,
                                    isRestrictedToPicked,
                                    skippedMatcher,
                                )
                            if (!isKept) continue
                            ensureActive()
                            val track =
                                readTrack(cursor, columns).withRecordingIds { uri ->
                                    recordingIds.idsOf(uri, columns.revision(cursor)) {
                                        context.contentResolver.readRecordingIds(uri)
                                    }
                                }
                            tracks += track
                            columns.fingerprint(cursor)?.let(knownFiles::add)
                            trackRefs += columns.trackRef(cursor, track.providerTrackId)
                        }
                    }
                recordingIds.save()
                MediaStoreCatalog(
                    tracks = tracks.toList(),
                    coverage = coverage,
                    knownFiles = knownFiles,
                    trackRefs = trackRefs.toList(),
                )
            }
            .mapLeft(::mapQueryError)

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

    private fun readStreamCandidate(cursor: Cursor, mediaId: Long): StreamCandidate =
        streamFactory.create(
            contentUri =
                ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId),
            mimeType =
                readString(cursor, cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE))
                    ?.takeIf(String::isNotBlank) ?: DEFAULT_MIME_TYPE,
            fileSizeBytes =
                readLong(cursor, cursor.getColumnIndex(MediaStore.Audio.Media.SIZE))
                    ?.takeIf { size -> size > 0L },
            durationMs =
                readLong(cursor, cursor.getColumnIndex(MediaStore.Audio.Media.DURATION))
                    ?.takeIf { duration -> duration > 0L },
            fallbackBitrateKbps = cursor.readMediaStoreBitrateKbps(),
        )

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
                add(MediaStore.Audio.Media.DATE_MODIFIED)
                add(MediaStore.Audio.Media.DISPLAY_NAME)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.Audio.Media.VOLUME_NAME)
                    add(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    add(LEGACY_DATA_COLUMN)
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

    private data class MediaStoreCatalog(
        val tracks: List<SourceTrack>,
        val coverage: ScanCoverage,
        val knownFiles: Set<FileFingerprint>,
        val trackRefs: List<MediaStoreTrackRef>,
    )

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
        val dateModified: Int,
        val displayName: Int,
        val bitrate: Int,
        val genre: Int,
        val albumArtist: Int,
        val volumeName: Int,
        val relativePath: Int,
        val data: Int,
    ) {
        fun folder(cursor: Cursor): StorageFolder? =
            if (relativePath >= 0) {
                mediaStoreFolder(
                    readString(cursor, volumeName)?.lowercase(),
                    readString(cursor, relativePath),
                )
            } else {
                readString(cursor, data)?.let(::storageFolderFromDataPath)
            }

        fun fingerprint(cursor: Cursor): FileFingerprint? {
            val name = readString(cursor, displayName)
            val sizeBytes = readLong(cursor, size)?.takeIf { bytes -> bytes > 0L }
            return if (name != null && sizeBytes != null) FileFingerprint(name, sizeBytes) else null
        }

        fun trackRef(cursor: Cursor, providerTrackId: String): MediaStoreTrackRef =
            MediaStoreTrackRef(
                providerTrackId = providerTrackId,
                displayName = readString(cursor, displayName),
                relativePath = readString(cursor, relativePath),
            )

        fun revision(cursor: Cursor): FileRevision? {
            val sizeBytes = readLong(cursor, size)
            val modifiedAt = readLong(cursor, dateModified)
            return if (sizeBytes != null && modifiedAt != null) {
                FileRevision(sizeBytes, modifiedAt)
            } else {
                null
            }
        }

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
                    dateModified = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED),
                    displayName = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME),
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
                    relativePath =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                        } else {
                            MISSING_COLUMN_INDEX
                        },
                    data =
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                            cursor.getColumnIndex(LEGACY_DATA_COLUMN)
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
        const val TRACK_DISC_DIVISOR = 1_000
        const val BITS_PER_KILOBIT = 1_000
        const val MISSING_COLUMN_INDEX = -1
        const val LEGACY_DATA_COLUMN = "_data"
        const val RECORDING_IDS_FILE = "recording-ids.json"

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

private fun audioCollectionUri(volumeName: String?): Uri =
    if (volumeName != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Audio.Media.getContentUri(volumeName)
    } else {
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }

private fun mountedVolumesCoverage(context: Context): ScanCoverage =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ScanCoverage.Only(
            MediaStore.getExternalVolumeNames(context).mapTo(HashSet()) { volumeName ->
                "${MediaStore.Audio.Media.getContentUri(volumeName)}/"
            },
        )
    } else {
        ScanCoverage.Complete
    }

private fun Cursor.readMediaStoreBitrateKbps(): Int? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
    val index = getColumnIndex(MediaStore.Audio.Media.BITRATE)
    if (index < 0 || isNull(index)) return null
    return (getInt(index) / MEDIA_STORE_BITS_PER_KILOBIT).takeIf { kbps -> kbps > 0 }
}
