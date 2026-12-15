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

package dev.lscythe.app.timbre.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.common_nav_discover
import dev.lscythe.app.timbre.core.i18n.common_nav_home
import dev.lscythe.app.timbre.core.i18n.common_placeholder_discover_subtitle
import dev.lscythe.app.timbre.core.i18n.common_placeholder_home_subtitle
import dev.lscythe.app.timbre.core.navigation.DiscoverRoute
import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.navigation.HomeRoute
import org.jetbrains.compose.resources.stringResource

internal fun corePlaceholderEntries(): EntryProviderInstaller = { _ ->
    entry<HomeRoute> {
        PlaceholderDestinationScreen(
            title = stringResource(I18nRes.string.common_nav_home),
            subtitle = stringResource(I18nRes.string.common_placeholder_home_subtitle),
        )
    }
    entry<DiscoverRoute> {
        PlaceholderDestinationScreen(
            title = stringResource(I18nRes.string.common_nav_discover),
            subtitle = stringResource(I18nRes.string.common_placeholder_discover_subtitle),
        )
    }
}

@Composable
private fun PlaceholderDestinationScreen(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
