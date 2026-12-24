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

package dev.lscythe.app.timbre.feature.library.sheets

import androidx.compose.runtime.Composable
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.library_header_eyebrow
import dev.lscythe.app.timbre.core.i18n.library_source_all
import dev.lscythe.app.timbre.core.i18n.library_source_sheet_title
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.resources.icons.CloudServer
import dev.lscythe.app.timbre.core.resources.icons.Database
import dev.lscythe.app.timbre.core.resources.icons.Smartphone
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.ui.i18n.LOCAL_SOURCE_ID_VALUE
import dev.lscythe.app.timbre.feature.library.LibrarySourceUi
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LibrarySourceSheet(
    sources: ImmutableList<LibrarySourceUi>,
    selected: LibrarySourceUi?,
    onSelect: (SourceId?) -> Unit,
    onDismiss: () -> Unit,
) {
    LibraryBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            eyebrow = stringResource(I18nRes.string.library_header_eyebrow),
            title = stringResource(I18nRes.string.library_source_sheet_title),
        )
        SheetOptionRow(
            icon = TimbreIcons.Database,
            title = stringResource(I18nRes.string.library_source_all),
            isSelected = selected == null,
            onClick = {
                onSelect(null)
                onDismiss()
            },
        )
        sources.forEach { source ->
            SheetOptionRow(
                icon =
                    if (source.id.value == LOCAL_SOURCE_ID_VALUE) {
                        TimbreIcons.Smartphone
                    } else {
                        TimbreIcons.CloudServer
                    },
                title = source.label.asString(),
                isSelected = source.id == selected?.id,
                onClick = {
                    onSelect(source.id)
                    onDismiss()
                },
            )
        }
    }
}
