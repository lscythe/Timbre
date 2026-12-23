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

import androidx.datastore.core.DataStore
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.CredentialId
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.preferences.SecureCredentialStore
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.domain.server.RemoteSyncPreferences
import dev.lscythe.app.timbre.domain.server.RemoteSyncScheduler
import dev.lscythe.app.timbre.extension.api.CatalogMusicSource
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

internal fun TestScope.testDispatchers(): AppDispatchers {
    val dispatcher = StandardTestDispatcher(testScheduler)
    return object : AppDispatchers {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
    }
}

internal class InMemorySettingsDataStore(initial: TimbreSettings = TimbreSettings()) :
    DataStore<TimbreSettings> {
    private val state = MutableStateFlow(initial)
    var isReadFailing: Boolean = false
    var readFailuresLeft: Int = 0

    override val data: Flow<TimbreSettings> = flow {
        if (isReadFailing || readFailuresLeft > 0) {
            readFailuresLeft -= 1
            throw IOException("Simulated settings read error")
        }
        emitAll(state)
    }

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings = transform(state.value).also { state.value = it }
}

internal fun testConnectionPolicy(
    store: InMemorySettingsDataStore = InMemorySettingsDataStore(),
): SettingsServerConnectionPolicy = SettingsServerConnectionPolicy(TimbreSettingsRepository(store))

internal class InMemorySecureCredentialStore : SecureCredentialStore {
    private val secrets = LinkedHashMap<CredentialId, String>()
    var isDeleteFailing: Boolean = false

    override suspend fun save(id: CredentialId, secret: String): Either<AppError.Storage, Unit> {
        secrets[id] = secret
        return Unit.right()
    }

    override suspend fun read(id: CredentialId): Either<AppError.Storage, String?> =
        secrets[id].right()

    override suspend fun delete(id: CredentialId): Either<AppError.Storage, Unit> {
        if (isDeleteFailing) {
            return AppError.Storage.CredentialStoreFailure("Simulated keychain delete error").left()
        }
        secrets.remove(id)
        return Unit.right()
    }

    fun snapshot(): Map<CredentialId, String> = secrets.toMap()
}

internal class RecordingRemoteSyncScheduler : RemoteSyncScheduler {
    val periodicConfigs = mutableListOf<Boolean>()
    val immediateRequests = mutableListOf<ServerAccountId?>()
    var cancelAllCount: Int = 0
        private set

    override fun configurePeriodicSync(isEnabled: Boolean) {
        periodicConfigs += isEnabled
    }

    override fun scheduleImmediateSync(accountId: ServerAccountId?) {
        immediateRequests += accountId
    }

    override fun cancelAll() {
        cancelAllCount += 1
    }
}

internal class MutableRemoteSyncPreferences(var isAutoSyncOn: Boolean = true) :
    RemoteSyncPreferences {
    override suspend fun isAutoSyncEnabled(): Boolean = isAutoSyncOn
}

internal fun fakeLocalCatalogSource(
    tracks: List<SourceTrack>,
    id: String = "builtin.local",
): CatalogMusicSource =
    object : CatalogMusicSource {
        override val manifest =
            ExtensionManifest(
                id = id,
                name = "Local Files",
                version = "1.0.0",
                author = "Timbre",
                capabilities =
                    setOf(ExtensionCapability.BROWSE_LIBRARY, ExtensionCapability.STREAM_AUDIO),
                isBuiltIn = true,
            )

        override suspend fun search(
            query: String,
            limit: Int,
        ): Either<ExtensionError, List<SourceTrack>> = emptyList<SourceTrack>().right()

        override suspend fun resolveStreams(
            providerTrackId: String,
            requestedQuality: SourceAudioQuality,
        ): Either<ExtensionError, List<StreamCandidate>> = emptyList<StreamCandidate>().right()

        override suspend fun scanCatalog(): Either<ExtensionError, CatalogScan> =
            CatalogScan(tracks = tracks).right()
    }

internal fun MockRequestHandleScope.jsonResponse(body: String) =
    respond(
        content = body,
        status = HttpStatusCode.OK,
        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
    )
