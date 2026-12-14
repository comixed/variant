/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License
 * as published by the Free Software Foundation, either version 3 of the License,
 * or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

package org.comixedproject.variant.catalog

import java.io.File
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.ConscryptMode

@ConscryptMode(ConscryptMode.Mode.OFF)
@RunWith(RobolectricTestRunner::class)
class AndroidCatalogCredentialStoreTest {
  private fun createStore(): AndroidCatalogCredentialStore {
    val context = RuntimeEnvironment.getApplication()
    val testKey = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
    return AndroidCatalogCredentialStore(context) { testKey }
  }

  @Test
  fun `save and get returns stored credentials`() {
    val store = createStore()
    val credentials = CatalogCredentials("reader", "secret")

    store.save("catalog-1", credentials)

    assertEquals(credentials, store.get("catalog-1"))
  }

  @Test
  fun `save replaces existing credentials`() {
    val store = createStore()
    store.save("catalog-1", CatalogCredentials("reader", "old-secret"))

    val updated = CatalogCredentials("reader", "new-secret")
    store.save("catalog-1", updated)

    assertEquals(updated, store.get("catalog-1"))
  }

  @Test
  fun `remove deletes only the requested credentials`() {
    val store = createStore()
    val first = CatalogCredentials("reader1", "secret1")
    val second = CatalogCredentials("reader2", "secret2")
    store.save("catalog-1", first)
    store.save("catalog-2", second)

    store.remove("catalog-1")

    assertNull(store.get("catalog-1"))
    assertEquals(second, store.get("catalog-2"))
  }

  @Test
  fun `stored credentials are encrypted`() {
    val store = createStore()
    val username = "private-reader"
    val password = "private-password"

    store.save("catalog-1", CatalogCredentials(username, password))

    val directory =
      File(RuntimeEnvironment.getApplication().noBackupFilesDir, "catalog-credentials")
    val storedFile = directory.listFiles()?.single() ?: error("Expected one stored credential file")
    val storedBytes = storedFile.readBytes()

    assertFalse(storedBytes.containsSequence(username.toByteArray()))
    assertFalse(storedBytes.containsSequence(password.toByteArray()))
  }

  private fun ByteArray.containsSequence(sequence: ByteArray): Boolean =
    asList().windowed(sequence.size).any { window ->
      window.map { it.toByte() } == sequence.toList()
    }
}
