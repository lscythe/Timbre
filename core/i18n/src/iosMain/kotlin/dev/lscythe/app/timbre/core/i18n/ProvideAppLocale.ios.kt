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
import platform.Foundation.NSUserDefaults

private const val APPLE_LANGUAGES_KEY = "AppleLanguages"
private var hasAppliedLanguageOverride = false

@Composable
actual fun ProvideAppLocale(
    languageTag: String?,
    content: @Composable () -> Unit,
) {
    val normalized = normalizeLanguageTag(languageTag)
    val appliedTag = remember(normalized) { applyIosLocale(normalized) }
    key(appliedTag) { content() }
}

private fun applyIosLocale(normalizedTag: String?): String? {
    val defaults = NSUserDefaults.standardUserDefaults
    if (normalizedTag != null) {
        defaults.setObject(listOf(normalizedTag), forKey = APPLE_LANGUAGES_KEY)
        hasAppliedLanguageOverride = true
    } else if (hasAppliedLanguageOverride) {
        defaults.removeObjectForKey(APPLE_LANGUAGES_KEY)
        hasAppliedLanguageOverride = false
    }
    return normalizedTag
}
