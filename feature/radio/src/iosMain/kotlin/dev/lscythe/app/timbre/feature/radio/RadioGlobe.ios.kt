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

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.lscythe.app.timbre.domain.radio.RadioCity
import kotlinx.collections.immutable.ImmutableList

@Composable
internal actual fun RadioGlobe(
    cities: ImmutableList<RadioCity>,
    selectedCity: RadioCity?,
    homeCity: RadioCity?,
    onSelectCity: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier,
) = RadioFlatMap(cities, selectedCity, homeCity, onSelectCity, contentPadding, modifier)
