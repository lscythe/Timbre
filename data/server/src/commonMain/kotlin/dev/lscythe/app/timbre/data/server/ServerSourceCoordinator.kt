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

import dev.lscythe.app.timbre.core.model.CredentialId
import dev.lscythe.app.timbre.core.network.TimbreNetworkJson
import dev.lscythe.app.timbre.domain.server.ServerAccount
import dev.lscythe.app.timbre.domain.server.ServerAccountRepository
import dev.lscythe.app.timbre.domain.server.ServerConnectionPolicy
import dev.lscythe.app.timbre.domain.server.ServerSourceSynchronizer
import dev.lscythe.app.timbre.domain.server.ServerType
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.lscythe.app.timbre.source.jellyfin.JellyfinApiClient
import dev.lscythe.app.timbre.source.jellyfin.JellyfinMusicSource
import dev.lscythe.app.timbre.source.jellyfin.JellyfinServerConfig
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicApiClient
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicAuthSigner
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicMusicSource
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicServerConfig
import dev.lscythe.app.timbre.source.plex.PlexApiClient
import dev.lscythe.app.timbre.source.plex.PlexMusicSource
import dev.lscythe.app.timbre.source.plex.PlexServerConfig
import io.ktor.client.HttpClient
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

private val ACCOUNT_STREAM_RETRY_DELAY = 1.seconds
private const val MAX_RETRY_STEPS = 30L

