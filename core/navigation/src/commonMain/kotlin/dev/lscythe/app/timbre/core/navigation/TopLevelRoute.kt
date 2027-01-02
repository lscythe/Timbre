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

package dev.lscythe.app.timbre.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Serializable sealed interface TopLevelRoute : NavKey

@Serializable data object HomeRoute : TopLevelRoute

@Serializable data object DiscoverRoute : TopLevelRoute

@Serializable data object LibraryRoute : TopLevelRoute

@Serializable data object SettingsRoute : TopLevelRoute

val TopLevelRoutes: ImmutableList<TopLevelRoute> =
    persistentListOf(
        HomeRoute,
        DiscoverRoute,
        LibraryRoute,
        SettingsRoute,
    )

val TopLevelRouteSerializersModule: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(HomeRoute::class)
        subclass(DiscoverRoute::class)
        subclass(LibraryRoute::class)
        subclass(SettingsRoute::class)
        subclass(ArtistDetailDestination::class)
        subclass(ArtistSongsDestination::class)
        subclass(ArtistAlbumsDestination::class)
        subclass(AlbumDetailDestination::class)
        subclass(PlaylistDetailDestination::class)
        subclass(LikedSongsDestination::class)
        subclass(SearchDestination::class)
        subclass(RadioDestination::class)
        subclass(LibraryAllSongsDestination::class)
        subclass(LibraryAllAlbumsDestination::class)
        subclass(LibraryAllArtistsDestination::class)
        subclass(LibraryHistoryDestination::class)
        subclass(SettingsSourcesDestination::class)
        subclass(SettingsServerDetailDestination::class)
        subclass(SettingsDuplicatesDestination::class)
        subclass(SettingsLocalFilesDestination::class)
        subclass(SettingsLocalLibraryDestination::class)
        subclass(SettingsExtensionsDestination::class)
        subclass(SettingsAppearanceDestination::class)
        subclass(SettingsQualityDestination::class)
        subclass(SettingsAboutDestination::class)
        subclass(SettingsLyricsDestination::class)
    }
}
