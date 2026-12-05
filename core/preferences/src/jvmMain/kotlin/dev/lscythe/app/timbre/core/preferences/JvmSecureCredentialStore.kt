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

package dev.lscythe.app.timbre.core.preferences

import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.CredentialId
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class JvmSecureCredentialStore(
    private val storeDir: File,
    private val ioDispatcher: CoroutineDispatcher,
) : SecureCredentialStore {
    private val secureRandom = SecureRandom()

    override suspend fun save(id: CredentialId, secret: String): Either<AppError.Storage, Unit> =
        withContext(ioDispatcher) {
            Either.catch {
                    storeDir.mkdirs()
                    val iv = ByteArray(GCM_IV_BYTES).apply(secureRandom::nextBytes)
                    val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
                    cipher.init(
                        Cipher.ENCRYPT_MODE,
                        getOrCreateSecretKey(),
                        GCMParameterSpec(GCM_TAG_BITS, iv),
                    )
                    val ciphertext = cipher.doFinal(secret.encodeToByteArray())
                    val payload = ByteArray(iv.size + ciphertext.size)
                    iv.copyInto(payload, destinationOffset = 0)
                    ciphertext.copyInto(payload, destinationOffset = iv.size)
                    val target = credentialFile(id)
                    target.writeBytes(payload)
                    restrictOwnerOnly(target)
                }
                .mapLeft { throwable ->
                    AppError.Storage.CredentialStoreFailure(
                        message = "Failed to save credential '${id.value}'",
                        cause = throwable,
                    )
                }
        }

    override suspend fun read(id: CredentialId): Either<AppError.Storage, String?> =
        withContext(ioDispatcher) {
            Either.catch {
                    val file = credentialFile(id)
                    if (!file.exists()) {
                        return@catch null
                    }
                    val payload = file.readBytes()
                    require(payload.size > GCM_IV_BYTES) { "Corrupted credential payload" }
                    val iv = payload.copyOfRange(0, GCM_IV_BYTES)
                    val ciphertext = payload.copyOfRange(GCM_IV_BYTES, payload.size)
                    val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
                    cipher.init(
                        Cipher.DECRYPT_MODE,
                        getOrCreateSecretKey(),
                        GCMParameterSpec(GCM_TAG_BITS, iv),
                    )
                    cipher.doFinal(ciphertext).decodeToString()
                }
                .mapLeft { throwable ->
                    AppError.Storage.CredentialStoreFailure(
                        message = "Failed to read credential '${id.value}'",
                        cause = throwable,
                    )
                }
        }

    override suspend fun delete(id: CredentialId): Either<AppError.Storage, Unit> =
        withContext(ioDispatcher) {
            Either.catch {
                    val file = credentialFile(id)
                    if (file.exists()) {
                        file.delete()
                    }
                }
                .mapLeft { throwable ->
                    AppError.Storage.CredentialStoreFailure(
                        message = "Failed to delete credential '${id.value}'",
                        cause = throwable,
                    )
                }
        }

    private fun credentialFile(id: CredentialId): File {
        val digest = MessageDigest.getInstance(HASH_ALGORITHM).digest(id.value.encodeToByteArray())
        val filename = digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
        return File(storeDir, "$filename.bin")
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyFile = File(storeDir, MASTER_KEY_FILE)
        if (keyFile.exists()) {
            return SecretKeySpec(keyFile.readBytes(), KEY_ALGORITHM)
        }
        val key = KeyGenerator.getInstance(KEY_ALGORITHM).apply { init(AES_KEY_BITS) }.generateKey()
        keyFile.writeBytes(key.encoded)
        restrictOwnerOnly(keyFile)
        return key
    }

    private fun restrictOwnerOnly(file: File) {
        runCatching {
            Files.setPosixFilePermissions(
                file.toPath(),
                setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE),
            )
        }
    }

    private companion object {
        const val KEY_ALGORITHM = "AES"
        const val MASTER_KEY_FILE = ".master.key"
        const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
        const val HASH_ALGORITHM = "SHA-256"
        const val AES_KEY_BITS = 256
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
    }
}
