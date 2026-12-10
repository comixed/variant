/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License
 * as published by the Free Software Foundation, either version 3 of the License,
 * or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.comixedproject.variant.catalog

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.COpaquePointerVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.set
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.serialization.json.Json
import org.comixedproject.variant.model.catalog.CatalogCredentials
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFDataGetBytePtr
import platform.CoreFoundation.CFDataGetLength
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDictionaryCreate
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringCreateWithCString
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFStringEncodingUTF8
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleWhenUnlockedThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

class IOSCatalogCredentialStore : CatalogCredentialStore {

  override fun get(configurationId: String): CatalogCredentials? {
    val query = createQuery(configurationId, includeReturnData = true)

    return try {
      memScoped {
        val result = alloc<CFTypeRefVar>()
        val status = SecItemCopyMatching(query, result.ptr)

        when (status) {
          errSecItemNotFound -> null

          errSecSuccess -> {
            val data = result.value ?: error("Keychain returned no credential data")

            try {
              val cfData: CFDataRef = data.reinterpret()
              val length = CFDataGetLength(cfData).toInt()
              val bytes =
                CFDataGetBytePtr(cfData)?.reinterpret<ByteVar>()?.readBytes(length)
                  ?: error("Keychain returned invalid credential data")

              Json.decodeFromString<CatalogCredentials>(bytes.decodeToString())
            } finally {
              CFRelease(data)
            }
          }

          else -> error("Unable to retrieve catalog credentials from Keychain: $status")
        }
      }
    } finally {
      CFRelease(query)
    }
  }

  override fun save(configurationId: String, credentials: CatalogCredentials) {
    val bytes = Json.encodeToString(credentials).encodeToByteArray()
    val data = bytes.toCFData()
    val query = createQuery(configurationId)

    val attributes =
      createDictionary(
        listOf(kSecValueData!!.reinterpret<ByteVar>() to data.reinterpret<ByteVar>())
      )

    try {
      val updateStatus = SecItemUpdate(query, attributes)

      if (updateStatus == errSecItemNotFound) {
        val addQuery =
          createQuery(
            configurationId,
            additionalEntries =
              listOf(
                kSecValueData!!.reinterpret<ByteVar>() to data.reinterpret<ByteVar>(),
                kSecAttrAccessible!!.reinterpret<ByteVar>() to
                  kSecAttrAccessibleWhenUnlockedThisDeviceOnly!!.reinterpret<ByteVar>(),
              ),
          )

        try {
          val addStatus = SecItemAdd(addQuery, null)

          check(addStatus == errSecSuccess) {
            "Unable to save catalog credentials to Keychain: $addStatus"
          }
        } finally {
          CFRelease(addQuery)
        }
      } else {
        check(updateStatus == errSecSuccess) {
          "Unable to update catalog credentials in Keychain: $updateStatus"
        }
      }
    } finally {
      CFRelease(attributes)
      CFRelease(query)
      CFRelease(data)
    }
  }

  override fun remove(configurationId: String) {
    val query = createQuery(configurationId)

    try {
      val status = SecItemDelete(query)

      check(status == errSecSuccess || status == errSecItemNotFound) {
        "Unable to remove catalog credentials from Keychain: $status"
      }
    } finally {
      CFRelease(query)
    }
  }

  private fun createQuery(
    configurationId: String,
    includeReturnData: Boolean = false,
    additionalEntries: List<Pair<COpaquePointer, COpaquePointer>> = emptyList(),
  ): CFDictionaryRef = memScoped {
    val service =
      CFStringCreateWithCString(null, SERVICE.cstr.ptr, kCFStringEncodingUTF8)
        ?: error("Unable to create Keychain service name")

    val account =
      CFStringCreateWithCString(null, configurationId.cstr.ptr, kCFStringEncodingUTF8)
        ?: error("Unable to create Keychain account name")

    try {
      val entries =
        mutableListOf<Pair<COpaquePointer, COpaquePointer>>(
          kSecClass!!.reinterpret<ByteVar>() to kSecClassGenericPassword!!.reinterpret<ByteVar>(),
          kSecAttrService!!.reinterpret<ByteVar>() to service.reinterpret<ByteVar>(),
          kSecAttrAccount!!.reinterpret<ByteVar>() to account.reinterpret<ByteVar>(),
        )

      if (includeReturnData) {
        entries.add(
          kSecReturnData!!.reinterpret<ByteVar>() to kCFBooleanTrue!!.reinterpret<ByteVar>()
        )
        entries.add(
          kSecMatchLimit!!.reinterpret<ByteVar>() to kSecMatchLimitOne!!.reinterpret<ByteVar>()
        )
      }

      entries.addAll(additionalEntries)

      createDictionary(entries)
    } finally {
      CFRelease(service)
      CFRelease(account)
    }
  }

  private fun createDictionary(
    entries: List<Pair<COpaquePointer, COpaquePointer>>
  ): CFDictionaryRef = memScoped {
    val keys = allocArray<COpaquePointerVar>(entries.size)
    val values = allocArray<COpaquePointerVar>(entries.size)

    entries.forEachIndexed { index, entry ->
      keys[index] = entry.first
      values[index] = entry.second
    }

    CFDictionaryCreate(
      null,
      keys.reinterpret(),
      values.reinterpret(),
      entries.size.toLong(),
      kCFTypeDictionaryKeyCallBacks.ptr,
      kCFTypeDictionaryValueCallBacks.ptr,
    ) ?: error("Unable to create Keychain query dictionary")
  }

  private fun ByteArray.toCFData() = usePinned { pinned ->
    CFDataCreate(null, pinned.addressOf(0).reinterpret(), size.toLong())
      ?: error("Unable to create Keychain credential data")
  }

  private companion object {
    const val SERVICE = "org.comixedproject.variant.catalog-credentials"
  }
}
