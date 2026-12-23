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

package dev.lscythe.app.timbre.core.model

import kotlinx.serialization.Serializable

private const val IPV4_OCTET_COUNT = 4
private const val OCTET_MAX_DIGITS = 3
private const val OCTET_MAX_VALUE = 255
private const val PRIVATE_CLASS_A = 10
private const val LOOPBACK = 127
private const val PRIVATE_CLASS_B = 172
private val PrivateClassBSecondOctets = 16..31
private const val PRIVATE_CLASS_C = 192
private const val PRIVATE_CLASS_C_SECOND_OCTET = 168
private val HomeNetworkSuffixes = listOf(".local", ".lan")
private const val AUTHORITY_TERMINATORS = "/?#\\"

@Serializable
enum class PlainHttpPolicy {
    NEVER,
    HOME_NETWORK,
    ANY_SERVER,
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
            PlainHttpPolicy.HOME_NETWORK -> isHomeNetworkHost(hostOfUrl(baseUrl))
            PlainHttpPolicy.ANY_SERVER -> true
        }
    return if (isAllowed) {
        PlainHttpAvailability.CAN_ALLOW
    } else {
        PlainHttpAvailability.BLOCKED_BY_POLICY
    }
}

fun hostOfUrl(url: String): String {
    val authority =
        url.trim()
            .substringAfter("://")
            .takeWhile { it !in AUTHORITY_TERMINATORS }
            .substringAfterLast('@')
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
    val parts = host.split('.')
    if (parts.size != IPV4_OCTET_COUNT || !parts.all(::isOctet)) return false
    val (first, second) = parts.map(String::toInt)
    return when (first) {
        PRIVATE_CLASS_A,
        LOOPBACK -> true
        PRIVATE_CLASS_B -> second in PrivateClassBSecondOctets
        PRIVATE_CLASS_C -> second == PRIVATE_CLASS_C_SECOND_OCTET
        else -> false
    }
}

private fun isOctet(part: String): Boolean =
    part.length in 1..OCTET_MAX_DIGITS &&
        part.all { it in '0'..'9' } &&
        (part == "0" || !part.startsWith('0')) &&
        part.toInt() <= OCTET_MAX_VALUE
