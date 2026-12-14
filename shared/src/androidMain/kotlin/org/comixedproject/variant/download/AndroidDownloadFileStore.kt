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

package org.comixedproject.variant.download

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class AndroidDownloadFileStore(context: Context) : DownloadFileStore {
  private val directory = File(context.filesDir, LIBRARY_DIRECTORY)

  override fun createWriter(downloadId: String): DownloadFileWriter {
    validateDownloadId(downloadId)
    ensureDirectory()

    val temporaryFile = temporaryFile(downloadId)
    if (temporaryFile.exists() && !temporaryFile.delete()) {
      error("Unable to remove an existing temporary download")
    }

    return AndroidDownloadFileWriter(temporaryFile)
  }

  override fun complete(downloadId: String, destinationFilename: String) {
    validateDownloadId(downloadId)
    validateFilename(destinationFilename)
    ensureDirectory()

    val temporaryFile = temporaryFile(downloadId)
    require(temporaryFile.isFile) { "Temporary download does not exist" }

    Files.move(
      temporaryFile.toPath(),
      File(directory, destinationFilename).toPath(),
      StandardCopyOption.ATOMIC_MOVE,
      StandardCopyOption.REPLACE_EXISTING,
    )
  }

  override fun exists(destinationFilename: String): Boolean {
    validateFilename(destinationFilename)
    return File(directory, destinationFilename).isFile
  }

  override fun discard(downloadId: String) {
    validateDownloadId(downloadId)

    val temporaryFile = temporaryFile(downloadId)
    if (temporaryFile.exists() && !temporaryFile.delete()) {
      error("Unable to remove temporary download")
    }
  }

  private fun ensureDirectory() {
    if (!directory.exists() && !directory.mkdirs()) {
      error("Unable to create the library directory")
    }
    require(directory.isDirectory) { "Library path is not a directory" }
  }

  private fun temporaryFile(downloadId: String) = File(directory, "$downloadId.part")

  private fun validateDownloadId(downloadId: String) {
    require(downloadId.matches(Regex("[A-Za-z0-9_-]+"))) { "Invalid download ID" }
  }

  private fun validateFilename(filename: String) {
    require(filename.isNotBlank() && File(filename).name == filename) {
      "Invalid download filename"
    }
  }

  private companion object {
    const val LIBRARY_DIRECTORY = "Variant"
  }
}

private class AndroidDownloadFileWriter(file: File) : DownloadFileWriter {
  private val output = FileOutputStream(file)
  private var closed = false

  override fun write(bytes: ByteArray, offset: Int, length: Int) {
    check(!closed) { "Download writer is closed" }
    require(offset >= 0 && length >= 0 && offset + length <= bytes.size) { "Invalid byte range" }
    output.write(bytes, offset, length)
  }

  override fun close() {
    if (closed) return
    try {
      output.fd.sync()
    } finally {
      output.close()
      closed = true
    }
  }
}
