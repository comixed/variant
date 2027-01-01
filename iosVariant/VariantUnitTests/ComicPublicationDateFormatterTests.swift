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

import XCTest

@testable import Variant

final class ComicPublicationDateFormatterTests: XCTestCase {
  func testFormatsMonthAndYear() {
    let result = ComicPublicationDateFormatter.format(
      year: 1963,
      month: 5,
      locale: Locale(identifier: "en_US"),
    )

    XCTAssertEqual(result, "May 1963")
  }

  func testDefaultsToJanuaryWhenMonthIsZero() {
    let result = ComicPublicationDateFormatter.format(
      year: 1963,
      month: 0,
      locale: Locale(identifier: "en_US"),
    )

    XCTAssertEqual(result, "January 1963")
  }

  func testReturnsNilWhenMonthIsInvalid() {
    let result = ComicPublicationDateFormatter.format(
      year: 1963,
      month: 13,
      locale: Locale(identifier: "en_US"),
    )

    XCTAssertNil(result)
  }

  func testReturnsNilWhenYearIsZero() {
    let result = ComicPublicationDateFormatter.format(
      year: 0,
      month: 5,
      locale: Locale(identifier: "en_US"),
    )

    XCTAssertNil(result)
  }
}
