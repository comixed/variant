/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

package org.comixedproject.variant.catalog

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.comixedproject.variant.model.catalog.CatalogCredentials

class AndroidCatalogCredentialStore(context: Context, private val keyProvider: () -> SecretKey) :
  CatalogCredentialStore {
  constructor(context: Context) : this(context, ::getOrCreateKey)

  private val credentialDirectory = File(context.noBackupFilesDir, CREDENTIAL_DIRECTORY)

  override fun get(configurationId: String): CatalogCredentials? {
    val file = credentialFile(configurationId)
    if (!file.exists()) return null

    val stored = file.readBytes()
    require(stored.size > IV_LENGTH + GCM_TAG_LENGTH / 8) {
      "Stored catalog credentials are invalid"
    }

    val iv = stored.copyOfRange(0, IV_LENGTH)
    val ciphertext = stored.copyOfRange(IV_LENGTH, stored.size)

    val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, keyProvider(), GCMParameterSpec(GCM_TAG_LENGTH, iv))

    return decodeCredentials(cipher.doFinal(ciphertext))
  }

  override fun save(configurationId: String, credentials: CatalogCredentials) {
    if (!credentialDirectory.exists() && !credentialDirectory.mkdirs()) {
      error("Unable to create catalog credential directory")
    }

    val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, keyProvider())

    val encrypted = cipher.iv + cipher.doFinal(encodeCredentials(credentials))
    credentialFile(configurationId).writeBytes(encrypted)
  }

  override fun remove(configurationId: String) {
    val file = credentialFile(configurationId)
    if (file.exists() && !file.delete()) {
      error("Unable to remove catalog credentials")
    }
  }

  private fun credentialFile(configurationId: String): File {
    val digest =
      MessageDigest.getInstance("SHA-256").digest(configurationId.toByteArray(Charsets.UTF_8))
    val filename = digest.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
    return File(credentialDirectory, filename)
  }

  private fun encodeCredentials(credentials: CatalogCredentials): ByteArray {
    val output = ByteArrayOutputStream()
    DataOutputStream(output).use {
      it.writeUTF(credentials.username)
      it.writeUTF(credentials.password)
    }
    return output.toByteArray()
  }

  private fun decodeCredentials(data: ByteArray): CatalogCredentials {
    DataInputStream(ByteArrayInputStream(data)).use {
      return CatalogCredentials(username = it.readUTF(), password = it.readUTF())
    }
  }

  private companion object {
    const val ANDROID_KEY_STORE = "AndroidKeyStore"
    const val KEY_ALIAS = "variant.catalog.credentials"
    const val CREDENTIAL_DIRECTORY = "catalog-credentials"
    const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
    const val IV_LENGTH = 12
    const val GCM_TAG_LENGTH = 128
    const val KEY_SIZE = 256

    fun getOrCreateKey(): SecretKey {
      val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }

      val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
      if (existingKey != null) return existingKey

      val keyGenerator =
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
      keyGenerator.init(
        KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
          )
          .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
          .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
          .setRandomizedEncryptionRequired(true)
          .setKeySize(KEY_SIZE)
          .build()
      )
      return keyGenerator.generateKey()
    }
  }
}
