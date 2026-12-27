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

package dev.lscythe.app.timbre.feature.radio

import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.navigation.Navigator
import dev.lscythe.app.timbre.core.navigation.RADIO_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.RadioDestination

fun radioEntryProviderInstaller(openPlayer: (Navigator) -> Unit): EntryProviderInstaller =
    { navigator ->
        entry<RadioDestination>(clazzContentKey = { RADIO_CONTENT_KEY_PREFIX }) {
            RadioRoute(
                onBack = navigator::goBack,
                onOpenPlayer = { openPlayer(navigator) },
                onDarkSurfaceChange = navigator::setDarkStatusBarOverride,
            )
        }
    }
