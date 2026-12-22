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
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_any_desc
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_any_label
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_home_desc
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_home_label
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_never_desc
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_never_label
import org.jetbrains.compose.resources.StringResource

private const val IPV4_OCTET_COUNT = 4
private const val PRIVATE_CLASS_A = 10
private const val LOOPBACK = 127
private const val PRIVATE_CLASS_B = 172
private val PrivateClassBSecondOctets = 16..31
private const val PRIVATE_CLASS_C = 192
private const val PRIVATE_CLASS_C_SECOND_OCTET = 168
private val HomeNetworkSuffixes = listOf(".local", ".lan")

enum class PlainHttpPolicy(val labelRes: StringResource, val descriptionRes: StringResource) {
    NEVER(
        I18nRes.string.settings_plain_http_never_label,
        I18nRes.string.settings_plain_http_never_desc,
    ),
    HOME_NETWORK(
        I18nRes.string.settings_plain_http_home_label,
        I18nRes.string.settings_plain_http_home_desc,
    ),
    ANY_SERVER(
        I18nRes.string.settings_plain_http_any_label,
        I18nRes.string.settings_plain_http_any_desc,
    ),
}

enum class PlainHttpAvailability {
    NOT_NEEDED,
    CAN_ALLOW,
    BLOCKED_BY_POLICY,
}

fun plainHttpAvailability(baseUrl: String, policy: PlainHttpPolicy): PlainHttpAvailability {
    if (!baseUrl.trim().startsWith("http://", ignoreCase = true)) {
        return PlainHttpAvailability.NOT_NEEDED
    }
    val isAllowed =
        when (policy) {
            PlainHttpPolicy.NEVER -> false
            PlainHttpPolicy.HOME_NETWORK -> isHomeNetworkHost(hostOf(baseUrl))
            PlainHttpPolicy.ANY_SERVER -> true
        }
    return if (isAllowed) {
        PlainHttpAvailability.CAN_ALLOW
    } else {
        PlainHttpAvailability.BLOCKED_BY_POLICY
    }
}

fun suggestedSourceName(baseUrl: String): String =
    if (baseUrl.contains("://")) hostOf(baseUrl) else ""

private fun hostOf(baseUrl: String): String {
    val authority =
        baseUrl.trim().substringAfter("://").substringBefore('/').substringAfterLast('@')
    val host =
        if (authority.startsWith("[")) {
            authority.substringAfter('[').substringBefore(']')
        } else {
            authority.substringBefore(':')
        }
    return host.lowercase()
}

private fun isHomeNetworkHost(host: String): Boolean =
    host == "localhost" || HomeNetworkSuffixes.any(host::endsWith) || isPrivateIpv4(host)

private fun isPrivateIpv4(host: String): Boolean {
    val octets = host.split('.').mapNotNull(String::toIntOrNull)
    if (octets.size != IPV4_OCTET_COUNT) return false
    val (first, second) = octets
    return when (first) {
        PRIVATE_CLASS_A,
        LOOPBACK -> true
        PRIVATE_CLASS_B -> second in PrivateClassBSecondOctets
        PRIVATE_CLASS_C -> second == PRIVATE_CLASS_C_SECOND_OCTET
        else -> false
    }
}
