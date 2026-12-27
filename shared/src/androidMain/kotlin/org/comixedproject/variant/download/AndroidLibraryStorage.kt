/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published
 * by the Free Software Foundation, either version 3 of the License,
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

package org.comixedproject.variant.download

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.oldguy.common.io.File as ArchiveFile
import com.russhwolf.settings.Settings
import java.io.File
import java.io.OutputStream
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.comixedproject.variant.storage.LibraryStorage

class AndroidLibraryStorage(private val context: Context, private val settings: Settings) :
  LibraryStorage, DownloadFileStore {

  fun setLocation(uri: Uri) {
    settings.putString(STORAGE_URI_KEY, uri.toString())
  }

  fun clearLocation() {
    settings.remove(STORAGE_URI_KEY)
  }

  override fun locationDescription(): String? = selectedTree()?.name

  override suspend fun listComicArchives(): List<ArchiveFile> =
    withContext(Dispatchers.IO) {
      val tree = requireSelectedTree()
      tree
        .listFiles()
        .filter { it.isFile && it.name?.substringAfterLast('.', "")?.equals("cbz", true) == true }
        .mapNotNull(::materialize)
        .map { ArchiveFile(it.absolutePath) }
    }

  override suspend fun deleteComicArchives(archivePaths: List<String>) =
    withContext(Dispatchers.IO) {
      val cacheDirectory = File(context.cacheDir, CACHE_DIRECTORY).canonicalFile
      val tree = requireSelectedTree()

      val hashes =
        archivePaths
          .map { archivePath ->
            val cachedFile = File(archivePath).canonicalFile
            require(cachedFile.parentFile == cacheDirectory) {
              "The selected comic does not belong to the library cache."
            }

            val hash = cachedFile.name.removeSuffix(".cbz")
            require(hash.matches(Regex("[0-9a-f]{64}"))) {
              "The selected comic has an invalid cache identifier."
            }

            hash
          }
          .distinct()

      // Resolve every source document before deleting anything.
      val documents =
        hashes.map { hash ->
          val document =
            tree.listFiles().firstOrNull { candidate ->
              candidate.isFile && sha256(candidate.uri.toString()) == hash
            } ?: error("Unable to find the original comic archive for $hash.")

          hash to document
        }

      documents.forEach { (hash, document) ->
        check(document.delete()) {
          "Unable to delete the original comic archive: ${document.name ?: hash}"
        }

        // Remove the materialized copy only after the original has been deleted.
        File(cacheDirectory, "$hash.cbz").delete()
        File(cacheDirectory, "$hash.meta").delete()
      }
    }

  override fun createWriter(downloadId: String): DownloadFileWriter {
    validateDownloadId(downloadId)

    val treeUri = selectedTreeUri()
    val tree = requireTree(treeUri)
    settings.putString(activeDownloadKey(downloadId), treeUri.toString())

    try {
      tree.findFile("$downloadId.part")?.let {
        check(it.delete()) { "Unable to remove an existing temporary download" }
      }

      val document =
        tree.createFile("application/octet-stream", "$downloadId.part")
          ?: error("Unable to create a temporary download in the selected storage location")
      val output =
        context.contentResolver.openOutputStream(document.uri, "wt")
          ?: error("Unable to open the temporary download for writing")
      return AndroidDocumentDownloadWriter(output)
    } catch (exception: Exception) {
      settings.remove(activeDownloadKey(downloadId))
      throw exception
    }
  }

  override fun complete(downloadId: String, destinationFilename: String) {
    validateDownloadId(downloadId)
    validateFilename(destinationFilename)

    val treeUri = activeDownloadUri(downloadId) ?: selectedTreeUri()
    val tree = requireTree(treeUri)
    val temporary = tree.findFile("$downloadId.part") ?: error("Temporary download does not exist")

    tree.findFile(destinationFilename)?.let {
      check(it.delete()) { "Unable to replace the existing download" }
    }

    if (!temporary.renameTo(destinationFilename)) {
      val destination =
        tree.createFile("application/octet-stream", destinationFilename)
          ?: error("Unable to create the completed download")
      try {
        val input =
          context.contentResolver.openInputStream(temporary.uri)
            ?: error("Unable to read the temporary download")
        val output =
          context.contentResolver.openOutputStream(destination.uri, "wt")
            ?: error("Unable to write the completed download")
        input.use { source -> output.use { target -> source.copyTo(target) } }
        check(temporary.delete()) { "Unable to remove the temporary download" }
      } catch (exception: Exception) {
        destination.delete()
        throw exception
      }
    }

    settings.putString(completedFileKey(destinationFilename), treeUri.toString())
    settings.remove(activeDownloadKey(downloadId))
  }

  override fun exists(destinationFilename: String): Boolean {
    validateFilename(destinationFilename)
    val treeUri =
      settings.getStringOrNull(completedFileKey(destinationFilename))
        ?: selectedTreeUriOrNull()?.toString()
        ?: return false
    return runCatching {
        requireTree(Uri.parse(treeUri)).findFile(destinationFilename)?.isFile == true
      }
      .getOrDefault(false)
  }

  override fun discard(downloadId: String) {
    validateDownloadId(downloadId)

    val treeUri = activeDownloadUri(downloadId) ?: selectedTreeUriOrNull()
    if (treeUri != null) {
      requireTree(treeUri).findFile("$downloadId.part")?.let {
        check(it.delete()) { "Unable to remove the temporary download" }
      }
    }
    settings.remove(activeDownloadKey(downloadId))
  }

  private fun selectedTreeUri(): Uri =
    selectedTreeUriOrNull()
      ?: error(
        "Choose a storage folder in Settings before using the library or downloading comics."
      )

  private fun selectedTreeUriOrNull(): Uri? =
    settings.getStringOrNull(STORAGE_URI_KEY)?.let(Uri::parse)

  private fun activeDownloadUri(downloadId: String): Uri? =
    settings.getStringOrNull(activeDownloadKey(downloadId))?.let(Uri::parse)

  private fun requireTree(uri: Uri): DocumentFile =
    DocumentFile.fromTreeUri(context, uri)?.takeIf { it.isDirectory }
      ?: error("The selected storage folder is no longer available.")

  private fun selectedTree(): DocumentFile? =
    selectedTreeUriOrNull()?.let { runCatching { requireTree(it) }.getOrNull() }

  private fun requireSelectedTree(): DocumentFile = requireTree(selectedTreeUri())

  private fun materialize(document: DocumentFile): File? {
    val uri = document.uri.toString()
    val cacheDirectory = File(context.cacheDir, CACHE_DIRECTORY)
    if (!cacheDirectory.exists() && !cacheDirectory.mkdirs()) {
      error("Unable to create the comic archive cache")
    }

    val key = sha256(uri)
    val cached = File(cacheDirectory, "$key.cbz")
    val metadata = File(cacheDirectory, "$key.meta")
    val sourceMetadata = "${document.length()}:${document.lastModified()}"

    if (cached.isFile && metadata.isFile && metadata.readText() == sourceMetadata) {
      return cached
    }

    val temporary = File(cacheDirectory, "$key.tmp")
    context.contentResolver.openInputStream(document.uri)?.use { input ->
      temporary.outputStream().use { output -> input.copyTo(output) }
    } ?: return null

    if (!temporary.renameTo(cached)) {
      temporary.copyTo(cached, overwrite = true)
      temporary.delete()
    }
    metadata.writeText(sourceMetadata)
    return cached
  }

  private fun sha256(value: String): String =
    MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") {
      "%02x".format(it)
    }

  private fun activeDownloadKey(downloadId: String) = "$ACTIVE_DOWNLOAD_PREFIX$downloadId"

  private fun completedFileKey(filename: String) = "$COMPLETED_FILE_PREFIX$filename"

  private fun validateDownloadId(downloadId: String) {
    require(downloadId.matches(Regex("[A-Za-z0-9_-]+"))) { "Invalid download ID" }
  }

  private fun validateFilename(filename: String) {
    require(filename.isNotBlank() && File(filename).name == filename) {
      "Invalid download filename"
    }
  }

  private companion object {
    const val STORAGE_URI_KEY = "library.storage.tree_uri"
    const val ACTIVE_DOWNLOAD_PREFIX = "library.storage.active."
    const val COMPLETED_FILE_PREFIX = "library.storage.completed."
    const val CACHE_DIRECTORY = "Variant"
  }
}

private class AndroidDocumentDownloadWriter(private val output: OutputStream) : DownloadFileWriter {
  private var closed = false

  override fun write(bytes: ByteArray, offset: Int, length: Int) {
    check(!closed) { "Download writer is closed" }
    require(offset >= 0 && length >= 0 && offset + length <= bytes.size) { "Invalid byte range" }
    output.write(bytes, offset, length)
  }

  override fun close() {
    if (closed) return
    output.flush()
    output.close()
    closed = true
  }
}
