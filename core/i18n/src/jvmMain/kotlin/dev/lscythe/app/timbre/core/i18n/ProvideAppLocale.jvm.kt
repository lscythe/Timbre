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
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import java.util.Locale

private var initialSystemLocale: Locale? = null

@Composable
actual fun ProvideAppLocale(
    languageTag: String?,
    content: @Composable () -> Unit,
) {
    val normalized = normalizeLanguageTag(languageTag)
    val activeLocale = remember(normalized) { applyJvmLocale(normalized) }
    key(activeLocale) { content() }
}

private fun applyJvmLocale(normalizedTag: String?): Locale {
    val fallback = initialSystemLocale ?: Locale.getDefault().also { initialSystemLocale = it }
    val targetLocale = normalizedTag?.let(Locale::forLanguageTag) ?: fallback
    if (Locale.getDefault() != targetLocale) {
        Locale.setDefault(targetLocale)
    }
    return targetLocale
}
