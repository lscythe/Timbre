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

package dev.lscythe.app.timbre.core.i18n

import androidx.compose.runtime.Composable

/** Normalizes a BCP-47 language tag (or blank/null to null for system default). */
internal fun normalizeLanguageTag(languageTag: String?): String? =
    languageTag?.trim()?.takeIf(String::isNotEmpty)

@Composable
expect fun ProvideAppLocale(
    languageTag: String?,
    content: @Composable () -> Unit,
)
