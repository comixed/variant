/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License
 * as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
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

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.ExperimentalXmlUtilApi
import nl.adaptivity.xmlutil.XmlDeclMode
import nl.adaptivity.xmlutil.core.XmlVersion
import nl.adaptivity.xmlutil.serialization.XML
import nl.adaptivity.xmlutil.serialization.XmlConfig
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName
import org.comixedproject.variant.model.catalog.CatalogContributor
import org.comixedproject.variant.model.catalog.CatalogFeed
import org.comixedproject.variant.model.catalog.CatalogGroup
import org.comixedproject.variant.model.catalog.CatalogLink
import org.comixedproject.variant.model.catalog.CatalogPublication

private const val ATOM_NAMESPACE = "http://www.w3.org/2005/Atom"
private const val DC_NAMESPACE = "http://purl.org/dc/elements/1.1/"
private const val ACQUISITION_RELATION = "http://opds-spec.org/acquisition"
private const val IMAGE_RELATION = "http://opds-spec.org/image"

object Opds1CatalogParser {

  private val xml = XML {
    xmlVersion = XmlVersion.XML10
    xmlDeclMode = XmlDeclMode.Auto
    defaultPolicy { unknownChildHandler = XmlConfig.IGNORING_UNKNOWN_CHILD_HANDLER }
  }

  private data class ParsedEntry(
    val publication: CatalogPublication?,
    val navigation: List<CatalogLink>,
    val collection: CatalogLink?,
  )

  @OptIn(ExperimentalXmlUtilApi::class)
  fun parse(bytes: ByteArray, catalogUrl: String): CatalogFeed {
    require(catalogUrl.startsWith("http://") || catalogUrl.startsWith("https://")) {
      "Invalid OPDS catalog URL: $catalogUrl"
    }

    val atomFeed =
      try {
        xml.decodeFromString(AtomFeed.serializer(), bytes.decodeToString())
      } catch (exception: Exception) {
        if (exception is IllegalArgumentException) throw exception
        throw IllegalArgumentException("Invalid OPDS 1 catalog document", exception)
      }

    require(atomFeed.title.isNotBlank()) { "Invalid OPDS 1 catalog document: missing feed title" }

    val parsedEntries = atomFeed.entries.map { it.toParsedEntry(catalogUrl) }

    val groupedEntries =
      parsedEntries.filter { it.collection != null }.groupBy { it.collection!!.href }

    val groups =
      groupedEntries.map { (href, entries) ->
        val collection = entries.first().collection!!

        val groupNavigation = entries.flatMap { it.navigation }.distinctBy { it.href }

        CatalogGroup(
          title = collection.title ?: groupNavigation.firstOrNull()?.title ?: href,
          links = listOf(collection.copy(relations = (collection.relations + "self").distinct())),
          navigation = groupNavigation,
          publications = entries.mapNotNull { it.publication },
        )
      }

    val navigation = parsedEntries.filter { it.collection == null }.flatMap { it.navigation }

    val publications =
      parsedEntries.mapNotNull { parsed ->
        if (parsed.collection == null) parsed.publication else null
      }

    return CatalogFeed(
      title = atomFeed.title,
      href = catalogUrl,
      links = atomFeed.links.map { it.toCatalogLink(catalogUrl) },
      navigation = navigation,
      groups = groups,
      publications = publications,
    )
  }

  private fun AtomEntry.toParsedEntry(catalogUrl: String): ParsedEntry {
    val collectionLink =
      links
        .firstOrNull { it.rel == "collection" }
        ?.let { link ->
          CatalogLink(
            href = CatalogUrlResolver.resolve(catalogUrl, link.href),
            title = link.title,
            relations = listOf("collection"),
            mediaType = link.type,
          )
        }

    val navigation =
      links
        .filter { it.rel == "subsection" }
        .map { link ->
          CatalogLink(
            href = CatalogUrlResolver.resolve(catalogUrl, link.href),
            title = title,
            relations = listOf("subsection"),
            mediaType = link.type,
          )
        }

    val acquisitionLinks =
      links
        .filter { it.rel.startsWith(ACQUISITION_RELATION) }
        .map { link ->
          CatalogLink(
            href = CatalogUrlResolver.resolve(catalogUrl, link.href),
            title = link.title,
            relations = listOf(link.rel),
            mediaType = link.type,
          )
        }

    val imageRelations = listOf(IMAGE_RELATION, "http://opds-spec.org/image-thumbnail", "cover")

    val imageLinks = links.filter { it.rel in imageRelations }

    val coverUrl =
      imageLinks
        .firstOrNull { it.rel == imageRelations.first() }
        ?.let { CatalogUrlResolver.resolve(catalogUrl, it.href) }
        ?: imageLinks.firstOrNull()?.let { CatalogUrlResolver.resolve(catalogUrl, it.href) }

    val publicationHref =
      links
        .firstOrNull { it.rel == "self" }
        ?.let { CatalogUrlResolver.resolve(catalogUrl, it.href) }

    val hasPublicationLink = acquisitionLinks.isNotEmpty()

    val publication =
      if (hasPublicationLink) {
        CatalogPublication(
          href = publicationHref,
          identifier = id,
          title = title,
          subtitle = subtitle,
          description = description,
          authors = authors.map { CatalogContributor(name = it.name) },
          creators = creators.map { CatalogContributor(name = it) },
          publishers = publishers.map { CatalogContributor(name = it) },
          published = published,
          coverUrl = coverUrl,
          subjects = subjects,
          acquisitionLinks = acquisitionLinks,
        )
      } else {
        null
      }

    return ParsedEntry(
      publication = publication,
      navigation = navigation,
      collection = collectionLink,
    )
  }

