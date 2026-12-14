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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ComicArchiveFormatTest {
  @Test
  fun `recognizes comic zip media types`() {
    assertEquals(
      ComicArchiveFormat.CBZ,
      ComicArchiveFormat.fromAcquisition("application/vnd.comicbook+zip", "download"),
    )
    assertEquals(
      ComicArchiveFormat.CBZ,
      ComicArchiveFormat.fromAcquisition("application/zip", "download"),
    )
    assertEquals(
      ComicArchiveFormat.CBZ,
      ComicArchiveFormat.fromAcquisition("application/x-cbz", "download"),
    )
  }

  @Test
  fun `recognizes media types with parameters`() {
    assertEquals(
      ComicArchiveFormat.CBZ,
      ComicArchiveFormat.fromAcquisition("application/zip; charset=binary", "download"),
    )
  }

  @Test
  fun `recognizes cbz and zip filename extensions`() {
    assertEquals(ComicArchiveFormat.CBZ, ComicArchiveFormat.fromAcquisition(null, "comic.cbz"))
    assertEquals(ComicArchiveFormat.CBZ, ComicArchiveFormat.fromAcquisition(null, "comic.zip"))
    assertEquals(ComicArchiveFormat.CBZ, ComicArchiveFormat.fromAcquisition(null, "comic.CBZ"))
  }

  @Test
  fun `ignores query and fragment when detecting filename extension`() {
    assertEquals(
      ComicArchiveFormat.CBZ,
      ComicArchiveFormat.fromAcquisition(null, "https://example.org/comic.cbz?token=123#download"),
    )
  }

  @Test
  fun `rejects unsupported media types`() {
    assertNull(ComicArchiveFormat.fromAcquisition("application/epub+zip", "comic.cbz"))
    assertNull(ComicArchiveFormat.fromAcquisition("application/x-cbr", "comic.cbr"))
    assertNull(ComicArchiveFormat.fromAcquisition("application/x-cb7", "comic.cb7"))
    assertNull(ComicArchiveFormat.fromAcquisition("application/octet-stream", "download"))
  }

  @Test
  fun `rejects unsupported filename extensions`() {
    assertNull(ComicArchiveFormat.fromAcquisition(null, "comic.cbr"))
    assertNull(ComicArchiveFormat.fromAcquisition(null, "comic.cb7"))
    assertNull(ComicArchiveFormat.fromAcquisition(null, "comic.epub"))
  }

  @Test
  fun `rejects conflicting media type and filename extension`() {
    assertNull(ComicArchiveFormat.fromAcquisition("application/zip", "comic.cbr"))
  }

  @Test
  fun `rejects extensionless acquisition without a recognized media type`() {
    assertNull(ComicArchiveFormat.fromAcquisition(null, "https://example.org/download"))
  }
}
