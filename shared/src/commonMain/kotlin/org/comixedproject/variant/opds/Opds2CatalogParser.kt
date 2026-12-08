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

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import org.comixedproject.variant.model.catalog.CatalogContributor
import org.comixedproject.variant.model.catalog.CatalogFeed
import org.comixedproject.variant.model.catalog.CatalogGroup
import org.comixedproject.variant.model.catalog.CatalogLink
import org.comixedproject.variant.model.catalog.CatalogPublication

object Opds2CatalogParser {

  private val json = Json { ignoreUnknownKeys = true }

  private data class ParsedLink(val originalHref: String, val catalogLink: CatalogLink)

  fun parse(bytes: ByteArray, catalogUrl: String): CatalogFeed {
    val root =
      json.parseToJsonElement(bytes.decodeToString()).asObject()
        ?: throw IllegalArgumentException("OPDS 2 document must be a JSON object")

    val metadata =
      root["metadata"].asObject()
        ?: throw IllegalArgumentException("OPDS 2 feed is missing metadata")

    val title =
      metadata.localizedString("title")
        ?: throw IllegalArgumentException("OPDS 2 feed is missing its title")

    return CatalogFeed(
      title = title,
      href = catalogUrl,
      links = root.links("links", catalogUrl),
      navigation = root.links("navigation", catalogUrl),
      groups = root.array("groups").map { it.toGroup(catalogUrl) },
      publications = root.array("publications").map { it.toPublication(catalogUrl) },
      currentPage = metadata.int("currentPage"),
      itemsPerPage = metadata.int("itemsPerPage"),
      numberOfItems = metadata.int("numberOfItems"),
    )
  }

  private fun JsonElement.toGroup(catalogUrl: String): CatalogGroup {
    val group = asObject() ?: throw IllegalArgumentException("OPDS 2 group must be a JSON object")

    val metadata =
      group["metadata"].asObject()
        ?: throw IllegalArgumentException("OPDS 2 group is missing metadata")

    val title =
      metadata.localizedString("title")
        ?: throw IllegalArgumentException("OPDS 2 group is missing its title")

    return CatalogGroup(
      title = title,
      links = group.links("links", catalogUrl),
      navigation = group.links("navigation", catalogUrl),
      publications = group.array("publications").map { it.toPublication(catalogUrl) },
    )
  }

  private fun JsonElement.toPublication(catalogUrl: String): CatalogPublication {
    val publication =
      asObject() ?: throw IllegalArgumentException("OPDS 2 publication must be a JSON object")

    val metadata =
      publication["metadata"].asObject()
        ?: throw IllegalArgumentException("OPDS 2 publication is missing metadata")

    val parsedLinks = publication.parsedLinks("links")
    val selfLink = parsedLinks.firstOrNull { "self" in it.catalogLink.relations }

    val publicationUrl =
      selfLink?.let { CatalogUrlResolver.resolve(catalogUrl, it.originalHref) } ?: catalogUrl

    val acquisitionLinks =
      parsedLinks
        .filter { link -> link.catalogLink.relations.any { it.startsWith(ACQUISITION_RELATION) } }
        .map { link ->
          link.catalogLink.copy(
            href = CatalogUrlResolver.resolve(publicationUrl, link.originalHref)
          )
        }

    val imageLinks =
      publication.parsedLinks("images").map { link ->
        link.catalogLink.copy(href = CatalogUrlResolver.resolve(publicationUrl, link.originalHref))
      } +
        parsedLinks
          .filter { link -> link.catalogLink.relations.any { it in IMAGE_RELATIONS } }
          .map { link ->
            link.catalogLink.copy(
              href = CatalogUrlResolver.resolve(publicationUrl, link.originalHref)
            )
          }

    val coverUrl =
      imageLinks.firstOrNull { IMAGE_RELATIONS.first() in it.relations }?.href
        ?: imageLinks.firstOrNull()?.href

    return CatalogPublication(
      href = selfLink?.let { CatalogUrlResolver.resolve(catalogUrl, it.originalHref) },
      identifier = metadata.string("identifier"),
      title = metadata.localizedString("title"),
      subtitle = metadata.string("subtitle"),
      description = metadata.string("description"),
      authors = metadata.contributors("author", "authors"),
      artists = metadata.contributors("artist", "artists"),
      publishers = metadata.contributors("publisher", "publishers"),
      series = metadata.belongsToSeries(),
      published = metadata.string("published"),
      coverUrl = coverUrl,
      subjects = metadata.strings("subject"),
      acquisitionLinks = acquisitionLinks,
    )
  }

