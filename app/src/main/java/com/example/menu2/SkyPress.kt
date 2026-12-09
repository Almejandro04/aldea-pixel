package com.example.menu2

/** Monotonic clock-driven envelope shared by all three sky effects. */
internal class SkyPress {
    private var startedAt: Long? = null
    private var attackAt = 0L
    private var attackFrom = 0f
    private var releasedAt: Long? = null

    fun begin(timeMs: Long) {
        if (startedAt != null && releasedAt == null) return
        val resumes = isActive(timeMs)
        val current = if (resumes) strength(timeMs) else 0f
        if (!resumes) startedAt = timeMs
        attackAt = timeMs
        attackFrom = current
        releasedAt = null
    }

    fun release(timeMs: Long) {
        if (startedAt != null && releasedAt == null) releasedAt = timeMs
    }

    fun cancel() {
        startedAt = null
        releasedAt = null
    }

    fun isActive(timeMs: Long): Boolean =
        startedAt != null && (releasedAt?.let { timeMs - it < RELEASE_MS } ?: true)

    fun strength(timeMs: Long): Float {
        if (!isActive(timeMs)) return 0f
        val attack = attackFrom + (1f - attackFrom) * smooth((timeMs - attackAt).toFloat() / ATTACK_MS)
        val elapsed = releasedAt?.let { timeMs - it } ?: return attack
        val fade = smooth((elapsed - PLATEAU_MS).toFloat() / (RELEASE_MS - PLATEAU_MS))
        return attack * (1f - fade)
    }

    fun ageSeconds(timeMs: Long): Float =
        startedAt?.let { (timeMs - it).coerceAtLeast(0L) / 1000f } ?: 0f

    private fun smooth(value: Float): Float {
        val x = value.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    private companion object {
        const val ATTACK_MS = 200L
        const val PLATEAU_MS = 190L
        const val RELEASE_MS = 500L
    }
}
