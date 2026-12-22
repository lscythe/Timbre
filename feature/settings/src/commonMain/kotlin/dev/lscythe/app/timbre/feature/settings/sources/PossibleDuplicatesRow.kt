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

package dev.lscythe.app.timbre.feature.settings.sources

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_sources_possible_duplicates_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_sources_possible_duplicates_title
import dev.lscythe.app.timbre.core.resources.icons.Copy
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

internal fun LazyListScope.possibleDuplicatesRow(count: Int, onOpen: () -> Unit) {
    if (count == 0) return
    item(key = "possible_duplicates", contentType = "possible_duplicates_row") {
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_sources_possible_duplicates_title),
            icon = TimbreIcons.Copy,
            subtitle =
                pluralStringResource(
                    I18nRes.plurals.settings_sources_possible_duplicates_subtitle,
                    count,
                    count,
                ),
            shape = groupedShape(0, 1),
            onClick = onOpen,
            modifier = Modifier.padding(top = 8.dp),
        ) {
            SourcesChevron()
        }
    }
}
