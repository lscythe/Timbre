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

package dev.lscythe.app.timbre.core.ui.i18n

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_sources_local_files_name
import dev.lscythe.app.timbre.core.model.SourceId
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toImmutableMap

const val LOCAL_SOURCE_ID_VALUE = "builtin.local"

fun sourceLabels(displayNames: Map<SourceId, String?>): ImmutableMap<SourceId, UiText> =
    displayNames
        .mapValues { (sourceId, displayName) -> sourceLabel(sourceId, displayName) }
        .toImmutableMap()

fun sourceLabel(sourceId: SourceId, displayName: String?): UiText =
    if (sourceId.value == LOCAL_SOURCE_ID_VALUE) {
        UiText.Resource(I18nRes.string.settings_sources_local_files_name)
    } else {
        UiText.Dynamic(displayName ?: sourceId.value)
    }
