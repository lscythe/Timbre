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

import dev.lscythe.app.timbre.extension.api.ScanCoverage
import dev.lscythe.app.timbre.extension.api.SourceTrack

internal object SafProviderId {
    private const val PREFIX = "doc:"

    fun encode(documentUri: String): String = PREFIX + documentUri

    fun decode(providerTrackId: String): String? =
        providerTrackId
            .takeIf { id -> id.startsWith(PREFIX) }
            ?.removePrefix(PREFIX)
            ?.ifBlank { null }
}

internal data class SafAudioDocument(
    val documentUri: String,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long?,
)

internal data class FileFingerprint(val displayName: String, val sizeBytes: Long)

internal data class SafTagMetadata(
    val title: String?,
    val artist: String?,
    val album: String?,
    val albumArtist: String?,
    val trackNumber: String?,
    val discNumber: String?,
    val year: String?,
    val durationMs: String?,
    val genre: String?,
    val bitrateBps: String?,
)

private const val AUDIO_MIME_PREFIX = "audio/"
private const val UNKNOWN_TITLE = "Unknown Title"
private const val UNKNOWN_ARTIST = "Unknown Artist"
private const val UNKNOWN_TAG = "<unknown>"
private const val BITS_PER_KILOBIT = 1_000
private const val YEAR_DIGITS = 4
private const val DEFAULT_MIME_TYPE = "audio/mpeg"

private val AudioExtensions =
    setOf(
        "mp3",
        "flac",
        "m4a",
        "aac",
        "ogg",
        "oga",
        "opus",
        "wav",
        "aiff",
        "aif",
        "alac",
        "wma",
        "ape",
        "wv",
        "mka",
    )

internal fun isAudioDocument(mimeType: String?, displayName: String): Boolean =
    mimeType?.startsWith(AUDIO_MIME_PREFIX) == true ||
        displayName.substringAfterLast('.', "").lowercase() in AudioExtensions

internal fun List<SafAudioDocument>.withoutKnownFiles(
    known: Set<FileFingerprint>,
): List<SafAudioDocument> =
    distinctBy(SafAudioDocument::documentUri).filterNot { document ->
        document.sizeBytes != null &&
            FileFingerprint(document.displayName, document.sizeBytes) in known
    }

internal fun SafAudioDocument.toSourceTrack(tags: SafTagMetadata?): SourceTrack? {
    val durationMs = tags?.durationMs?.trim()?.toLongOrNull()?.takeIf { duration -> duration > 0L }
    if (tags == null || durationMs == null) return null
    return SourceTrack(
        providerTrackId = SafProviderId.encode(documentUri),
        title = tags.title.knownOrNull() ?: displayName.fileNameWithoutExtension(),
        artistName = tags.artist.knownOrNull() ?: UNKNOWN_ARTIST,
        albumTitle = tags.album.knownOrNull(),
        albumArtistName = tags.albumArtist.knownOrNull(),
        trackNumber = tags.trackNumber.leadingPositiveInt(),
        discNumber = tags.discNumber.leadingPositiveInt(),
        durationMs = durationMs,
        releaseYear = tags.year.leadingYear(),
        genres = listOfNotNull(tags.genre.knownOrNull()),
        uri = documentUri,
        mimeType = mimeType?.takeIf(String::isNotBlank) ?: DEFAULT_MIME_TYPE,
        bitrateKbps =
            tags.bitrateBps?.trim()?.toIntOrNull()?.div(BITS_PER_KILOBIT)?.takeIf { kbps ->
                kbps > 0
            },
        fileSizeBytes = sizeBytes?.takeIf { size -> size > 0L },
    )
}

internal data class SafFolderPlan(val readable: List<String>, val skipped: List<String>)

private const val CONTENT_SCHEME_PREFIX = "content://"

internal fun planSafFolders(
    configuredFolders: List<String>,
    persistedTreeUris: Set<String>,
): SafFolderPlan {
    val trees =
        configuredFolders.filter { folder -> folder.startsWith(CONTENT_SCHEME_PREFIX) }.distinct()
    val (readable, skipped) = trees.partition { tree -> tree in persistedTreeUris }
    return SafFolderPlan(readable = readable, skipped = skipped)
}

internal fun treeDocumentPrefix(treeUri: String): String = "$treeUri/document/"

internal fun isScanUnauthorized(hasMediaAccess: Boolean, readableFolderCount: Int): Boolean =
    !hasMediaAccess && readableFolderCount == 0

internal sealed interface SafTreeWalk {
    data class Reachable(val documents: List<SafAudioDocument>) : SafTreeWalk

    data object Unreachable : SafTreeWalk
}

internal data class SafTreeScanOutcome(
    val documents: List<SafAudioDocument>,
    val unreachableTrees: List<String>,
)

internal fun combineTreeWalks(walks: Map<String, SafTreeWalk>): SafTreeScanOutcome =
    SafTreeScanOutcome(
        documents = walks.values.filterIsInstance<SafTreeWalk.Reachable>().flatMap { it.documents },
        unreachableTrees =
            walks.filterValues { walk -> walk == SafTreeWalk.Unreachable }.keys.toList(),
    )

private const val MEDIA_STORE_PREFIX = "content://media/"

internal fun safCoverage(
    mediaStoreCoverage: ScanCoverage?,
    unreadableDocumentPrefixes: Set<String>,
): ScanCoverage {
    val documents = ScanCoverage.AllExcept(unreadableDocumentPrefixes + MEDIA_STORE_PREFIX)
    return when (mediaStoreCoverage) {
        null -> documents
        is ScanCoverage.Only -> ScanCoverage.Union(listOf(mediaStoreCoverage, documents))
        is ScanCoverage.Union -> ScanCoverage.Union(mediaStoreCoverage.parts + documents)
        is ScanCoverage.AllExcept ->
            ScanCoverage.AllExcept(mediaStoreCoverage.uriPrefixes + unreadableDocumentPrefixes)
        ScanCoverage.Complete ->
            if (unreadableDocumentPrefixes.isEmpty()) {
                ScanCoverage.Complete
            } else {
                ScanCoverage.AllExcept(unreadableDocumentPrefixes)
            }
    }
}

private fun String?.knownOrNull(): String? =
    this?.trim()?.takeIf { text -> text.isNotEmpty() && text != UNKNOWN_TAG }

private fun String?.leadingPositiveInt(): Int? =
    this?.trim()?.substringBefore('/')?.toIntOrNull()?.takeIf { number -> number > 0 }

private fun String?.leadingYear(): Int? =
    this?.trim()?.take(YEAR_DIGITS)?.toIntOrNull()?.takeIf { year -> year > 0 }

private fun String.fileNameWithoutExtension(): String =
    substringBeforeLast('.', this).trim().ifEmpty { UNKNOWN_TITLE }
