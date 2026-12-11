/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.comixedproject.variant.android.view.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials

@Composable
fun CatalogConnectionEditor(
  connection: CatalogConnection? = null,
  onDismiss: () -> Unit,
  onSave: (CatalogConfiguration, CatalogCredentials?) -> Unit,
  onRemoveCredentials: (() -> Unit)? = null,
) {
  var name by
    rememberSaveable(connection?.configuration?.id) {
      mutableStateOf(connection?.configuration?.name.orEmpty())
    }
  var rootUrl by
    rememberSaveable(connection?.configuration?.id) {
      mutableStateOf(connection?.configuration?.rootUrl.orEmpty())
    }
  var username by
    rememberSaveable(connection?.configuration?.id) {
      mutableStateOf(connection?.credentials?.username.orEmpty())
    }
  var password by rememberSaveable(connection?.configuration?.id) { mutableStateOf("") }
  var error by rememberSaveable(connection?.configuration?.id) { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (connection == null) "Add catalog" else "Edit catalog") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = rootUrl,
          onValueChange = { rootUrl = it },
          label = { Text("Catalog URL") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Optional credentials", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
          value = username,
          onValueChange = { username = it },
          label = { Text("Username") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = {
            Text(
              if (connection?.credentials != null) "New password (leave blank to keep current)"
              else "Password"
            )
          },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          modifier = Modifier.fillMaxWidth(),
        )
        if (connection?.credentials != null && onRemoveCredentials != null) {
          TextButton(onClick = onRemoveCredentials) { Text("Remove saved credentials") }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          val cleanName = name.trim()
          val cleanUrl = rootUrl.trim()
          val cleanUsername = username.trim()

          val existingCredentials = connection?.credentials

          when {
            cleanName.isEmpty() -> error = "Enter a catalog name."
            cleanUrl.isEmpty() -> error = "Enter the catalog URL."
            (cleanUsername.isEmpty() && password.isNotEmpty()) ||
              (existingCredentials == null && cleanUsername.isNotEmpty() && password.isEmpty()) ->
              error = "Enter both a username and password."
            existingCredentials != null &&
              password.isEmpty() &&
              cleanUsername != existingCredentials.username ->
              error = "Enter a new password when changing the username."
            else -> {
              val configuration =
                CatalogConfiguration(
                  id =
                    connection?.configuration?.id
                      ?: CatalogConfiguration(name = cleanName, rootUrl = cleanUrl).id,
                  name = cleanName,
                  rootUrl = cleanUrl,
                )
              val credentials =
                if (cleanUsername.isNotEmpty() && password.isNotEmpty()) {
                  CatalogCredentials(cleanUsername, password)
                } else {
                  null
                }
              onSave(configuration, credentials)
            }
          }
        }
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
@Preview
fun CatalogConnectionEditorPreview() {
  VariantTheme { CatalogConnectionEditor(onDismiss = {}, onSave = { _, _ -> }) }
}
