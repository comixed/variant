/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2025, The ComiXed Project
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

package org.comixedproject.variant.adaptor

import co.touchlab.stately.collections.ConcurrentMutableMap
import com.oldguy.common.io.File
import com.oldguy.common.io.ZipFile
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.model.library.ComicBookMetadata
import org.comixedproject.variant.model.library.ComicPage
import org.comixedproject.variant.platform.Log

private const val TAG = "ArchiveAPI"

public object ArchiveAPI {
  private val imageCache = ConcurrentMutableMap<String, ByteArray?>()

  /** Invalidates all cached images belonging to the specified comic archive. */
  fun invalidateComic(comicFilename: String) {
    val prefix = cacheKeyPrefix(comicFilename)

    imageCache.block { cache ->
      cache.keys.filter { it.startsWith(prefix) }.forEach { cache.remove(it) }
    }

    Log.debug(TAG, "Invalidated image cache for comic: $comicFilename")
  }

  /**
   * Loads a comic's metadata and image page list from its archive.
   *
   * Image pages are sorted by filename, ignoring case, with a case-sensitive tie-breaker to ensure
   * deterministic ordering across platforms.
   */
  suspend fun loadComicBook(archive: File): ComicBook {
    val pages = mutableListOf<ComicPage>()
    val metadata = ComicBookMetadata()

    Log.debug(TAG, "Loading comic archive entries: ${archive.path}")

    try {
      ZipFile(archive).use { zip ->
        val entries =
          zip.map.entries.sortedWith(
            compareBy<Map.Entry<String, *>> { it.key.lowercase() }.thenBy { it.key }
          )

        entries.forEach { entry ->
          val filename = entry.key

          when {
            filename.endsWith("ComicInfo.xml", ignoreCase = true) -> {
              val content = StringBuilder()
              zip.readTextEntry(filename) { text, last ->
                content.append(text)
                if (last) {
                  MetadataAPI.loadMetadata(metadata, content.toString())
                }
              }
            }

            isImageFile(filename) -> pages.add(ComicPage(filename))
          }
        }
      }
    } catch (error: Exception) {
      Log.error(TAG, "Failed to load comic file entries for ${archive.name}: ${error.message}")
      error.printStackTrace()
    }

    return ComicBook(
      archive.fullPath,
      archive.name,
      archive.size.toLong(),
      archive.lastModifiedEpoch,
      metadata,
      pages,
    )
  }

  /** Loads a comic's cover image, using the shared image cache. */
  suspend fun loadCover(comicFilename: String, pageFilename: String): ByteArray? =
    loadImage(comicFilename, pageFilename)

  /** Loads an individual comic page, using the shared image cache. */
  suspend fun loadPage(comicFilename: String, pageFilename: String): ByteArray? =
    loadImage(comicFilename, pageFilename)

  private suspend fun loadImage(comicFilename: String, pageFilename: String): ByteArray? {
    val key = cacheKey(comicFilename, pageFilename)

    if (imageCache.contains(key)) {
      Log.debug(TAG, "Retrieving cached image: $key")
      return imageCache.get(key)
    }

    val image = loadImageFromArchive(comicFilename, pageFilename)
    imageCache.put(key, image)

    Log.debug(TAG, "Cached image $key (${image?.size ?: 0} bytes)")
    return image
  }

  private suspend fun loadImageFromArchive(
    comicFilename: String,
    pageFilename: String,
  ): ByteArray? {
    Log.debug(TAG, "Loading image from archive: $comicFilename:$pageFilename")

    var result: ByteArray? = null

    try {
      ZipFile(File(comicFilename)).use { zip ->
        val entry = zip.map[pageFilename]
        if (entry != null) {
          val chunks = mutableListOf<ByteArray>()
          var totalSize = 0

          zip.readEntry(entry) { _, content, count, _ ->
            val chunk = content.copyOf(count.toInt())
            chunks.add(chunk)
            totalSize += chunk.size
          }

          result =
            ByteArray(totalSize).also { bytes ->
              var offset = 0
              chunks.forEach { chunk ->
                chunk.copyInto(bytes, destinationOffset = offset)
                offset += chunk.size
              }
            }
        }
      }
    } catch (error: Exception) {
      Log.error(
        TAG,
        "Failed to load archive entry $pageFilename from $comicFilename: ${error.message}",
      )
      error.printStackTrace()
    }

    return result
  }

  private fun isImageFile(filename: String): Boolean {
    val normalized = filename.lowercase()
    return normalized.endsWith(".jpg") ||
      normalized.endsWith(".jpeg") ||
      normalized.endsWith(".gif") ||
      normalized.endsWith(".png")
  }

  private fun cacheKeyPrefix(comicFilename: String): String = "$comicFilename:"

  private fun cacheKey(comicFilename: String, pageFilename: String): String =
    "${cacheKeyPrefix(comicFilename)}$pageFilename"
}
