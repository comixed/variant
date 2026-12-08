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

package org.comixedproject.variant.opds

import org.comixedproject.variant.model.catalog.CatalogContributor
import org.comixedproject.variant.model.catalog.CatalogFeed
import org.comixedproject.variant.model.catalog.CatalogGroup
import org.comixedproject.variant.model.catalog.CatalogLink
import org.comixedproject.variant.model.catalog.CatalogPublication
import org.readium.r2.opds.OPDS1Parser
import org.readium.r2.opds.OPDS2Parser
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.InternalReadiumApi
import org.readium.r2.shared.opds.Feed
import org.readium.r2.shared.opds.Group
import org.readium.r2.shared.publication.Contributor
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.Url

@OptIn(InternalReadiumApi::class, ExperimentalReadiumApi::class)
object ReadiumCatalogParser {

  fun parseOpds1(bytes: ByteArray, url: String): CatalogFeed? {
    val readiumUrl = requireNotNull(Url(url)) { "Invalid OPDS catalog URL: $url" }

    return OPDS1Parser.parse(bytes, readiumUrl).feed?.toCatalogFeed()
  }

  fun parseOpds2(bytes: ByteArray, url: String): CatalogFeed? {
    val readiumUrl = requireNotNull(Url(url)) { "Invalid OPDS catalog URL: $url" }

    return OPDS2Parser.parse(bytes, readiumUrl).feed?.toCatalogFeed()
  }

  private fun Feed.toCatalogFeed() =
    CatalogFeed(
      title = title,
      href = href.toString(),
      links = links.map { it.toCatalogLink(href) },
      navigation = navigation.map { it.toCatalogLink(href) },
      groups = groups.map { it.toCatalogGroup(href) },
      publications = publications.map { it.toCatalogPublication(href) },
      currentPage = metadata.currentPage,
      itemsPerPage = metadata.itemsPerPage,
      numberOfItems = metadata.numberOfItems,
    )

  private fun Group.toCatalogGroup(catalogUrl: Url) =
    CatalogGroup(
      title = title,
      links = links.map { it.toCatalogLink(catalogUrl) },
      navigation = navigation.map { it.toCatalogLink(catalogUrl) },
      publications = publications.map { it.toCatalogPublication(catalogUrl) },
    )

  private fun Link.toCatalogLink(baseUrl: Url) = toCatalogLink(url(baseUrl).toString())

  private fun Link.toCatalogLink(resolvedHref: String) =
    CatalogLink(
      href = resolvedHref,
      title = title,
      relations = rels.toList(),
      mediaType = mediaType?.toString(),
      templated = href.isTemplated,
    )

  private fun Publication.toCatalogPublication(catalogUrl: Url) =
    CatalogPublication(
      href = linkWithRel("self")?.let { url(it).toString() },
      identifier = metadata.identifier,
      title = metadata.title,
      subtitle = metadata.localizedSubtitle?.string,
      description = metadata.description,
      authors = metadata.authors.map { it.toCatalogContributor() },
      artists = metadata.artists.map { it.toCatalogContributor() },
      publishers = metadata.publishers.map { it.toCatalogContributor() },
      series = metadata.belongsToSeries.map { it.toCatalogContributor() },
      published = metadata.published?.toString(),
      coverUrl = findCoverUrl(catalogUrl),
      subjects = metadata.subjects.map { it.name },
      acquisitionLinks =
        links
          .filter { link -> link.rels.any { it.startsWith(ACQUISITION_RELATION) } }
          .map { link -> link.toCatalogLink(link.url(catalogUrl).toString()) },
    )

  private fun Publication.findCoverUrl(catalogUrl: Url): String? {
    val imageLinks =
      subcollections["images"].orEmpty().flatMap { it.links } +
        links.filter { link -> link.rels.any { it in IMAGE_RELATIONS } }

    return imageLinks
      .firstOrNull { IMAGE_RELATIONS.first() in it.rels }
      ?.url(catalogUrl)
      ?.toString() ?: imageLinks.firstOrNull()?.url(catalogUrl)?.toString()
  }

  private fun Contributor.toCatalogContributor() =
    CatalogContributor(name = name, roles = roles.toList(), position = position)

  private const val ACQUISITION_RELATION = "http://opds-spec.org/acquisition"

  private val IMAGE_RELATIONS =
    listOf("http://opds-spec.org/image", "http://opds-spec.org/image-thumbnail", "cover")
}
