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

enum class ComicArchiveFormat(
  val extension: String,
  private val mediaTypes: Set<String>,
  private val filenameExtensions: Set<String>,
) {
  CBZ(
    extension = "cbz",
    mediaTypes = setOf("application/vnd.comicbook+zip", "application/zip", "application/x-cbz"),
    filenameExtensions = setOf("cbz", "zip"),
  );

  companion object {
    fun fromAcquisition(mediaType: String?, href: String): ComicArchiveFormat? {
      val normalizedMediaType = mediaType?.substringBefore(';')?.trim()?.lowercase()
      val filename = href.substringBefore('?').substringBefore('#').substringAfterLast('/')
      val urlExtension =
        filename.substringAfterLast('.', "").lowercase().takeIf {
          it.isNotBlank() && filename.contains('.')
        }

      val formatFromMediaType =
        entries.firstOrNull { normalizedMediaType != null && normalizedMediaType in it.mediaTypes }
      val formatFromExtension =
        entries.firstOrNull { urlExtension != null && urlExtension in it.filenameExtensions }

      if (normalizedMediaType != null && formatFromMediaType == null) return null
      if (urlExtension != null && formatFromExtension == null) return null
      if (
        formatFromMediaType != null &&
          formatFromExtension != null &&
          formatFromMediaType != formatFromExtension
      )
        return null

      return formatFromMediaType ?: formatFromExtension
    }
  }
}
