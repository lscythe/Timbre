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

import dev.lscythe.app.timbre.core.preferences.LocalAudioFileType
import dev.lscythe.app.timbre.core.preferences.LocalCoverArtPreference
import dev.lscythe.app.timbre.core.preferences.LocalLibrarySettings
import dev.lscythe.app.timbre.extension.api.SourceTrack

object LocalScanFilter {
    private val ExtensionToType: Map<String, LocalAudioFileType> = buildMap {
        LocalAudioFileType.entries.forEach { type ->
            type.extensions.forEach { ext -> put(ext, type) }
        }
    }

    private val MimeTokensToType: List<Pair<String, LocalAudioFileType>> =
        listOf(
            "mpeg" to LocalAudioFileType.MP3,
            "mp3" to LocalAudioFileType.MP3,
            "flac" to LocalAudioFileType.FLAC,
            "wav" to LocalAudioFileType.WAV,
            "mp4" to LocalAudioFileType.AAC,
            "aac" to LocalAudioFileType.AAC,
            "m4a" to LocalAudioFileType.AAC,
            "ogg" to LocalAudioFileType.OGG,
            "opus" to LocalAudioFileType.OGG,
            "vorbis" to LocalAudioFileType.OGG,
        )

    fun filterTrack(track: SourceTrack, settings: LocalLibrarySettings): SourceTrack? {
        val fileType = resolveFileType(track)
        if (fileType !in settings.enabledFileTypes) {
            return null
        }
        return if (settings.coverArtPreference == LocalCoverArtPreference.NONE) {
            track.copy(artworkUri = null)
        } else {
            track
        }
    }

    private fun resolveFileType(track: SourceTrack): LocalAudioFileType {
        val ext = extractExtension(track.providerTrackId) ?: track.uri?.let(::extractExtension)
        if (ext != null) {
            return ExtensionToType[ext] ?: LocalAudioFileType.OTHER
        }
        val mime = track.mimeType?.lowercase()?.substringBefore(';')?.trim().orEmpty()
        return MimeTokensToType.firstOrNull { (token, _) -> mime.contains(token) }?.second
            ?: LocalAudioFileType.OTHER
    }

    private fun extractExtension(path: String): String? {
        val fileName = path.replace('\\', '/').substringBefore('?').substringAfterLast('/')
        val dotIndex = fileName.lastIndexOf('.')
        if (dotIndex <= 0 || dotIndex == fileName.lastIndex) {
            return null
        }
        return fileName.substring(dotIndex + 1).lowercase()
    }
}
