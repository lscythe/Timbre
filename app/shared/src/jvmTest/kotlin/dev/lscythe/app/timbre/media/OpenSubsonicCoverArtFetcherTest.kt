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

package dev.lscythe.app.timbre.media

import arrow.core.Either
import arrow.core.right
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.decode.DataSource
import coil3.disk.DiskCache
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.size.Size
import coil3.toUri
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.CredentialId
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.network.createTimbreHttpClient
import dev.lscythe.app.timbre.data.server.ServerSourceCoordinator
import dev.lscythe.app.timbre.domain.server.ServerAccount
import dev.lscythe.app.timbre.domain.server.ServerAccountDraft
import dev.lscythe.app.timbre.domain.server.ServerAccountRepository
import dev.lscythe.app.timbre.domain.server.ServerConnectionPolicy
import dev.lscythe.app.timbre.domain.server.ServerType
import dev.lscythe.app.timbre.source.opensubsonic.OpenSubsonicEndpoints
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.io.path.createTempDirectory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import okio.FileSystem
import okio.IOException
import okio.Path.Companion.toOkioPath

class OpenSubsonicCoverArtFetcherTest :
    FunSpec({
        test("fetches cover art from signed getCoverArt URL as network SourceFetchResult") {
            val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
            val expectedBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)
            var capturedUrl: String? = null
            val handler: MockRequestHandler = { request ->
                capturedUrl = request.url.toString()
                respond(
                    content = expectedBytes,
                    status = HttpStatusCode.OK,
                    headers =
                        headersOf(
                            HttpHeaders.ContentType,
                            ContentType.Image.PNG.toString(),
                        ),
                )
            }
            withCoverArtClient(handler) { httpClient ->
                val coordinator =
                    ServerSourceCoordinator(
                        serverAccountRepository =
                            FakeServerAccountRepository(
                                accounts =
                                    listOf(testServerAccount(id = "acc-1", isEnabled = true)),
                                passwords = mapOf("cred-1" to "super-secret-password"),
                            ),
                        httpClient = httpClient,
                        scope = scope,
                        connectionPolicy = AllowAllConnectionPolicy,
                        saltGenerator = { "fixedsalt" },
                    )
                val imageLoader =
                    ImageLoader.Builder(PlatformContext.INSTANCE).diskCache(null).build()
                val factory =
                    OpenSubsonicCoverArtFetcher.Factory(
                        httpClient = httpClient,
                        serverSourceCoordinator = coordinator,
                    )
                val options = Options(context = PlatformContext.INSTANCE, size = Size(256, 128))
                val fetcher =
                    factory
                        .create(
                            data = "timbre-subsonic://acc-1/cover/al-42".toUri(),
                            options = options,
                            imageLoader = imageLoader,
                        )
                        .shouldNotBeNull()

                try {
                    val result = fetcher.fetch().shouldBeInstanceOf<SourceFetchResult>()
                    result.dataSource shouldBe DataSource.NETWORK
                    result.mimeType shouldBe "image/png"
                    result.source.source().readByteArray() shouldBe expectedBytes

                    val requestedUrl = capturedUrl.shouldNotBeNull()
                    requestedUrl.contains(OpenSubsonicEndpoints.GET_COVER_ART_PATH) shouldBe true
                    requestedUrl.contains("id=al-42") shouldBe true
                    requestedUrl.contains("size=512") shouldBe true
                    requestedUrl.contains("u=alice") shouldBe true
                    requestedUrl.contains("s=fixedsalt") shouldBe true
                    requestedUrl.contains("t=") shouldBe true
                } finally {
                    imageLoader.shutdown()
                    scope.cancel()
                }
            }
        }

        test("returns null for non-subsonic URIs, malformed URIs, and unknown accounts") {
            val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
            val handler: MockRequestHandler = {
                error("HTTP client should not be called for invalid URI or missing account")
            }
            withCoverArtClient(handler) { httpClient ->
                val coordinator =
                    ServerSourceCoordinator(
                        serverAccountRepository =
                            FakeServerAccountRepository(
                                accounts =
                                    listOf(testServerAccount(id = "acc-1", isEnabled = false)),
                                passwords = mapOf("cred-1" to "super-secret-password"),
                            ),
                        httpClient = httpClient,
                        scope = scope,
                        connectionPolicy = AllowAllConnectionPolicy,
                    )
                val imageLoader =
                    ImageLoader.Builder(PlatformContext.INSTANCE).diskCache(null).build()
                val factory =
                    OpenSubsonicCoverArtFetcher.Factory(
                        httpClient = httpClient,
                        serverSourceCoordinator = coordinator,
                    )
                val options = Options(context = PlatformContext.INSTANCE)

                try {
                    factory
                        .create(
                            data = "https://music.example.com/cover.jpg".toUri(),
                            options = options,
                            imageLoader = imageLoader,
                        )
                        .shouldBeNull()
                    factory
                        .create(
                            data = "timbre-subsonic://acc-1/notcover/al-42".toUri(),
                            options = options,
                            imageLoader = imageLoader,
                        )
                        .shouldBeNull()
                    factory
                        .create(
                            data = "timbre-subsonic://acc-1/cover/".toUri(),
                            options = options,
                            imageLoader = imageLoader,
                        )
                        .shouldBeNull()

                    val disabledAccountFetcher =
                        factory
                            .create(
                                data = "timbre-subsonic://acc-1/cover/al-42".toUri(),
                                options = options,
                                imageLoader = imageLoader,
                            )
                            .shouldNotBeNull()
                    disabledAccountFetcher.fetch().shouldBeNull()

                    val missingAccountFetcher =
                        factory
                            .create(
                                data = "timbre-subsonic://missing/cover/al-42".toUri(),
                                options = options,
                                imageLoader = imageLoader,
                            )
                            .shouldNotBeNull()
                    missingAccountFetcher.fetch().shouldBeNull()
                } finally {
                    imageLoader.shutdown()
                    scope.cancel()
                }
            }
        }

        test("throws IOException on non-2xx HTTP status without leaking signed query parameters") {
            val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
            val handler: MockRequestHandler = {
                respondError(status = HttpStatusCode.NotFound, content = "Not found")
            }
            withCoverArtClient(handler) { httpClient ->
                val coordinator =
                    ServerSourceCoordinator(
                        serverAccountRepository =
                            FakeServerAccountRepository(
                                accounts =
                                    listOf(testServerAccount(id = "acc-1", isEnabled = true)),
                                passwords = mapOf("cred-1" to "super-secret-password"),
                            ),
                        httpClient = httpClient,
                        scope = scope,
                        connectionPolicy = AllowAllConnectionPolicy,
                        saltGenerator = { "fixedsalt" },
                    )
                val imageLoader =
                    ImageLoader.Builder(PlatformContext.INSTANCE).diskCache(null).build()
                val factory =
                    OpenSubsonicCoverArtFetcher.Factory(
                        httpClient = httpClient,
                        serverSourceCoordinator = coordinator,
                    )
                val fetcher =
                    factory
                        .create(
                            data = "timbre-subsonic://acc-1/cover/al-42".toUri(),
                            options = Options(context = PlatformContext.INSTANCE),
                            imageLoader = imageLoader,
                        )
                        .shouldNotBeNull()

                try {
                    val error = shouldThrow<IOException> { fetcher.fetch() }
                    error.message shouldBe "OpenSubsonic cover art request failed with HTTP 404"
                    error.message.orEmpty() shouldNotContain "fixedsalt"
                    error.message.orEmpty() shouldNotContain "super-secret-password"
                    error.message.orEmpty() shouldNotContain "alice"
                    error.message.orEmpty() shouldNotContain "music.example.com"
                } finally {
                    imageLoader.shutdown()
                    scope.cancel()
                }
            }
        }

        test("redacts signed URLs and credentials when HTTP transport throws") {
            val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
            val handler: MockRequestHandler = { request ->
                throw IllegalStateException("Connection failed for ${request.url}")
            }
            withCoverArtClient(handler) { httpClient ->
                val coordinator =
                    ServerSourceCoordinator(
                        serverAccountRepository =
                            FakeServerAccountRepository(
                                accounts =
                                    listOf(testServerAccount(id = "acc-1", isEnabled = true)),
                                passwords = mapOf("cred-1" to "super-secret-password"),
                            ),
                        httpClient = httpClient,
                        scope = scope,
                        connectionPolicy = AllowAllConnectionPolicy,
                        saltGenerator = { "fixedsalt" },
                    )
                val imageLoader =
                    ImageLoader.Builder(PlatformContext.INSTANCE).diskCache(null).build()
                val factory =
                    OpenSubsonicCoverArtFetcher.Factory(
                        httpClient = httpClient,
                        serverSourceCoordinator = coordinator,
                    )
                val fetcher =
                    factory
                        .create(
                            data = "timbre-subsonic://acc-1/cover/al-42".toUri(),
                            options = Options(context = PlatformContext.INSTANCE),
                            imageLoader = imageLoader,
                        )
                        .shouldNotBeNull()

                try {
                    val error = shouldThrow<IOException> { fetcher.fetch() }
                    error.message shouldBe "Failed to fetch OpenSubsonic cover art"
                    error.message.orEmpty() shouldNotContain "fixedsalt"
                    error.message.orEmpty() shouldNotContain "super-secret-password"
                    error.message.orEmpty() shouldNotContain "alice"
                    error.message.orEmpty() shouldNotContain "music.example.com"
                    error.message.orEmpty() shouldNotContain "t="
                } finally {
                    imageLoader.shutdown()
                    scope.cancel()
                }
            }
        }

        test("rejects non-image responses such as OpenSubsonic JSON errors") {
            val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
            val handler: MockRequestHandler = {
                respond(
                    content = """{"subsonic-response":{"status":"failed"}}""",
                    status = HttpStatusCode.OK,
                    headers =
                        headersOf(
                            HttpHeaders.ContentType,
                            ContentType.Application.Json.toString(),
                        ),
                )
            }
            withCoverArtClient(handler) { httpClient ->
                val coordinator =
                    ServerSourceCoordinator(
                        serverAccountRepository =
                            FakeServerAccountRepository(
                                accounts =
                                    listOf(testServerAccount(id = "acc-1", isEnabled = true)),
                                passwords = mapOf("cred-1" to "super-secret-password"),
                            ),
                        httpClient = httpClient,
                        scope = scope,
                        connectionPolicy = AllowAllConnectionPolicy,
                    )
                val imageLoader =
                    ImageLoader.Builder(PlatformContext.INSTANCE).diskCache(null).build()
                val factory =
                    OpenSubsonicCoverArtFetcher.Factory(
                        httpClient = httpClient,
                        serverSourceCoordinator = coordinator,
                    )
                val fetcher =
                    factory
                        .create(
                            data = "timbre-subsonic://acc-1/cover/al-42".toUri(),
                            options = Options(context = PlatformContext.INSTANCE),
                            imageLoader = imageLoader,
                        )
                        .shouldNotBeNull()

                try {
                    val error = shouldThrow<IOException> { fetcher.fetch() }
                    error.message shouldBe
                        "OpenSubsonic cover art request returned non-image response"
                } finally {
                    imageLoader.shutdown()
                    scope.cancel()
                }
            }
        }

        test("caches cover art in Coil DiskCache under credential-free key") {
            val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
            val expectedBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A)
            var requestCount = 0
            val handler: MockRequestHandler = {
                requestCount += 1
                respond(
                    content = expectedBytes,
                    status = HttpStatusCode.OK,
                    headers =
                        headersOf(
                            HttpHeaders.ContentType,
                            ContentType.Image.PNG.toString(),
                        ),
                )
            }
            withCoverArtClient(handler) { httpClient ->
                val coordinator =
                    ServerSourceCoordinator(
                        serverAccountRepository =
                            FakeServerAccountRepository(
                                accounts =
                                    listOf(testServerAccount(id = "acc-1", isEnabled = true)),
                                passwords = mapOf("cred-1" to "super-secret-password"),
                            ),
                        httpClient = httpClient,
                        scope = scope,
                        connectionPolicy = AllowAllConnectionPolicy,
                        saltGenerator = { "fixedsalt" },
                    )
                val tempDir = createTempDirectory("timbre-cover-disk-cache")
                val diskCache =
                    DiskCache.Builder()
                        .directory(tempDir.toFile().toOkioPath())
                        .fileSystem(FileSystem.SYSTEM)
                        .maxSizeBytes(1024L * 1024L)
                        .build()
                val imageLoader =
                    ImageLoader.Builder(PlatformContext.INSTANCE).diskCache { diskCache }.build()
                val factory =
                    OpenSubsonicCoverArtFetcher.Factory(
                        httpClient = httpClient,
                        serverSourceCoordinator = coordinator,
                    )
                val uri = "timbre-subsonic://acc-1/cover/al-99".toUri()
                val sizes = listOf(Size(128, 128), Size(256, 256), Size(512, 512), Size(160, 160))

                try {
                    sizes.forEachIndexed { index, size ->
                        val options = Options(context = PlatformContext.INSTANCE, size = size)
                        val fetcher = factory.create(uri, options, imageLoader).shouldNotBeNull()
                        val result = fetcher.fetch().shouldBeInstanceOf<SourceFetchResult>()
                        result.dataSource shouldBe
                            if (index == 0) DataSource.NETWORK else DataSource.DISK
                        result.source.use { source ->
                            source.source().readByteArray() shouldBe expectedBytes
                        }
                    }
                    requestCount shouldBe 1
                } finally {
                    imageLoader.shutdown()
                    diskCache.shutdown()
                    scope.cancel()
                    tempDir.toFile().deleteRecursively()
                }
            }
        }

        test("resolves playback artwork to a signed URL and ignores other schemes") {
            val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
            val handler: MockRequestHandler = { respondError(HttpStatusCode.NotFound) }
            withCoverArtClient(handler) { httpClient ->
                val coordinator =
                    ServerSourceCoordinator(
                        serverAccountRepository =
                            FakeServerAccountRepository(
                                accounts =
                                    listOf(testServerAccount(id = "acc-1", isEnabled = true)),
                                passwords = mapOf("cred-1" to "super-secret-password"),
                            ),
                        httpClient = httpClient,
                        scope = scope,
                        connectionPolicy = AllowAllConnectionPolicy,
                        saltGenerator = { "fixedsalt" },
                    )

                try {
                    val signedUrl =
                        coordinator
                            .resolvePlaybackArtworkUrl("timbre-subsonic://acc-1/cover/al-42")
                            .shouldNotBeNull()
                    signedUrl.contains(OpenSubsonicEndpoints.GET_COVER_ART_PATH) shouldBe true
                    signedUrl.contains("id=al-42") shouldBe true
                    signedUrl.contains("size=$PLAYBACK_ARTWORK_SIZE_PX") shouldBe true
                    signedUrl shouldNotContain "super-secret-password"

                    coordinator
                        .resolvePlaybackArtworkUrl("https://example.com/a.jpg")
                        .shouldBeNull()
                    coordinator
                        .resolvePlaybackArtworkUrl("timbre-subsonic://gone/cover/al-1")
                        .shouldBeNull()
                } finally {
                    scope.cancel()
                }
            }
        }
    })

