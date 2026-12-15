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

package dev.lscythe.app.timbre.media

import dev.lscythe.app.timbre.data.server.ServerSourceCoordinator
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicArtworkUri

const val PLAYBACK_ARTWORK_SIZE_PX = 512

suspend fun ServerSourceCoordinator.resolvePlaybackArtworkUrl(artworkUri: String): String? {
    val parsed = OpenSubsonicArtworkUri.parse(artworkUri) ?: return null
    return resolveCoverArtUrl(
        accountId = parsed.accountId,
        coverArtId = parsed.coverArtId,
        sizePx = PLAYBACK_ARTWORK_SIZE_PX,
    )
}
