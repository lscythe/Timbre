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

package dev.lscythe.app.timbre.source.opensubsonic

object OpenSubsonicEndpoints {
    const val REST_PREFIX = "/rest/"

    const val PING = "ping.view"
    const val GET_EXTENSIONS = "getOpenSubsonicExtensions.view"
    const val GET_ALBUM_LIST_2 = "getAlbumList2.view"
    const val GET_ALBUM = "getAlbum.view"
    const val GET_SONG = "getSong.view"
    const val SEARCH_3 = "search3.view"
    const val STREAM = "stream.view"
    const val GET_COVER_ART = "getCoverArt.view"

    const val PING_PATH = REST_PREFIX + PING
    const val GET_EXTENSIONS_PATH = REST_PREFIX + GET_EXTENSIONS
    const val GET_ALBUM_LIST_2_PATH = REST_PREFIX + GET_ALBUM_LIST_2
    const val GET_ALBUM_PATH = REST_PREFIX + GET_ALBUM
    const val SEARCH_3_PATH = REST_PREFIX + SEARCH_3
    const val STREAM_PATH = REST_PREFIX + STREAM
    const val GET_COVER_ART_PATH = REST_PREFIX + GET_COVER_ART
}
