package com.example.cardvault

import kotlin.math.abs

internal enum class CardGesture { PENDING, SCROLL, SWIPE }

internal object CardMotion {
    fun gesture(dx: Float, dy: Float, slop: Int) = when {
        maxOf(abs(dx), abs(dy)) <= slop -> CardGesture.PENDING
        abs(dx) > abs(dy) * 1.3f -> CardGesture.SWIPE
        else -> CardGesture.SCROLL
    }

    // A fast flick wins over distance. Otherwise use hysteresis so a small
    // nudge does not reverse a previously settled tray.
    fun shouldOpen(wasOpen: Boolean, fraction: Float, velocityDp: Float): Boolean = when {
        velocityDp < -650f -> true
        velocityDp > 650f -> false
        wasOpen -> fraction > 0.6f
        else -> fraction >= 0.4f
    }

    fun tilt(position: Float, length: Int): Float =
        if (length <= 0) 0f else (2f * position / length - 1f).coerceIn(-1f, 1f)
}
