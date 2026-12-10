import Foundation

enum AppDestination: String, CaseIterable, Identifiable {
  case library
  case discover
  case downloads
  case settings

  var id: Self { self }

  var title: String {
    switch self {
    case .library: "Library"
    case .discover: "Discover"
    case .downloads: "Downloads"
    case .settings: "Settings"
    }
  }

  var systemImage: String {
    switch self {
    case .library: "books.vertical"
    case .discover: "safari"
    case .downloads: "arrow.down.circle"
    case .settings: "gear"
    }
  }
}
