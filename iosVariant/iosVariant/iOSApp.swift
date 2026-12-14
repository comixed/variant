/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2025, The ComiXed Project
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

import Foundation
import SwiftUI
import shared

private let TAG = "iOSApp"

@main
struct iOSApp: App {
  private let libraryDirectory: URL

  var body: some Scene {
    WindowGroup {
      HomeView(libraryDirectory: libraryDirectory)
    }
  }

  init() {
    Log().info(tag: TAG, message: "Starting Variant")
    Koin.start()
    let downloadService: DownloadService = Koin.instance.get()
    _ = downloadService.recoverInterruptedDownloads()

    guard
      let documentsDirectory = FileManager.default.urls(
        for: .documentDirectory,
        in: .userDomainMask
      ).first
    else {
      fatalError("Unable to locate the Documents directory.")
    }

    let directory = documentsDirectory.appendingPathComponent("Variant")
    Log().debug(tag: TAG, message: "Directory: \(directory)")

    do {
      try FileManager.default.createDirectory(
        at: directory,
        withIntermediateDirectories: true,
        attributes: nil
      )
    } catch {
      fatalError(
        "Unable to create the library directory: \(error.localizedDescription)"
      )
    }

    libraryDirectory = directory
  }
}
