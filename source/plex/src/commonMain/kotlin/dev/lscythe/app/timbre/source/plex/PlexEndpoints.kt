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

package dev.lscythe.app.timbre.source.plex

object PlexEndpoints {
    const val PLEX_TV_BASE_URL: String = "https://plex.tv"
    const val PLEX_TV_SIGNIN_PATH: String = "/api/v2/users/signin"
    const val PLEX_TV_RESOURCES_PATH: String = "/api/v2/resources"
    const val IDENTITY_PATH: String = "/"
    const val SECTIONS_PATH: String = "/library/sections"
    const val PHOTO_TRANSCODE_PATH: String = "/photo/:/transcode"
    const val AUDIO_TRANSCODE_PATH: String = "/music/:/transcode/universal/start.mp3"
    const val TOKEN_HEADER: String = "X-Plex-Token"

    private const val CLIENT_PRODUCT = "Timbre"
    private const val CLIENT_VERSION = "1.0.0"
    private const val CLIENT_PLATFORM = "Multiplatform"
    private const val SECTION_ALL_TEMPLATE = "/library/sections/{sectionKey}/all"
    private const val METADATA_TEMPLATE = "/library/metadata/{ratingKey}"
    private const val SECTION_KEY_TOKEN = "{sectionKey}"
    private const val RATING_KEY_TOKEN = "{ratingKey}"

    fun sectionAllPath(sectionKey: String): String =
        SECTION_ALL_TEMPLATE.replace(SECTION_KEY_TOKEN, sectionKey)

    fun metadataPath(ratingKey: String): String =
        METADATA_TEMPLATE.replace(RATING_KEY_TOKEN, ratingKey)

    fun clientHeaders(clientIdentifier: String): Map<String, String> =
        mapOf(
            "Accept" to "application/json",
            "X-Plex-Client-Identifier" to clientIdentifier,
            "X-Plex-Product" to CLIENT_PRODUCT,
            "X-Plex-Version" to CLIENT_VERSION,
            "X-Plex-Device" to CLIENT_PRODUCT,
            "X-Plex-Platform" to CLIENT_PLATFORM,
        )
}
