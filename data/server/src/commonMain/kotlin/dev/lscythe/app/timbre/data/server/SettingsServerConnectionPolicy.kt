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

package dev.lscythe.app.timbre.data.server

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.PlainHttpAvailability
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.plainHttpAvailability
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.domain.server.ServerConnectionPolicy
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen

private val SETTINGS_RETRY_DELAY = 1.seconds

class SettingsServerConnectionPolicy(
    private val settingsRepository: TimbreSettingsRepository,
) : ServerConnectionPolicy {
    override val changes: Flow<Unit> =
        settingsRepository.settings
            .map<_, Any?> { it.plainHttpPolicy to it.plainHttpBlockedServerIds }
            .retryWhen { _, _ ->
                emit(null)
                delay(SETTINGS_RETRY_DELAY)
                true
            }
            .distinctUntilChanged()
            .map {}

    override suspend fun check(
        serverId: ServerAccountId?,
        baseUrl: String,
        isPlainHttpConfirmed: Boolean,
    ): Either<AppError.Source.ConnectionBlocked, Unit> {
        val settings = Either.catch { settingsRepository.settings.first() }.getOrNull()
        val availability =
            plainHttpAvailability(baseUrl, settings?.plainHttpPolicy ?: PlainHttpPolicy.NEVER)
        val isServerBlocked =
            !isPlainHttpConfirmed && serverId in settings?.plainHttpBlockedServerIds.orEmpty()
        return when {
            availability == PlainHttpAvailability.BLOCKED_BY_POLICY -> blocked(serverId, "address")
            availability == PlainHttpAvailability.CAN_ALLOW && isServerBlocked ->
                blocked(serverId, "server")
            else -> Unit.right()
        }
    }

    private fun blocked(
        serverId: ServerAccountId?,
        target: String,
    ): Either<AppError.Source.ConnectionBlocked, Unit> =
        AppError.Source.ConnectionBlocked(
                sourceId = serverId?.value.orEmpty(),
                message =
                    "Plain HTTP is not allowed for this $target. " +
                        "Change it in Settings, Sources, or use https.",
            )
            .left()
}
