/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

import Foundation
import shared

enum AppLocalization {
  static func localized(_ resource: StringResource) -> String {
    Utils.shared.localizedString(stringRes: resource)
  }

  static func localizedFormat(
    _ resource: StringResource,
    arguments: [CVarArg],
  ) -> String {
    let format = resource.bundle.localizedString(
      forKey: resource.resourceId,
      value: nil,
      table: nil,
    )

    let swiftFormat = format.replacingOccurrences(
      of: #"(%\d+\$)s"#,
      with: "$1@",
      options: .regularExpression,
    )

    return String(
      format: swiftFormat,
      locale: Locale.current,
      arguments: arguments,
    )
  }
}
