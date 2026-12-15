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

package dev.lscythe.app.timbre.di

import dev.lscythe.app.timbre.domain.server.ServerAccount
import kotlinx.coroutines.flow.first

suspend fun configureStartupRemoteSync(appGraph: TimbreAppGraph) {
    val settings = appGraph.settingsRepository.settings.first()
    val hasEnabledAccounts =
        appGraph.serverAccountRepository
            .listAccounts()
            .getOrNull()
            ?.any(ServerAccount::isEnabled) == true
    appGraph.remoteSyncScheduler.configurePeriodicSync(
        isEnabled = settings.isRemoteAutoSyncEnabled && hasEnabledAccounts,
    )
}
