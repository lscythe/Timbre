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

import android.content.Context
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import arrow.core.Either
import java.io.Closeable
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate

internal class SafDocumentTree(private val context: Context) {
    fun persistedReadableTrees(): Set<String> =
        context.contentResolver.persistedUriPermissions
            .filter { permission -> permission.isReadPermission }
            .mapTo(HashSet()) { permission -> permission.uri.toString() }

    fun walkTree(treeUri: String, skippedMatcher: SkippedFolderMatcher): SafTreeWalk {
        val tree = Uri.parse(treeUri)
        val rootDirectory = storageFolderFromTreeUri(treeUri)?.fullDirectory().orEmpty()
        val rootId =
            Either.catch { DocumentsContract.getTreeDocumentId(tree) }.getOrNull()
                ?: return SafTreeWalk.Unreachable
        val rootChildren = listChildren(tree, rootId) ?: return SafTreeWalk.Unreachable
        val visitedDirectories = HashSet<String>()
        val documents = ArrayList<SafAudioDocument>()
        val pending = ArrayDeque<PendingDirectory>()
        pending.addLast(PendingDirectory(rootId, depth = 0, relativePath = ""))
        while (pending.isNotEmpty()) {
            val directory = pending.removeFirst()
            if (!visitedDirectories.add(directory.documentId)) continue
            val children =
                if (directory.depth == 0) rootChildren else listChildren(tree, directory.documentId)
            children.orEmpty().forEach { child ->
                if (child.mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                    val childPath =
                        listOf(directory.relativePath, child.displayName)
                            .filter(String::isNotEmpty)
                            .joinToString("/")
                    val childDirectory =
                        listOf(rootDirectory, childPath)
                            .filter(String::isNotEmpty)
                            .joinToString("/")
                    if (
                        directory.depth < MAX_DEPTH &&
                            !skippedMatcher.isSkipped(childDirectory, rootDirectory)
                    ) {
                        pending.addLast(
                            PendingDirectory(child.documentId, directory.depth + 1, childPath),
                        )
                    }
                } else if (isAudioDocument(child.mimeType, child.displayName)) {
                    documents +=
                        SafAudioDocument(
                            documentUri =
                                DocumentsContract.buildDocumentUriUsingTree(tree, child.documentId)
                                    .toString(),
                            displayName = child.displayName,
                            mimeType = child.mimeType,
                            sizeBytes = child.sizeBytes,
                        )
                }
            }
        }
        return SafTreeWalk.Reachable(documents)
    }

    fun scanTracks(
        readableTrees: List<String>,
        knownFiles: Set<FileFingerprint>,
        skippedMatcher: SkippedFolderMatcher,
        checkActive: () -> Unit,
    ): SafTrackScan {
        val outcome =
            combineTreeWalks(readableTrees.associateWith { tree -> walkTree(tree, skippedMatcher) })
        val tracks =
            outcome.documents.withoutKnownFiles(knownFiles).mapNotNull { document ->
                checkActive()
                document
                    .toSourceTrack(readTags(document.documentUri))
                    ?.withRecordingIds(context.contentResolver::readRecordingIds)
            }
        return SafTrackScan(tracks, outcome.unreachableTrees)
    }

    fun resolveStream(
        documentUri: String,
        factory: AudioStreamCandidateFactory,
    ): StreamCandidate? =
        readDocument(documentUri)?.let { document ->
            factory.create(
                contentUri = Uri.parse(documentUri),
                mimeType = document.mimeType?.takeIf(String::isNotBlank) ?: DEFAULT_MIME_TYPE,
                fileSizeBytes = document.sizeBytes,
                durationMs = readDurationMs(documentUri),
                fallbackBitrateKbps = null,
            )
        }

    fun readTags(documentUri: String): SafTagMetadata? =
        Either.catch {
                context.withRetriever(documentUri) { retriever -> retriever.toTagMetadata() }
            }
            .getOrNull()

    fun readDocument(documentUri: String): SafDocumentInfo? =
        context.contentResolver
            .query(
                Uri.parse(documentUri),
                arrayOf(
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE,
                ),
                null,
                null,
                null,
            )
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    SafDocumentInfo(
                        mimeType = cursor.stringOrNull(0),
                        sizeBytes = cursor.longOrNull(1)?.takeIf { size -> size > 0L },
                    )
                } else {
                    null
                }
            }

    fun readDurationMs(documentUri: String): Long? =
        readTags(documentUri)?.durationMs?.toLongOrNull()?.takeIf { duration -> duration > 0L }

    private fun listChildren(tree: Uri, parentDocumentId: String): List<ChildDocument>? =
        Either.catch {
                context.contentResolver
                    .query(
                        DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentDocumentId),
                        CHILD_PROJECTION,
                        null,
                        null,
                        null,
                    )
                    ?.use { cursor ->
                        buildList {
                            while (cursor.moveToNext()) {
                                cursor.toChildDocument()?.let(::add)
                            }
                        }
                    }
            }
            .getOrNull()

    private fun Cursor.toChildDocument(): ChildDocument? =
        stringOrNull(ID_COLUMN)?.let { documentId ->
            ChildDocument(
                documentId = documentId,
                mimeType = stringOrNull(MIME_COLUMN),
                displayName = stringOrNull(NAME_COLUMN).orEmpty(),
                sizeBytes = longOrNull(SIZE_COLUMN)?.takeIf { size -> size > 0L },
            )
        }

    private fun Cursor.stringOrNull(index: Int): String? =
        if (isNull(index)) null else getString(index)

    private fun Cursor.longOrNull(index: Int): Long? = if (isNull(index)) null else getLong(index)

    private data class PendingDirectory(
        val documentId: String,
        val depth: Int,
        val relativePath: String,
    )

    private data class ChildDocument(
        val documentId: String,
        val mimeType: String?,
        val displayName: String,
        val sizeBytes: Long?,
    )

    private companion object {
        const val MAX_DEPTH = 32
        const val DEFAULT_MIME_TYPE = "audio/mpeg"
        const val ID_COLUMN = 0
        const val MIME_COLUMN = 1
        const val NAME_COLUMN = 2
        const val SIZE_COLUMN = 3
        val CHILD_PROJECTION =
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            )
    }
}

internal data class SafTrackScan(val tracks: List<SourceTrack>, val unreachableTrees: List<String>)

internal data class SafDocumentInfo(val mimeType: String?, val sizeBytes: Long?)

private fun <T> Context.withRetriever(
    documentUri: String,
    block: (MediaMetadataRetriever) -> T,
): T {
    return ReleasableRetriever().use { releasable ->
        releasable.retriever.setDataSource(this, Uri.parse(documentUri))
        block(releasable.retriever)
    }
}

private class ReleasableRetriever : Closeable {
    val retriever = MediaMetadataRetriever()

    override fun close() = retriever.release()
}

private fun MediaMetadataRetriever.toTagMetadata(): SafTagMetadata =
    SafTagMetadata(
        title = extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),
        artist = extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST),
        album = extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM),
        albumArtist = extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST),
        trackNumber = extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER),
        discNumber = extractMetadata(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER),
        year =
            extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                ?: extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE),
        durationMs = extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION),
        genre = extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE),
        bitrateBps = extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE),
    )
