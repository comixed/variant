/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2027, The ComiXed Project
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

enum ComicPublicationDateFormatter {
  static func format(
    year: Int32,
    month: Int32,
    locale: Locale = .current,
  ) -> String? {
    guard year > 0 else {
      return nil
    }

    let selectedMonth = month > 0 ? month : 1

    guard selectedMonth <= 12 else {
      return nil
    }

    var calendar = Calendar.current
    calendar.locale = locale

    var components = DateComponents()
    components.year = Int(year)
    components.month = Int(selectedMonth)

    guard let date = calendar.date(from: components) else {
      return nil
    }

    return date.formatted(
      .dateTime
        .locale(locale)
        .month(.wide)
        .year()
    )
  }
}