  private fun AtomLink.toCatalogLink(catalogUrl: String) =
    CatalogLink(
      href = CatalogUrlResolver.resolve(catalogUrl, href),
      title = title,
      relations = listOfNotNull(rel.takeIf { it.isNotBlank() }),
      mediaType = type,
    )
}

@Serializable
@XmlSerialName(value = "feed", namespace = ATOM_NAMESPACE, prefix = "")
private data class AtomFeed(
  @XmlElement(true)
  @XmlSerialName(value = "title", namespace = ATOM_NAMESPACE, prefix = "")
  val title: String = "",
  @XmlSerialName(value = "link", namespace = ATOM_NAMESPACE, prefix = "")
  val links: List<AtomLink> = emptyList(),
  @XmlSerialName(value = "entry", namespace = ATOM_NAMESPACE, prefix = "")
  val entries: List<AtomEntry> = emptyList(),
)

@Serializable
@XmlSerialName(value = "entry", namespace = ATOM_NAMESPACE, prefix = "")
private data class AtomEntry(
  @XmlElement(true)
  @XmlSerialName(value = "id", namespace = ATOM_NAMESPACE, prefix = "")
  val id: String? = null,
  @XmlElement(true)
  @XmlSerialName(value = "title", namespace = ATOM_NAMESPACE, prefix = "")
  val title: String? = null,
  @XmlElement(true)
  @XmlSerialName(value = "subtitle", namespace = ATOM_NAMESPACE, prefix = "")
  val subtitle: String? = null,
  @XmlSerialName(value = "author", namespace = ATOM_NAMESPACE, prefix = "")
  val authors: List<AtomAuthor> = emptyList(),
  @XmlElement(true)
  @XmlSerialName(value = "creator", namespace = DC_NAMESPACE, prefix = "dc")
  val creators: List<String> = emptyList(),
  @XmlSerialName(value = "link", namespace = ATOM_NAMESPACE, prefix = "")
  val links: List<AtomLink> = emptyList(),
  @XmlElement(true)
  @XmlSerialName(value = "description", namespace = DC_NAMESPACE, prefix = "dc")
  val description: String? = null,
  @XmlElement(true)
  @XmlSerialName(value = "publisher", namespace = DC_NAMESPACE, prefix = "dc")
  val publishers: List<String> = emptyList(),
  @XmlElement(true)
  @XmlSerialName(value = "date", namespace = DC_NAMESPACE, prefix = "dc")
  val published: String? = null,
  @XmlElement(true)
  @XmlSerialName(value = "subject", namespace = DC_NAMESPACE, prefix = "dc")
  val subjects: List<String> = emptyList(),
)

@Serializable
@XmlSerialName(value = "author", namespace = ATOM_NAMESPACE, prefix = "")
private data class AtomAuthor(
  @XmlElement(true)
  @XmlSerialName(value = "name", namespace = ATOM_NAMESPACE, prefix = "")
  val name: String = ""
)

@Serializable
@XmlSerialName(value = "link", namespace = ATOM_NAMESPACE, prefix = "")
private data class AtomLink(
  @XmlSerialName(value = "rel", namespace = "", prefix = "")
  @XmlElement(false)
  val rel: String = "alternate",
  @XmlSerialName(value = "href", namespace = "", prefix = "")
  @XmlElement(false)
  val href: String = "",
  @XmlSerialName(value = "type", namespace = "", prefix = "")
  @XmlElement(false)
  val type: String? = null,
  @XmlSerialName(value = "title", namespace = "", prefix = "")
  @XmlElement(false)
  val title: String? = null,
)
