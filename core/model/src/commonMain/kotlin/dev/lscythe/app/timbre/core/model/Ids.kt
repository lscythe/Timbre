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

package dev.lscythe.app.timbre.core.model

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@Serializable @JvmInline value class TrackId(val value: String)

@Serializable @JvmInline value class AlbumId(val value: String)

@Serializable @JvmInline value class ArtistId(val value: String)

@Serializable @JvmInline value class PlaylistId(val value: String)

const val DAILY_MIX_PLAYLIST_ID_PREFIX: String = "daily-mix-"

val PlaylistId.isDailyMix: Boolean
    get() = value.startsWith(DAILY_MIX_PLAYLIST_ID_PREFIX)

@Serializable @JvmInline value class SourceId(val value: String)

val LocalSourceId = SourceId("builtin.local")

@Serializable @JvmInline value class DownloadId(val value: String)

@Serializable @JvmInline value class CredentialId(val value: String)

@Serializable @JvmInline value class ServerAccountId(val value: String)