private suspend fun <T> withCoverArtClient(
    handler: MockRequestHandler,
    block: suspend (HttpClient) -> T,
): T = createTimbreHttpClient(MockEngine) { addHandler(handler) }.use { block(it) }

private fun testServerAccount(id: String, isEnabled: Boolean): ServerAccount =
    ServerAccount(
        id = ServerAccountId(id),
        sourceId = SourceId("builtin.opensubsonic.$id"),
        serverType = ServerType.OPENSUBSONIC,
        displayName = "Test Server",
        baseUrl = "https://music.example.com",
        username = "alice",
        credentialId = CredentialId("cred-1"),
        isEnabled = isEnabled,
        isLegacyAuthEnabled = false,
        createdAtEpochMs = 1_000L,
        lastSyncedAtEpochMs = null,
        lastSyncError = null,
        trackCount = 0,
    )

private object AllowAllConnectionPolicy : ServerConnectionPolicy {
    override val changes: Flow<Unit> = emptyFlow()

    override suspend fun check(
        serverId: ServerAccountId?,
        baseUrl: String,
        isPlainHttpConfirmed: Boolean,
    ): Either<AppError.Source.ConnectionBlocked, Unit> = Unit.right()
}

private class FakeServerAccountRepository(
    accounts: List<ServerAccount>,
    private val passwords: Map<String, String>,
) : ServerAccountRepository {
    private val accountsFlow = MutableStateFlow(accounts)

    override fun observeAccounts(): Flow<List<ServerAccount>> = accountsFlow

    override suspend fun listAccounts(): Either<AppError.Storage, List<ServerAccount>> =
        accountsFlow.value.right()

    override suspend fun getAccount(id: ServerAccountId): Either<AppError.Storage, ServerAccount?> =
        accountsFlow.value.firstOrNull { it.id == id }.right()

    override suspend fun saveAccount(draft: ServerAccountDraft): Either<AppError, ServerAccount> =
        error("Unused in OpenSubsonicCoverArtFetcherTest")

    override suspend fun setEnabled(
        id: ServerAccountId,
        isEnabled: Boolean,
    ): Either<AppError.Storage, Unit> = Unit.right()

    override suspend fun recordSyncSuccess(
        id: ServerAccountId,
        trackCount: Int,
        syncedAtEpochMs: Long,
    ): Either<AppError.Storage, Unit> = Unit.right()

    override suspend fun recordSyncFailure(
        id: ServerAccountId,
        errorMessage: String,
    ): Either<AppError.Storage, Unit> = Unit.right()

    override suspend fun deleteAccount(id: ServerAccountId): Either<AppError.Storage, Unit> =
        Unit.right()

    override suspend fun readPassword(
        credentialId: CredentialId,
    ): Either<AppError.Storage, String?> = passwords[credentialId.value].right()
}
