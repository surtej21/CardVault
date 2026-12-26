package com.example.cardvault

/** Process-local deadline. Supply elapsedRealtime so device sleep counts as idle. */
object SessionKeeper {
    const val TIMEOUT_MS = 60_000L
    private var deadline = 0L

    fun start(now: Long) {
        deadline = now + TIMEOUT_MS
    }

    fun remaining(now: Long): Long = (deadline - now).coerceIn(0L, TIMEOUT_MS)

    /** A late interaction must never revive an expired session. */
    fun interact(now: Long): Boolean {
        if (remaining(now) == 0L) return false
        start(now)
        return true
    }
}
