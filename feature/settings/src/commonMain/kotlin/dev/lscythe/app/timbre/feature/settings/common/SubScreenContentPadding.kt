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

package dev.lscythe.app.timbre.feature.settings.common

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.ui.layout.LocalSnackbarBottomPadding

internal val SettingsBottomExtraPadding = 24.dp

@Composable
@ReadOnlyComposable
internal fun subScreenContentPadding(): PaddingValues =
    PaddingValues(
        start = TimbreSpacing.Medium,
        end = TimbreSpacing.Medium,
        top = TimbreSpacing.Small,
        bottom = LocalSnackbarBottomPadding.current + SettingsBottomExtraPadding,
    )
