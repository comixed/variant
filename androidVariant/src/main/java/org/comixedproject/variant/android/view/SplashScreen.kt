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

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Movie
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView

@Suppress("DEPRECATION")
private class OneShotGifDrawable(
  context: Context,
  resourceId: Int,
  private val onAnimationFinished: () -> Unit,
) : Drawable(), Runnable, android.graphics.drawable.Animatable {

  private val movie =
    context.resources.openRawResource(resourceId).use { Movie.decodeStream(it) }
      ?: error("Unable to decode the splash animation")

  private val duration = movie.duration().coerceAtLeast(1)

  private var startedAt = 0L
  private var running = false
  private var finished = false

  override fun start() {
    if (running || finished) return

    running = true
    startedAt = SystemClock.uptimeMillis()
    scheduleSelf(this, startedAt)
  }

  override fun stop() {
    running = false
    unscheduleSelf(this)
  }

  override fun isRunning(): Boolean = running

  override fun run() {
    if (!running) return

    val elapsed = (SystemClock.uptimeMillis() - startedAt).coerceAtMost(duration.toLong())

    movie.setTime(elapsed.toInt().coerceAtMost(duration - 1))

    invalidateSelf()

    if (elapsed >= duration) {
      running = false
      finished = true
      movie.setTime(duration - 1)
      invalidateSelf()

      android.os
        .Handler(android.os.Looper.getMainLooper())
        .postDelayed({ onAnimationFinished() }, 2_000L)
    } else {
      scheduleSelf(this, SystemClock.uptimeMillis() + 16L)
    }
  }

  override fun draw(canvas: Canvas) {
    val bounds = bounds
    if (bounds.isEmpty) return

    val scale =
      minOf(bounds.width().toFloat() / movie.width(), bounds.height().toFloat() / movie.height())

    val scaledWidth = movie.width() * scale
    val scaledHeight = movie.height() * scale

    val left = bounds.left + (bounds.width() - scaledWidth) / 2f
    val top = bounds.top + (bounds.height() - scaledHeight) / 2f

    val saveCount = canvas.save()

    canvas.clipRect(bounds)
    canvas.translate(left, top)
    canvas.scale(scale, scale)
    movie.draw(canvas, 0f, 0f)

    canvas.restoreToCount(saveCount)
  }

  override fun getIntrinsicWidth(): Int = movie.width()

  override fun getIntrinsicHeight(): Int = movie.height()

  override fun setAlpha(alpha: Int) = Unit

  override fun setColorFilter(colorFilter: ColorFilter?) = Unit

  @Deprecated("Deprecated in Android") override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

@Composable
fun SplashScreen(modifier: Modifier = Modifier, onAnimationFinished: () -> Unit) {
  Box(
    modifier = modifier.fillMaxSize().background(Color.Black),
    contentAlignment = Alignment.Center,
  ) {
    AndroidView(
      modifier = Modifier.fillMaxSize(),
      factory = { context ->
        val resourceId =
          context.resources.getIdentifier("variant_splash", "raw", context.packageName)

        check(resourceId != 0) { "Missing Android splash animation: res/raw/variant_splash.gif" }

        ImageView(context).apply {
          scaleType = ImageView.ScaleType.FIT_CENTER

          val drawable =
            OneShotGifDrawable(
              context = context,
              resourceId = resourceId,
              onAnimationFinished = onAnimationFinished,
            )

          setImageDrawable(drawable)
          drawable.start()
        }
      },
    )
  }
}
