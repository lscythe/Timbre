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

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_warning_password_in_cleartext
import dev.lscythe.app.timbre.core.i18n.settings_warning_unencrypted_connection
import org.jetbrains.compose.resources.StringResource

enum class ServerConnectionWarning(val messageRes: StringResource) {
    UnencryptedConnection(I18nRes.string.settings_warning_unencrypted_connection),
    PasswordInClearText(I18nRes.string.settings_warning_password_in_cleartext),
}

fun serverConnectionWarning(
    baseUrl: String,
    isLegacyAuthEnabled: Boolean,
): ServerConnectionWarning? {
    val isPlainHttp = baseUrl.trim().startsWith("http://", ignoreCase = true)
    return when {
        !isPlainHttp -> null
        isLegacyAuthEnabled -> ServerConnectionWarning.PasswordInClearText
        else -> ServerConnectionWarning.UnencryptedConnection
    }
}
