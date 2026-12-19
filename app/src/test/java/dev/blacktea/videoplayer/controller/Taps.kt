package dev.blacktea.videoplayer.controller

/** The double tap limits the tests pass where the view passes the system's: Android's default time, and a distance in pixels. */
const val DOUBLE_TAP_TIMEOUT_MS = 300L
const val DOUBLE_TAP_SLOP = 100f

/** The time of the latest helper tap. Each helper starts well after the one before, so taps of separate calls never pair up. */
private var lastHelperTapMs = 0L

/** A single tap at [x] on a picture [width] by [height], reported the way the view reports it. */
fun PlayerController.tap(x: Float, width: Float, height: Float) {
    lastHelperTapMs += 10_000
    taps.onPictureTapped(x, height / 2, x, lastHelperTapMs, width, height, DOUBLE_TAP_TIMEOUT_MS, DOUBLE_TAP_SLOP)
}

/** Two quick taps at [x] on a picture [width] by [height]: a double tap. */
fun PlayerController.doubleTap(x: Float, width: Float, height: Float) {
    lastHelperTapMs += 10_000
    taps.onPictureTapped(x, height / 2, x, lastHelperTapMs, width, height, DOUBLE_TAP_TIMEOUT_MS, DOUBLE_TAP_SLOP)
    taps.onPictureTapped(x, height / 2, x, lastHelperTapMs + 100, width, height, DOUBLE_TAP_TIMEOUT_MS, DOUBLE_TAP_SLOP)
}
