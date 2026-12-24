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

package dev.lscythe.app.timbre.core.network

import dev.lscythe.app.timbre.core.model.PlainHttpAvailability
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.plainHttpAvailability
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.SendingRequest
import io.ktor.client.plugins.api.createClientPlugin

internal fun plainHttpGuard(policy: suspend () -> PlainHttpPolicy): ClientPlugin<Unit> =
    createClientPlugin("PlainHttpGuard") {
        on(SendingRequest) { request, _ ->
            val availability = plainHttpAvailability(request.url.buildString(), policy())
            if (availability == PlainHttpAvailability.BLOCKED_BY_POLICY) {
                throw PlainHttpBlockedException(request.url.host)
            }
        }
    }
