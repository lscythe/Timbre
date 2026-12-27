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

package dev.lscythe.app.timbre.source.jellyfin

object JellyfinEndpoints {
    const val AUTH_BY_NAME_PATH: String = "/Users/AuthenticateByName"
    const val SYSTEM_INFO_PUBLIC_PATH: String = "/System/Info/Public"
    const val USER_ITEMS_PATH_TEMPLATE: String = "/Users/{userId}/Items"
    const val USER_ITEM_DETAIL_PATH_TEMPLATE: String = "/Users/{userId}/Items/{itemId}"
    const val AUDIO_STREAM_PATH_TEMPLATE: String = "/Audio/{itemId}/stream"
    const val AUDIO_UNIVERSAL_PATH_TEMPLATE: String = "/Audio/{itemId}/universal"
    const val ITEM_PRIMARY_IMAGE_PATH_TEMPLATE: String = "/Items/{itemId}/Images/Primary"
    const val AUTH_HEADER: String = "Authorization"
    private const val CLIENT_NAME = "Timbre"
    private const val CLIENT_VERSION = "1.0.0"
    private const val USER_ID_TOKEN = "{userId}"
    private const val ITEM_ID_TOKEN = "{itemId}"

    fun userItemsPath(userId: String): String =
        USER_ITEMS_PATH_TEMPLATE.replace(USER_ID_TOKEN, userId)

    fun userItemDetailPath(userId: String, itemId: String): String =
        USER_ITEM_DETAIL_PATH_TEMPLATE.replace(USER_ID_TOKEN, userId).replace(ITEM_ID_TOKEN, itemId)

    fun audioStreamPath(itemId: String): String =
        AUDIO_STREAM_PATH_TEMPLATE.replace(ITEM_ID_TOKEN, itemId)

    fun audioUniversalPath(itemId: String): String =
        AUDIO_UNIVERSAL_PATH_TEMPLATE.replace(ITEM_ID_TOKEN, itemId)

    fun itemPrimaryImagePath(itemId: String): String =
        ITEM_PRIMARY_IMAGE_PATH_TEMPLATE.replace(ITEM_ID_TOKEN, itemId)

    fun buildAuthorizationHeader(deviceId: String, accessToken: String? = null): String {
        val base =
            """MediaBrowser Client="$CLIENT_NAME", Device="$CLIENT_NAME", """ +
                """DeviceId="$deviceId", Version="$CLIENT_VERSION""""
        return if (!accessToken.isNullOrBlank()) {
            """$base, Token="$accessToken""""
        } else {
            base
        }
    }
}
