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

package dev.lscythe.app.timbre.feature.player

import androidx.navigation3.runtime.NavKey
import dev.lscythe.app.timbre.feature.player.nowplaying.NowPlayingRoute
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/** Base marker interface for navigation destinations owned by the player feature. */
@Serializable sealed interface PlayerRoute : NavKey

/** Stable Bundle-saveable content key used by Navigation 3 for [NowPlayingRoute]. */
const val NOW_PLAYING_CONTENT_KEY: String = "timbre.now_playing"

/** Full-screen Now Playing navigation route. */
@Serializable data object NowPlayingRoute : PlayerRoute

/** Polymorphic serializers module registering player routes under [NavKey]. */
val PlayerRouteSerializersModule: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(NowPlayingRoute::class, NowPlayingRoute.serializer())
    }
}
