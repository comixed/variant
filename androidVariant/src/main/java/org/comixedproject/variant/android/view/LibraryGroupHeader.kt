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

package org.comixedproject.variant.android.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.library_collapse_group
import org.comixedproject.variant.resources.library_expand_group
import org.comixedproject.variant.resources.library_group_other
import org.comixedproject.variant.resources.library_group_ungrouped

@Composable
fun LibraryGroupHeader(title: String, expanded: Boolean, onToggle: () -> Unit) {
  val displayTitle =
    when (title) {
      "Other" -> stringResource(MR.strings.library_group_other)
      "Ungrouped" -> stringResource(MR.strings.library_group_ungrouped)
      else -> title
    }

  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
      contentDescription =
        stringResource(
          if (expanded) MR.strings.library_collapse_group else MR.strings.library_expand_group,
          displayTitle,
        ),
    )
    Text(text = displayTitle, style = MaterialTheme.typography.titleMedium)
  }
}

@Preview(showBackground = true)
@Composable
fun LibraryGroupHeaderPreview() {
  VariantTheme { LibraryGroupHeader(title = "Batman", expanded = true, onToggle = {}) }
}
