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

import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

@Composable
actual fun ProvideAppLocale(
    languageTag: String?,
    content: @Composable () -> Unit,
) {
    val normalized = normalizeLanguageTag(languageTag)
    val baseConfiguration = LocalConfiguration.current
    val systemLocale =
        baseConfiguration.locales.takeUnless { it.isEmpty }?.get(0) ?: resolveSystemLocale()
    val targetLocale =
        remember(normalized, systemLocale) {
            (normalized?.let(Locale::forLanguageTag) ?: systemLocale).also(::applyDefaultLocale)
        }

    val updatedConfig =
        remember(baseConfiguration, targetLocale) {
            Configuration(baseConfiguration).apply { setLocale(targetLocale) }
        }

    CompositionLocalProvider(LocalConfiguration provides updatedConfig) {
        key(normalized) { content() }
    }
}

private fun resolveSystemLocale(): Locale {
    val locales = Resources.getSystem().configuration.locales
    return if (locales.isEmpty) Locale.ENGLISH else locales[0]
}

private fun applyDefaultLocale(locale: Locale) {
    if (Locale.getDefault() != locale) {
        Locale.setDefault(locale)
    }
}