class ServerSourceCoordinator(
    private val serverAccountRepository: ServerAccountRepository,
    private val httpClient: HttpClient,
    scope: CoroutineScope,
    private val connectionPolicy: ServerConnectionPolicy,
    private val json: Json = TimbreNetworkJson,
    private val saltGenerator: () -> String = OpenSubsonicAuthSigner::generateSalt,
) : ServerSourceSynchronizer {
    private val mutex = Mutex()
    private val entriesByAccountId = LinkedHashMap<String, ManagedServerSource>()
    private var hasInitialized = false

    val sources: StateFlow<List<MusicSource>>
        field = MutableStateFlow<List<MusicSource>>(emptyList())

    init {
        scope.launch {
            merge(serverAccountRepository.observeAccounts().map {}, connectionPolicy.changes)
                .conflate()
                .retryWhen { _, attempt ->
                    val step = (attempt + 1).coerceAtMost(MAX_RETRY_STEPS).toInt()
                    delay(ACCOUNT_STREAM_RETRY_DELAY * step)
                    true
                }
                .collect { syncNow() }
        }
    }

    override suspend fun refreshSources() {
        syncNow()
    }

    suspend fun syncNow() {
        mutex.withLock {
            val accounts = serverAccountRepository.listAccounts().getOrNull() ?: return
            applyAccountsLocked(accounts)
        }
    }

    suspend fun resolveCoverArtUrl(
        accountId: String,
        coverArtId: String,
        sizePx: Int,
    ): String? {
        if (accountId.isBlank() || coverArtId.isBlank()) {
            return null
        }
        val resolver =
            mutex.withLock {
                if (!hasInitialized) {
                    serverAccountRepository.listAccounts().getOrNull()?.let {
                        applyAccountsLocked(it)
                    }
                }
                entriesByAccountId[accountId]?.resolveCoverArt
            } ?: return null
        val requestedSize = sizePx.takeIf { size -> size > 0 }
        return resolver(coverArtId, requestedSize)
    }

    private suspend fun applyAccountsLocked(accounts: List<ServerAccount>) {
        val nextEntries = LinkedHashMap<String, ManagedServerSource>()
        for (account in accounts) {
            if (
                !account.isEnabled || connectionPolicy.check(account.id, account.baseUrl).isLeft()
            ) {
                continue
            }
            val fingerprint = account.toFingerprint()
            val existing = entriesByAccountId[account.id.value]
            val entry =
                if (existing != null && existing.fingerprint == fingerprint) {
                    existing
                } else {
                    createEntry(account, fingerprint)
                }
            nextEntries[account.id.value] = entry
        }
        entriesByAccountId.clear()
        entriesByAccountId.putAll(nextEntries)
        hasInitialized = true
        sources.value = nextEntries.values.map(ManagedServerSource::musicSource)
    }

    private fun createEntry(
        account: ServerAccount,
        fingerprint: ConnectionFingerprint,
    ): ManagedServerSource =
        when (account.serverType) {
            ServerType.OPENSUBSONIC -> createOpenSubsonicEntry(account, fingerprint)
            ServerType.JELLYFIN -> createJellyfinEntry(account, fingerprint)
            ServerType.PLEX -> createPlexEntry(account, fingerprint)
        }

    private fun createOpenSubsonicEntry(
        account: ServerAccount,
        fingerprint: ConnectionFingerprint,
    ): ManagedServerSource {
        val config =
            OpenSubsonicServerConfig(
                accountId = account.id.value,
                displayName = account.displayName,
                baseUrl = account.baseUrl,
                username = account.username,
                isLegacyAuthEnabled = account.isLegacyAuthEnabled,
                passwordProvider = {
                    serverAccountRepository.readPassword(account.credentialId).getOrNull()
                },
            )
        val apiClient =
            OpenSubsonicApiClient(
                httpClient = httpClient,
                config = config,
                saltGenerator = saltGenerator,
                json = json,
            )
        return ManagedServerSource(
            fingerprint = fingerprint,
            resolveCoverArt = { coverArtId, sizePx ->
                apiClient.buildCoverArtUrl(coverArtId = coverArtId, sizePx = sizePx).getOrNull()
            },
            musicSource = OpenSubsonicMusicSource(config = config, apiClient = apiClient),
        )
    }

    private fun createJellyfinEntry(
        account: ServerAccount,
        fingerprint: ConnectionFingerprint,
    ): ManagedServerSource {
        val config =
            JellyfinServerConfig(
                accountId = account.id.value,
                displayName = account.displayName,
                baseUrl = account.baseUrl,
                username = account.username,
                passwordProvider = {
                    serverAccountRepository.readPassword(account.credentialId).getOrNull()
                },
            )
        val apiClient = JellyfinApiClient(httpClient = httpClient, config = config, json = json)
        return ManagedServerSource(
            fingerprint = fingerprint,
            resolveCoverArt = { coverArtId, sizePx ->
                val itemId = coverArtId.substringBefore('|')
                val tag =
                    coverArtId
                        .substringAfter('|', missingDelimiterValue = "")
                        .takeIf(String::isNotBlank)
                apiClient.buildCoverArtUrl(itemId = itemId, sizePx = sizePx, tag = tag).getOrNull()
            },
            musicSource = JellyfinMusicSource(config = config, apiClient = apiClient),
        )
    }

    private fun createPlexEntry(
        account: ServerAccount,
        fingerprint: ConnectionFingerprint,
    ): ManagedServerSource {
        val config =
            PlexServerConfig(
                accountId = account.id.value,
                displayName = account.displayName,
                baseUrl = account.baseUrl,
                username = account.username,
                passwordProvider = {
                    serverAccountRepository.readPassword(account.credentialId).getOrNull()
                },
            )
        val apiClient = PlexApiClient(httpClient = httpClient, config = config, json = json)
        return ManagedServerSource(
            fingerprint = fingerprint,
            resolveCoverArt = { coverArtId, sizePx ->
                apiClient.buildCoverArtUrl(thumbPath = coverArtId, sizePx = sizePx).getOrNull()
            },
            musicSource = PlexMusicSource(config = config, apiClient = apiClient),
        )
    }

    private fun ServerAccount.toFingerprint(): ConnectionFingerprint =
        ConnectionFingerprint(
            serverType = serverType,
            displayName = displayName,
            baseUrl = baseUrl,
            username = username,
            credentialId = credentialId,
            isLegacyAuthEnabled = isLegacyAuthEnabled,
        )

    private data class ConnectionFingerprint(
        val serverType: ServerType,
        val displayName: String,
        val baseUrl: String,
        val username: String,
        val credentialId: CredentialId,
        val isLegacyAuthEnabled: Boolean,
    )

    private data class ManagedServerSource(
        val fingerprint: ConnectionFingerprint,
        val resolveCoverArt: suspend (coverArtId: String, sizePx: Int?) -> String?,
        val musicSource: MusicSource,
    )
}
