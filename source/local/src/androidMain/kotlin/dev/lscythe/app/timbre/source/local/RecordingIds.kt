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

import android.content.ContentResolver
import android.net.Uri
import arrow.core.Either
import dev.lscythe.app.timbre.extension.api.SourceTrack
import java.io.FileInputStream

internal fun SourceTrack.withRecordingIds(readIds: (uri: String) -> RecordingIds?): SourceTrack {
    val ids = uri?.let(readIds) ?: return this
    return copy(recordingMbid = ids.recordingMbid, isrc = ids.isrc)
}

internal fun ContentResolver.readRecordingIds(uri: String): RecordingIds? =
    Either.catch {
            openFileDescriptor(Uri.parse(uri), "r")?.use { descriptor ->
                FileInputStream(descriptor.fileDescriptor).use { input ->
                    val tags = readAudioTags(input.channel)
                    RecordingIds(tags.recordingMbid, tags.isrc)
                }
            }
        }
        .getOrNull()
