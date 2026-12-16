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

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.comixedproject.variant.download

import kotlinx.cinterop.CPointer
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.posix.FILE
import platform.posix.errno
import platform.posix.fclose
import platform.posix.fflush
import platform.posix.fileno
import platform.posix.fopen
import platform.posix.fsync
import platform.posix.fwrite
import platform.posix.rename
import platform.posix.strerror

class IOSDownloadFileStore : DownloadFileStore {
  private val fileManager = NSFileManager.defaultManager

  private val directory: String
    get() {
      val iCloudDirectory =
        fileManager
          .URLForUbiquityContainerIdentifier(ICLOUD_CONTAINER_ID)
          ?.URLByAppendingPathComponent("Documents")
          ?.URLByAppendingPathComponent(LIBRARY_DIRECTORY)

      val documentsURL =
        fileManager.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask).firstOrNull() as? NSURL

      val localDirectory = documentsURL?.URLByAppendingPathComponent(LIBRARY_DIRECTORY)

      return (iCloudDirectory ?: localDirectory)?.path
        ?: error("Unable to locate the library directory")
    }

  override fun createWriter(downloadId: String): DownloadFileWriter {
    validateDownloadId(downloadId)
    ensureDirectory()

    val path = temporaryPath(downloadId)
    if (fileManager.fileExistsAtPath(path)) {
      check(fileManager.removeItemAtPath(path, null)) {
        "Unable to remove an existing temporary download"
      }
    }

    val file = fopen(path, "wb") ?: error("Unable to create temporary download: ${posixError()}")

    return IOSDownloadFileWriter(file)
  }

  override fun complete(downloadId: String, destinationFilename: String) {
    validateDownloadId(downloadId)
    validateFilename(destinationFilename)
    ensureDirectory()

    val source = temporaryPath(downloadId)
    require(fileManager.fileExistsAtPath(source)) { "Temporary download does not exist" }

    val destination = "$directory/$destinationFilename"
    check(rename(source, destination) == 0) {
      "Unable to move completed download into the library: ${posixError()}"
    }
  }

  override fun exists(destinationFilename: String): Boolean {
    validateFilename(destinationFilename)
    return fileManager.fileExistsAtPath("$directory/$destinationFilename")
  }

  override fun discard(downloadId: String) {
    validateDownloadId(downloadId)

    val path = temporaryPath(downloadId)
    if (fileManager.fileExistsAtPath(path)) {
      check(fileManager.removeItemAtPath(path, null)) { "Unable to remove temporary download" }
    }
  }

  private fun ensureDirectory() {
    if (!fileManager.fileExistsAtPath(directory)) {
      check(fileManager.createDirectoryAtPath(directory, true, null, null)) {
        "Unable to create the library directory"
      }
    }
  }

  private fun temporaryPath(downloadId: String) = "$directory/$downloadId.part"

  private fun validateDownloadId(downloadId: String) {
    require(downloadId.matches(Regex("[A-Za-z0-9_-]+"))) { "Invalid download ID" }
  }

  private fun validateFilename(filename: String) {
    require(filename.isNotBlank() && !filename.contains('/') && !filename.contains('\\')) {
      "Invalid download filename"
    }
  }

  private companion object {
    const val ICLOUD_CONTAINER_ID = "iCloud.org.comixedproject.variant"
    const val LIBRARY_DIRECTORY = "Variant"
  }
}

private class IOSDownloadFileWriter(private val file: CPointer<FILE>) : DownloadFileWriter {
  private var closed = false

  override fun write(bytes: ByteArray, offset: Int, length: Int) {
    check(!closed) { "Download writer is closed" }
    require(offset >= 0 && length >= 0 && offset + length <= bytes.size) { "Invalid byte range" }
    if (length == 0) return

    bytes.usePinned { pinned ->
      var written = 0
      while (written < length) {
        val count =
          fwrite(
            pinned.addressOf(offset + written),
            1.convert(),
            (length - written).convert(),
            file,
          )
        check(count > 0uL) { "Unable to write download data: ${posixError()}" }
        written += count.toInt()
      }
    }
  }

  override fun close() {
    if (closed) return

    var failure: String? = null
    if (fflush(file) != 0) {
      failure = "Unable to flush download data: ${posixError()}"
    } else if (fsync(fileno(file)) != 0) {
      failure = "Unable to sync download data: ${posixError()}"
    }

    if (fclose(file) != 0 && failure == null) {
      failure = "Unable to close download file: ${posixError()}"
    }
    closed = true

    check(failure == null) { failure ?: "Unable to close download file" }
  }
}

private fun posixError(): String = strerror(errno)?.toKString() ?: "Unknown POSIX error"
