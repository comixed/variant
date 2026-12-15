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

package org.comixedproject.variant.adaptor

import com.oldguy.common.io.File
import java.io.File as JavaFile
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ArchiveAPITest {

  @Test
  fun `load comic book reads pages in deterministic filename order and extracts metadata`() =
    runTest {
      val archive = exampleArchive()

      val comicBook = ArchiveAPI.loadComicBook(archive)

      assertEquals("example.cbz", comicBook.filename)
      assertEquals(
        listOf("example.jpeg", "example.jpg", "example.png", "exampleCBR.jpg"),
        comicBook.pages.map { it.filename },
      )

      assertEquals("Test Title", comicBook.metadata.title)
      assertEquals("Test Series", comicBook.metadata.series)
      assertEquals("Test Publisher", comicBook.metadata.publisher)
      assertEquals("2011", comicBook.metadata.volume)
      assertEquals("24", comicBook.metadata.issueNumber)
      assertEquals("Test summary <em>inner tag</em>", comicBook.metadata.summary)
      assertEquals("Test notes", comicBook.metadata.notes)
      assertEquals(2013, comicBook.metadata.year)
      assertEquals(12, comicBook.metadata.month)
    }

  @Test
  fun `load page reads image bytes from archive`() = runTest {
    val archive = exampleArchive()

    val image = ArchiveAPI.loadPage(archive.path, "example.jpg")

    assertNotNull(image)
    assertTrue(image.isNotEmpty())
  }

  @Test
  fun `load cover returns the same image data as loading the page`() = runTest {
    val archive = exampleArchive()

    val cover = ArchiveAPI.loadCover(archive.path, "example.jpeg")
    val page = ArchiveAPI.loadPage(archive.path, "example.jpeg")

    assertNotNull(cover)
    assertContentEquals(cover, page)
  }

  @Test
  fun `load page returns null when the requested entry does not exist`() = runTest {
    val archive = exampleArchive()

    assertNull(ArchiveAPI.loadPage(archive.path, "missing.jpg"))
  }

  @Test
  fun `invalidate comic removes cached images`() = runTest {
    val resource = assertNotNull(javaClass.classLoader?.getResource("example.cbz"))
    val temporaryArchive = JavaFile.createTempFile("archive-api-", ".cbz")

    try {
      JavaFile(resource.toURI()).copyTo(temporaryArchive, overwrite = true)
      val filename = temporaryArchive.absolutePath

      val original = assertNotNull(ArchiveAPI.loadPage(filename, "example.jpg"))
      assertTrue(original.isNotEmpty())

      assertTrue(temporaryArchive.delete())

      val cached = ArchiveAPI.loadPage(filename, "example.jpg")
      assertContentEquals(original, cached)

      ArchiveAPI.invalidateComic(filename)

      assertNull(ArchiveAPI.loadPage(filename, "example.jpg"))
    } finally {
      temporaryArchive.delete()
      ArchiveAPI.invalidateComic(temporaryArchive.absolutePath)
    }
  }

  private fun exampleArchive(): File {
    val resource = assertNotNull(javaClass.classLoader?.getResource("example.cbz"))
    return File(JavaFile(resource.toURI()).absolutePath)
  }
}
