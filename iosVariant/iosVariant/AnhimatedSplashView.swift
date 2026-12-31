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

import ImageIO
import SwiftUI
import UIKit

struct AnimatedSplashView: UIViewRepresentable {
  let onAnimationFinished: () -> Void

  func makeCoordinator() -> Coordinator {
    Coordinator(onAnimationFinished: onAnimationFinished)
  }

  func makeUIView(context: Context) -> UIImageView {
    let imageView = UIImageView()

    imageView.backgroundColor = .black
    imageView.contentMode = .scaleAspectFit
    imageView.clipsToBounds = true

    guard
      let url = Bundle.main.url(
        forResource: "variant_splash",
        withExtension: "gif",
      ),
      let source = CGImageSourceCreateWithURL(
        url as CFURL,
        nil,
      )
    else {
      fatalError("Unable to load variant_splash.gif")
    }

    let frameCount = CGImageSourceGetCount(source)

    var frames: [UIImage] = []

    for index in 0..<frameCount {
      guard
        let cgImage = CGImageSourceCreateImageAtIndex(
          source,
          index,
          nil,
        )
      else {
        continue
      }

      frames.append(UIImage(cgImage: cgImage))
    }

    guard !frames.isEmpty else {
      fatalError("The splash animation contains no frames")
    }

    imageView.image = frames.last
    imageView.animationImages = frames
    imageView.animationDuration = 3.6
    imageView.animationRepeatCount = 1
    imageView.startAnimating()

    DispatchQueue.main.asyncAfter(deadline: .now() + 5.6) {
      imageView.stopAnimating()
      imageView.animationImages = nil
      imageView.image = frames.last

      context.coordinator.finish()
    }

    return imageView
  }

  func updateUIView(
    _ uiView: UIImageView,
    context: Context,
  ) {}

  final class Coordinator {
    private let onAnimationFinished: () -> Void
    private var hasFinished = false

    init(onAnimationFinished: @escaping () -> Void) {
      self.onAnimationFinished = onAnimationFinished
    }

    func finish() {
      guard !hasFinished else { return }

      hasFinished = true
      onAnimationFinished()
    }
  }
}
