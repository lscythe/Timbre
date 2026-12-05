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

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.CredentialId
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class AndroidSecureCredentialStore(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : SecureCredentialStore {
    private val storeDir = File(context.noBackupFilesDir, STORE_DIRECTORY)

    override suspend fun save(id: CredentialId, secret: String): Either<AppError.Storage, Unit> =
        withContext(ioDispatcher) {
            Either.catch {
                    storeDir.mkdirs()
                    val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
                    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
                    val iv = cipher.iv
                    val ciphertext = cipher.doFinal(secret.encodeToByteArray())
                    val payload = ByteArray(iv.size + ciphertext.size)
                    iv.copyInto(payload, destinationOffset = 0)
                    ciphertext.copyInto(payload, destinationOffset = iv.size)
                    credentialFile(id).writeBytes(payload)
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
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) {
            return existing
        }
        val keyGenerator =
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec =
            KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(AES_KEY_BITS)
                .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "timbre_credentials_master_key"
        const val STORE_DIRECTORY = "timbre_credentials"
        const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
        const val HASH_ALGORITHM = "SHA-256"
        const val AES_KEY_BITS = 256
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
    }
}
