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

import nl.adaptivity.xmlutil.ExperimentalXmlUtilApi
import nl.adaptivity.xmlutil.XmlDeclMode
import nl.adaptivity.xmlutil.core.XmlVersion
import nl.adaptivity.xmlutil.serialization.XML
import nl.adaptivity.xmlutil.serialization.XmlConfig
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.model.library.ComicBookCredits
import org.comixedproject.variant.model.library.ComicBookMetadata
import org.comixedproject.variant.model.library.ComicInfo
import org.comixedproject.variant.platform.Log

private const val TAG = "MetadataAPI"

public object MetadataAPI {
  @OptIn(ExperimentalXmlUtilApi::class)
  fun loadMetadata(metadata: ComicBookMetadata, content: String) {
    Log.debug(TAG, "Processing metadata content: $content")

    val xml = XML {
      xmlVersion = XmlVersion.XML10
      xmlDeclMode = XmlDeclMode.Auto
      defaultPolicy { unknownChildHandler = XmlConfig.IGNORING_UNKNOWN_CHILD_HANDLER }
    }

    try {
      val decoded = xml.decodeFromString(ComicInfo.serializer(), content)

      Log.debug(TAG, "Copying metadata data")

      metadata.publisher = decoded.publisher.value
      metadata.series = decoded.series.value
      metadata.volume = decoded.volume.value
      metadata.issueNumber = decoded.issueNumber.value
      metadata.title = decoded.title.value
      metadata.notes = decoded.notes.value
      metadata.summary = decoded.summary.value
      metadata.year = decoded.year.value.toIntOrNull() ?: 0
      metadata.month = decoded.month.value.toIntOrNull() ?: 0
      metadata.day = decoded.day.value.toIntOrNull() ?: 0

      metadata.characters = parseNames(decoded.characters.value)
      metadata.teams = parseNames(decoded.teams.value)
      metadata.locations = parseNames(decoded.locations.value)
      metadata.stories = parseNames(decoded.storyArc.value)
      metadata.storyArcNumber = decoded.storyArcNumber.value
      metadata.seriesGroup = decoded.seriesGroup.value

      metadata.credits =
        ComicBookCredits(
          writer = parseNames(decoded.writer.value),
          penciller = parseNames(decoded.penciller.value),
          inker = parseNames(decoded.inker.value),
          colorist = parseNames(decoded.colorist.value),
          letterer = parseNames(decoded.letterer.value),
          coverArtist = parseNames(decoded.coverArtist.value),
          editor = parseNames(decoded.editor.value),
          translator = parseNames(decoded.translator.value),
        )
    } catch (error: Exception) {
      Log.error(TAG, "Failed to extract metadata: ${error.message}")
      error.printStackTrace()
    }
  }

  /**
   * Splits a ComicInfo contributor or classification field into individual names.
   *
   * ComicInfo stores these values as comma-separated strings.
   */
  private fun parseNames(value: String): List<String> =
    value.split(",").map { it.trim() }.filter { it.isNotEmpty() }

  fun displayableTitle(comicBook: ComicBook): String {
    val metadata = comicBook.metadata

    if (metadata.series.isEmpty() || metadata.volume.isEmpty() || metadata.issueNumber.isEmpty()) {
      return comicBook.filename
    }

    return "${metadata.series} V${metadata.volume} #${metadata.issueNumber}"
  }
}
