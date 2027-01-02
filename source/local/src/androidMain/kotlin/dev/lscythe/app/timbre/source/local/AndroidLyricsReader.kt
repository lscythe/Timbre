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
import android.net.Uri
import android.provider.DocumentsContract
import arrow.core.Either
import java.io.File
import java.io.FileInputStream

private const val DATA_COLUMN = "_data"

internal class AndroidLyricsReader(
    private val context: Context,
    private val documentTree: SafDocumentTree,
) {
    fun read(uri: String): String? {
        val song = Uri.parse(uri)
        return Either.catch { readSidecar(song) }.getOrNull()
            ?: Either.catch { readTag(song) }.getOrNull()
    }

    private fun readTag(song: Uri): String? =
        context.contentResolver.openFileDescriptor(song, "r")?.use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).use { input ->
                readEmbeddedLyrics(input.channel)
            }
        }

    private fun readSidecar(song: Uri): String? =
        if (DocumentsContract.isDocumentUri(context, song)) {
            readSiblingDocument(song, DocumentsContract.getDocumentId(song))
        } else {
            dataPath(song)?.let { path -> readSiblingFile(File(path)) ?: readFromTrees(path) }
        }

    private fun readSiblingDocument(tree: Uri, documentId: String): String? =
        SidecarExtensions.firstNotNullOfOrNull { extension ->
            val siblingId = withExtension(documentId, extension) ?: return@firstNotNullOfOrNull null
            val sibling = DocumentsContract.buildDocumentUriUsingTree(tree, siblingId)
            Either.catch {
                    context.contentResolver.openInputStream(sibling)?.use(::readSidecarText)
                }
                .getOrNull()
        }

    private fun readSiblingFile(song: File): String? =
        SidecarExtensions.firstNotNullOfOrNull { extension ->
            val sidecar = File(song.parentFile, "${song.nameWithoutExtension}.$extension")
            Either.catch { sidecar.inputStream().use(::readSidecarText) }.getOrNull()
        }

    private fun readFromTrees(path: String): String? {
        val folder = storageFolderFromDataPath(path) ?: return null
        val name = path.substringAfterLast('/')
        return documentTree.persistedReadableTrees().firstNotNullOfOrNull { treeUri ->
            if (storageFolderFromTreeUri(treeUri)?.contains(folder) != true) {
                return@firstNotNullOfOrNull null
            }
            val tree = Uri.parse(treeUri)
            val volume = DocumentsContract.getTreeDocumentId(tree).substringBefore(':')
            val songPath = listOf(folder.path, name).filter(String::isNotEmpty).joinToString("/")
            readSiblingDocument(tree, "$volume:$songPath")
        }
    }

    private fun dataPath(song: Uri): String? =
        context.contentResolver.query(song, arrayOf(DATA_COLUMN), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    private fun withExtension(documentId: String, extension: String): String? {
        val dot = documentId.lastIndexOf('.')
        return if (dot > documentId.lastIndexOf('/')) {
            "${documentId.take(dot)}.$extension"
        } else {
            null
        }
    }
}
