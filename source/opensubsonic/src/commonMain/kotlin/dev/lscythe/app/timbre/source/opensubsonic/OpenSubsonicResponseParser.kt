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

package dev.lscythe.app.timbre.source.opensubsonic

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.extension.api.ExtensionError
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

internal object OpenSubsonicResponseParser {
    private const val STATUS_OK = "ok"
    private const val CODE_WRONG_CREDENTIALS = 40
    private const val CODE_TOKEN_AUTH_UNSUPPORTED = 41
    private const val CODE_AUTH_MECHANISM_UNSUPPORTED = 42
    private const val CODE_MULTIPLE_AUTH_MECHANISMS = 43
    private const val CODE_INVALID_API_KEY = 44
    private const val CODE_NOT_AUTHORIZED = 50
    private const val CODE_NOT_FOUND = 70
    private val UnauthorizedCodes =
        setOf(
            CODE_WRONG_CREDENTIALS,
            CODE_TOKEN_AUTH_UNSUPPORTED,
            CODE_AUTH_MECHANISM_UNSUPPORTED,
            CODE_MULTIPLE_AUTH_MECHANISMS,
            CODE_INVALID_API_KEY,
            CODE_NOT_AUTHORIZED,
        )
    private val QueryStringRegex = Regex("""\?[^\s,\])"'>]+""")
    private val SensitiveParamRegex = Regex("""(?i)(^|[\s&?,\[("'])(p|t|s)=[^\s&,\])"'>]+""")

    fun decodeAndValidate(
        status: HttpStatusCode,
        retryAfterHeader: String?,
        bodyText: String,
        json: Json,
    ): Either<ExtensionError, SubsonicResponseDto> {
        if (!status.isSuccess()) {
            return mapHttpStatus(status, retryAfterHeader).left()
        }
        val envelope =
            try {
                json.decodeFromString<SubsonicEnvelope>(bodyText)
            } catch (exception: SerializationException) {
                val reason = exception.message ?: "null"
                return ExtensionError.Network(
                        message = "Failed to decode OpenSubsonic response: $reason",
                        cause = exception,
                    )
                    .left()
            }
        val response = envelope.response
        val isOk = response.status.equals(STATUS_OK, ignoreCase = true) && response.error == null
        return if (isOk) {
            response.right()
        } else {
            mapSubsonicError(response.error).left()
        }
    }

    fun mapHttpStatus(status: HttpStatusCode, retryAfterHeader: String?): ExtensionError =
        when (status) {
            HttpStatusCode.Unauthorized,
            HttpStatusCode.Forbidden ->
                ExtensionError.Unauthorized("Server rejected credentials (HTTP ${status.value})")
            HttpStatusCode.NotFound ->
                ExtensionError.NotFound("OpenSubsonic endpoint or resource not found (HTTP 404)")
            HttpStatusCode.TooManyRequests ->
                ExtensionError.RateLimited(
                    retryAfterSeconds =
                        retryAfterHeader?.trim()?.toLongOrNull()?.takeIf { seconds ->
                            seconds >= 0L
                        },
                    message = "OpenSubsonic server rate-limited request (HTTP 429)",
                )
            else ->
                ExtensionError.Network(
                    "OpenSubsonic server returned HTTP ${status.value}: ${status.description}",
                )
        }

    fun mapSubsonicError(error: SubsonicErrorDto?): ExtensionError {
        val code = error?.code ?: 0
        val detail = error?.message?.trim().orEmpty().ifEmpty { "Subsonic error code $code" }
        return when (code) {
            in UnauthorizedCodes -> ExtensionError.Unauthorized(detail)
            CODE_NOT_FOUND -> ExtensionError.NotFound(detail)
            else -> ExtensionError.Unknown(detail)
        }
    }

    fun sanitizeExceptionMessage(endpoint: String, rawMessage: String?): String {
        val cleaned =
            rawMessage
                ?.replace(QueryStringRegex, "")
                ?.replace(SensitiveParamRegex, "$1$2=<redacted>")
                ?.trim()
                .orEmpty()
        return cleaned.ifEmpty { "OpenSubsonic request to rest/$endpoint failed" }
    }
}