  private fun JsonObject.links(property: String, baseUrl: String): List<CatalogLink> =
    parsedLinks(property).map { link ->
      if (link.catalogLink.templated) {
        link.catalogLink
      } else {
        link.catalogLink.copy(href = CatalogUrlResolver.resolve(baseUrl, link.originalHref))
      }
    }

  private fun JsonObject.parsedLinks(property: String): List<ParsedLink> =
    array(property).map { element ->
      val link =
        element.asObject() ?: throw IllegalArgumentException("OPDS 2 link must be a JSON object")

      val href =
        link.string("href") ?: throw IllegalArgumentException("OPDS 2 link is missing href")

      val relations =
        when (val rel = link["rel"]) {
          null -> emptyList()
          is JsonArray -> rel.mapNotNull { it.asString() }
          else -> listOfNotNull(rel.asString())
        }

      val templated = link.boolean("templated") ?: false

      ParsedLink(
        originalHref = href,
        catalogLink =
          CatalogLink(
            href = href,
            title = link.string("title"),
            relations = relations,
            mediaType = link.string("type"),
            templated = templated,
          ),
      )
    }

  private fun JsonObject.contributors(vararg properties: String): List<CatalogContributor> {
    val elements = properties.firstNotNullOfOrNull { this[it] } ?: return emptyList()

    val contributors =
      when (elements) {
        is JsonArray -> elements.toList()
        else -> listOf(elements)
      }

    return contributors.mapNotNull { element ->
      val contributor =
        when (element) {
          is JsonPrimitive -> {
            val name = element.contentOrNull ?: return@mapNotNull null
            return@mapNotNull CatalogContributor(name = name)
          }
          is JsonObject -> element
          else -> return@mapNotNull null
        }

      val name = contributor.string("name") ?: return@mapNotNull null

      val roles =
        when (val role = contributor["role"]) {
          null -> emptyList()
          is JsonArray -> role.mapNotNull { it.asString() }
          else -> listOfNotNull(role.asString())
        }

      CatalogContributor(name = name, roles = roles, position = contributor.double("position"))
    }
  }

  private fun JsonObject.belongsToSeries(): List<CatalogContributor> =
    this["belongsTo"].asObject()?.contributors("series") ?: emptyList()

  private fun JsonObject.array(property: String): List<JsonElement> = this[property].asArray()

  private fun JsonObject.string(property: String): String? = this[property].asString()

  private fun JsonObject.int(property: String): Int? = this[property].asInt()

  private fun JsonObject.double(property: String): Double? = this[property].asDouble()

  private fun JsonObject.boolean(property: String): Boolean? = this[property].asBoolean()

  private fun JsonObject.localizedString(property: String): String? {
    val value = this[property] ?: return null

    value.asString()?.let {
      return it
    }

    val translations = value.asObject() ?: return null

    return translations.entries
      .firstOrNull {
        it.key.equals("en", ignoreCase = true) || it.key.startsWith("en-", ignoreCase = true)
      }
      ?.value
      ?.asString()
      ?.takeIf { it.isNotBlank() }
      ?: translations.values.firstNotNullOfOrNull { it.asString()?.takeIf(String::isNotBlank) }
  }

  private fun JsonObject.strings(property: String): List<String> {
    val value = this[property] ?: return emptyList()

    val elements = if (value is JsonArray) value.toList() else listOf(value)

    return elements.mapNotNull { element ->
      element.asString() ?: element.asObject()?.string("name")
    }
  }

  private fun JsonElement?.asObject(): JsonObject? = this as? JsonObject

  private fun JsonElement?.asArray(): List<JsonElement> =
    (this as? JsonArray)?.toList() ?: emptyList()

  private fun JsonElement?.asString(): String? = (this as? JsonPrimitive)?.contentOrNull

  private fun JsonElement?.asInt(): Int? = (this as? JsonPrimitive)?.intOrNull

  private fun JsonElement?.asDouble(): Double? = (this as? JsonPrimitive)?.doubleOrNull

  private fun JsonElement?.asBoolean(): Boolean? = (this as? JsonPrimitive)?.booleanOrNull

  private const val ACQUISITION_RELATION = "http://opds-spec.org/acquisition"

  private val IMAGE_RELATIONS =
    listOf("http://opds-spec.org/image", "http://opds-spec.org/image-thumbnail", "cover")
}
